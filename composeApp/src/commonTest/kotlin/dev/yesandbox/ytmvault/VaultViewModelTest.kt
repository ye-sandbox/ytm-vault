package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.auth.InMemoryAuthSessionStore
import dev.yesandbox.ytmvault.auth.YouTubeAuthSession
import dev.yesandbox.ytmvault.auth.YouTubeLoginResult
import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.automation.InMemoryAutomationRuleStore
import dev.yesandbox.ytmvault.di.createSharedHttpClient
import dev.yesandbox.ytmvault.di.vaultJson
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteAccountPlaylist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackLyrics
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.lyrics.LyricsLookupQuery
import dev.yesandbox.ytmvault.lyrics.LyricsProvider
import dev.yesandbox.ytmvault.lyrics.LyricsProviderResult
import dev.yesandbox.ytmvault.player.PlayerController
import dev.yesandbox.ytmvault.portability.VaultExportImport
import dev.yesandbox.ytmvault.preferences.InMemoryVaultUserPreferencesStore
import dev.yesandbox.ytmvault.preferences.VaultUserPreferences
import dev.yesandbox.ytmvault.scrobbler.LastFmScrobbleClient
import dev.yesandbox.ytmvault.scrobbler.LastFmSession
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionStore
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionVault
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSession
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionStore
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionVault
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import dev.yesandbox.ytmvault.ui.AccountPlaylistSelection
import dev.yesandbox.ytmvault.ui.InsightsPeriod
import dev.yesandbox.ytmvault.ui.LyricsLoadStatus
import dev.yesandbox.ytmvault.ui.VaultDestination
import dev.yesandbox.ytmvault.ui.VaultExportFormat
import dev.yesandbox.ytmvault.ui.VaultViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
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

    @Test
    fun insightsSourceFilterTogglesLocalVsAllSourcesAndPopulatesEnrichedState() =
        runTest {
            val repo = createSeededRepository()
            val mediaProvider = createFakeMediaProvider()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val viewModel = createTestViewModel(repo, mediaProvider, testScope)
            viewModel.selectInsightsPeriod(InsightsPeriod.OVERALL)
            advanceUntilIdle()

            assertNotNull(viewModel.uiState.value.insightsDeltaMetrics)
            assertNotNull(viewModel.uiState.value.insightsDiscovery)
            assertNotNull(viewModel.uiState.value.insightsFingerprint)
            assertTrue(
                viewModel.uiState.value.insightsDailySeries
                    .isNotEmpty(),
            )

            repo.recordListeningEvent(
                ListeningEvent(
                    id = "ev-ext",
                    videoId = null,
                    trackTitle = "Resonance",
                    artistName = "HOME",
                    albumTitle = "Odyssey",
                    durationSec = 212,
                    durationListenedSec = 212,
                    mbid = null,
                    source = ListeningEventSource.LASTFM_IMPORT,
                    playedAt = "2025-12-10T10:00:00Z",
                ),
                createdAtIso = "2025-12-10T10:00:00Z",
            )
            viewModel.selectInsightsSourceFilter(InsightsSourceFilter.ALL_SOURCES)
            advanceUntilIdle()
            assertEquals(2L, viewModel.uiState.value.listeningSummary.totalPlays)

            viewModel.selectInsightsSourceFilter(InsightsSourceFilter.LOCAL_ONLY)
            advanceUntilIdle()
            assertEquals(1L, viewModel.uiState.value.listeningSummary.totalPlays)
            assertEquals(InsightsSourceFilter.LOCAL_ONLY, viewModel.uiState.value.insightsSourceFilter)
            testScope.cancel()
        }

    @Test
    fun periodicReportGenerationAndOpenFlowUpdatesInsightsAndDismissesBanner() =
        runTest {
            val repo = createSeededRepository()
            val mediaProvider = createFakeMediaProvider()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val viewModel = createTestViewModel(repo, mediaProvider, testScope)
            advanceUntilIdle()

            viewModel.generatePeriodicReportNow(PeriodicReportType.WEEKLY)
            advanceUntilIdle()

            val banner = viewModel.uiState.value.pendingReportBanner
            assertNotNull(banner)
            assertEquals(1, viewModel.uiState.value.periodicReports.size)

            viewModel.openPeriodicReport(banner)
            advanceUntilIdle()

            assertEquals(VaultDestination.INSIGHTS, viewModel.uiState.value.selectedDestination)
            assertNull(viewModel.uiState.value.pendingReportBanner)
            assertNotNull(
                viewModel.uiState.value.periodicReports
                    .first()
                    .notifiedAt,
            )
            testScope.cancel()
        }

    @Test
    fun authAndLastFmFlows() =
        runTest {
            val repo = createSeededRepository()
            val mediaProvider = createFakeMediaProvider()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val viewModel = createFullTestViewModel(repo, mediaProvider, testScope)
            advanceUntilIdle()

            viewModel.handleYouTubeLoginResult(
                YouTubeLoginResult.Success(
                    YouTubeAuthSession(
                        sapisid = "sap",
                        authUser = "1",
                        updatedAtIso = "2026-12-10T00:00:00Z",
                    ),
                ),
            )
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isYouTubeAuthenticated)
            assertEquals("1", viewModel.uiState.value.youTubeAuthUser)

            viewModel.logoutYouTube()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isYouTubeAuthenticated)

            viewModel.beginLastFmAuth("k", "s")
            advanceUntilIdle()
            assertEquals("tok-123", viewModel.uiState.value.pendingLastFmAuthToken)
            assertNotNull(viewModel.uiState.value.lastFmAuthApprovalUrl)

            viewModel.completeLastFmAuth("k", "s", "")
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isLastFmConnected)
            assertEquals("yegear", viewModel.uiState.value.lastFmUsername)

            viewModel.flushLastFmScrobbles()
            viewModel.importLastFmHistory(maxPages = 1)
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.lastFmStatusMessage
                    ?.contains("Imported") == true,
            )

            viewModel.disconnectLastFm()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isLastFmConnected)
            assertNull(viewModel.uiState.value.lastFmUsername)
            testScope.cancel()
        }

    @Test
    fun portabilityAndAutoHealFlows() =
        runTest {
            val repo = createSeededRepository()
            repo.tracks += createUnavailableTrack()
            val mediaProvider = createFakeMediaProvider()
            val blobStore = FakeVaultBlobStore()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val viewModel = createFullTestViewModel(repo, mediaProvider, testScope, blobStore)
            advanceUntilIdle()

            assertEquals(1, viewModel.uiState.value.unavailableTracks.size)

            viewModel.exportPlaylist("pl-1", VaultExportFormat.JSON, "/tmp/out.ytvault.json")
            advanceUntilIdle()
            assertTrue(blobStore.exists("/tmp/out.ytvault.json"))

            viewModel.importPlaylist(VaultExportFormat.JSON, "/tmp/out.ytvault.json")
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.portabilityStatusMessage
                    ?.contains("Imported") == true,
            )

            viewModel.bindManualReplacement("vid-dead", "https://youtu.be/newVid99")
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.vaultStatusMessage
                    ?.contains("newVid99") == true,
            )

            viewModel.syncPlaylistByBrowseId("https://music.youtube.com/playlist?list=PL_FROM_URL")
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.vaultStatusMessage
                    ?.contains("Synced:") == true,
            )
            testScope.cancel()
        }

    @Test
    fun loadAccountPlaylistsAndSyncSelectedAccountPlaylists() =
        runTest {
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val repo = createSeededRepository()
            val mediaProvider =
                createFakeMediaProvider().apply {
                    accountPlaylists =
                        persistentListOf(
                            RemoteAccountPlaylist(
                                browseId = "VLLM",
                                title = "Liked Music",
                                subtitle = "Auto playlist",
                            ),
                            RemoteAccountPlaylist(
                                browseId = "VLPL_CHILL",
                                title = "Chill Mix",
                                subtitle = "12 songs",
                            ),
                        )
                }
            val viewModel = createFullTestViewModel(repo, mediaProvider, testScope)

            viewModel.handleYouTubeLoginResult(
                YouTubeLoginResult.Success(
                    session =
                        YouTubeAuthSession(
                            sapisid = "abc123",
                            hsid = "xyz",
                            authUser = "0",
                            updatedAtIso = "2026-12-13T00:00:00Z",
                        ),
                ),
            )
            advanceUntilIdle()

            viewModel.loadAccountPlaylists()
            advanceUntilIdle()
            assertEquals(2, viewModel.uiState.value.accountPlaylists.size)

            viewModel.syncSelectedAccountPlaylists(
                listOf(
                    AccountPlaylistSelection(browseId = "VLLM", downloadOffline = true),
                    AccountPlaylistSelection(browseId = "VLPL_CHILL", downloadOffline = false),
                ),
            )
            advanceUntilIdle()
            assertTrue(
                viewModel.uiState.value.vaultStatusMessage
                    ?.contains("Synced 2 playlist(s)") == true,
            )
            testScope.cancel()
        }

    private fun createUnavailableTrack(): Track =
        Track(
            videoId = "vid-dead",
            replacementVideoId = null,
            title = "Dead Track",
            artists = persistentListOf("Artist"),
            album = "Album",
            durationSec = 212,
            thumbnailUrl = null,
            remoteStatus = RemoteStatus.UNAVAILABLE_ON_YT,
            localAudioPath = null,
            localCoverPath = null,
            audioCodec = null,
            bitrateKbps = null,
            fileSha256 = null,
            downloadedAt = null,
            createdAt = "2026-12-10T00:00:00Z",
            updatedAt = "2026-12-10T00:00:00Z",
        )

    private fun createFullTestViewModel(
        repo: InMemoryVaultRepository,
        mediaProvider: FakeMediaProvider,
        scope: CoroutineScope,
        blobStore: FakeVaultBlobStore = FakeVaultBlobStore(),
    ): VaultViewModel {
        val dispatcher =
            scope.coroutineContext[kotlin.coroutines.ContinuationInterceptor]
                as? kotlinx.coroutines.CoroutineDispatcher
        val engineConfig =
            MockEngineConfig().apply {
                if (dispatcher != null) {
                    this.dispatcher = dispatcher
                }
                addHandler { request ->
                    val body =
                        when (request.url.parameters["method"]) {
                            "auth.getToken" -> """{"token":"tok-123"}"""
                            "auth.getSession" -> """{"session":{"name":"yegear","key":"sk-123"}}"""
                            "user.getRecentTracks" -> """{"recenttracks":{"@attr":{"totalPages":"1"},"track":[]}}"""
                            else -> """{"lfm":{"status":"ok"}}"""
                        }
                    respond(
                        content = body,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            }
        val mockEngine = MockEngine(engineConfig)
        val sessionStore =
            object : LastFmSessionStore {
                private var session: LastFmSession? = null

                override suspend fun load(): LastFmSession? = session

                override suspend fun save(session: LastFmSession) {
                    this.session = session
                }

                override suspend fun clear() {
                    session = null
                }
            }
        val lfmVault = LastFmSessionVault(sessionStore)
        val lfmClient = LastFmScrobbleClient(createSharedHttpClient(mockEngine), lfmVault, repo, vaultJson)
        val autoHeal = AutoHealMatcher(mediaProvider = mediaProvider, repository = repo)
        val downloadQueue =
            LazyDownloadQueue(
                repository = repo,
                mediaProvider = mediaProvider,
                httpClient = HttpClient(MockEngine { respondOk("") }),
                blobStore = blobStore,
                autoHealMatcher = autoHeal,
            )
        return VaultViewModel(
            repository = repo,
            mediaProvider = mediaProvider,
            syncEngine = ImmutableSyncEngine(mediaProvider = mediaProvider, repository = repo),
            downloadQueue = downloadQueue,
            playerController = PlayerController(FakeAudioPlayer(), mediaProvider, repo, scope),
            scope = scope,
            authSessionVault = AuthSessionVault(InMemoryAuthSessionStore()),
            lastFmSessionVault = lfmVault,
            lastFmScrobbleClient = lfmClient,
            vaultExportImport = VaultExportImport(repository = repo, blobStore = blobStore, json = vaultJson),
            autoHealMatcher = autoHeal,
        )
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

    @Test
    fun lyricsOfflineFirstCacheFetchAndRetry() =
        runTest {
            val repo = createSeededRepository()
            val mediaProvider = createFakeMediaProvider()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            var fetchCalls = 0
            var shouldFail = true
            val fakeProvider =
                object : LyricsProvider {
                    override suspend fun fetchLyrics(query: LyricsLookupQuery): LyricsProviderResult {
                        fetchCalls++
                        if (shouldFail) {
                            error("network timeout")
                        }
                        return LyricsProviderResult(
                            syncedLrc = "[00:10.00]I'm giving you a night call",
                            plainLyrics = "I'm giving you a night call",
                            source = "LRCLIB",
                        )
                    }
                }
            val viewModel = createTestViewModel(repo, mediaProvider, testScope, lyricsProvider = fakeProvider)
            advanceUntilIdle()

            // Cache miss -> provider fails -> ERROR state
            val track = repo.tracks.first()
            viewModel.playVaultTracks(listOf(track), 0)
            advanceUntilIdle()
            assertEquals(LyricsLoadStatus.ERROR, viewModel.uiState.value.lyricsState.status)
            assertEquals(1, fetchCalls)

            // Retry succeeds -> LOADED and persisted to repository
            shouldFail = false
            viewModel.retryLyrics()
            advanceUntilIdle()
            val loadedState = viewModel.uiState.value.lyricsState
            assertEquals(LyricsLoadStatus.LOADED, loadedState.status)
            assertTrue(loadedState.isSynced)
            assertEquals(1, loadedState.lines.size)
            assertEquals(10_000L, loadedState.lines.first().timestampMs)
            assertNotNull(repo.getTrackLyrics(track.videoId))
            assertEquals(2, fetchCalls)

            // Playing a second track that is already cached hits SQLite without calling provider
            val cachedTrack =
                track.copy(
                    videoId = "vid-cached",
                    title = "Cached Song",
                )
            repo.tracks += cachedTrack
            repo.upsertTrackLyrics(
                TrackLyrics(
                    videoId = "vid-cached",
                    syncedLrc = "[00:05.00]From SQLite cache",
                    plainLyrics = "From SQLite cache",
                    source = "LRCLIB",
                    language = null,
                    isSynced = true,
                    fetchedAt = "2026-12-10T12:00:00Z",
                ),
            )
            viewModel.playVaultTracks(listOf(cachedTrack), 0)
            advanceUntilIdle()
            assertEquals(2, fetchCalls)
            assertEquals(LyricsLoadStatus.LOADED, viewModel.uiState.value.lyricsState.status)
            assertEquals(
                "From SQLite cache",
                viewModel.uiState.value.lyricsState.lines
                    .first()
                    .text,
            )

            testScope.cancel()
        }

    @Test
    fun primaryDestinationsAndAutomationHubStateTransitions() =
        runTest {
            assertEquals(
                listOf(VaultDestination.LIBRARY, VaultDestination.EXPLORE, VaultDestination.INSIGHTS),
                VaultDestination.primaryDestinations,
            )
            val repo = createSeededRepository()
            val mediaProvider = createFakeMediaProvider()
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val ruleStore = InMemoryAutomationRuleStore()
            val viewModel =
                createTestViewModel(
                    repo = repo,
                    mediaProvider = mediaProvider,
                    scope = testScope,
                    automationRuleStore = ruleStore,
                )
            advanceUntilIdle()

            assertEquals(VaultDestination.LIBRARY, viewModel.uiState.value.selectedDestination)
            assertTrue(viewModel.uiState.value.automationRules.wifiOnly)
            assertTrue(viewModel.uiState.value.automationRules.batteryFriendly)

            val updatedRules = AutomationRules(autoSync = false, wifiOnly = false)
            viewModel.updateAutomationRules(updatedRules)
            assertEquals(updatedRules, viewModel.uiState.value.automationRules)
            assertEquals(updatedRules, ruleStore.load())

            viewModel.selectDestination(VaultDestination.SETTINGS)
            viewModel.setVaultAdvancedHubOpen(true)
            assertTrue(viewModel.uiState.value.isVaultAdvancedHubOpen)

            viewModel.selectDestination(VaultDestination.LIBRARY)
            assertFalse(viewModel.uiState.value.isVaultAdvancedHubOpen)
            testScope.cancel()
        }

    @Test
    fun `saves and disconnects ListenBrainz token in settings`() =
        runTest {
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val repo = InMemoryVaultRepository()
            val mediaProvider = createFakeMediaProvider()
            val lbStore =
                object : ListenBrainzSessionStore {
                    private var session: ListenBrainzSession? = null

                    override suspend fun load(): ListenBrainzSession? = session

                    override suspend fun save(session: ListenBrainzSession) {
                        this.session = session
                    }

                    override suspend fun clear() {
                        session = null
                    }
                }
            val lbVault = ListenBrainzSessionVault(lbStore)
            val viewModel =
                createTestViewModel(
                    repo = repo,
                    mediaProvider = mediaProvider,
                    scope = testScope,
                    listenBrainzSessionVault = lbVault,
                )
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isListenBrainzConnected)

            viewModel.saveListenBrainzToken("  lb-user-token-xyz  ")
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isListenBrainzConnected)
            assertEquals("lb-user-token-xyz", lbVault.loadSession()?.userToken)

            viewModel.disconnectListenBrainz()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isListenBrainzConnected)
            assertEquals(null, lbVault.loadSession())
            testScope.cancel()
        }

    @Test
    fun `updates user preferences and honors autoOpenPlayerOnPlay`() =
        runTest {
            val testScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val prefStore = InMemoryVaultUserPreferencesStore()
            val repo = createSeededRepository()
            val viewModel =
                createTestViewModel(
                    repo = repo,
                    mediaProvider = createFakeMediaProvider(),
                    scope = testScope,
                    userPreferencesStore = prefStore,
                )
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.userPreferences.autoOpenPlayerOnPlay)
            assertFalse(viewModel.uiState.value.isFullPlayerOpen)

            val updated =
                VaultUserPreferences(
                    autoOpenPlayerOnPlay = true,
                    showLyricsByDefault = true,
                    confirmLocalRemoval = false,
                    showUnavailableTracks = false,
                )
            viewModel.updateUserPreferences(updated)
            assertEquals(updated, viewModel.uiState.value.userPreferences)
            assertEquals(updated, prefStore.load())

            val track =
                createUnavailableTrack().copy(remoteStatus = RemoteStatus.AVAILABLE)
            viewModel.playVaultTracks(listOf(track), startIndex = 0)
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isFullPlayerOpen)
            testScope.cancel()
        }

    @Suppress("LongParameterList")
    private fun createTestViewModel(
        repo: InMemoryVaultRepository,
        mediaProvider: FakeMediaProvider,
        scope: kotlinx.coroutines.CoroutineScope,
        lyricsProvider: LyricsProvider? = null,
        automationRuleStore: InMemoryAutomationRuleStore = InMemoryAutomationRuleStore(),
        userPreferencesStore: InMemoryVaultUserPreferencesStore = InMemoryVaultUserPreferencesStore(),
        listenBrainzSessionVault: ListenBrainzSessionVault? = null,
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
            lyricsProvider = lyricsProvider,
            automationRuleStore = automationRuleStore,
            userPreferencesStore = userPreferencesStore,
            listenBrainzSessionVault = listenBrainzSessionVault,
        )
    }
}
