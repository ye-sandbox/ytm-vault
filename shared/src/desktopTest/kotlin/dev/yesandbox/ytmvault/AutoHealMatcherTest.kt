package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.autoheal.AutoHealResult
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AutoHealMatcherTest {
    @Test
    fun healsUnavailableTrackWithinDurationToleranceAndEnqueuesDownload() =
        runTest {
            withEnv(
                searchResults =
                    listOf(
                        RemoteTrack(
                            videoId = "vid_wrong_duration",
                            title = "Midnight City",
                            artists = persistentListOf("M83"),
                            album = "Hurry Up, We're Dreaming",
                            durationSec = 260,
                            thumbnailUrl = null,
                        ),
                        RemoteTrack(
                            videoId = "vid_replacement",
                            title = "Midnight City",
                            artists = persistentListOf("M83"),
                            album = "Hurry Up, We're Dreaming",
                            durationSec = 242,
                            thumbnailUrl = "https://img.example/cover.jpg",
                        ),
                    ),
            ) { env ->
                env.seedTrack(
                    videoId = "vid_dead",
                    title = "Midnight City",
                    artists = listOf("M83"),
                    durationSec = 244,
                    remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
                )

                val result = env.matcher.healTrack("vid_dead")
                val healed = assertIs<AutoHealResult.Healed>(result)
                assertEquals("vid_dead", healed.originalVideoId)
                assertEquals("vid_replacement", healed.replacementVideoId)

                val updatedTrack = env.repository.getTrackByVideoId("vid_dead")
                assertNotNull(updatedTrack)
                assertEquals("vid_replacement", updatedTrack.replacementVideoId)
                assertEquals(RemoteStatus.REPLACED, updatedTrack.remoteStatus)

                val job = env.repository.getDownloadJobByVideoId("vid_dead")
                assertNotNull(job)
                assertEquals(DownloadStatus.PENDING, job.status)
            }
        }

    @Test
    fun rejectsCandidatesOutsideFiveSecondToleranceOrMismatchedArtist() =
        runTest {
            withEnv(
                searchResults =
                    listOf(
                        RemoteTrack(
                            videoId = "vid_too_long",
                            title = "Intro",
                            artists = persistentListOf("The xx"),
                            album = "xx",
                            durationSec = 135,
                            thumbnailUrl = null,
                        ),
                        RemoteTrack(
                            videoId = "vid_wrong_artist",
                            title = "Intro",
                            artists = persistentListOf("Different Band"),
                            album = null,
                            durationSec = 128,
                            thumbnailUrl = null,
                        ),
                    ),
            ) { env ->
                env.seedTrack(
                    videoId = "vid_dead",
                    title = "Intro",
                    artists = listOf("The xx"),
                    durationSec = 128,
                    remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
                )

                val result = env.matcher.healTrack("vid_dead")
                assertEquals(AutoHealResult.NoMatchFound, result)

                val track = env.repository.getTrackByVideoId("vid_dead")
                assertNotNull(track)
                assertNull(track.replacementVideoId)
                assertNull(env.repository.getDownloadJobByVideoId("vid_dead"))
            }
        }

    @Test
    fun skipsSearchWhenTrackAlreadyHasLocalAudio() =
        runTest {
            var searchCount = 0
            val provider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> {
                        searchCount++
                        return persistentListOf()
                    }

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream? = null
                }

            withEnv(providerOverride = provider) { env ->
                env.seedTrack(
                    videoId = "vid_local",
                    title = "Saved Track",
                    artists = listOf("Artist"),
                    durationSec = 180,
                    remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
                    localAudioPath = "/vault/audio/vid_local.opus",
                )

                val result = env.matcher.healTrack("vid_local")
                assertEquals(AutoHealResult.AlreadyDownloaded("/vault/audio/vid_local.opus"), result)
                assertEquals(0, searchCount)
            }
        }

    private suspend fun withEnv(
        searchResults: List<RemoteTrack> = emptyList(),
        providerOverride: YouTubeMediaProvider? = null,
        block: suspend (TestEnv) -> Unit,
    ) {
        val tempDir = Files.createTempDirectory("ytmvault_autoheal_test").toFile()
        val session = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = tempDir), dbName = "vault.db")
        try {
            val repository = SqlDelightVaultRepository(session, vaultJson)
            val provider =
                providerOverride ?: object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> = searchResults.toImmutableList()

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream? = null
                }
            val matcher =
                AutoHealMatcher(
                    mediaProvider = provider,
                    repository = repository,
                    nowProvider = { 1_700_000_000_000L },
                )
            block(TestEnv(session, repository, matcher))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private class TestEnv(
        private val session: VaultDatabaseSession,
        val repository: SqlDelightVaultRepository,
        val matcher: AutoHealMatcher,
    ) {
        @Suppress("LongParameterList")
        suspend fun seedTrack(
            videoId: String,
            title: String,
            artists: List<String>,
            durationSec: Int,
            remoteStatus: RemoteStatus,
            localAudioPath: String? = null,
        ) {
            val now = "2026-12-10T12:00:00Z"
            session.writeImmediate {
                upsertTrack(
                    video_id = videoId,
                    replacement_video_id = null,
                    title = title,
                    artists_json = vaultJson.encodeToString(artists),
                    album = "Album",
                    duration_sec = durationSec.toLong(),
                    thumbnail_url = null,
                    remote_status = remoteStatus.name,
                    local_audio_path = localAudioPath,
                    local_cover_path = null,
                    audio_codec = null,
                    bitrate_kbps = null,
                    file_sha256 = null,
                    downloaded_at = null,
                    created_at = now,
                    updated_at = now,
                )
            }
        }
    }
}
