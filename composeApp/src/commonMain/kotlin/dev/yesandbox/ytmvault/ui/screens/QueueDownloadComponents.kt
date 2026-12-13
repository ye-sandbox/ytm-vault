package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.QueueJobFilter
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.primaryArtist
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.queue_control_summary
import ytm_vault.composeapp.generated.resources.queue_control_title
import ytm_vault.composeapp.generated.resources.queue_filter_all
import ytm_vault.composeapp.generated.resources.queue_filter_done
import ytm_vault.composeapp.generated.resources.queue_filter_failed
import ytm_vault.composeapp.generated.resources.queue_filter_paused
import ytm_vault.composeapp.generated.resources.queue_filter_pending
import ytm_vault.composeapp.generated.resources.queue_filter_running
import ytm_vault.composeapp.generated.resources.queue_job_attempts
import ytm_vault.composeapp.generated.resources.queue_job_pause
import ytm_vault.composeapp.generated.resources.queue_job_resume
import ytm_vault.composeapp.generated.resources.queue_pause_all
import ytm_vault.composeapp.generated.resources.queue_resume_all
import ytm_vault.composeapp.generated.resources.queue_run_next

@Composable
fun QueueControlHeaderCard(
    pendingCount: Int,
    failedCount: Int,
    pausedCount: Int,
    isProcessingQueue: Boolean,
    actions: QueueScreenActions,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("queue_control_header_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.queue_control_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.queue_control_summary, pendingCount, failedCount, pausedCount),
                    style = vaultMetricNumberStyle(sizeSp = 12f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (pendingCount > 0) {
                VaultStatusBadge(label = "$pendingCount ACTIVE", tone = VaultBadgeTone.QUEUED)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            VaultPrimaryButton(
                text = stringResource(Res.string.queue_run_next),
                leadingGlyph = VaultIconGlyph.PLAY,
                isLoading = isProcessingQueue,
                enabled = (pendingCount > 0 || failedCount > 0) && !isProcessingQueue,
                onClick = actions.onRunNext,
                modifier = Modifier.weight(1.2f).testTag("queue_run_next_button"),
            )
            VaultSecondaryButton(
                text = stringResource(Res.string.queue_pause_all),
                enabled = pendingCount > 0 && !isProcessingQueue,
                onClick = actions.onPauseAll,
                modifier = Modifier.weight(1f).testTag("queue_pause_all_button"),
            )
            VaultSecondaryButton(
                text = stringResource(Res.string.queue_resume_all),
                enabled = (pausedCount > 0 || failedCount > 0) && !isProcessingQueue,
                onClick = actions.onResumeAll,
                modifier = Modifier.weight(1f).testTag("queue_resume_all_button"),
            )
        }
    }
}

@Composable
fun QueueFilterChipRow(
    selectedFilter: QueueJobFilter,
    jobs: List<DownloadJob>,
    onSelectFilter: (QueueJobFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("queue_filter_chip_row"),
    ) {
        QueueJobFilter.entries.forEach { filter ->
            val count = countJobsForFilter(jobs, filter)
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onSelectFilter(filter) },
                shape = RoundedCornerShape(VaultRadii.Small),
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(queueFilterLabel(filter), style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = count.toString(),
                            style = vaultMetricNumberStyle(sizeSp = 11f, weight = FontWeight.SemiBold),
                        )
                    }
                },
                modifier =
                    Modifier.defaultMinSize(minHeight = 48.dp).testTag("queue_filter_${filter.name.lowercase()}"),
            )
        }
    }
}

@Composable
fun DownloadJobRow(
    priorityIndex: Int,
    job: DownloadJob,
    resolvedTrack: Track?,
    onPauseJob: (String) -> Unit,
    onResumeJob: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val title = resolvedTrack?.title ?: job.videoId
    val artist = resolvedTrack?.primaryArtist.orEmpty()
    val canPause = job.status == DownloadStatus.PENDING || job.status == DownloadStatus.RUNNING
    val canResume = job.status == DownloadStatus.PAUSED || job.status == DownloadStatus.FAILED

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(
                    chrome.borderWidth,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(VaultRadii.Medium),
                ).padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("download_job_row_${job.id}"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 34.dp, minHeight = 32.dp)
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 6.dp),
            ) {
                Text(
                    text = "#$priorityIndex",
                    style = vaultMetricNumberStyle(sizeSp = 12f, weight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            VaultStatusBadge(
                label = job.status.name,
                tone =
                    when (job.status) {
                        DownloadStatus.DONE -> VaultBadgeTone.VAULTED
                        DownloadStatus.FAILED -> VaultBadgeTone.TOMBSTONED
                        DownloadStatus.RUNNING, DownloadStatus.PENDING -> VaultBadgeTone.QUEUED
                        DownloadStatus.PAUSED -> VaultBadgeTone.NEUTRAL
                    },
            )
        }

        if (job.status == DownloadStatus.RUNNING) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(VaultRadii.Hairline)),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.queue_job_attempts, job.attempts),
                    style = vaultMetricNumberStyle(sizeSp = 11f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val lastError = job.lastError
                if (job.status == DownloadStatus.FAILED && !lastError.isNullOrBlank()) {
                    Text(
                        text = lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.tombstoned,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (canPause) {
                Spacer(Modifier.width(8.dp))
                VaultSecondaryButton(
                    text = stringResource(Res.string.queue_job_pause),
                    leadingGlyph = VaultIconGlyph.PAUSE,
                    onClick = { onPauseJob(job.id) },
                    modifier = Modifier.testTag("queue_job_pause_${job.id}"),
                )
            } else if (canResume) {
                Spacer(Modifier.width(8.dp))
                VaultSecondaryButton(
                    text = stringResource(Res.string.queue_job_resume),
                    leadingGlyph = VaultIconGlyph.PLAY,
                    onClick = { onResumeJob(job.id) },
                    modifier = Modifier.testTag("queue_job_resume_${job.id}"),
                )
            }
        }
    }
}

fun countJobsForFilter(
    jobs: List<DownloadJob>,
    filter: QueueJobFilter,
): Int =
    when (filter) {
        QueueJobFilter.ALL -> jobs.size
        QueueJobFilter.PENDING -> jobs.count { it.status == DownloadStatus.PENDING }
        QueueJobFilter.RUNNING -> jobs.count { it.status == DownloadStatus.RUNNING }
        QueueJobFilter.PAUSED -> jobs.count { it.status == DownloadStatus.PAUSED }
        QueueJobFilter.FAILED -> jobs.count { it.status == DownloadStatus.FAILED }
        QueueJobFilter.DONE -> jobs.count { it.status == DownloadStatus.DONE }
    }

@Composable
fun queueFilterLabel(filter: QueueJobFilter): String =
    when (filter) {
        QueueJobFilter.ALL -> stringResource(Res.string.queue_filter_all)
        QueueJobFilter.PENDING -> stringResource(Res.string.queue_filter_pending)
        QueueJobFilter.RUNNING -> stringResource(Res.string.queue_filter_running)
        QueueJobFilter.PAUSED -> stringResource(Res.string.queue_filter_paused)
        QueueJobFilter.FAILED -> stringResource(Res.string.queue_filter_failed)
        QueueJobFilter.DONE -> stringResource(Res.string.queue_filter_done)
    }
