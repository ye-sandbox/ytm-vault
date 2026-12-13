package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.db.VaultDatabaseDriverFactory
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.db.openVaultDatabaseSession
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.downloader.CachedStreamMedia
import dev.yesandbox.ytmvault.downloader.DownloadAttemptResult
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.downloader.NoOpStreamMediaCache
import dev.yesandbox.ytmvault.downloader.StreamMediaCache
import dev.yesandbox.ytmvault.portability.PlatformVaultBlobStore
import dev.yesandbox.ytmvault.repository.SqlDelightVaultRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LazyDownloadQueueTest {
    @Test
    fun drainsQueueInPriorityOrderWithJitterAndCookieDecoupling() =
        runTest {
            val authCalls = mutableListOf<Pair<String, Boolean>>()
            val recordedDelays = mutableListOf<Long>()
            val mockEngine =
                MockEngine { request ->
                    when {
                        request.url.encodedPath.endsWith(".opus") ->
                            respond(
                                content = buildMinimalOpusStream(),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, "audio/ogg"),
                            )

                        request.url.encodedPath.endsWith(".jpg") ->
                            respond(
                                content = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Image.JPEG.toString()),
                            )

                        else -> respond("Not Found", HttpStatusCode.NotFound)
                    }
                }

            val provider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> = persistentListOf()

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream? {
                        authCalls += videoId to allowAuthenticatedSession
                        return when (videoId) {
                            "vid_public" ->
                                AudioStream(
                                    videoId = videoId,
                                    streamUrl = "https://cdn.example/$videoId.opus",
                                    codec = "opus",
                                    bitrateKbps = 160,
                                    requiresAuthSession = false,
                                )

                            "vid_private" ->
                                if (allowAuthenticatedSession) {
                                    AudioStream(
                                        videoId = videoId,
                                        streamUrl = "https://cdn.example/$videoId.opus",
                                        codec = "opus",
                                        bitrateKbps = 128,
                                        requiresAuthSession = true,
                                    )
                                } else {
                                    null
                                }

                            else -> null
                        }
                    }
                }

            withQueueEnv(
                mediaProvider = provider,
                mockEngine = mockEngine,
                delayFn = { ms -> recordedDelays += ms },
                randomLong = { min, _ -> min + 500L },
            ) { env ->
                env.seedTrack("vid_public", "Public Track", listOf("Artist 1"), 200, "https://cdn.example/cover1.jpg")
                env.seedTrack("vid_private", "Private Track", listOf("Artist 2"), 210, "https://cdn.example/cover2.jpg")

                env.queue.enqueue("vid_public", priority = 1)
                env.queue.enqueue("vid_private", priority = 10)

                val summary = env.queue.drainQueue()
                assertEquals(2, summary.completedCount)
                assertEquals(0, summary.failedCount)

                // Priority 10 ran first (fell back to auth=true), then priority 1 (public auth=false only)
                assertEquals(
                    listOf(
                        "vid_private" to false,
                        "vid_private" to true,
                        "vid_public" to false,
                    ),
                    authCalls,
                )

                // Inter-download jitter applied between the two jobs (2000 + 500 = 2500ms)
                assertEquals(listOf(2_500L), recordedDelays)

                val track1 = assertNotNull(env.repository.getTrackByVideoId("vid_public"))
                val audioPath1 = assertNotNull(track1.localAudioPath)
                assertTrue(File(audioPath1).isFile)
                val coverPath1 = assertNotNull(track1.localCoverPath)
                assertTrue(File(coverPath1).isFile)
                assertNotNull(track1.fileSha256)
                assertEquals("opus", track1.audioCodec)
                assertEquals(160, track1.bitrateKbps)
            }
        }

    @Test
    fun honorsRetryAfterAndStopsAfterThreeAttempts() =
        runTest {
            var nowMs = 1_700_000_000_000L
            val mockEngine =
                MockEngine {
                    respond(
                        content = "Rate Limited",
                        status = HttpStatusCode.TooManyRequests,
                        headers = headersOf(HttpHeaders.RetryAfter, "12"),
                    )
                }

            val provider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> = persistentListOf()

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream =
                        AudioStream(
                            videoId = videoId,
                            streamUrl = "https://cdn.example/$videoId.opus",
                            codec = "opus",
                            bitrateKbps = 128,
                            requiresAuthSession = false,
                        )
                }

            withQueueEnv(
                mediaProvider = provider,
                mockEngine = mockEngine,
                nowProvider = { nowMs },
            ) { env ->
                env.seedTrack("vid_429", "Throttled Track", listOf("Artist"), 180)
                env.queue.enqueue("vid_429")

                // Attempt 1 -> RetryScheduled (+12s)
                val r1 = assertIs<DownloadAttemptResult.RetryScheduled>(env.queue.processNext())
                assertEquals(1, r1.attempts)
                assertEquals("2023-11-14T22:13:32Z", r1.nextRetryAtIso)

                // Before retry window, queue returns empty
                nowMs += 5_000L
                assertEquals(DownloadAttemptResult.QueueEmpty, env.queue.processNext())

                // After retry window, Attempt 2 -> RetryScheduled
                nowMs += 10_000L
                val r2 = assertIs<DownloadAttemptResult.RetryScheduled>(env.queue.processNext())
                assertEquals(2, r2.attempts)

                // Attempt 3 -> PermanentlyFailed
                nowMs += 15_000L
                val r3 = assertIs<DownloadAttemptResult.PermanentlyFailed>(env.queue.processNext())
                assertEquals(3, r3.attempts)

                // Further calls do not re-run permanently failed job
                nowMs += 120_000L
                assertEquals(DownloadAttemptResult.QueueEmpty, env.queue.processNext())
                val persisted = env.repository.getDownloadJobByVideoId("vid_429")
                assertEquals(DownloadStatus.FAILED, persisted?.status)
                assertEquals(3, persisted?.attempts)
                assertNull(persisted?.nextRetryAt)
            }
        }

    @Test
    fun pauseAndResumeControlJobEligibility() =
        runTest {
            val mockEngine =
                MockEngine {
                    respond(
                        content = buildMinimalOpusStream(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "audio/ogg"),
                    )
                }
            val provider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> = persistentListOf()

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream =
                        AudioStream(
                            videoId = videoId,
                            streamUrl = "https://cdn.example/$videoId.opus",
                            codec = "opus",
                            bitrateKbps = 128,
                            requiresAuthSession = false,
                        )
                }

            withQueueEnv(mediaProvider = provider, mockEngine = mockEngine) { env ->
                env.seedTrack("vid_pause", "Pausable", listOf("Artist"), 190)
                env.queue.enqueue("vid_pause")
                val job = env.repository.getDownloadJobByVideoId("vid_pause")!!

                env.queue.pauseJob(job.id)
                assertEquals(DownloadStatus.PAUSED, env.repository.getDownloadJobByVideoId("vid_pause")?.status)
                assertEquals(DownloadAttemptResult.QueueEmpty, env.queue.processNext())

                env.queue.resumeJob(job.id)
                assertEquals(DownloadStatus.PENDING, env.repository.getDownloadJobByVideoId("vid_pause")?.status)
                val completed = assertIs<DownloadAttemptResult.Completed>(env.queue.processNext())
                assertEquals("vid_pause", completed.videoId)
            }
        }

    @Test
    fun autoHealsUnavailableTrackDuringDownload() =
        runTest {
            val mockEngine =
                MockEngine {
                    respond(
                        content = buildMinimalOpusStream(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "audio/ogg"),
                    )
                }
            val provider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> =
                        listOf(
                            RemoteTrack(
                                videoId = "vid_healed_live",
                                title = "Lost Track",
                                artists = persistentListOf("Some Artist"),
                                album = "Album",
                                durationSec = 201,
                                thumbnailUrl = null,
                            ),
                        ).toImmutableList()

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream? =
                        if (videoId == "vid_healed_live") {
                            AudioStream(
                                videoId = videoId,
                                streamUrl = "https://cdn.example/healed.opus",
                                codec = "opus",
                                bitrateKbps = 128,
                                requiresAuthSession = false,
                            )
                        } else {
                            null
                        }
                }

            withQueueEnv(mediaProvider = provider, mockEngine = mockEngine) { env ->
                env.seedTrack(
                    videoId = "vid_dead",
                    title = "Lost Track",
                    artists = listOf("Some Artist"),
                    durationSec = 200,
                    remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
                )
                env.queue.enqueue("vid_dead")

                val completed = assertIs<DownloadAttemptResult.Completed>(env.queue.processNext())
                assertEquals("vid_dead", completed.videoId)
                assertFalse(completed.usedAuthenticatedSession)

                val track = env.repository.getTrackByVideoId("vid_dead")!!
                assertEquals("vid_healed_live", track.replacementVideoId)
                assertEquals(RemoteStatus.REPLACED, track.remoteStatus)
                val audioPath = assertNotNull(track.localAudioPath)
                assertTrue(File(audioPath).isFile)
            }
        }

    @Test
    fun promotesCompleteStreamCacheWithoutNetworkRequests() =
        runTest {
            var httpCalls = 0
            val mockEngine =
                MockEngine {
                    httpCalls++
                    respond(content = "error", status = HttpStatusCode.InternalServerError)
                }
            var resolveCalls = 0
            val provider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> = persistentListOf()

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream? {
                        resolveCalls++
                        return null
                    }
                }
            val cache =
                object : StreamMediaCache {
                    override suspend fun readCompleteAudio(videoId: String): CachedStreamMedia? =
                        if (videoId == "vid_cached_stream") {
                            CachedStreamMedia(
                                bytes = buildMinimalOpusStream(),
                                codec = "opus",
                                bitrateKbps = 128,
                            )
                        } else {
                            null
                        }
                }

            withQueueEnv(mediaProvider = provider, mockEngine = mockEngine, streamMediaCache = cache) { env ->
                env.seedTrack("vid_cached_stream", "Streamed Track", listOf("Artist"), 200)
                env.queue.enqueue("vid_cached_stream")

                val completed = assertIs<DownloadAttemptResult.Completed>(env.queue.processNext())
                assertEquals("vid_cached_stream", completed.videoId)
                assertEquals(0, resolveCalls)
                assertEquals(0, httpCalls)
                assertTrue(File(completed.localAudioPath).isFile)
            }
        }

    @Test
    fun appliesRateLimitCooldownOnHttp429BeforeNextJob() =
        runTest {
            val delays = mutableListOf<Long>()
            val mockEngine =
                MockEngine { request ->
                    if (request.url.encodedPath.contains("429")) {
                        respond(
                            content = "rate limited",
                            status = HttpStatusCode.TooManyRequests,
                            headers = headersOf(HttpHeaders.RetryAfter, "25"),
                        )
                    } else {
                        respond(
                            content = buildMinimalOpusStream(),
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, "audio/ogg"),
                        )
                    }
                }
            val provider =
                object : YouTubeMediaProvider {
                    override suspend fun searchTracks(
                        query: String,
                        limit: Int,
                    ): ImmutableList<RemoteTrack> = persistentListOf()

                    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot = error("Unused")

                    override suspend fun resolveAudioStream(
                        videoId: String,
                        allowAuthenticatedSession: Boolean,
                    ): AudioStream =
                        AudioStream(
                            videoId = videoId,
                            streamUrl = "https://cdn.example/$videoId.opus",
                            codec = "opus",
                            bitrateKbps = 128,
                            requiresAuthSession = false,
                        )
                }

            withQueueEnv(
                mediaProvider = provider,
                mockEngine = mockEngine,
                delayFn = { ms -> delays += ms },
            ) { env ->
                env.seedTrack("vid_429", "First", listOf("Artist"), 180)
                env.seedTrack("vid_ok", "Second", listOf("Artist"), 180)
                env.queue.enqueue("vid_429", priority = 10)
                env.queue.enqueue("vid_ok", priority = 1)

                val summary = env.queue.drainQueue()
                assertEquals(1, summary.completedCount)
                assertEquals(1, summary.retryScheduledCount)
                assertTrue(delays.contains(25_000L))
            }
        }

    @Suppress("LongParameterList")
    private suspend fun withQueueEnv(
        mediaProvider: YouTubeMediaProvider,
        mockEngine: MockEngine,
        nowProvider: () -> Long = { 1_700_000_000_000L },
        delayFn: suspend (Long) -> Unit = {},
        randomLong: (Long, Long) -> Long = { min, _ -> min },
        streamMediaCache: StreamMediaCache = NoOpStreamMediaCache,
        block: suspend (QueueEnv) -> Unit,
    ) {
        val tempDir = Files.createTempDirectory("ytmvault_queue_test").toFile()
        val dbDir = tempDir.resolve("db").apply { mkdirs() }
        val vaultDir = tempDir.resolve("vault").apply { mkdirs() }.absolutePath
        val session = openVaultDatabaseSession(VaultDatabaseDriverFactory(databaseDir = dbDir), dbName = "vault.db")
        val httpClient = createSharedHttpClient(mockEngine)
        try {
            val repository = SqlDelightVaultRepository(session, vaultJson)
            val blobStore = PlatformVaultBlobStore(vaultDir)
            val autoHealMatcher =
                AutoHealMatcher(
                    mediaProvider = mediaProvider,
                    repository = repository,
                    nowProvider = nowProvider,
                )
            val queue =
                LazyDownloadQueue(
                    repository = repository,
                    mediaProvider = mediaProvider,
                    httpClient = httpClient,
                    blobStore = blobStore,
                    autoHealMatcher = autoHealMatcher,
                    nowProvider = nowProvider,
                    delayFn = delayFn,
                    randomLong = randomLong,
                    streamMediaCache = streamMediaCache,
                )
            block(QueueEnv(session, repository, queue))
        } finally {
            httpClient.close()
            tempDir.deleteRecursively()
        }
    }

    private class QueueEnv(
        private val session: VaultDatabaseSession,
        val repository: SqlDelightVaultRepository,
        val queue: LazyDownloadQueue,
    ) {
        @Suppress("LongParameterList")
        suspend fun seedTrack(
            videoId: String,
            title: String,
            artists: List<String>,
            durationSec: Int,
            thumbnailUrl: String? = null,
            remoteStatus: RemoteStatus = RemoteStatus.AVAILABLE,
        ) {
            val now = "2026-12-10T12:00:00Z"
            session.writeImmediate {
                upsertTrack(
                    video_id = videoId,
                    replacement_video_id = null,
                    title = title,
                    artists_json = vaultJson.encodeToString(artists),
                    album = "Test Album",
                    duration_sec = durationSec.toLong(),
                    thumbnail_url = thumbnailUrl,
                    remote_status = remoteStatus.name,
                    local_audio_path = null,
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

    private fun buildMinimalOpusStream(): ByteArray {
        val opusHead = "OpusHead".encodeToByteArray() + ByteArray(11)
        val opusTags =
            "OpusTags".encodeToByteArray() +
                byteArrayOf(4, 0, 0, 0) +
                "test".encodeToByteArray() +
                byteArrayOf(0, 0, 0, 0)
        return buildOggPage(opusHead, 0) + buildOggPage(opusTags, 1)
    }

    private fun buildOggPage(
        payload: ByteArray,
        seq: Int,
    ): ByteArray {
        val page = ByteArray(28 + payload.size)
        "OggS".encodeToByteArray().copyInto(page, 0)
        page[14] = 1
        page[18] = seq.toByte()
        page[26] = 1
        page[27] = payload.size.toByte()
        payload.copyInto(page, 28)
        return page
    }
}
