package dev.yesandbox.ytmvault.automation

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.lyrics.LyricsLookupQuery
import dev.yesandbox.ytmvault.lyrics.LyricsProvider
import dev.yesandbox.ytmvault.lyrics.LyricsProviderResult
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackgroundAutomationRunnerTest {
    @Test
    fun automationRulesDefaultToWifiOnlyAndBatteryFriendly() {
        val defaults = AutomationRules()
        assertTrue(defaults.autoSync)
        assertTrue(defaults.autoDownload)
        assertTrue(defaults.autoEnrichMetadataAndLyrics)
        assertTrue(defaults.silentAutoHeal)
        assertTrue(defaults.wifiOnly)
        assertTrue(defaults.batteryFriendly)
    }

    @Test
    fun runCycleRespectsWifiOnlyAndBatteryConstraints() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-auto-constraints").toFile()
            try {
                val repo =
                    SqlDelightVaultRepository(
                        openVaultDatabaseSession(
                            VaultDatabaseDriverFactory(databaseDir = tempDir),
                            dbName = "auto-constraints.db",
                        ),
                        vaultJson,
                    )
                var env = AutomationEnvironmentSnapshot(isUnmeteredWifi = false, isBatteryHealthy = true)
                val runner = createRunner(repo = repo, tempDir = tempDir, envProvider = { env })

                val wifiSkipped = runner.runCycle(AutomationRules(wifiOnly = true))
                assertEquals("Waiting for Wi-Fi", wifiSkipped.skippedReason)

                env = AutomationEnvironmentSnapshot(isUnmeteredWifi = true, isBatteryHealthy = false)
                val batterySkipped = runner.runCycle(AutomationRules(wifiOnly = true, batteryFriendly = true))
                assertEquals("Paused for battery saver", batterySkipped.skippedReason)
            } finally {
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun runCycleSyncsAutoOfflinePlaylistsAndPrefetchesLyrics() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-auto-run").toFile()
            try {
                val repo =
                    SqlDelightVaultRepository(
                        openVaultDatabaseSession(
                            VaultDatabaseDriverFactory(databaseDir = tempDir),
                            dbName = "auto-run.db",
                        ),
                        vaultJson,
                    )
                val mediaProvider =
                    object : YouTubeMediaProvider {
                        override suspend fun searchTracks(
                            query: String,
                            limit: Int,
                        ) = persistentListOf<RemoteTrack>()

                        override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot =
                            RemotePlaylistSnapshot(
                                browseId = browseId,
                                title = "Night Drive",
                                description = null,
                                tracks =
                                    persistentListOf(
                                        RemoteTrack(
                                            videoId = "vid-night",
                                            title = "Nightcall",
                                            artists = persistentListOf("Kavinsky"),
                                            album = null,
                                            durationSec = 258,
                                            thumbnailUrl = null,
                                        ),
                                    ),
                            )

                        override suspend fun resolveAudioStream(
                            videoId: String,
                            allowAuthenticatedSession: Boolean,
                        ): AudioStream? = null
                    }
                val syncEngine = ImmutableSyncEngine(repository = repo, mediaProvider = mediaProvider)
                syncEngine.syncPlaylist(browseId = "PL123", targetSyncMode = SyncMode.AUTO_OFFLINE)

                val lyricsProvider =
                    object : LyricsProvider {
                        override suspend fun fetchLyrics(query: LyricsLookupQuery): LyricsProviderResult =
                            LyricsProviderResult(
                                syncedLrc = "[00:01.00]${query.trackTitle}",
                                plainLyrics = query.trackTitle,
                                source = "LRCLIB",
                            )
                    }
                val runner =
                    createRunner(
                        repo = repo,
                        tempDir = tempDir,
                        mediaProvider = mediaProvider,
                        lyricsProvider = lyricsProvider,
                    )

                val summary =
                    runner.runCycle(
                        AutomationRules(
                            autoSync = true,
                            autoDownload = false,
                            autoEnrichMetadataAndLyrics = true,
                            silentAutoHeal = false,
                        ),
                    )
                assertNull(summary.skippedReason)
                assertEquals(1, summary.syncedPlaylists)
                assertEquals(1, summary.fetchedLyrics)
                val cachedLyrics = repo.getTrackLyrics("vid-night")
                assertNotNull(cachedLyrics)
                assertTrue(cachedLyrics.isSynced)
            } finally {
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun runCycleSkipsConcurrentInvocationWhileActive() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-auto-mutex").toFile()
            try {
                val repo =
                    SqlDelightVaultRepository(
                        openVaultDatabaseSession(
                            VaultDatabaseDriverFactory(databaseDir = tempDir),
                            dbName = "auto-mutex.db",
                        ),
                        vaultJson,
                    )
                val firstEntered = CompletableDeferred<Unit>()
                val releaseFirst = CompletableDeferred<Unit>()
                var callCount = 0
                val runner =
                    createRunner(
                        repo = repo,
                        tempDir = tempDir,
                        envProvider = {
                            callCount++
                            if (callCount == 1) {
                                firstEntered.complete(Unit)
                                releaseFirst.await()
                            }
                            AutomationEnvironmentSnapshot()
                        },
                    )
                val rules =
                    AutomationRules(
                        autoSync = false,
                        autoDownload = false,
                        autoEnrichMetadataAndLyrics = false,
                        silentAutoHeal = false,
                    )

                val firstJob = async { runner.runCycle(rules) }
                firstEntered.await()

                val concurrentSummary = runner.runCycle(rules)
                assertEquals("Automation already running", concurrentSummary.skippedReason)

                releaseFirst.complete(Unit)
                val firstSummary = firstJob.await()
                assertNull(firstSummary.skippedReason)

                val subsequentSummary = runner.runCycle(rules)
                assertNull(subsequentSummary.skippedReason)
            } finally {
                tempDir.deleteRecursively()
            }
        }

    private fun createRunner(
        repo: SqlDelightVaultRepository,
        tempDir: File,
        mediaProvider: YouTubeMediaProvider =
            object : YouTubeMediaProvider {
                override suspend fun searchTracks(
                    query: String,
                    limit: Int,
                ) = persistentListOf<RemoteTrack>()

                override suspend fun fetchPlaylist(browseId: String) =
                    RemotePlaylistSnapshot(
                        browseId = browseId,
                        title = "Empty",
                        description = null,
                        tracks = persistentListOf(),
                    )

                override suspend fun resolveAudioStream(
                    videoId: String,
                    allowAuthenticatedSession: Boolean,
                ): AudioStream? = null
            },
        lyricsProvider: LyricsProvider? = null,
        envProvider: AutomationEnvironmentProvider =
            AutomationEnvironmentProvider { AutomationEnvironmentSnapshot() },
    ): BackgroundAutomationRunner {
        val httpClient = createSharedHttpClient(MockEngine { respondOk("") })
        val syncEngine = ImmutableSyncEngine(repository = repo, mediaProvider = mediaProvider)
        val healMatcher = AutoHealMatcher(repository = repo, mediaProvider = mediaProvider)
        val queue =
            LazyDownloadQueue(
                repository = repo,
                mediaProvider = mediaProvider,
                httpClient = httpClient,
                blobStore = PlatformVaultBlobStore(vaultRootDir = tempDir.absolutePath),
                autoHealMatcher = healMatcher,
            )
        return BackgroundAutomationRunner(
            repository = repo,
            syncEngine = syncEngine,
            downloadQueue = queue,
            autoHealMatcher = healMatcher,
            lyricsProvider = lyricsProvider,
            environmentProvider = envProvider,
        )
    }
}
