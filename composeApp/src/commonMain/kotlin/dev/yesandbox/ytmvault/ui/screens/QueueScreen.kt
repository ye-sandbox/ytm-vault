package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.ui.QueueJobFilter
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.queue_empty_body
import ytm_vault.composeapp.generated.resources.queue_empty_title
import ytm_vault.composeapp.generated.resources.queue_filtered_empty_body
import ytm_vault.composeapp.generated.resources.queue_filtered_empty_title
import ytm_vault.composeapp.generated.resources.queue_show_all_jobs

/**
 * Adaptive QueueScreen: pairs DownloadQueueColumn (0.6f) alongside WifiPeerSyncPanel (0.4f)
 * on Expanded widths (>= 720dp), and renders a single-column DownloadQueueColumn on Compact.
 */
@Composable
fun QueueScreen(
    downloadJobs: List<DownloadJob>,
    tracksById: Map<String, Track>,
    isProcessingQueue: Boolean,
    queueActions: QueueScreenActions,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    isPeerServerRunning: Boolean,
    peerHostAddress: String,
    peerPairingPin: String,
    peerPairingUri: String,
    peerConnectInput: String,
    isPeerSyncing: Boolean,
    peerSyncStatus: String?,
    onStartPeerServer: () -> Unit,
    onStopPeerServer: () -> Unit,
    onUpdatePeerConnectInput: (String) -> Unit,
    onSyncFromPeer: () -> Unit,
    modifier: Modifier = Modifier,
    initialFilter: QueueJobFilter = QueueJobFilter.ALL,
) {
    if (isExpandedLayout) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
            DownloadQueueColumn(
                downloadJobs = downloadJobs,
                tracksById = tracksById,
                isProcessingQueue = isProcessingQueue,
                actions = queueActions,
                bottomPadding = bottomPadding,
                horizontalPadding = 0.dp,
                initialFilter = initialFilter,
                modifier =
                    Modifier
                        .weight(0.6f)
                        .fillMaxHeight(),
            )
            Column(
                modifier =
                    Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp, bottom = bottomPadding),
            ) {
                WifiPeerSyncPanel(
                    isPeerServerRunning = isPeerServerRunning,
                    peerHostAddress = peerHostAddress,
                    peerPairingPin = peerPairingPin,
                    peerPairingUri = peerPairingUri,
                    peerConnectInput = peerConnectInput,
                    isPeerSyncing = isPeerSyncing,
                    peerSyncStatus = peerSyncStatus,
                    onStartPeerServer = onStartPeerServer,
                    onStopPeerServer = onStopPeerServer,
                    onUpdatePeerConnectInput = onUpdatePeerConnectInput,
                    onSyncFromPeer = onSyncFromPeer,
                )
            }
        }
    } else {
        DownloadQueueColumn(
            downloadJobs = downloadJobs,
            tracksById = tracksById,
            isProcessingQueue = isProcessingQueue,
            actions = queueActions,
            bottomPadding = bottomPadding,
            horizontalPadding = 16.dp,
            initialFilter = initialFilter,
            modifier = modifier.fillMaxSize(),
        )
    }
}

@Composable
fun DownloadQueueColumn(
    downloadJobs: List<DownloadJob>,
    tracksById: Map<String, Track>,
    isProcessingQueue: Boolean,
    actions: QueueScreenActions,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    initialFilter: QueueJobFilter = QueueJobFilter.ALL,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val spacing = if (chrome.compactDensity) 8.dp else 12.dp
    var selectedFilter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }

    val filteredJobs =
        remember(downloadJobs, selectedFilter) {
            when (selectedFilter) {
                QueueJobFilter.ALL -> downloadJobs
                QueueJobFilter.PENDING -> downloadJobs.filter { it.status == DownloadStatus.PENDING }
                QueueJobFilter.RUNNING -> downloadJobs.filter { it.status == DownloadStatus.RUNNING }
                QueueJobFilter.PAUSED -> downloadJobs.filter { it.status == DownloadStatus.PAUSED }
                QueueJobFilter.FAILED -> downloadJobs.filter { it.status == DownloadStatus.FAILED }
                QueueJobFilter.DONE -> downloadJobs.filter { it.status == DownloadStatus.DONE }
            }
        }

    val pendingCount =
        downloadJobs.count {
            it.status == DownloadStatus.PENDING || it.status == DownloadStatus.RUNNING
        }
    val failedCount = downloadJobs.count { it.status == DownloadStatus.FAILED }
    val pausedCount = downloadJobs.count { it.status == DownloadStatus.PAUSED }

    LazyColumn(
        contentPadding =
            PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 12.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("download_queue_column"),
    ) {
        item(key = "queue_notification_gate") {
            NotificationPermissionCard(
                hasDownloadJobs = downloadJobs.isNotEmpty(),
            )
        }

        item(key = "queue_control_header") {
            QueueControlHeaderCard(
                pendingCount = pendingCount,
                failedCount = failedCount,
                pausedCount = pausedCount,
                isProcessingQueue = isProcessingQueue,
                actions = actions,
            )
        }

        item(key = "queue_filter_chips") {
            QueueFilterChipRow(
                selectedFilter = selectedFilter,
                jobs = downloadJobs,
                onSelectFilter = { selectedFilter = it },
            )
        }

        when {
            downloadJobs.isEmpty() -> {
                item(key = "queue_empty_state") {
                    VaultEmptyStateCard(
                        glyph = VaultIconGlyph.QUEUE,
                        title = stringResource(Res.string.queue_empty_title),
                        body = stringResource(Res.string.queue_empty_body),
                        modifier = Modifier.testTag("queue_empty_state_card"),
                    )
                }
            }

            filteredJobs.isEmpty() -> {
                item(key = "queue_filtered_empty_state") {
                    val activeFilterName = queueFilterLabel(selectedFilter)
                    VaultEmptyStateCard(
                        glyph = VaultIconGlyph.QUEUE,
                        title = stringResource(Res.string.queue_filtered_empty_title, activeFilterName),
                        body = stringResource(Res.string.queue_filtered_empty_body, activeFilterName),
                        actionLabel = stringResource(Res.string.queue_show_all_jobs),
                        onAction = { selectedFilter = QueueJobFilter.ALL },
                        isSecondaryAction = true,
                        modifier = Modifier.testTag("queue_filtered_empty_card"),
                    )
                }
            }

            else -> {
                itemsIndexed(
                    items = filteredJobs,
                    key = { _, job -> job.id },
                ) { index, job ->
                    DownloadJobRow(
                        priorityIndex = index + 1,
                        job = job,
                        resolvedTrack = tracksById[job.videoId],
                        onPauseJob = actions.onPauseJob,
                        onResumeJob = actions.onResumeJob,
                    )
                }
            }
        }
    }
}
