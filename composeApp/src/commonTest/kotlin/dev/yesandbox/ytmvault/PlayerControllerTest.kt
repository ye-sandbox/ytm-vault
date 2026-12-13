package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.catalog.ListenBrainzScrobbleClient
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerController
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.RepeatMode
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respondOk
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerControllerTest {
    @Test
    fun playsLocalAudioFirstAndFallsBackToStream() =
        runTest {
            val player = FakeAudioPlayer()
            val provider =
                FakeMediaProvider().apply {
                    resolvedStream =
                        AudioStream(
                            videoId = "stream-2",
                            streamUrl = "https://example.test/audio.opus",
                            codec = "opus",
                            bitrateKbps = 160,
                            requiresAuthSession = false,
                        )
                }
            val repo = InMemoryVaultRepository()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val controller =
                PlayerController(
                    audioPlayer = player,
                    mediaProvider = provider,
                    repository = repo,
                    scope = testScope,
                    nowProvider = { 1_700_000_000_000L },
                )

            val localItem =
                PlayerQueueItem(
                    videoId = "local-1",
                    title = "Vault Track",
                    artist = "Artist A",
                    album = "Album A",
                    durationSec = 180,
                    localAudioPath = "/vault/audio/local-1.opus",
                    localCoverPath = null,
                    thumbnailUrl = null,
                )
            val streamItem =
                PlayerQueueItem(
                    videoId = "stream-2",
                    title = "Stream Track",
                    artist = "Artist B",
                    album = null,
                    durationSec = 200,
                    localAudioPath = null,
                    localCoverPath = null,
                    thumbnailUrl = null,
                )

            controller.playQueue(listOf(localItem, streamItem), startIndex = 0)
            advanceUntilIdle()

            assertEquals(listOf("/vault/audio/local-1.opus"), player.playedSources)
            assertEquals(PlaybackStatus.PLAYING, controller.state.value.status)

            controller.skipNext()
            advanceUntilIdle()

            assertEquals(
                listOf("/vault/audio/local-1.opus", "https://example.test/audio.opus"),
                player.playedSources,
            )
            assertEquals(1, controller.state.value.currentIndex)
            testScope.cancel()
        }

    @Test
    fun recordsListeningEventOncePastThresholdAndAutoAdvancesOnEnd() =
        runTest {
            val player = FakeAudioPlayer()
            val provider = FakeMediaProvider()
            val repo = InMemoryVaultRepository()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val controller =
                PlayerController(
                    audioPlayer = player,
                    mediaProvider = provider,
                    repository = repo,
                    scope = testScope,
                    nowProvider = { 1_700_000_000_000L },
                    idGenerator = { "evt-1" },
                )

            val first =
                PlayerQueueItem(
                    videoId = "v1",
                    title = "First Song",
                    artist = "Artist One",
                    album = "LP",
                    durationSec = 180,
                    localAudioPath = "/vault/audio/v1.opus",
                    localCoverPath = null,
                    thumbnailUrl = null,
                )
            val second =
                PlayerQueueItem(
                    videoId = "v2",
                    title = "Second Song",
                    artist = "Artist Two",
                    album = null,
                    durationSec = 120,
                    localAudioPath = "/vault/audio/v2.opus",
                    localCoverPath = null,
                    thumbnailUrl = null,
                )

            controller.playQueue(listOf(first, second), startIndex = 0)
            advanceUntilIdle()

            // Before 50% (90_000 ms), no event recorded
            player.emitProgress(positionMs = 45_000L, durationMs = 180_000L)
            advanceUntilIdle()
            assertEquals(0, repo.listeningEvents.size)

            // Past 50% threshold, recorded once
            player.emitProgress(positionMs = 95_000L, durationMs = 180_000L)
            advanceUntilIdle()
            player.emitProgress(positionMs = 110_000L, durationMs = 180_000L)
            advanceUntilIdle()
            assertEquals(1, repo.listeningEvents.size)
            assertEquals(ListeningEventSource.LOCAL_VAULT, repo.listeningEvents.first().source)
            assertEquals("First Song", repo.listeningEvents.first().trackTitle)

            // Ended triggers auto-advance to index 1
            player.emitEnded()
            advanceUntilIdle()
            assertEquals(1, controller.state.value.currentIndex)
            assertEquals("/vault/audio/v2.opus", player.playedSources.last())
            testScope.cancel()
        }

    @Test
    fun cyclesRepeatModes() =
        runTest {
            val controller =
                PlayerController(
                    audioPlayer = FakeAudioPlayer(),
                    mediaProvider = FakeMediaProvider(),
                    repository = InMemoryVaultRepository(),
                    scope = backgroundScope,
                )
            assertEquals(RepeatMode.OFF, controller.state.value.repeatMode)
            controller.cycleRepeatMode()
            assertEquals(RepeatMode.ALL, controller.state.value.repeatMode)
            controller.cycleRepeatMode()
            assertEquals(RepeatMode.ONE, controller.state.value.repeatMode)
            controller.cycleRepeatMode()
            assertEquals(RepeatMode.OFF, controller.state.value.repeatMode)
        }

    @Test
    fun `updates queue item and persists duration when backend reports duration for zero-duration track`() =
        runTest {
            val testScope = CoroutineScope(coroutineContext + SupervisorJob())
            val player = FakeAudioPlayer()
            val repo = InMemoryVaultRepository()
            repo.tracks +=
                dev.yesandbox.ytmvault.domain.Track(
                    videoId = "v_zero",
                    replacementVideoId = null,
                    title = "Unknown Duration",
                    artists = kotlinx.collections.immutable.persistentListOf("Artist"),
                    album = null,
                    durationSec = 0,
                    thumbnailUrl = null,
                    remoteStatus = dev.yesandbox.ytmvault.domain.RemoteStatus.AVAILABLE,
                    localAudioPath = "/vault/audio/v_zero.opus",
                    localCoverPath = null,
                    audioCodec = "opus",
                    bitrateKbps = 128,
                    fileSha256 = null,
                    downloadedAt = null,
                    createdAt = "2026-12-13T00:00:00Z",
                    updatedAt = "2026-12-13T00:00:00Z",
                )

            val controller =
                PlayerController(
                    audioPlayer = player,
                    mediaProvider = FakeMediaProvider(),
                    repository = repo,
                    scope = testScope,
                )

            controller.playSingle(
                PlayerQueueItem(
                    videoId = "v_zero",
                    title = "Unknown Duration",
                    artist = "Artist",
                    album = null,
                    durationSec = 0,
                    localAudioPath = "/vault/audio/v_zero.opus",
                    localCoverPath = null,
                    thumbnailUrl = null,
                ),
            )
            advanceUntilIdle()

            val updatedItem =
                controller.state.value.queue
                    .first()
            assertEquals(180, updatedItem.durationSec)
            assertEquals(180, repo.tracks.firstOrNull { it.videoId == "v_zero" }?.durationSec)
            testScope.cancel()
        }

    @Test
    fun `dispatches playing_now and single listens to ListenBrainz when token is present`() =
        runTest {
            val capturedBodies = mutableListOf<String>()
            val capturedAuthHeaders = mutableListOf<String?>()
            val testDispatcher = UnconfinedTestDispatcher(testScheduler)
            val mockEngine =
                MockEngine(
                    MockEngineConfig().apply {
                        dispatcher = testDispatcher
                        addHandler { request ->
                            capturedAuthHeaders += request.headers[HttpHeaders.Authorization]
                            capturedBodies += (request.body as TextContent).text
                            respondOk("""{"status":"ok"}""")
                        }
                    },
                )
            val lbClient =
                ListenBrainzScrobbleClient(
                    httpClient = createSharedHttpClient(mockEngine),
                    json = vaultJson,
                    tokenProvider = { "lb-secret-token" },
                )
            val player = FakeAudioPlayer()
            val repo = InMemoryVaultRepository()
            val testScope = CoroutineScope(SupervisorJob() + testDispatcher)
            val controller =
                PlayerController(
                    audioPlayer = player,
                    mediaProvider = FakeMediaProvider(),
                    repository = repo,
                    scope = testScope,
                    nowProvider = { 1_700_000_000_000L },
                    idGenerator = { "evt-lb-1" },
                    listenBrainzClient = lbClient,
                )

            val track =
                PlayerQueueItem(
                    videoId = "v-lb",
                    title = "Midnight City",
                    artist = "M83",
                    album = "Hurry Up, We're Dreaming",
                    durationSec = 240,
                    localAudioPath = "/vault/audio/v-lb.opus",
                    localCoverPath = null,
                    thumbnailUrl = null,
                )

            controller.playSingle(track)
            advanceUntilIdle()

            kotlin.test.assertTrue(capturedBodies.any { it.contains(""""listen_type":"playing_now"""") })
            kotlin.test.assertTrue(capturedAuthHeaders.all { it == "Token lb-secret-token" })

            // Cross 50% threshold (120_000 ms)
            player.emitProgress(positionMs = 125_000L, durationMs = 240_000L)
            advanceUntilIdle()

            kotlin.test.assertTrue(capturedBodies.any { it.contains(""""listen_type":"single"""") })
            kotlin.test.assertTrue(capturedBodies.any { it.contains(""""track_name":"Midnight City"""") })
            testScope.cancel()
        }
}
