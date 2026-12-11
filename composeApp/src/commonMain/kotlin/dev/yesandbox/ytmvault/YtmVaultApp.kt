package dev.yesandbox.ytmvault

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.VaultTheme
import dev.yesandbox.ytmvault.ui.FullPlayerActions
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultDestination
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.VaultShellActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.VaultViewModel
import dev.yesandbox.ytmvault.ui.player.FullPlayerSheet
import dev.yesandbox.ytmvault.ui.player.MiniPlayerBar
import dev.yesandbox.ytmvault.ui.screens.ExploreScreen
import dev.yesandbox.ytmvault.ui.screens.InsightsScreen
import dev.yesandbox.ytmvault.ui.screens.QueueScreen
import dev.yesandbox.ytmvault.ui.screens.SettingsScreen
import dev.yesandbox.ytmvault.ui.screens.VaultScreen
import org.koin.compose.koinInject

private val COMPACT_WIDTH_THRESHOLD = 720.dp

/**
 * Root Compose Multiplatform application entry point wired to Koin [VaultViewModel].
 */
@Composable
fun YtmVaultApp(
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val actions = remember(viewModel) { buildShellActions(viewModel) }

    VaultTheme {
        VaultShellScreen(
            uiState = uiState,
            playerState = playerState,
            actions = actions,
            modifier = modifier,
        )
    }
}

private fun buildShellActions(viewModel: VaultViewModel): VaultShellActions =
    VaultShellActions(
        onSelectDestination = viewModel::selectDestination,
        onSetFullPlayerOpen = viewModel::setFullPlayerOpen,
        onSelectInsightsPeriod = viewModel::selectInsightsPeriod,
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
            ),
        vault =
            VaultScreenActions(
                onSearchQueryChange = viewModel::updateVaultSearchQuery,
                onSyncPlaylist = viewModel::syncPlaylistByBrowseId,
                onDismissStatus = viewModel::dismissVaultStatusMessage,
                onOpenPlaylist = viewModel::openPlaylist,
                onClosePlaylist = viewModel::closePlaylist,
                onPlayTracks = viewModel::playVaultTracks,
                onEnqueueDownload = viewModel::enqueueTrackDownload,
                onHealTrack = viewModel::healTrack,
                onHealAllUnavailable = viewModel::healAllUnavailable,
                onBindManualReplacement = viewModel::bindManualReplacement,
                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
            ),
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
        onExportPlaylist = viewModel::exportPlaylist,
        onImportPlaylist = viewModel::importPlaylist,
        onHealAllUnavailable = viewModel::healAllUnavailable,
    )

@Composable
internal fun VaultShellScreen(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    actions: VaultShellActions,
    modifier: Modifier = Modifier,
) {
    if (uiState.isFullPlayerOpen) {
        FullPlayerSheet(
            playerState = playerState,
            actions = actions.fullPlayer,
            modifier = modifier,
        )
        return
    }
    VaultResponsiveScaffold(
        uiState = uiState,
        playerState = playerState,
        actions = actions,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultResponsiveScaffold(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    actions: VaultShellActions,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideViewport = maxWidth >= COMPACT_WIDTH_THRESHOLD
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "ytm-vault · ${uiState.selectedDestination.label}",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                )
            },
            bottomBar = {
                if (!isWideViewport) {
                    VaultCompactBottomBar(
                        selectedDestination = uiState.selectedDestination,
                        playerState = playerState,
                        actions = actions,
                    )
                }
            },
        ) { innerPadding ->
            VaultBodyLayout(
                isWideViewport = isWideViewport,
                uiState = uiState,
                playerState = playerState,
                actions = actions,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
        }
    }
}

@Composable
private fun VaultCompactBottomBar(
    selectedDestination: VaultDestination,
    playerState: PlayerUiState,
    actions: VaultShellActions,
) {
    Column {
        MiniPlayerBar(
            playerState = playerState,
            onOpenFullPlayer = { actions.onSetFullPlayerOpen(true) },
            onTogglePlayPause = actions.fullPlayer.onTogglePlayPause,
            onSkipNext = actions.fullPlayer.onSkipNext,
        )
        VaultBottomBar(
            selectedDestination = selectedDestination,
            onSelectDestination = actions.onSelectDestination,
        )
    }
}

@Composable
private fun VaultBodyLayout(
    isWideViewport: Boolean,
    uiState: VaultUiState,
    playerState: PlayerUiState,
    actions: VaultShellActions,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        if (isWideViewport) {
            VaultNavigationRail(
                selectedDestination = uiState.selectedDestination,
                onSelectDestination = actions.onSelectDestination,
            )
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Box(modifier = Modifier.weight(1f)) {
                VaultDestinationContent(uiState = uiState, actions = actions)
            }
            if (isWideViewport) {
                MiniPlayerBar(
                    playerState = playerState,
                    onOpenFullPlayer = { actions.onSetFullPlayerOpen(true) },
                    onTogglePlayPause = actions.fullPlayer.onTogglePlayPause,
                    onSkipNext = actions.fullPlayer.onSkipNext,
                )
            }
        }
    }
}

@Composable
private fun VaultDestinationContent(
    uiState: VaultUiState,
    actions: VaultShellActions,
) {
    when (uiState.selectedDestination) {
        VaultDestination.VAULT -> VaultScreen(uiState = uiState, actions = actions.vault)
        VaultDestination.EXPLORE ->
            ExploreScreen(
                uiState = uiState,
                onQueryChange = actions.onUpdateExploreQuery,
                onSearch = actions.onSearchExplore,
                onPlayRemoteTrack = actions.onPlayRemoteTrack,
            )
        VaultDestination.QUEUE -> QueueScreen(uiState = uiState, actions = actions.queue)
        VaultDestination.INSIGHTS ->
            InsightsScreen(uiState = uiState, onSelectPeriod = actions.onSelectInsightsPeriod)
        VaultDestination.SETTINGS -> SettingsScreen(uiState = uiState, actions = actions.settings)
    }
}

@Composable
private fun VaultBottomBar(
    selectedDestination: VaultDestination,
    onSelectDestination: (VaultDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        VaultDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = selectedDestination == destination,
                onClick = { onSelectDestination(destination) },
                icon = { Text(text = destination.shortBadge, style = MaterialTheme.typography.labelLarge) },
                label = { Text(text = destination.label, style = MaterialTheme.typography.labelMedium) },
            )
        }
    }
}

@Composable
private fun VaultNavigationRail(
    selectedDestination: VaultDestination,
    onSelectDestination: (VaultDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(modifier = modifier) {
        VaultDestination.entries.forEach { destination ->
            NavigationRailItem(
                selected = selectedDestination == destination,
                onClick = { onSelectDestination(destination) },
                icon = { Text(text = destination.shortBadge, style = MaterialTheme.typography.labelLarge) },
                label = { Text(text = destination.label, style = MaterialTheme.typography.labelMedium) },
            )
        }
    }
}
