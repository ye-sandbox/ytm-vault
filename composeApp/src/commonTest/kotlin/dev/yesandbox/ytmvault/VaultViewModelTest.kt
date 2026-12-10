package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.player.PlayerController
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import dev.yesandbox.ytmvault.ui.InsightsPeriod
import dev.yesandbox.ytmvault.ui.VaultDestination
import dev.yesandbox.ytmvault.ui.VaultViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModelTest {
    @Test
    fun loadsVaultHealthExploreQueueAndInsights() =
        runTest {
            val repo = createSeededRepository()
            val mediaProvider = createFakeMediaProvider()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val viewModel = createTestViewModel(repo, mediaProvider, testScope)
            advanceUntilIdle()
            assertEquals(1, viewModel.uiState.value.health.totalPlaylists)
            assertEquals(1, viewModel.uiState.value.health.downloadedTracks)
            viewModel.selectDestination(VaultDestination.EXPLORE)
            viewModel.updateExploreQuery("Resonance")
            viewModel.searchExplore()
            advanceUntilIdle()
            assertEquals(1, viewModel.uiState.value.exploreResults.size)
            assertEquals(
                "Resonance",
                viewModel.uiState.value.exploreResults
                    .first()
                    .title,
            )
            viewModel.enqueueTrackDownload("vid-remote")
            advanceUntilIdle()
            assertEquals(1, viewModel.uiState.value.downloadJobs.size)
            viewModel.pauseAllJobs()
            advanceUntilIdle()
            assertEquals(
                DownloadStatus.PAUSED,
                viewModel.uiState.value.downloadJobs
                    .first()
                    .status,
            )
            viewModel.resumeAllJobs()
            advanceUntilIdle()
            assertEquals(
                DownloadStatus.PENDING,
                viewModel.uiState.value.downloadJobs
                    .first()
                    .status,
            )

            viewModel.selectInsightsPeriod(InsightsPeriod.OVERALL)
            advanceUntilIdle()
            assertEquals(1L, viewModel.uiState.value.listeningSummary.totalPlays)
            assertEquals(
                "Kavinsky",
                viewModel.uiState.value.topArtists
                    .first()
                    .artistName,
            )
            testScope.cancel()
        }

    private fun createFakeMediaProvider(): FakeMediaProvider =
        FakeMediaProvider().apply {
            searchResults =
                persistentListOf(
                    RemoteTrack(
                        videoId = "vid-remote",
                        title = "Resonance",
                        artists = persistentListOf("HOME"),
                        album = "Odyssey",
                        durationSec = 212,
                        thumbnailUrl = null,
                    ),
                )
        }

    private fun createSeededRepository(): InMemoryVaultRepository =
        InMemoryVaultRepository().apply {
            playlists +=
                Playlist(
                    id = "pl-1",
                    ytBrowseId = "VLPL1",
                    title = "Synthwave Vault",
                    description = "Offline archive",
                    coverLocalPath = null,
                    syncMode = SyncMode.AUTO_OFFLINE,
                    autoHealEnabled = true,
                    lastSyncedAt = null,
                    createdAt = "2026-12-10T00:00:00Z",
                    updatedAt = "2026-12-10T00:00:00Z",
                )
            tracks +=
                Track(
                    videoId = "vid-1",
                    replacementVideoId = null,
                    title = "Nightcall",
                    artists = persistentListOf("Kavinsky"),
                    album = "OutRun",
                    durationSec = 258,
                    thumbnailUrl = null,
                    remoteStatus = RemoteStatus.AVAILABLE,
                    localAudioPath = "/vault/audio/vid-1.opus",
                    localCoverPath = null,
                    audioCodec = "opus",
                    bitrateKbps = 160,
                    fileSha256 = "abc",
                    downloadedAt = "2026-12-10T00:00:00Z",
                    createdAt = "2026-12-10T00:00:00Z",
                    updatedAt = "2026-12-10T00:00:00Z",
                )
            listeningEvents +=
                ListeningEvent(
                    id = "evt-1",
                    videoId = "vid-1",
                    trackTitle = "Nightcall",
                    artistName = "Kavinsky",
                    albumTitle = "OutRun",
                    durationSec = 258,
                    durationListenedSec = 258,
                    mbid = null,
                    source = ListeningEventSource.LOCAL_VAULT,
                    playedAt = "2026-12-09T12:00:00Z",
                )
        }

    private fun createTestViewModel(
        repo: InMemoryVaultRepository,
        mediaProvider: FakeMediaProvider,
        scope: kotlinx.coroutines.CoroutineScope,
    ): VaultViewModel {
        val httpClient = HttpClient(MockEngine { respondOk("") })
        val blobStore = FakeVaultBlobStore()
        val syncEngine = ImmutableSyncEngine(mediaProvider = mediaProvider, repository = repo)
        val autoHeal = AutoHealMatcher(mediaProvider = mediaProvider, repository = repo)
        val downloadQueue =
            LazyDownloadQueue(
                repository = repo,
                mediaProvider = mediaProvider,
                httpClient = httpClient,
                blobStore = blobStore,
                autoHealMatcher = autoHeal,
            )
        val playerController =
            PlayerController(
                audioPlayer = FakeAudioPlayer(),
                mediaProvider = mediaProvider,
                repository = repo,
                scope = scope,
            )
        return VaultViewModel(
            repository = repo,
            mediaProvider = mediaProvider,
            syncEngine = syncEngine,
            downloadQueue = downloadQueue,
            playerController = playerController,
            scope = scope,
            nowProvider = { Instant.parse("2026-12-10T12:00:00Z").toEpochMilliseconds() },
        )
    }
}
