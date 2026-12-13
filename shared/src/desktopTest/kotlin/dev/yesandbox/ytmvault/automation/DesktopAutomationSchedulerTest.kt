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
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class DesktopAutomationSchedulerTest {
    @Test
    fun schedulerRunsPeriodicallyAndStopsCleanly() =
        runTest {
            val tempDir = Files.createTempDirectory("ytmvault-desktop-scheduler").toFile()
            try {
                var fetchCount = 0
                val firstSyncDone = CompletableDeferred<Unit>()
                val ruleStore =
                    InMemoryAutomationRuleStore(
                        AutomationRules(
                            autoSync = true,
                            autoDownload = false,
                            autoEnrichMetadataAndLyrics = false,
                            silentAutoHeal = false,
                        ),
                    )
                val runner =
                    createRunner(tempDir, ruleStore) {
                        fetchCount++
                        if (!firstSyncDone.isCompleted) firstSyncDone.complete(Unit)
                    }
                fetchCount = 0
                val scheduler =
                    DesktopAutomationScheduler(
                        runner = runner,
                        ruleStore = ruleStore,
                        interval = 10.seconds,
                        initialDelay = Duration.ZERO,
                    )

                scheduler.start(this)
                runCurrent()
                firstSyncDone.await()
                assertEquals(1, fetchCount)

                advanceTimeBy(10.seconds)
                runCurrent()
                assertEquals(2, fetchCount)

                ruleStore.save(
                    AutomationRules(
                        autoSync = false,
                        autoDownload = false,
                        autoEnrichMetadataAndLyrics = false,
                        silentAutoHeal = false,
                    ),
                )
                advanceTimeBy(10.seconds)
                runCurrent()
                assertEquals(2, fetchCount)

                scheduler.stop()
            } finally {
                tempDir.deleteRecursively()
            }
        }

    private suspend fun createRunner(
        tempDir: File,
        ruleStore: AutomationRuleStore,
        onFetchPlaylist: () -> Unit,
    ): BackgroundAutomationRunner {
        val repo =
            SqlDelightVaultRepository(
                openVaultDatabaseSession(
                    VaultDatabaseDriverFactory(databaseDir = tempDir),
                    dbName = "desktop-scheduler.db",
                ),
                vaultJson,
            )
        val mediaProvider =
            object : YouTubeMediaProvider {
                override suspend fun searchTracks(
                    query: String,
                    limit: Int,
                ) = persistentListOf<RemoteTrack>()

                override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot {
                    onFetchPlaylist()
                    return RemotePlaylistSnapshot(
                        browseId = browseId,
                        title = "Auto Playlist",
                        description = null,
                        tracks = persistentListOf(),
                    )
                }

                override suspend fun resolveAudioStream(
                    videoId: String,
                    allowAuthenticatedSession: Boolean,
                ): AudioStream? = null
            }
        val syncEngine = ImmutableSyncEngine(repository = repo, mediaProvider = mediaProvider)
        syncEngine.syncPlaylist(browseId = "VLPL_SCHED", targetSyncMode = SyncMode.AUTO_OFFLINE)
        val httpClient = createSharedHttpClient(MockEngine { respondOk("") })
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
            ruleStore = ruleStore,
        )
    }
}
