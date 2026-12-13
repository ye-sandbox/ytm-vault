package dev.yesandbox.ytmvault.ui
import androidx.compose.runtime.Immutable
import dev.yesandbox.ytmvault.analytics.LocalAnalyticsEngine
import dev.yesandbox.ytmvault.analytics.PeriodicReportGenerator
import dev.yesandbox.ytmvault.auth.AuthSessionVault
import dev.yesandbox.ytmvault.auth.YouTubeLoginResult
import dev.yesandbox.ytmvault.autoheal.AutoHealMatcher
import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.automation.AutomationScheduleUpdater
import dev.yesandbox.ytmvault.automation.BackgroundAutomationRunner
import dev.yesandbox.ytmvault.automation.InMemoryAutomationRuleStore
import dev.yesandbox.ytmvault.diagnostics.DiagnosticEnvironment
import dev.yesandbox.ytmvault.diagnostics.DiagnosticLogger
import dev.yesandbox.ytmvault.diagnostics.DiagnosticStage
import dev.yesandbox.ytmvault.diagnostics.NoOpDiagnosticLogger
import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.AnalyticsPeriod
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.DailyPlayBucket
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.DiscoveryMetrics
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.InsightsSnapshot
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningClock
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningFingerprint
import dev.yesandbox.ytmvault.domain.ListeningStreaks
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.MusicRatioMetrics
import dev.yesandbox.ytmvault.domain.PeriodDeltaMetrics
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteAccountPlaylist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.downloader.LazyDownloadQueue
import dev.yesandbox.ytmvault.lyrics.LyricLine
import dev.yesandbox.ytmvault.lyrics.LyricsProvider
import dev.yesandbox.ytmvault.peersync.PeerPairingUri
import dev.yesandbox.ytmvault.peersync.PeerSyncServerHandler
import dev.yesandbox.ytmvault.peersync.PlatformPeerSyncServer
import dev.yesandbox.ytmvault.peersync.WifiPeerSyncClient
import dev.yesandbox.ytmvault.player.PlayerController
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.player.toQueueItem
import dev.yesandbox.ytmvault.portability.VaultExportImport
import dev.yesandbox.ytmvault.preferences.InMemoryVaultUserPreferencesStore
import dev.yesandbox.ytmvault.preferences.VaultUserPreferences
import dev.yesandbox.ytmvault.preferences.VaultUserPreferencesStore
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.scrobbler.LastFmImportProgress
import dev.yesandbox.ytmvault.scrobbler.LastFmScrobbleClient
import dev.yesandbox.ytmvault.scrobbler.LastFmSessionVault
import dev.yesandbox.ytmvault.scrobbler.ListenBrainzSessionVault
import dev.yesandbox.ytmvault.sync.ImmutableSyncEngine
import dev.yesandbox.ytmvault.sync.PlaylistBrowseIdParser
import dev.yesandbox.ytmvault.ui.components.dayLabel
import dev.yesandbox.ytmvault.ui.components.playCount
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Top-level navigation destinations for ytm-vault.
 */
enum class VaultDestination(
    val label: String,
    val shortBadge: String,
) {
    LIBRARY(label = "Library", shortBadge = "L"),
    EXPLORE(label = "Explore", shortBadge = "E"),
    INSIGHTS(label = "Insights", shortBadge = "I"),
    SETTINGS(label = "Settings", shortBadge = "S"),
    ;

    val routeId: String get() = name.lowercase()

    companion object {
        val primaryDestinations: List<VaultDestination> = listOf(LIBRARY, EXPLORE, INSIGHTS)
    }
}

/**
 * Time window filters for Last.fm-style Local Listening Insights.
 */
enum class InsightsPeriod(
    val label: String,
    val daysBack: Int?,
) {
    LAST_7D("7d", 7),
    LAST_1M("1m", 30),
    LAST_3M("3m", 90),
    LAST_6M("6m", 180),
    LAST_1Y("1y", 365),
    OVERALL("overall", null),
}

/**
 * Loading lifecycle for track lyrics.
 */
enum class LyricsLoadStatus {
    IDLE,
    LOADING,
    LOADED,
    NOT_FOUND,
    ERROR,
}

/**
 * Immutable UI state for synchronized or plain-text lyrics of the active track.
 */
@Immutable
data class LyricsUiState(
    val videoId: String? = null,
    val status: LyricsLoadStatus = LyricsLoadStatus.IDLE,
    val lines: ImmutableList<LyricLine> = persistentListOf(),
    val isSynced: Boolean = false,
    val source: String? = null,
    val errorMessage: String? = null,
)

/**
 * Immutable UI state for the entire ytm-vault shell.
 */
@Immutable
data class VaultUiState(
    val selectedDestination: VaultDestination = VaultDestination.LIBRARY,
    val isFullPlayerOpen: Boolean = false,
    val isVaultAdvancedHubOpen: Boolean = false,
    val isDesktopSidePanelOpen: Boolean = true,
    val isSyncSheetOpen: Boolean = false,
    val isQuickActivityOpen: Boolean = false,
    val isPaletteBrowserOpen: Boolean = false,
    val isYouTubeLoginOpen: Boolean = false,
    val isPortabilitySheetOpen: Boolean = false,
    val portabilitySheetMode: PortabilitySheetMode = PortabilitySheetMode.EXPORT,
    val portabilityPreviewJson: String = "",
    val manualReplaceTarget: Track? = null,
    val removeConfirmTarget: Track? = null,
    val healingVideoId: String? = null,
    val isTombstoneFocusFilter: Boolean = false,
    val health: VaultHealthSummary =
        VaultHealthSummary(
            totalPlaylists = 0,
            totalTracks = 0,
            downloadedTracks = 0,
            unavailableTracks = 0,
            pendingJobs = 0,
            failedJobs = 0,
            pausedJobs = 0,
        ),
    val playlists: ImmutableList<Playlist> = persistentListOf(),
    val selectedPlaylist: Playlist? = null,
    val selectedPlaylistTracks: ImmutableList<Track> = persistentListOf(),
    val allTracks: ImmutableList<Track> = persistentListOf(),
    val unavailableTracks: ImmutableList<Track> = persistentListOf(),
    val isHealingTracks: Boolean = false,
    val vaultSearchQuery: String = "",
    val vaultSearchResults: ImmutableList<Track> = persistentListOf(),
    val isSyncingPlaylist: Boolean = false,
    val accountPlaylists: ImmutableList<RemoteAccountPlaylist> = persistentListOf(),
    val isLoadingAccountPlaylists: Boolean = false,
    val accountPlaylistsError: String? = null,
    val vaultStatusMessage: String? = null,
    val isYouTubeAuthenticated: Boolean = false,
    val youTubeAuthUser: String? = null,
    val isLastFmConnected: Boolean = false,
    val lastFmUsername: String? = null,
    val pendingLastFmAuthToken: String? = null,
    val lastFmAuthApprovalUrl: String? = null,
    val isLastFmBusy: Boolean = false,
    val lastFmImportProgress: LastFmImportProgress? = null,
    val lastFmStatusMessage: String? = null,
    val isListenBrainzConnected: Boolean = false,
    val isListenBrainzBusy: Boolean = false,
    val listenBrainzStatusMessage: String? = null,
    val isPortabilityBusy: Boolean = false,
    val portabilityStatusMessage: String? = null,
    val exploreQuery: String = "",
    val exploreResults: ImmutableList<RemoteTrack> = persistentListOf(),
    val isSearchingExplore: Boolean = false,
    val exploreError: String? = null,
    val downloadJobs: ImmutableList<DownloadJob> = persistentListOf(),
    val isProcessingQueue: Boolean = false,
    val isPeerServerRunning: Boolean = false,
    val peerEndpointLabel: String? = null,
    val peerPin: String? = null,
    val peerPairingUri: String? = null,
    val peerConnectInput: String = "",
    val isPeerSyncing: Boolean = false,
    val peerSyncStatus: String? = null,
    val insightsPeriod: InsightsPeriod = InsightsPeriod.LAST_7D,
    val insightsSourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    val listeningSummary: ListeningSummary = ListeningSummary(0L, 0L, 0L, 0L),
    val topArtists: ImmutableList<ArtistPlayStat> = persistentListOf(),
    val topTracks: ImmutableList<TrackPlayStat> = persistentListOf(),
    val topAlbums: ImmutableList<AlbumPlayStat> = persistentListOf(),
    val recentPlays: ImmutableList<ListeningEvent> = persistentListOf(),
    val listeningStreaks: ListeningStreaks = ListeningStreaks(0, 0, 0),
    val listeningClock: ListeningClock = ListeningClock(persistentListOf(), persistentListOf(), null, null),
    val insightsDeltaMetrics: PeriodDeltaMetrics? = null,
    val insightsDailySeries: ImmutableList<DailyPlayBucket> = persistentListOf(),
    val insightsDiscovery: DiscoveryMetrics? = null,
    val insightsTopGenres: ImmutableList<GenreStat> = persistentListOf(),
    val insightsDecades: ImmutableList<DecadeStat> = persistentListOf(),
    val insightsFingerprint: ListeningFingerprint? = null,
    val diagnosticEntryCount: Int = 0,
    val diagnosticsStatusMessage: String? = null,
    val lyricsState: LyricsUiState = LyricsUiState(),
    val automationRules: AutomationRules = AutomationRules(),
    val userPreferences: VaultUserPreferences = VaultUserPreferences(),
    val isRunningAutomation: Boolean = false,
    val automationStatusMessage: String? = null,
    val periodicReports: ImmutableList<PeriodicReport> = persistentListOf(),
    val pendingReportBanner: PeriodicReport? = null,
    val isGeneratingReport: Boolean = false,
) {
    val healthSummary: VaultHealthSummary get() = health
    val isP2pHosting: Boolean get() = isPeerServerRunning
    val p2pEndpointLabel: String get() = peerEndpointLabel ?: "LAN Host Idle"
    val peerHostAddress: String get() = peerEndpointLabel ?: ""
    val peerPairingPin: String get() = peerPin ?: ""
    val lastFmPendingToken: String? get() = pendingLastFmAuthToken
    val lastFmApprovalUrl: String? get() = lastFmAuthApprovalUrl
    val insights: InsightsSnapshot
        get() {
            val totalPlays = listeningSummary.totalPlays
            val avgDaily =
                if (insightsDailySeries.isEmpty()) {
                    0f
                } else {
                    insightsDailySeries.sumOf { it.playCount }.toFloat() / insightsDailySeries.size
                }
            val peakDay = insightsDailySeries.maxByOrNull { it.playCount }
            val playsPerArtist =
                if (listeningSummary.uniqueArtists > 0) {
                    totalPlays.toFloat() / listeningSummary.uniqueArtists
                } else {
                    0f
                }
            val playsPerTrack =
                if (listeningSummary.uniqueTracks > 0) {
                    totalPlays.toFloat() / listeningSummary.uniqueTracks
                } else {
                    0f
                }
            val albumConc =
                if (totalPlays > 0L && topAlbums.isNotEmpty()) {
                    ((topAlbums.first().playCount.toFloat() / totalPlays) * 100f).toInt().coerceIn(0, 100)
                } else {
                    0
                }
            return InsightsSnapshot(
                period = insightsPeriod,
                sourceFilter = insightsSourceFilter,
                summary = listeningSummary,
                deltaMetrics = insightsDeltaMetrics,
                dailySeries = insightsDailySeries,
                avgDailyPlays = avgDaily,
                mostActiveDayLabel = peakDay?.dayLabel ?: "—",
                mostActiveDayPlays = peakDay?.playCount ?: 0,
                streaks = listeningStreaks,
                clock = listeningClock,
                ratios = MusicRatioMetrics(playsPerArtist, playsPerTrack, albumConc),
                discovery = insightsDiscovery,
                genres = insightsTopGenres,
                decades = insightsDecades,
                fingerprint = insightsFingerprint,
                topArtists = topArtists,
                topTracks = topTracks,
                topAlbums = topAlbums,
                recentPlays = recentPlays,
            )
        }
}

/**
 * Coordinates repository queries, sync/download actions, and local analytics for the UI.
 */
@Suppress("TooManyFunctions", "LongParameterList", "LargeClass")
class VaultViewModel(
    private val repository: VaultRepository,
    private val mediaProvider: YouTubeMediaProvider,
    private val syncEngine: ImmutableSyncEngine,
    private val downloadQueue: LazyDownloadQueue,
    val playerController: PlayerController,
    private val scope: CoroutineScope,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val peerSyncHandler: PeerSyncServerHandler? = null,
    private val peerSyncServer: PlatformPeerSyncServer? = null,
    private val peerSyncClient: WifiPeerSyncClient? = null,
    private val analyticsEngine: LocalAnalyticsEngine =
        LocalAnalyticsEngine(
            repository = repository,
            nowProvider = nowProvider,
        ),
    private val authSessionVault: AuthSessionVault? = null,
    private val lastFmSessionVault: LastFmSessionVault? = null,
    private val lastFmScrobbleClient: LastFmScrobbleClient? = null,
    private val listenBrainzSessionVault: ListenBrainzSessionVault? = null,
    private val vaultExportImport: VaultExportImport? = null,
    private val autoHealMatcher: AutoHealMatcher? = null,
    private val diagnosticLogger: DiagnosticLogger = NoOpDiagnosticLogger,
    private val diagnosticEnvironment: DiagnosticEnvironment? = null,
    private val lyricsProvider: LyricsProvider? = null,
    private val automationRuleStore: AutomationRuleStore = InMemoryAutomationRuleStore(),
    private val userPreferencesStore: VaultUserPreferencesStore = InMemoryVaultUserPreferencesStore(),
    private val automationRunner: BackgroundAutomationRunner? = null,
    private val automationScheduleUpdater: AutomationScheduleUpdater? = null,
    private val periodicReportGenerator: PeriodicReportGenerator? = null,
) {
    private val _uiState =
        MutableStateFlow(
            VaultUiState(
                automationRules = automationRuleStore.load(),
                userPreferences = userPreferencesStore.load(),
            ),
        )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()
    val playerState: StateFlow<PlayerUiState> = playerController.state

    private val settingsCoordinator =
        VaultSettingsCoordinator(
            uiState = _uiState,
            repository = repository,
            downloadQueue = downloadQueue,
            nowProvider = nowProvider,
            authSessionVault = authSessionVault,
            lastFmSessionVault = lastFmSessionVault,
            lastFmScrobbleClient = lastFmScrobbleClient,
            listenBrainzSessionVault = listenBrainzSessionVault,
            vaultExportImport = vaultExportImport,
            autoHealMatcher = autoHealMatcher,
            onRefreshVaultAndQueue = {
                refreshVault()
                refreshQueue()
            },
            onRefreshInsights = ::refreshInsights,
            diagnosticLogger = diagnosticLogger,
        )

    private val lyricsCoordinator =
        VaultLyricsCoordinator(
            uiState = _uiState,
            repository = repository,
            lyricsProvider = lyricsProvider,
            scope = scope,
            nowProvider = nowProvider,
            diagnosticLogger = diagnosticLogger,
        )

    private val diagnosticsCoordinator =
        VaultDiagnosticsCoordinator(
            uiState = _uiState,
            diagnosticLogger = diagnosticLogger,
            diagnosticEnvironment = diagnosticEnvironment,
        )

    private val automationCoordinator =
        VaultAutomationCoordinator(
            uiState = _uiState,
            ruleStore = automationRuleStore,
            runner = automationRunner,
            scheduleUpdater = automationScheduleUpdater,
            onRefreshAfterRun = {
                refreshVault()
                refreshQueue()
                refreshDiagnosticsCount()
            },
        )

    init {
        refreshAll()
        checkPeriodicReportsOnStartup()
        scope.launch {
            playerController.state
                .map { it.currentItem }
                .distinctUntilChangedBy { it?.videoId }
                .collect { item ->
                    lyricsCoordinator.loadLyricsForItem(item)
                }
        }
    }

    fun retryLyrics() {
        lyricsCoordinator.loadLyricsForItem(
            item = playerController.state.value.currentItem,
            forceRefresh = true,
        )
    }

    fun selectDestination(destination: VaultDestination) {
        _uiState.update {
            it.copy(
                selectedDestination = destination,
                isVaultAdvancedHubOpen =
                    if (destination == VaultDestination.SETTINGS) it.isVaultAdvancedHubOpen else false,
            )
        }
        when (destination) {
            VaultDestination.LIBRARY -> refreshVault()
            VaultDestination.INSIGHTS -> refreshInsights()
            VaultDestination.SETTINGS -> {
                refreshAccountStatus()
                refreshQueue()
                refreshVault()
                refreshDiagnosticsCount()
            }
            VaultDestination.EXPLORE -> Unit
        }
    }

    fun setVaultAdvancedHubOpen(open: Boolean) {
        _uiState.update { it.copy(isVaultAdvancedHubOpen = open) }
        if (open) {
            refreshVault()
            refreshQueue()
            refreshDiagnosticsCount()
        }
    }

    fun updateAutomationRules(rules: AutomationRules) {
        automationCoordinator.updateRules(rules)
    }

    fun updateUserPreferences(preferences: VaultUserPreferences) {
        userPreferencesStore.save(preferences)
        _uiState.update { it.copy(userPreferences = preferences) }
    }

    fun runAutomationNow() {
        scope.launch {
            automationCoordinator.runNow()
        }
    }

    fun setFullPlayerOpen(open: Boolean) {
        _uiState.update { it.copy(isFullPlayerOpen = open) }
    }

    fun refreshAll() {
        refreshVault()
        refreshQueue()
        refreshInsights()
        refreshAccountStatus()
        refreshDiagnosticsCount()
    }

    fun refreshVault() {
        scope.launch {
            val health = repository.getVaultHealthSummary()
            val playlists = repository.listAllPlaylists()
            val tracks = repository.listAllTracks()
            val activePlaylist = _uiState.value.selectedPlaylist
            val activeTracks =
                if (activePlaylist != null) {
                    repository.getPlaylistTracks(activePlaylist.id)
                } else {
                    persistentListOf()
                }
            _uiState.update {
                it.copy(
                    health = health,
                    playlists = playlists,
                    allTracks = tracks,
                    unavailableTracks =
                        tracks
                            .filter { track -> track.remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT }
                            .toImmutableList(),
                    selectedPlaylistTracks = activeTracks,
                )
            }
        }
    }

    fun openPlaylist(playlist: Playlist) {
        scope.launch {
            val tracks = repository.getPlaylistTracks(playlist.id)
            _uiState.update {
                it.copy(
                    selectedPlaylist = playlist,
                    selectedPlaylistTracks = tracks,
                )
            }
        }
    }

    fun closePlaylist() {
        _uiState.update {
            it.copy(
                selectedPlaylist = null,
                selectedPlaylistTracks = persistentListOf(),
            )
        }
    }

    fun updateVaultSearchQuery(query: String) {
        _uiState.update { it.copy(vaultSearchQuery = query) }
        if (query.isBlank()) {
            _uiState.update { it.copy(vaultSearchResults = persistentListOf()) }
            return
        }
        scope.launch {
            val results =
                runCatching { repository.searchTracks(query.trim()) }
                    .getOrElse { persistentListOf() }
            _uiState.update { it.copy(vaultSearchResults = results) }
        }
    }

    private val accountSyncCoordinator: VaultAccountSyncCoordinator by lazy {
        VaultAccountSyncCoordinator(
            uiState = _uiState,
            mediaProvider = mediaProvider,
            syncEngine = syncEngine,
            repository = repository,
            callbacks =
                VaultAccountSyncCallbacks(
                    onRefreshState = {
                        refreshVault()
                        refreshQueue()
                    },
                    onQueueMissingForPlaylist = ::queueMissingForPlaylist,
                    onRecordError = ::recordDiagnosticError,
                ),
        )
    }

    fun loadAccountPlaylists() {
        scope.launch { accountSyncCoordinator.loadAccountPlaylists() }
    }

    fun syncSelectedAccountPlaylists(selections: List<AccountPlaylistSelection>) {
        scope.launch { accountSyncCoordinator.syncSelectedAccountPlaylists(selections) }
    }

    fun togglePlaylistSyncMode(playlistId: String) {
        scope.launch { accountSyncCoordinator.togglePlaylistSyncMode(playlistId) }
    }

    fun syncPlaylistByBrowseId(browseId: String) {
        val normalized = PlaylistBrowseIdParser.parsePlaylistBrowseId(browseId) ?: return
        scope.launch {
            _uiState.update { it.copy(isSyncingPlaylist = true, vaultStatusMessage = null) }
            runCatching { syncEngine.syncPlaylist(normalized) }
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            isSyncingPlaylist = false,
                            vaultStatusMessage =
                                "Synced: +${result.addedCount} added, " +
                                    "${result.restoredCount} restored, ${result.tombstonedCount} tombstoned",
                        )
                    }
                    refreshVault()
                    refreshQueue()
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    recordDiagnosticError(
                        stage = DiagnosticStage.SYNC,
                        sourceUrl = "https://music.youtube.com/playlist?list=$normalized",
                        error = error,
                        meta = mapOf("browseId" to normalized),
                    )
                    _uiState.update {
                        it.copy(
                            isSyncingPlaylist = false,
                            vaultStatusMessage = error.message ?: "Sync failed.",
                        )
                    }
                }
        }
    }

    fun dismissVaultStatusMessage() {
        _uiState.update { it.copy(vaultStatusMessage = null) }
    }

    fun playVaultTracks(
        tracks: List<Track>,
        startIndex: Int,
    ) {
        val queueItems = tracks.map { it.toQueueItem() }
        playerController.playQueue(queueItems, startIndex)
        if (_uiState.value.userPreferences.autoOpenPlayerOnPlay) {
            setFullPlayerOpen(true)
        }
    }

    fun enqueueTrackDownload(videoId: String) {
        scope.launch {
            downloadQueue.enqueue(videoId)
            refreshQueue()
            refreshVault()
        }
    }

    fun queueMissingForPlaylist(playlistId: String) {
        scope.launch {
            val tracks = repository.getPlaylistTracks(playlistId)
            val missing =
                tracks.filter { track ->
                    track.localAudioPath.isNullOrBlank() && track.remoteStatus != RemoteStatus.UNAVAILABLE_ON_YT
                }
            missing.forEach { track ->
                downloadQueue.enqueue(track.videoId)
            }
            if (missing.isNotEmpty()) {
                _uiState.update {
                    it.copy(vaultStatusMessage = "Queued ${missing.size} missing track(s) for offline download.")
                }
            }
            refreshQueue()
            refreshVault()
        }
    }

    fun updateExploreQuery(query: String) {
        _uiState.update { it.copy(exploreQuery = query) }
    }

    fun searchExplore() {
        val query = _uiState.value.exploreQuery.trim()
        if (query.isEmpty()) return
        scope.launch {
            _uiState.update { it.copy(isSearchingExplore = true, exploreError = null) }
            runCatching { mediaProvider.searchTracks(query) }
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            exploreResults = results,
                            isSearchingExplore = false,
                        )
                    }
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    recordDiagnosticError(
                        stage = DiagnosticStage.EXTRACTOR,
                        error = error,
                        meta = mapOf("op" to "searchExplore"),
                    )
                    _uiState.update {
                        it.copy(
                            isSearchingExplore = false,
                            exploreError = error.message ?: "Search failed.",
                        )
                    }
                }
        }
    }

    fun playRemoteTrack(track: RemoteTrack) {
        playerController.playSingle(track.toQueueItem())
        if (_uiState.value.userPreferences.autoOpenPlayerOnPlay) {
            setFullPlayerOpen(true)
        }
    }

    fun refreshQueue() {
        scope.launch {
            val jobs = repository.listDownloadJobs()
            val health = repository.getVaultHealthSummary()
            _uiState.update { it.copy(downloadJobs = jobs, health = health) }
        }
    }

    fun pauseJob(jobId: String) {
        scope.launch {
            downloadQueue.pauseJob(jobId)
            refreshQueue()
        }
    }

    fun resumeJob(jobId: String) {
        scope.launch {
            downloadQueue.resumeJob(jobId)
            refreshQueue()
        }
    }

    fun pauseAllJobs() {
        scope.launch {
            downloadQueue.pauseAll()
            refreshQueue()
        }
    }

    fun resumeAllJobs() {
        scope.launch {
            downloadQueue.resumeAll()
            refreshQueue()
        }
    }

    fun runNextDownload() {
        if (_uiState.value.isProcessingQueue) return
        scope.launch {
            _uiState.update { it.copy(isProcessingQueue = true) }
            try {
                downloadQueue.processNext()
            } finally {
                _uiState.update { it.copy(isProcessingQueue = false) }
                refreshQueue()
                refreshVault()
            }
        }
    }

    fun startPeerServer() {
        val server = peerSyncServer ?: return
        val handler = peerSyncHandler ?: return
        val endpoint = server.start()
        val pairing = handler.createPairingSession(host = endpoint.host, port = endpoint.port)
        val uri = PeerPairingUri.encode(pairing)
        _uiState.update {
            it.copy(
                isPeerServerRunning = true,
                peerEndpointLabel = "${endpoint.host}:${endpoint.port}",
                peerPin = pairing.pin,
                peerPairingUri = uri,
                peerSyncStatus = "LAN pairing server active on ${endpoint.host}:${endpoint.port}",
            )
        }
    }

    fun stopPeerServer() {
        peerSyncServer?.stop()
        _uiState.update {
            it.copy(
                isPeerServerRunning = false,
                peerEndpointLabel = null,
                peerPin = null,
                peerPairingUri = null,
                peerSyncStatus = "LAN pairing server stopped",
            )
        }
    }

    fun updatePeerConnectInput(input: String) {
        _uiState.update { it.copy(peerConnectInput = input) }
    }

    @Suppress("TooGenericExceptionCaught")
    fun syncFromPeer() {
        val client = peerSyncClient ?: return
        val rawInput = _uiState.value.peerConnectInput.trim()
        if (rawInput.isBlank() || _uiState.value.isPeerSyncing) return
        scope.launch {
            _uiState.update { it.copy(isPeerSyncing = true, peerSyncStatus = "Pairing & syncing from peer...") }
            try {
                val report = client.pairAndSync(pairingUri = rawInput)
                val failureSuffix =
                    if (report.sha256Failures.isNotEmpty()) {
                        " (${report.sha256Failures.size} SHA-256 mismatch)"
                    } else {
                        ""
                    }
                _uiState.update {
                    it.copy(
                        isPeerSyncing = false,
                        peerSyncStatus =
                            "Synced ${report.playlistsSynced} playlists, ${report.audioFilesTransferred} audio, " +
                                "${report.coverFilesTransferred} covers$failureSuffix",
                    )
                }
                refreshAll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                recordDiagnosticError(
                    stage = DiagnosticStage.PEERSYNC,
                    sourceUrl = _uiState.value.peerConnectInput,
                    error = e,
                    meta = mapOf("op" to "syncFromPeer"),
                )
                _uiState.update {
                    it.copy(
                        isPeerSyncing = false,
                        peerSyncStatus = e.message ?: "Peer sync failed",
                    )
                }
            }
        }
    }

    fun selectInsightsPeriod(period: InsightsPeriod) {
        _uiState.update { it.copy(insightsPeriod = period) }
        refreshInsights()
    }

    fun selectInsightsSourceFilter(filter: InsightsSourceFilter) {
        _uiState.update { it.copy(insightsSourceFilter = filter) }
        refreshInsights()
    }

    fun generatePeriodicReportNow(reportType: PeriodicReportType) {
        val generator =
            periodicReportGenerator
                ?: PeriodicReportGenerator(
                    repository = repository,
                    analyticsEngine = analyticsEngine,
                    ruleStore = automationRuleStore,
                    lastFmScrobbleClient = lastFmScrobbleClient,
                    nowProvider = nowProvider,
                )
        scope.launch {
            _uiState.update { it.copy(isGeneratingReport = true) }
            runCatching {
                val report = generator.generateReportNow(reportType = reportType)
                val reports = repository.listPeriodicReports()
                _uiState.update {
                    it.copy(
                        isGeneratingReport = false,
                        periodicReports = reports,
                        pendingReportBanner = report,
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isGeneratingReport = false) }
            }
        }
    }

    fun openPeriodicReport(report: PeriodicReport) {
        val targetPeriod =
            when (report.reportType) {
                PeriodicReportType.WEEKLY -> InsightsPeriod.LAST_7D
                PeriodicReportType.MONTHLY -> InsightsPeriod.LAST_1M
            }
        _uiState.update {
            it.copy(
                selectedDestination = VaultDestination.INSIGHTS,
                insightsPeriod = targetPeriod,
                insightsSourceFilter = report.sourceFilter,
                pendingReportBanner = null,
                isVaultAdvancedHubOpen = false,
            )
        }
        refreshInsights()
        scope.launch {
            val nowIso = Instant.fromEpochMilliseconds(nowProvider()).toString()
            repository.markPeriodicReportNotified(report.id, nowIso)
            _uiState.update { it.copy(periodicReports = repository.listPeriodicReports()) }
        }
    }

    fun dismissReportBanner() {
        val banner = _uiState.value.pendingReportBanner ?: return
        _uiState.update { it.copy(pendingReportBanner = null) }
        scope.launch {
            val nowIso = Instant.fromEpochMilliseconds(nowProvider()).toString()
            repository.markPeriodicReportNotified(banner.id, nowIso)
            _uiState.update { it.copy(periodicReports = repository.listPeriodicReports()) }
        }
    }

    private fun checkPeriodicReportsOnStartup() {
        val generator =
            periodicReportGenerator
                ?: PeriodicReportGenerator(
                    repository = repository,
                    analyticsEngine = analyticsEngine,
                    ruleStore = automationRuleStore,
                    lastFmScrobbleClient = lastFmScrobbleClient,
                    nowProvider = nowProvider,
                )
        scope.launch {
            runCatching {
                val generated = generator.checkAndGenerateDueReports()
                val reports = repository.listPeriodicReports()
                val banner = generated.firstOrNull() ?: reports.firstOrNull { it.notifiedAt == null }
                _uiState.update {
                    it.copy(
                        periodicReports = reports,
                        pendingReportBanner = banner,
                    )
                }
            }
        }
    }

    fun refreshInsights() {
        val state = _uiState.value
        val period = state.insightsPeriod.toAnalyticsPeriod()
        val sourceFilter = state.insightsSourceFilter
        scope.launch {
            val snapshot =
                analyticsEngine.loadSnapshot(
                    period = period,
                    limit = INSIGHTS_LIMIT,
                    recentLimit = RECENT_PLAYS_LIMIT,
                    sourceFilter = sourceFilter,
                )
            _uiState.update {
                it.copy(
                    listeningSummary = snapshot.summary,
                    topArtists = snapshot.topArtists,
                    topTracks = snapshot.topTracks,
                    topAlbums = snapshot.topAlbums,
                    recentPlays = snapshot.recentTracks,
                    listeningStreaks = snapshot.streaks,
                    listeningClock = snapshot.listeningClock,
                    insightsDeltaMetrics = snapshot.deltaMetrics,
                    insightsDailySeries = snapshot.dailyPlaySeries,
                    insightsDiscovery = snapshot.discoveryMetrics,
                    insightsTopGenres = snapshot.topGenres,
                    insightsDecades = snapshot.decades,
                    insightsFingerprint = snapshot.fingerprint,
                )
            }
        }
    }

    fun refreshAccountStatus() {
        scope.launch { settingsCoordinator.refreshAccountStatus() }
    }

    fun handleYouTubeLoginResult(result: YouTubeLoginResult) {
        scope.launch { settingsCoordinator.handleYouTubeLoginResult(result) }
    }

    fun logoutYouTube() {
        scope.launch { settingsCoordinator.logoutYouTube() }
    }

    fun beginLastFmAuth(
        apiKey: String,
        apiSecret: String,
    ) {
        scope.launch { settingsCoordinator.beginLastFmAuth(apiKey, apiSecret) }
    }

    fun completeLastFmAuth(
        apiKey: String,
        apiSecret: String,
        token: String,
    ) {
        scope.launch { settingsCoordinator.completeLastFmAuth(apiKey, apiSecret, token) }
    }

    fun disconnectLastFm() {
        scope.launch { settingsCoordinator.disconnectLastFm() }
    }

    fun saveListenBrainzToken(token: String) {
        scope.launch { settingsCoordinator.saveListenBrainzToken(token) }
    }

    fun disconnectListenBrainz() {
        scope.launch { settingsCoordinator.disconnectListenBrainz() }
    }

    fun flushLastFmScrobbles() {
        scope.launch { settingsCoordinator.flushLastFmScrobbles() }
    }

    fun importLastFmHistory(
        username: String? = null,
        apiKey: String? = null,
        maxPages: Int = Int.MAX_VALUE,
    ) {
        scope.launch { settingsCoordinator.importLastFmHistory(username, apiKey, maxPages) }
    }

    fun exportPlaylist(
        playlistId: String,
        format: VaultExportFormat,
        destinationPath: String,
    ) {
        scope.launch { settingsCoordinator.exportPlaylist(playlistId, format, destinationPath) }
    }

    fun importPlaylist(
        format: VaultExportFormat,
        sourcePath: String,
    ) {
        scope.launch { settingsCoordinator.importPlaylist(format, sourcePath) }
    }

    fun healTrack(videoId: String) {
        scope.launch { settingsCoordinator.healTrack(videoId) }
    }

    fun healAllUnavailable() {
        scope.launch { settingsCoordinator.healAllUnavailable() }
    }

    fun bindManualReplacement(
        originalVideoId: String,
        replacementInput: String,
    ) {
        scope.launch { settingsCoordinator.bindManualReplacement(originalVideoId, replacementInput) }
    }

    fun removeTrackFromPlaylist(
        playlistId: String,
        videoId: String,
    ) {
        if (playlistId.isBlank() || videoId.isBlank()) return
        scope.launch {
            repository.deleteTrackFromPlaylistLocally(playlistId = playlistId, videoId = videoId)
            _uiState.update {
                it.copy(vaultStatusMessage = "Removed track from playlist.")
            }
            refreshVault()
        }
    }

    fun refreshDiagnosticsCount() {
        diagnosticsCoordinator.refreshCount()
    }

    fun buildDiagnosticsClipboardText(): String = diagnosticsCoordinator.buildClipboardText()

    fun exportDiagnosticsJsonl() {
        diagnosticsCoordinator.exportJsonl()
    }

    fun clearDiagnostics() {
        diagnosticsCoordinator.clear()
    }

    fun setDesktopSidePanelOpen(open: Boolean) {
        _uiState.update { it.copy(isDesktopSidePanelOpen = open) }
    }

    fun toggleDesktopSidePanel() {
        _uiState.update { it.copy(isDesktopSidePanelOpen = !it.isDesktopSidePanelOpen) }
    }

    fun setSyncSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isSyncSheetOpen = open) }
    }

    fun setQuickActivityOpen(open: Boolean) {
        _uiState.update { it.copy(isQuickActivityOpen = open) }
    }

    fun setPaletteBrowserOpen(open: Boolean) {
        _uiState.update { it.copy(isPaletteBrowserOpen = open) }
    }

    fun setYouTubeLoginOpen(open: Boolean) {
        _uiState.update { it.copy(isYouTubeLoginOpen = open) }
    }

    fun openPortabilitySheet(mode: PortabilitySheetMode = PortabilitySheetMode.EXPORT) {
        _uiState.update {
            it.copy(
                isPortabilitySheetOpen = true,
                portabilitySheetMode = mode,
            )
        }
    }

    fun dismissPortabilitySheet() {
        _uiState.update { it.copy(isPortabilitySheetOpen = false) }
    }

    fun setManualReplaceTarget(track: Track?) {
        _uiState.update { it.copy(manualReplaceTarget = track) }
    }

    fun setRemoveConfirmTarget(track: Track?) {
        _uiState.update { it.copy(removeConfirmTarget = track) }
    }

    fun toggleTombstoneFocusFilter() {
        _uiState.update { it.copy(isTombstoneFocusFilter = !it.isTombstoneFocusFilter) }
    }

    fun togglePinPlaylist(playlist: Playlist) {
        val prefs = _uiState.value.userPreferences
        val updated =
            if (playlist.id in prefs.pinnedPlaylistIds) {
                prefs.pinnedPlaylistIds - playlist.id
            } else {
                prefs.pinnedPlaylistIds + playlist.id
            }
        updateUserPreferences(prefs.copy(pinnedPlaylistIds = updated))
    }

    fun clearCompletedDownloads() {
        scope.launch {
            repository.clearCompletedDownloadJobs()
            refreshVault()
        }
    }

    private fun recordDiagnosticError(
        stage: DiagnosticStage,
        sourceUrl: String? = null,
        error: Throwable,
        meta: Map<String, String> = emptyMap(),
    ) {
        diagnosticsCoordinator.recordError(
            stage = stage,
            sourceUrl = sourceUrl,
            error = error,
            meta = meta,
        )
    }

    private fun InsightsPeriod.toAnalyticsPeriod(): AnalyticsPeriod =
        when (this) {
            InsightsPeriod.LAST_7D -> AnalyticsPeriod.DAYS_7
            InsightsPeriod.LAST_1M -> AnalyticsPeriod.MONTH_1
            InsightsPeriod.LAST_3M -> AnalyticsPeriod.MONTH_3
            InsightsPeriod.LAST_6M -> AnalyticsPeriod.MONTH_6
            InsightsPeriod.LAST_1Y -> AnalyticsPeriod.YEAR_1
            InsightsPeriod.OVERALL -> AnalyticsPeriod.OVERALL
        }

    companion object {
        private const val INSIGHTS_LIMIT = 10
        private const val RECENT_PLAYS_LIMIT = 20
    }
}
