package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.advanced_p2p_title
import ytm_vault.composeapp.generated.resources.p2p_badge_hosting
import ytm_vault.composeapp.generated.resources.p2p_start_host
import ytm_vault.composeapp.generated.resources.p2p_stop_host
import ytm_vault.composeapp.generated.resources.queue_clear_completed
import ytm_vault.composeapp.generated.resources.queue_empty_body
import ytm_vault.composeapp.generated.resources.queue_empty_title
import ytm_vault.composeapp.generated.resources.quick_activity_open_hub
import ytm_vault.composeapp.generated.resources.quick_activity_title
import ytm_vault.composeapp.generated.resources.sync_cancel

/**
 * Adaptive Quick Activity overlay (ModalBottomSheet on compact / AlertDialog on expanded)
 * surfacing everyday Download Queue controls and Wi-Fi P2P LAN Sync without forcing Settings navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActivitySheet(
    jobs: List<DownloadJob>,
    tracksById: Map<String, Track>,
    isProcessingQueue: Boolean,
    isExpandedLayout: Boolean,
    isP2pHosting: Boolean,
    p2pEndpoint: String,
    queueActions: QueueScreenActions,
    onToggleP2p: () -> Unit,
    onOpenAdvancedHub: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Text(
                    text = stringResource(Res.string.quick_activity_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                QuickActivityBody(
                    jobs = jobs,
                    tracksById = tracksById,
                    isProcessingQueue = isProcessingQueue,
                    isP2pHosting = isP2pHosting,
                    p2pEndpoint = p2pEndpoint,
                    queueActions = queueActions,
                    onToggleP2p = onToggleP2p,
                    onOpenAdvancedHub = onOpenAdvancedHub,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(Res.string.sync_cancel))
                }
            },
        )
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.quick_activity_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                QuickActivityBody(
                    jobs = jobs,
                    tracksById = tracksById,
                    isProcessingQueue = isProcessingQueue,
                    isP2pHosting = isP2pHosting,
                    p2pEndpoint = p2pEndpoint,
                    queueActions = queueActions,
                    onToggleP2p = onToggleP2p,
                    onOpenAdvancedHub = onOpenAdvancedHub,
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun QuickActivityBody(
    jobs: List<DownloadJob>,
    tracksById: Map<String, Track>,
    isProcessingQueue: Boolean,
    isP2pHosting: Boolean,
    p2pEndpoint: String,
    queueActions: QueueScreenActions,
    onToggleP2p: () -> Unit,
    onOpenAdvancedHub: () -> Unit,
) {
    val pendingCount = jobs.count { it.status == DownloadStatus.PENDING || it.status == DownloadStatus.RUNNING }
    val failedCount = jobs.count { it.status == DownloadStatus.FAILED }
    val pausedCount = jobs.count { it.status == DownloadStatus.PAUSED }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("quick_activity_body"),
    ) {
        // Wi-Fi P2P quick strip
        VaultCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.advanced_p2p_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (isP2pHosting) {
                            VaultStatusBadge(
                                label = stringResource(Res.string.p2p_badge_hosting),
                                tone = VaultBadgeTone.VAULTED,
                            )
                        }
                    }
                    Text(
                        text = p2pEndpoint,
                        style = vaultMetricNumberStyle(sizeSp = 11f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                VaultSecondaryButton(
                    text =
                        if (isP2pHosting) {
                            stringResource(Res.string.p2p_stop_host)
                        } else {
                            stringResource(
                                Res.string.p2p_start_host,
                            )
                        },
                    leadingGlyph = VaultIconGlyph.WIFI_P2P,
                    onClick = onToggleP2p,
                    modifier = Modifier.testTag("quick_p2p_toggle"),
                )
            }
        }

        QueueControlHeaderCard(
            pendingCount = pendingCount,
            failedCount = failedCount,
            pausedCount = pausedCount,
            isProcessingQueue = isProcessingQueue,
            actions = queueActions,
        )

        if (jobs.isEmpty()) {
            VaultEmptyStateCard(
                glyph = VaultIconGlyph.QUEUE,
                title = stringResource(Res.string.queue_empty_title),
                body = stringResource(Res.string.queue_empty_body),
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
            ) {
                itemsIndexed(jobs.take(8), key = { _, job -> job.id }) { index, job ->
                    DownloadJobRow(
                        priorityIndex = index + 1,
                        job = job,
                        resolvedTrack = tracksById[job.videoId],
                        onPauseJob = queueActions.onPauseJob,
                        onResumeJob = queueActions.onResumeJob,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (jobs.any { it.status == DownloadStatus.DONE }) {
                TextButton(
                    onClick = queueActions.onClearCompleted,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(Res.string.queue_clear_completed))
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            TextButton(
                onClick = onOpenAdvancedHub,
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("quick_activity_open_hub"),
            ) {
                Text(stringResource(Res.string.quick_activity_open_hub))
            }
        }
    }
}
