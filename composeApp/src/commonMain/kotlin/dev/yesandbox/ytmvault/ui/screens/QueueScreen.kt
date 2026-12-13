package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.queue_action_show_all_jobs
import ytm_vault.composeapp.generated.resources.queue_empty_body
import ytm_vault.composeapp.generated.resources.queue_empty_title
import ytm_vault.composeapp.generated.resources.queue_filtered_empty_body
import ytm_vault.composeapp.generated.resources.queue_filtered_empty_title
import ytm_vault.composeapp.generated.resources.queue_tab_downloads
import ytm_vault.composeapp.generated.resources.queue_tab_wifi_sync

private val QueueExpandedThreshold = 720.dp

private enum class QueueCompactSection { DOWNLOADS, WIFI_SYNC }

@Composable
fun QueueScreen(
    uiState: VaultUiState,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: QueueScreenActions,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(QueueJobFilter.ALL) }
    var compactSection by rememberSaveable { mutableStateOf(QueueCompactSection.DOWNLOADS) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useTwoColumn = isExpandedLayout || maxWidth >= QueueExpandedThreshold
        if (useTwoColumn) {
            Row(
                modifier = Modifier.fillMaxSize().testTag("queue_expanded_layout"),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DownloadQueueColumn(
                    uiState = uiState,
                    selectedFilter = selectedFilter,
                    onSelectFilter = { selectedFilter = it },
                    bottomPadding = bottomPadding,
                    actions = actions,
                    modifier = Modifier.weight(0.6f).fillMaxHeight(),
                )
                Column(
                    modifier =
                        Modifier
                            .weight(0.4f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp, end = 16.dp, bottom = bottomPadding),
                ) {
                    WifiPeerSyncPanel(uiState = uiState, actions = actions)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().testTag("queue_compact_layout")) {
                QueueCompactSectionSwitch(
                    selectedSection = compactSection,
                    activeCount = uiState.health.pendingJobs,
                    isHosting = uiState.isPeerServerRunning || uiState.isPeerSyncing,
                    onSelectSection = { compactSection = it },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                )
                if (compactSection == QueueCompactSection.DOWNLOADS) {
                    DownloadQueueColumn(
                        uiState = uiState,
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it },
                        bottomPadding = bottomPadding,
                        actions = actions,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else {
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
                    ) {
                        WifiPeerSyncPanel(uiState = uiState, actions = actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueCompactSectionSwitch(
    selectedSection: QueueCompactSection,
    activeCount: Int,
    isHosting: Boolean,
    onSelectSection: (QueueCompactSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("queue_compact_switch"),
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val dlBase = stringResource(Res.string.queue_tab_downloads)
            val syncBase = stringResource(Res.string.queue_tab_wifi_sync)
            val segments =
                listOf(
                    Triple(
                        QueueCompactSection.DOWNLOADS,
                        if (activeCount > 0) "$dlBase ($activeCount)" else dlBase,
                        "queue_segment_downloads",
                    ),
                    Triple(
                        QueueCompactSection.WIFI_SYNC,
                        if (isHosting) "$syncBase ●" else syncBase,
                        "queue_segment_wifi_sync",
                    ),
                )
            segments.forEach { (section, label, tag) ->
                val selected = selectedSection == section
                Surface(
                    onClick = { onSelectSection(section) },
                    shape = RoundedCornerShape(VaultRadii.Small),
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag(tag),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color =
                                if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DownloadQueueColumn(
    uiState: VaultUiState,
    selectedFilter: QueueJobFilter,
    onSelectFilter: (QueueJobFilter) -> Unit,
    bottomPadding: Dp,
    actions: QueueScreenActions,
    modifier: Modifier = Modifier,
) {
    val tracksById = remember(uiState.allTracks) { uiState.allTracks.associateBy { it.videoId } }
    val filterCounts =
        remember(uiState.downloadJobs) {
            QueueJobFilter.entries.associateWith { f -> uiState.downloadJobs.count { it.matchesFilter(f) } }
        }
    val filteredJobs =
        remember(uiState.downloadJobs, selectedFilter) {
            uiState.downloadJobs.filter { it.matchesFilter(selectedFilter) }
        }

    LazyColumn(
        modifier = modifier.testTag("lazy_queue_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "notification_permission_card", contentType = "notification_permission") {
            NotificationPermissionCard(hasDownloadJobs = uiState.downloadJobs.isNotEmpty())
        }
        item(key = "queue_control_header", contentType = "queue_header") {
            QueueControlHeaderCard(
                health = uiState.health,
                isProcessingQueue = uiState.isProcessingQueue,
                onRunNext = actions.onRunNext,
                onPauseAll = actions.onPauseAll,
                onResumeAll = actions.onResumeAll,
            )
        }
        item(key = "queue_filter_chips", contentType = "queue_filters") {
            QueueFilterChipRow(
                selectedFilter = selectedFilter,
                counts = filterCounts,
                onSelectFilter = onSelectFilter,
            )
        }
        when {
            uiState.downloadJobs.isEmpty() ->
                item(key = "queue_empty_card", contentType = "empty_state") {
                    VaultEmptyStateCard(
                        icon = VaultIconGlyph.QUEUE,
                        title = stringResource(Res.string.queue_empty_title),
                        body = stringResource(Res.string.queue_empty_body),
                        modifier = Modifier.testTag("queue_empty_state"),
                    )
                }
            filteredJobs.isEmpty() ->
                item(key = "queue_filtered_empty", contentType = "filtered_empty_state") {
                    VaultEmptyStateCard(
                        icon = VaultIconGlyph.QUEUE,
                        title =
                            stringResource(
                                Res.string.queue_filtered_empty_title,
                                queueFilterLabel(selectedFilter),
                            ),
                        body = stringResource(Res.string.queue_filtered_empty_body),
                        secondaryActionLabel = stringResource(Res.string.queue_action_show_all_jobs),
                        onSecondaryAction = { onSelectFilter(QueueJobFilter.ALL) },
                        modifier = Modifier.testTag("queue_filtered_empty_state"),
                    )
                }
            else ->
                itemsIndexed(
                    items = filteredJobs,
                    key = { _, job -> job.id },
                    contentType = { _, _ -> "download_job" },
                ) { index, job ->
                    DownloadJobRow(
                        job = job,
                        track = tracksById[job.videoId],
                        priority = index + 1,
                        onPauseJob = { actions.onPauseJob(job.id) },
                        onResumeJob = { actions.onResumeJob(job.id) },
                    )
                }
        }
    }
}
