package dev.yesandbox.ytmvault

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.InMemoryVaultThemeStore
import dev.yesandbox.ytmvault.theme.VaultTheme
import dev.yesandbox.ytmvault.theme.VaultThemeController
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.theme.VaultThemePreferencesStore
import dev.yesandbox.ytmvault.ui.FullPlayerActions
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultDestination
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.VaultShellActions
import dev.yesandbox.ytmvault.ui.VaultThemeActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.VaultViewModel
import dev.yesandbox.ytmvault.ui.player.FullPlayerSheet
import dev.yesandbox.ytmvault.ui.player.fullPlayerEnterTransition
import dev.yesandbox.ytmvault.ui.player.fullPlayerExitTransition
import dev.yesandbox.ytmvault.ui.screens.ExploreScreen
import dev.yesandbox.ytmvault.ui.screens.InsightsScreen
import dev.yesandbox.ytmvault.ui.screens.SettingsScreen
import dev.yesandbox.ytmvault.ui.screens.VaultScreen
import dev.yesandbox.ytmvault.ui.shell.CompactVaultLayout
import dev.yesandbox.ytmvault.ui.shell.ExpandedVaultLayout
import org.koin.compose.getKoin
import org.koin.compose.koinInject

private val CompactWidthThreshold = 720.dp

/**
 * Root Compose Multiplatform application entry point wired to Koin [VaultViewModel].
 */
@Composable
fun YtmVaultApp(
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = koinInject(),
    initialDestination: VaultDestination? = null,
    initialSourceFilter: InsightsSourceFilter? = null,
) {
    LaunchedEffect(initialDestination, initialSourceFilter) {
        if (initialSourceFilter != null) {
            viewModel.selectInsightsSourceFilter(initialSourceFilter)
        }
        if (initialDestination != null) {
            viewModel.selectDestination(initialDestination)
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val themeScope = rememberCoroutineScope()
    val koin = getKoin()
    val themeStore =
        remember(koin) {
            koin.getOrNull<VaultThemePreferencesStore>() ?: InMemoryVaultThemeStore()
        }
    val themeController =
        remember(themeScope, themeStore) {
            VaultThemeController(store = themeStore, scope = themeScope)
        }
    val themePreferences by themeController.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, themeController) { buildShellActions(viewModel, themeController) }

    VaultTheme(preferences = themePreferences) {
        VaultShellScreen(
            uiState = uiState,
            playerState = playerState,
            actions = actions,
            themePreferences = themePreferences,
            modifier = modifier,
        )
    }
}

private fun buildShellActions(
    viewModel: VaultViewModel,
    themeController: VaultThemeController,
): VaultShellActions =
    VaultShellActions(
        onSelectDestination = viewModel::selectDestination,
        onSetFullPlayerOpen = viewModel::setFullPlayerOpen,
        onSelectInsightsPeriod = viewModel::selectInsightsPeriod,
        onSelectInsightsSourceFilter = viewModel::selectInsightsSourceFilter,
        onUpdateExploreQuery = viewModel::updateExploreQuery,
        onSearchExplore = viewModel::searchExplore,
        onPlayRemoteTrack = viewModel::playRemoteTrack,
        fullPlayer =
            FullPlayerActions(
                onClose = { viewModel.setFullPlayerOpen(false) },
                onTogglePlayPause = viewModel.playerController::togglePlayPause,
                onSeekTo = viewModel.playerController::seekTo,
                onSkipPrevious = viewModel.playerController::skipPrevious,
                onSkipNext = viewModel.playerController::skipNext,
                onCycleRepeat = viewModel.playerController::cycleRepeatMode,
                onToggleShuffle = viewModel.playerController::toggleShuffle,
                onSelectQueueIndex = { index ->
                    val queue = viewModel.playerState.value.queue
                    viewModel.playerController.playQueue(queue, startIndex = index)
                },
                onRetryLyrics = viewModel::retryLyrics,
            ),
        vault = buildVaultActions(viewModel),
        queue =
            QueueScreenActions(
                onPauseAll = viewModel::pauseAllJobs,
                onResumeAll = viewModel::resumeAllJobs,
                onRunNext = viewModel::runNextDownload,
                onPauseJob = viewModel::pauseJob,
                onResumeJob = viewModel::resumeJob,
                onStartPeerServer = viewModel::startPeerServer,
                onStopPeerServer = viewModel::stopPeerServer,
                onUpdatePeerConnectInput = viewModel::updatePeerConnectInput,
                onSyncFromPeer = viewModel::syncFromPeer,
            ),
        settings = buildSettingsActions(viewModel),
        theme =
            VaultThemeActions(
                onSetScheme = themeController::setScheme,
                onSetPalette = themeController::setPalette,
                onSetAccent = themeController::setAccent,
                onSetSolidSurfaces = themeController::setSolidSurfaces,
                onSetHighContrast = themeController::setHighContrast,
                onSetReduceMotion = themeController::setReduceMotion,
                onSetCompactDensity = themeController::setCompactDensity,
                onSetArtworkCornerStyle = themeController::setArtworkCornerStyle,
                onResetDefaults = themeController::resetToDefaults,
            ),
    )

private fun buildVaultActions(viewModel: VaultViewModel): VaultScreenActions =
    VaultScreenActions(
        onSearchQueryChange = viewModel::updateVaultSearchQuery,
        onSyncPlaylist = viewModel::syncPlaylistByBrowseId,
        onLoadAccountPlaylists = viewModel::loadAccountPlaylists,
        onSyncAccountPlaylists = viewModel::syncSelectedAccountPlaylists,
        onDismissStatus = viewModel::dismissVaultStatusMessage,
        onOpenPlaylist = viewModel::openPlaylist,
        onClosePlaylist = viewModel::closePlaylist,
        onPlayTracks = viewModel::playVaultTracks,
        onEnqueueDownload = viewModel::enqueueTrackDownload,
        onHealTrack = viewModel::healTrack,
        onHealAllUnavailable = viewModel::healAllUnavailable,
        onBindManualReplacement = viewModel::bindManualReplacement,
        onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
        onQueueMissingForPlaylist = viewModel::queueMissingForPlaylist,
        onTogglePlaylistSyncMode = viewModel::togglePlaylistSyncMode,
    )

private fun buildSettingsActions(viewModel: VaultViewModel): SettingsScreenActions =
    SettingsScreenActions(
        onYouTubeLoginResult = viewModel::handleYouTubeLoginResult,
        onYouTubeLogout = viewModel::logoutYouTube,
        onBeginLastFmAuth = viewModel::beginLastFmAuth,
        onCompleteLastFmAuth = viewModel::completeLastFmAuth,
        onDisconnectLastFm = viewModel::disconnectLastFm,
        onFlushLastFmScrobbles = viewModel::flushLastFmScrobbles,
        onImportLastFmHistory = viewModel::importLastFmHistory,
        onSaveListenBrainzToken = viewModel::saveListenBrainzToken,
        onDisconnectListenBrainz = viewModel::disconnectListenBrainz,
        onExportPlaylist = viewModel::exportPlaylist,
        onImportPlaylist = viewModel::importPlaylist,
        onHealAllUnavailable = viewModel::healAllUnavailable,
        onBuildDiagnosticsPayload = viewModel::buildDiagnosticsClipboardText,
        onExportDiagnosticsJsonl = viewModel::exportDiagnosticsJsonl,
        onClearDiagnostics = viewModel::clearDiagnostics,
        onOpenVaultAdvancedHub = { viewModel.setVaultAdvancedHubOpen(true) },
        onCloseVaultAdvancedHub = { viewModel.setVaultAdvancedHubOpen(false) },
        onUpdateAutomationRules = viewModel::updateAutomationRules,
        onUpdateUserPreferences = viewModel::updateUserPreferences,
        onRunAutomationNow = viewModel::runAutomationNow,
        onGeneratePeriodicReport = viewModel::generatePeriodicReportNow,
        onOpenPeriodicReport = viewModel::openPeriodicReport,
        onDismissReportBanner = viewModel::dismissReportBanner,
        onSyncPlaylist = viewModel::syncPlaylistByBrowseId,
        onLoadAccountPlaylists = viewModel::loadAccountPlaylists,
        onSyncAccountPlaylists = viewModel::syncSelectedAccountPlaylists,
    )

@Suppress("LongMethod")
@Composable
internal fun VaultShellScreen(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    actions: VaultShellActions,
    modifier: Modifier = Modifier,
    themePreferences: VaultThemePreferences = VaultThemePreferences(),
) {
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        val isExpanded = maxWidth >= CompactWidthThreshold
        val hostContent: @Composable (Dp) -> Unit = { bottomPadding ->
            VaultDestinationHost(
                uiState = uiState,
                playerState = playerState,
                themePreferences = themePreferences,
                isExpandedLayout = isExpanded,
                bottomPadding = bottomPadding,
                actions = actions,
            )
        }

        if (isExpanded) {
            ExpandedVaultLayout(
                uiState = uiState,
                playerState = playerState,
                actions = actions,
                onExpandPlayer = { actions.onSetFullPlayerOpen(true) },
                content = hostContent,
            )
        } else {
            CompactVaultLayout(
                uiState = uiState,
                playerState = playerState,
                actions = actions,
                onExpandPlayer = { actions.onSetFullPlayerOpen(true) },
                content = hostContent,
            )
        }

        AnimatedVisibility(
            visible = uiState.isFullPlayerOpen,
            enter = fullPlayerEnterTransition(),
            exit = fullPlayerExitTransition(),
        ) {
            FullPlayerSheet(
                playerState = playerState,
                actions = actions.fullPlayer,
                lyricsState = uiState.lyricsState,
            )
        }
    }
}

@Composable
private fun VaultDestinationHost(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    themePreferences: VaultThemePreferences,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: VaultShellActions,
) {
    when (uiState.selectedDestination) {
        VaultDestination.LIBRARY ->
            VaultScreen(
                uiState = uiState,
                activeVideoId = playerState.currentItem?.videoId,
                isExpandedLayout = isExpandedLayout,
                bottomPadding = bottomPadding,
                actions = actions.vault,
            )
        VaultDestination.EXPLORE ->
            ExploreScreen(
                uiState = uiState,
                bottomPadding = bottomPadding,
                onUpdateQuery = actions.onUpdateExploreQuery,
                onSearch = actions.onSearchExplore,
                onPlayRemoteTrack = actions.onPlayRemoteTrack,
                activePlayingVideoId = playerState.currentItem?.videoId,
                isExpandedLayout = isExpandedLayout,
            )
        VaultDestination.INSIGHTS ->
            InsightsScreen(
                uiState = uiState,
                bottomPadding = bottomPadding,
                onSelectPeriod = actions.onSelectInsightsPeriod,
                onSelectSourceFilter = actions.onSelectInsightsSourceFilter,
                onOpenReport = actions.settings.onOpenPeriodicReport,
                onDismissReportBanner = actions.settings.onDismissReportBanner,
                isExpandedLayout = isExpandedLayout,
            )
        VaultDestination.SETTINGS ->
            SettingsScreen(
                uiState = uiState,
                themePreferences = themePreferences,
                isExpandedLayout = isExpandedLayout,
                bottomPadding = bottomPadding,
                actions = actions.settings,
                themeActions = actions.theme,
                queueActions = actions.queue,
            )
    }
}
