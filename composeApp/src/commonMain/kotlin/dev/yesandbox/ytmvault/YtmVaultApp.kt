package dev.yesandbox.ytmvault

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yesandbox.ytmvault.auth.YouTubeLoginDialog
import dev.yesandbox.ytmvault.auth.YouTubeLoginResult
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.theme.InMemoryVaultThemeStore
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultTheme
import dev.yesandbox.ytmvault.theme.VaultThemeController
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.theme.VaultThemePreferencesStore
import dev.yesandbox.ytmvault.ui.ExploreScreenActions
import dev.yesandbox.ytmvault.ui.InsightsScreenActions
import dev.yesandbox.ytmvault.ui.PlayerActions
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultDestination
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.VaultShellActions
import dev.yesandbox.ytmvault.ui.VaultThemeActions
import dev.yesandbox.ytmvault.ui.VaultViewModel
import dev.yesandbox.ytmvault.ui.player.FullPlayerSheet
import dev.yesandbox.ytmvault.ui.screens.ExploreScreen
import dev.yesandbox.ytmvault.ui.screens.InsightsScreen
import dev.yesandbox.ytmvault.ui.screens.LocalRemovalConfirmDialog
import dev.yesandbox.ytmvault.ui.screens.ManualReplacementSheet
import dev.yesandbox.ytmvault.ui.screens.PaletteBrowserSheet
import dev.yesandbox.ytmvault.ui.screens.PortabilityModalSheet
import dev.yesandbox.ytmvault.ui.screens.QuickActivitySheet
import dev.yesandbox.ytmvault.ui.screens.SettingsScreen
import dev.yesandbox.ytmvault.ui.screens.VaultAdvancedHubScreen
import dev.yesandbox.ytmvault.ui.screens.VaultScreen
import dev.yesandbox.ytmvault.ui.screens.VaultSyncSheet
import dev.yesandbox.ytmvault.ui.shell.CompactVaultShell
import dev.yesandbox.ytmvault.ui.shell.ExpandedVaultShell
import org.koin.compose.getKoin
import org.koin.compose.koinInject

private val CompactWidthThreshold = 720.dp

/**
 * Root Compose Multiplatform application entry point wired to Koin [VaultViewModel].
 */
@Composable
@Suppress("CyclomaticComplexMethod")
fun YtmVaultApp(
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = koinInject(),
    initialDestination: VaultDestination? = null,
    initialSourceFilter: InsightsSourceFilter? = null,
    onThemePreferencesChange: ((VaultThemePreferences) -> Unit)? = null,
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
    val lyricsState = uiState.lyricsState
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
    val themePrefs by themeController.state.collectAsStateWithLifecycle()
    LaunchedEffect(themePrefs, onThemePreferencesChange) {
        onThemePreferencesChange?.invoke(themePrefs)
    }
    val actions = remember(viewModel, themeController) { buildShellActions(viewModel, themeController) }

    VaultTheme(preferences = themePrefs) {
        val chrome = LocalVaultThemeChromeConfig.current

        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isExpandedLayout = maxWidth >= CompactWidthThreshold

            val destinationContent: @Composable (Dp) -> Unit = { bottomPadding ->
                when (uiState.selectedDestination) {
                    VaultDestination.LIBRARY -> {
                        VaultScreen(
                            uiState = uiState,
                            activeVideoId = playerState.currentItem?.videoId,
                            isExpandedLayout = isExpandedLayout,
                            bottomPadding = bottomPadding,
                            actions = actions.vault,
                        )
                    }

                    VaultDestination.EXPLORE -> {
                        val exploreActions =
                            remember(
                                actions,
                                isExpandedLayout,
                                uiState.userPreferences.autoOpenPlayerOnPlay,
                            ) {
                                actions.explore.copy(
                                    onPlayRemoteTrack = { track ->
                                        actions.explore.onPlayRemoteTrack(track)
                                        if (!isExpandedLayout && uiState.userPreferences.autoOpenPlayerOnPlay) {
                                            actions.player.onOpenFullPlayer()
                                        }
                                    },
                                )
                            }
                        ExploreScreen(
                            query = uiState.exploreQuery,
                            results = uiState.exploreResults,
                            isSearchingExplore = uiState.isSearchingExplore,
                            exploreError = uiState.exploreError,
                            activePlayingVideoId = playerState.currentItem?.videoId,
                            isExpandedLayout = isExpandedLayout,
                            bottomPadding = bottomPadding,
                            actions = exploreActions,
                        )
                    }

                    VaultDestination.INSIGHTS -> {
                        InsightsScreen(
                            snapshot = uiState.insights,
                            pendingReportBanner = uiState.pendingReportBanner,
                            isExpandedLayout = isExpandedLayout,
                            bottomPadding = bottomPadding,
                            actions = actions.insights,
                        )
                    }

                    VaultDestination.SETTINGS -> {
                        if (uiState.isVaultAdvancedHubOpen) {
                            VaultAdvancedHubScreen(
                                uiState = uiState,
                                isExpandedLayout = isExpandedLayout,
                                bottomPadding = bottomPadding,
                                settingsActions = actions.settings,
                                queueActions = actions.queue,
                                onOpenSyncSheet = actions.vault.onOpenSyncSheet,
                                onDismissStatus = actions.vault.onDismissStatus,
                            )
                        } else {
                            SettingsScreen(
                                uiState = uiState,
                                themePrefs = themePrefs,
                                isExpandedLayout = isExpandedLayout,
                                bottomPadding = bottomPadding,
                                actions = actions.settings,
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (isExpandedLayout) {
                    ExpandedVaultShell(
                        uiState = uiState,
                        playerState = playerState,
                        lyricsState = lyricsState,
                        actions = actions,
                        content = destinationContent,
                    )
                } else {
                    CompactVaultShell(
                        uiState = uiState,
                        playerState = playerState,
                        actions = actions,
                        content = destinationContent,
                    )
                }

                AnimatedVisibility(
                    visible = uiState.isFullPlayerOpen,
                    enter = VaultMotion.fullPlayerEnterTransition(chrome.reduceMotion),
                    exit = VaultMotion.fullPlayerExitTransition(chrome.reduceMotion),
                ) {
                    FullPlayerSheet(
                        playerState = playerState,
                        lyricsState = lyricsState,
                        actions = actions.player,
                        defaultToLyrics = uiState.userPreferences.showLyricsByDefault,
                    )
                }
            }

            if (uiState.isSyncSheetOpen) {
                VaultSyncSheet(
                    isExpandedLayout = isExpandedLayout,
                    isYouTubeAuthenticated = uiState.isYouTubeAuthenticated,
                    accountPlaylists = uiState.accountPlaylists,
                    isLoadingAccountPlaylists = uiState.isLoadingAccountPlaylists,
                    accountPlaylistsError = uiState.accountPlaylistsError,
                    isSyncing = uiState.isSyncingPlaylist,
                    onLoadAccountPlaylists = actions.vault.onLoadAccountPlaylists,
                    onSubmitSync = actions.vault.onSubmitSync,
                    onDismiss = actions.vault.onDismissSyncSheet,
                )
            }

            if (uiState.isQuickActivityOpen) {
                val tracksById = remember(uiState.allTracks) { uiState.allTracks.associateBy { it.videoId } }
                QuickActivitySheet(
                    jobs = uiState.downloadJobs,
                    tracksById = tracksById,
                    isProcessingQueue = uiState.isProcessingQueue,
                    isExpandedLayout = isExpandedLayout,
                    isP2pHosting = uiState.isPeerServerRunning,
                    p2pEndpoint = uiState.p2pEndpointLabel,
                    queueActions = actions.queue,
                    onToggleP2p = actions.settings.onToggleP2pHosting,
                    onOpenAdvancedHub = {
                        actions.onDismissQuickActivity()
                        actions.onSelectDestination(VaultDestination.SETTINGS)
                        actions.settings.onOpenVaultAdvancedHub()
                    },
                    onDismiss = actions.onDismissQuickActivity,
                )
            }

            uiState.manualReplaceTarget?.let { target ->
                ManualReplacementSheet(
                    track = target,
                    replacementCandidates = uiState.exploreResults,
                    isExpandedLayout = isExpandedLayout,
                    isHealingTracks = uiState.isHealingTracks,
                    onAutoHeal = actions.vault.onHealTrack,
                    onBindReplacement = actions.vault.onApplyManualReplace,
                    onDismiss = actions.vault.onDismissManualReplace,
                )
            }

            uiState.removeConfirmTarget?.let { target ->
                LocalRemovalConfirmDialog(
                    track = target,
                    playlistTitle = uiState.selectedPlaylist?.title,
                    onConfirmRemove = actions.vault.onConfirmRemoveLocal,
                    onDismiss = actions.vault.onDismissRemoveLocal,
                )
            }

            if (uiState.isPaletteBrowserOpen) {
                PaletteBrowserSheet(
                    currentPalette = themePrefs.palette,
                    currentAccent = themePrefs.accent,
                    isDark = chrome.isDark,
                    isExpandedLayout = isExpandedLayout,
                    highContrastOverride = themePrefs.highContrast,
                    onSelectPalette = actions.settings.theme.onSetPalette,
                    onDismiss = actions.settings.onDismissPaletteBrowser,
                )
            }

            if (uiState.isYouTubeLoginOpen) {
                YouTubeLoginDialog(
                    onResult = { result ->
                        if (result !is YouTubeLoginResult.Cancelled) {
                            actions.settings.onSaveYouTubeLogin(result)
                        }
                        actions.settings.onDismissYouTubeLogin()
                    },
                )
            }

            if (uiState.isPortabilitySheetOpen) {
                PortabilityModalSheet(
                    mode = uiState.portabilitySheetMode,
                    playlists = uiState.playlists,
                    manifestPreviewJson = uiState.portabilityPreviewJson,
                    isExpandedLayout = isExpandedLayout,
                    isPortabilityBusy = uiState.isPortabilityBusy,
                    onExecuteExport = actions.settings.onExecutePortabilityExport,
                    onExecuteImport = actions.settings.onExecutePortabilityImport,
                    onDismiss = actions.settings.onDismissPortabilitySheet,
                )
            }
        }
    }
}

@Suppress("LongMethod")
private fun buildShellActions(
    viewModel: VaultViewModel,
    themeController: VaultThemeController,
): VaultShellActions =
    VaultShellActions(
        onSelectDestination = viewModel::selectDestination,
        onOpenQuickActivity = { viewModel.setQuickActivityOpen(true) },
        onDismissQuickActivity = { viewModel.setQuickActivityOpen(false) },
        vault = buildVaultActions(viewModel),
        explore =
            ExploreScreenActions(
                onUpdateExploreQuery = viewModel::updateExploreQuery,
                onSearchExplore = viewModel::searchExplore,
                onPlayRemoteTrack = viewModel::playRemoteTrack,
            ),
        insights =
            InsightsScreenActions(
                onSelectPeriod = viewModel::selectInsightsPeriod,
                onSelectSourceFilter = viewModel::selectInsightsSourceFilter,
                onOpenPeriodicReport = viewModel::openPeriodicReport,
                onDismissReportBanner = viewModel::dismissReportBanner,
            ),
        settings = buildSettingsActions(viewModel, themeController),
        queue =
            QueueScreenActions(
                onRunNext = viewModel::runNextDownload,
                onPauseAll = viewModel::pauseAllJobs,
                onResumeAll = viewModel::resumeAllJobs,
                onPauseJob = viewModel::pauseJob,
                onResumeJob = viewModel::resumeJob,
                onClearCompleted = viewModel::clearCompletedDownloads,
            ),
        player =
            PlayerActions(
                onTogglePlayPause = viewModel.playerController::togglePlayPause,
                onSkipNext = viewModel.playerController::skipNext,
                onSkipPrevious = viewModel.playerController::skipPrevious,
                onSeekTo = viewModel.playerController::seekTo,
                onToggleShuffle = viewModel.playerController::toggleShuffle,
                onCycleRepeat = viewModel.playerController::cycleRepeatMode,
                onJumpToQueueIndex = { index ->
                    val queue = viewModel.playerState.value.queue
                    viewModel.playerController.playQueue(queue, startIndex = index)
                },
                onRemoveFromQueue = viewModel.playerController::removeFromQueue,
                onRetryLyrics = viewModel::retryLyrics,
                onOpenFullPlayer = { viewModel.setFullPlayerOpen(true) },
                onCloseFullPlayer = { viewModel.setFullPlayerOpen(false) },
                onToggleSidePanel = viewModel::toggleDesktopSidePanel,
            ),
    )

private fun buildVaultActions(viewModel: VaultViewModel): VaultScreenActions =
    VaultScreenActions(
        onSearchQueryChange = viewModel::updateVaultSearchQuery,
        onOpenPlaylist = viewModel::openPlaylist,
        onClosePlaylist = viewModel::closePlaylist,
        onTogglePinPlaylist = viewModel::togglePinPlaylist,
        onTogglePlaylistSyncMode = viewModel::togglePlaylistSyncMode,
        onOpenSyncSheet = { viewModel.setSyncSheetOpen(true) },
        onDismissSyncSheet = { viewModel.setSyncSheetOpen(false) },
        onLoadAccountPlaylists = viewModel::loadAccountPlaylists,
        onSubmitSync = { selections, manualInput ->
            if (selections.isNotEmpty()) {
                viewModel.syncSelectedAccountPlaylists(selections)
            }
            if (manualInput.isNotBlank()) {
                viewModel.syncPlaylistByBrowseId(manualInput)
            }
            viewModel.setSyncSheetOpen(false)
        },
        onSyncPlaylistNow = { playlist ->
            val target = playlist.ytBrowseId ?: playlist.id
            viewModel.syncPlaylistByBrowseId(target)
        },
        onPlayTracks = { tracks, index -> viewModel.playVaultTracks(tracks, index) },
        onShuffleTracks = { tracks ->
            if (tracks.isNotEmpty()) {
                val shuffled = tracks.shuffled()
                viewModel.playVaultTracks(shuffled, 0)
            }
        },
        onEnqueueDownload = viewModel::enqueueTrackDownload,
        onDownloadMissingForPlaylist = viewModel::queueMissingForPlaylist,
        onHealTrack = viewModel::healTrack,
        onHealAllInPlaylist = { viewModel.healAllUnavailable() },
        onOpenManualReplace = { track -> viewModel.setManualReplaceTarget(track) },
        onDismissManualReplace = { viewModel.setManualReplaceTarget(null) },
        onApplyManualReplace = { originalVideoId, replacementInput ->
            viewModel.bindManualReplacement(originalVideoId, replacementInput)
            viewModel.setManualReplaceTarget(null)
        },
        onRequestRemoveLocal = { track ->
            val state = viewModel.uiState.value
            val playlistId = state.selectedPlaylist?.id
            if (state.userPreferences.confirmLocalRemoval) {
                viewModel.setRemoveConfirmTarget(track)
            } else if (playlistId != null) {
                viewModel.removeTrackFromPlaylist(playlistId, track.videoId)
            }
        },
        onDismissRemoveLocal = { viewModel.setRemoveConfirmTarget(null) },
        onConfirmRemoveLocal = { videoId ->
            viewModel.uiState.value.selectedPlaylist?.id?.let { playlistId ->
                viewModel.removeTrackFromPlaylist(playlistId, videoId)
            }
            viewModel.setRemoveConfirmTarget(null)
        },
        onDismissStatus = viewModel::dismissVaultStatusMessage,
        onOpenTombstoneFilter = viewModel::toggleTombstoneFocusFilter,
    )

@Suppress("LongMethod")
private fun buildSettingsActions(
    viewModel: VaultViewModel,
    themeController: VaultThemeController,
): SettingsScreenActions =
    SettingsScreenActions(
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
        onOpenPaletteBrowser = { viewModel.setPaletteBrowserOpen(true) },
        onDismissPaletteBrowser = { viewModel.setPaletteBrowserOpen(false) },
        onSetAutoOpenPlayerOnPlay = { enabled ->
            viewModel.updateUserPreferences(
                viewModel.uiState.value.userPreferences
                    .copy(autoOpenPlayerOnPlay = enabled),
            )
        },
        onSetShowLyricsByDefault = { enabled ->
            viewModel.updateUserPreferences(
                viewModel.uiState.value.userPreferences
                    .copy(showLyricsByDefault = enabled),
            )
        },
        onSetConfirmLocalRemoval = { enabled ->
            viewModel.updateUserPreferences(
                viewModel.uiState.value.userPreferences
                    .copy(confirmLocalRemoval = enabled),
            )
        },
        onSetShowUnavailableTracks = { enabled ->
            viewModel.updateUserPreferences(
                viewModel.uiState.value.userPreferences
                    .copy(showUnavailableTracks = enabled),
            )
        },
        onResetPlaybackDefaults = {
            val current = viewModel.uiState.value.userPreferences
            viewModel.updateUserPreferences(
                dev.yesandbox.ytmvault.preferences.VaultUserPreferences(
                    pinnedPlaylistIds = current.pinnedPlaylistIds,
                ),
            )
        },
        onSetAutoSyncPlaylists = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(autoSync = enabled),
            )
        },
        onSetAutoDownloadAudio = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(autoDownload = enabled),
            )
        },
        onSetAutoEnrichMetadata = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(autoEnrichMetadataAndLyrics = enabled),
            )
        },
        onSetAutoHealTombstones = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(silentAutoHeal = enabled),
            )
        },
        onSetWifiOnly = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(wifiOnly = enabled),
            )
        },
        onSetBatteryFriendly = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(batteryFriendly = enabled),
            )
        },
        onRunAutomationNow = viewModel::runAutomationNow,
        onSetWeeklyReportsEnabled = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(weeklyReportEnabled = enabled),
            )
        },
        onSetMonthlyReportsEnabled = { enabled ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(monthlyReportEnabled = enabled),
            )
        },
        onSetReportSourceFilter = { filter ->
            viewModel.updateAutomationRules(
                viewModel.uiState.value.automationRules
                    .copy(reportSourceFilter = filter),
            )
        },
        onGeneratePeriodicReport = viewModel::generatePeriodicReportNow,
        onOpenPeriodicReport = viewModel::openPeriodicReport,
        onDismissReportBanner = viewModel::dismissReportBanner,
        onOpenYouTubeLogin = { viewModel.setYouTubeLoginOpen(true) },
        onDismissYouTubeLogin = { viewModel.setYouTubeLoginOpen(false) },
        onSaveYouTubeLogin = viewModel::handleYouTubeLoginResult,
        onDisconnectYouTube = viewModel::logoutYouTube,
        onRequestLastFmToken = viewModel::beginLastFmAuth,
        onCompleteLastFmSession = viewModel::completeLastFmAuth,
        onFlushLastFmScrobbles = viewModel::flushLastFmScrobbles,
        onImportLastFmHistory = { username -> viewModel.importLastFmHistory(username = username) },
        onDisconnectLastFm = viewModel::disconnectLastFm,
        onSaveListenBrainzToken = viewModel::saveListenBrainzToken,
        onDisconnectListenBrainz = viewModel::disconnectListenBrainz,
        onOpenVaultAdvancedHub = { viewModel.setVaultAdvancedHubOpen(true) },
        onCloseAdvancedHub = { viewModel.setVaultAdvancedHubOpen(false) },
        onRunBatchAutoHeal = viewModel::healAllUnavailable,
        onToggleP2pHosting = {
            if (viewModel.uiState.value.isPeerServerRunning) {
                viewModel.stopPeerServer()
            } else {
                viewModel.startPeerServer()
            }
        },
        onStartPeerServer = viewModel::startPeerServer,
        onStopPeerServer = viewModel::stopPeerServer,
        onUpdatePeerConnectInput = viewModel::updatePeerConnectInput,
        onSyncFromPeer = viewModel::syncFromPeer,
        onClearCompletedDownloads = viewModel::clearCompletedDownloads,
        onOpenPortabilitySheet = { viewModel.openPortabilitySheet() },
        onOpenPortabilityMode = viewModel::openPortabilitySheet,
        onDismissPortabilitySheet = viewModel::dismissPortabilitySheet,
        onExecutePortabilityExport = { playlistId, format, destinationPath ->
            val targetId =
                playlistId ?: viewModel.uiState.value.playlists
                    .firstOrNull()
                    ?.id
                    .orEmpty()
            viewModel.exportPlaylist(targetId, format, destinationPath)
        },
        onExecutePortabilityImport = viewModel::importPlaylist,
        onBuildDiagnosticsPayload = viewModel::buildDiagnosticsClipboardText,
        onExportDiagnosticsJsonl = viewModel::exportDiagnosticsJsonl,
        onClearDiagnostics = viewModel::clearDiagnostics,
    )
