@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSectionChip
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.artistsLabel
import dev.yesandbox.ytmvault.ui.components.coverPath
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.queue_action_pause_all
import ytm_vault.composeapp.generated.resources.queue_action_pause_job
import ytm_vault.composeapp.generated.resources.queue_action_resume_all
import ytm_vault.composeapp.generated.resources.queue_action_resume_job
import ytm_vault.composeapp.generated.resources.queue_action_run_next
import ytm_vault.composeapp.generated.resources.queue_action_running
import ytm_vault.composeapp.generated.resources.queue_filter_active
import ytm_vault.composeapp.generated.resources.queue_filter_all
import ytm_vault.composeapp.generated.resources.queue_filter_done
import ytm_vault.composeapp.generated.resources.queue_filter_failed
import ytm_vault.composeapp.generated.resources.queue_filter_paused
import ytm_vault.composeapp.generated.resources.queue_job_meta
import ytm_vault.composeapp.generated.resources.queue_pacing_note
import ytm_vault.composeapp.generated.resources.queue_pill_failed
import ytm_vault.composeapp.generated.resources.queue_pill_paused
import ytm_vault.composeapp.generated.resources.queue_pill_pending
import ytm_vault.composeapp.generated.resources.queue_status_done
import ytm_vault.composeapp.generated.resources.queue_status_failed
import ytm_vault.composeapp.generated.resources.queue_status_paused
import ytm_vault.composeapp.generated.resources.queue_status_pending
import ytm_vault.composeapp.generated.resources.queue_status_running
import ytm_vault.composeapp.generated.resources.queue_title

internal enum class QueueJobFilter(
    val tagKey: String,
) {
    ALL("all"),
    ACTIVE("active"),
    PAUSED("paused"),
    FAILED("failed"),
    DONE("done"),
}

internal fun DownloadJob.matchesFilter(filter: QueueJobFilter): Boolean =
    when (filter) {
        QueueJobFilter.ALL -> true
        QueueJobFilter.ACTIVE -> status == DownloadStatus.RUNNING || status == DownloadStatus.PENDING
        QueueJobFilter.PAUSED -> status == DownloadStatus.PAUSED
        QueueJobFilter.FAILED -> status == DownloadStatus.FAILED
        QueueJobFilter.DONE -> status == DownloadStatus.DONE
    }

@Suppress("LongMethod")
@Composable
internal fun QueueControlHeaderCard(
    health: VaultHealthSummary,
    isProcessingQueue: Boolean,
    onRunNext: () -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val runNextEnabled = !isProcessingQueue && health.pendingJobs > 0

    VaultCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = 16.dp,
        modifier = modifier.fillMaxWidth().testTag("queue_control_header"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(Res.string.queue_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.queue_pacing_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QueueSummaryPill(
                label = stringResource(Res.string.queue_pill_pending),
                count = health.pendingJobs,
                valueColor = semantics.queued,
                modifier =
                    Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("queue_pill_pending"),
            )
            QueueSummaryPill(
                label = stringResource(Res.string.queue_pill_paused),
                count = health.pausedJobs,
                valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).testTag("queue_pill_paused"),
            )
            QueueSummaryPill(
                label = stringResource(Res.string.queue_pill_failed),
                count = health.failedJobs,
                valueColor =
                    if (health.failedJobs > 0) {
                        semantics.tombstoned
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.weight(1f).testTag("queue_pill_failed"),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        VaultPrimaryButton(
            onClick = onRunNext,
            enabled = runNextEnabled,
            modifier = Modifier.fillMaxWidth().testTag("queue_run_next_button"),
        ) {
            if (isProcessingQueue) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.queue_action_running))
            } else {
                VaultIcon(glyph = VaultIconGlyph.PLAY, size = 15.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.queue_action_run_next))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TonalQueueActionButton(
                label = stringResource(Res.string.queue_action_pause_all),
                glyph = VaultIconGlyph.PAUSE,
                onClick = onPauseAll,
                modifier = Modifier.weight(1f).testTag("queue_pause_all_button"),
            )
            TonalQueueActionButton(
                label = stringResource(Res.string.queue_action_resume_all),
                glyph = VaultIconGlyph.PLAY,
                onClick = onResumeAll,
                modifier = Modifier.weight(1f).testTag("queue_resume_all_button"),
            )
        }
    }
}

@Composable
private fun QueueSummaryPill(
    label: String,
    count: Int,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(VaultRadii.Small),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = count.toString(), style = vaultMetricNumberStyle(), color = valueColor, maxLines = 1)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TonalQueueActionButton(
    label: String,
    glyph: VaultIconGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(VaultRadii.Medium),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        colors =
            ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
    ) {
        VaultIcon(glyph = glyph, size = 14.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun QueueFilterChipRow(
    selectedFilter: QueueJobFilter,
    counts: Map<QueueJobFilter, Int>,
    onSelectFilter: (QueueJobFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().testTag("queue_filter_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = QueueJobFilter.entries, key = { it.tagKey }) { filter ->
            val label = queueFilterLabel(filter)
            val count = counts[filter] ?: 0
            val selected = selectedFilter == filter
            VaultSectionChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("queue_filter_${filter.tagKey}"),
            ) {
                Text(
                    text = "$label $count",
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun queueFilterLabel(filter: QueueJobFilter): String =
    when (filter) {
        QueueJobFilter.ALL -> stringResource(Res.string.queue_filter_all)
        QueueJobFilter.ACTIVE -> stringResource(Res.string.queue_filter_active)
        QueueJobFilter.PAUSED -> stringResource(Res.string.queue_filter_paused)
        QueueJobFilter.FAILED -> stringResource(Res.string.queue_filter_failed)
        QueueJobFilter.DONE -> stringResource(Res.string.queue_filter_done)
    }

@Suppress("LongMethod")
@Composable
internal fun DownloadJobRow(
    job: DownloadJob,
    track: Track?,
    priority: Int,
    onPauseJob: () -> Unit,
    onResumeJob: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val resolvedTitle = track?.title?.takeIf { it.isNotBlank() } ?: job.videoId
    val resolvedArtist = track?.artistsLabel ?: job.videoId
    val (statusLabel, badgeTone) =
        when (job.status) {
            DownloadStatus.DONE -> stringResource(Res.string.queue_status_done) to VaultBadgeTone.VAULTED
            DownloadStatus.FAILED -> stringResource(Res.string.queue_status_failed) to VaultBadgeTone.TOMBSTONED
            DownloadStatus.RUNNING -> stringResource(Res.string.queue_status_running) to VaultBadgeTone.QUEUED
            DownloadStatus.PENDING -> stringResource(Res.string.queue_status_pending) to VaultBadgeTone.QUEUED
            DownloadStatus.PAUSED -> stringResource(Res.string.queue_status_paused) to VaultBadgeTone.NEUTRAL
        }

    VaultCard(
        contentPadding = 12.dp,
        shape = RoundedCornerShape(VaultRadii.Medium),
        modifier = modifier.fillMaxWidth().testTag("download_job_${job.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TrackArtworkThumb(coverPath = track?.coverPath, fallbackTitle = resolvedTitle, size = 48.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = resolvedArtist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VaultStatusBadge(label = statusLabel, tone = badgeTone)
                    Text(
                        text = stringResource(Res.string.queue_job_meta, job.attempts, priority),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when (job.status) {
                DownloadStatus.RUNNING -> {
                    Box(
                        modifier = Modifier.size(48.dp).testTag("job_running_indicator_${job.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = semantics.queued,
                        )
                    }
                }
                DownloadStatus.PENDING, DownloadStatus.FAILED -> {
                    IconButton(
                        onClick = onPauseJob,
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("pause_job_${job.id}"),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.PAUSE,
                            size = 18.dp,
                            contentDescription = stringResource(Res.string.queue_action_pause_job, resolvedTitle),
                        )
                    }
                }
                DownloadStatus.PAUSED -> {
                    IconButton(
                        onClick = onResumeJob,
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("resume_job_${job.id}"),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.PLAY,
                            size = 18.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            contentDescription = stringResource(Res.string.queue_action_resume_job, resolvedTitle),
                        )
                    }
                }
                DownloadStatus.DONE -> Unit
            }
        }
        job.lastError?.takeIf { it.isNotBlank() }?.let { errorText ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("job_error_${job.id}"),
            )
        }
        if (job.status == DownloadStatus.RUNNING) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(VaultRadii.Hairline)),
                color = semantics.queued,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
    }
}
