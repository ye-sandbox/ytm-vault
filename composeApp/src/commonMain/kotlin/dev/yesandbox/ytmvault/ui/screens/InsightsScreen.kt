package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.InsightsPeriod
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSectionChip
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_badge_local
import ytm_vault.composeapp.generated.resources.insights_empty_body
import ytm_vault.composeapp.generated.resources.insights_empty_title
import ytm_vault.composeapp.generated.resources.insights_kpi_artists
import ytm_vault.composeapp.generated.resources.insights_kpi_listening_time
import ytm_vault.composeapp.generated.resources.insights_kpi_plays
import ytm_vault.composeapp.generated.resources.insights_kpi_tracks
import ytm_vault.composeapp.generated.resources.insights_summary_title

private val InsightsExpandedThreshold = 720.dp

@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun InsightsScreen(
    uiState: VaultUiState,
    bottomPadding: Dp,
    onSelectPeriod: (InsightsPeriod) -> Unit,
    modifier: Modifier = Modifier,
    onSelectSourceFilter: (InsightsSourceFilter) -> Unit = {},
    onOpenReport: (PeriodicReport) -> Unit = {},
    onDismissReportBanner: () -> Unit = {},
    isExpandedLayout: Boolean = false,
) {
    val summary = uiState.listeningSummary
    var selectedTab by rememberSaveable { mutableStateOf(InsightsRankingTab.ARTISTS) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = isExpandedLayout || maxWidth >= InsightsExpandedThreshold
        val inset = Modifier.padding(horizontal = 16.dp)

        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .testTag(if (isExpanded) "insights_expanded_list" else "insights_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "insights_period_bar", contentType = "period_selector") {
                InsightsPeriodSelector(
                    selected = uiState.insightsPeriod,
                    isExpanded = isExpanded,
                    onSelect = onSelectPeriod,
                    modifier = if (isExpanded) inset else Modifier,
                )
            }
            item(key = "insights_source_filter_bar", contentType = "source_filter") {
                InsightsSourceFilterBar(
                    selected = uiState.insightsSourceFilter,
                    onSelect = onSelectSourceFilter,
                    modifier = inset,
                )
            }

            uiState.pendingReportBanner?.let { banner ->
                item(key = "insights_report_banner", contentType = "report_banner") {
                    PeriodicReportBannerCard(
                        report = banner,
                        onOpen = { onOpenReport(banner) },
                        onDismiss = onDismissReportBanner,
                        modifier = inset,
                    )
                }
            }

            if (summary.totalPlays == 0L) {
                item(key = "insights_zero_kpi_band", contentType = "summary_metrics") {
                    InsightsSummaryKpiCard(summary = summary, modifier = inset)
                }
                item(key = "insights_empty_state", contentType = "empty_state") {
                    VaultEmptyStateCard(
                        icon = VaultIconGlyph.INSIGHTS,
                        title = stringResource(Res.string.insights_empty_title),
                        body = stringResource(Res.string.insights_empty_body),
                        modifier = inset.testTag("insights_empty_state"),
                    )
                }
            } else if (isExpanded) {
                item(key = "insights_expanded_hero_row", contentType = "comparative_hero") {
                    Row(
                        modifier = inset.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        ComparativeHeroCard(
                            summary = summary,
                            deltaMetrics = uiState.insightsDeltaMetrics,
                            dailySeries = uiState.insightsDailySeries,
                            modifier = Modifier.weight(0.55f),
                        )
                        QuickFactsCard(
                            summary = summary,
                            deltaMetrics = uiState.insightsDeltaMetrics,
                            modifier = Modifier.weight(0.45f),
                        )
                    }
                }
                item(key = "insights_expanded_top_row", contentType = "expanded_hero") {
                    Row(
                        modifier = inset.fillMaxWidth().testTag("insights_expanded_top_row"),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        InsightsSummaryKpiCard(summary = summary, modifier = Modifier.weight(0.42f))
                        ListeningClockCard(
                            streaks = uiState.listeningStreaks,
                            clock = uiState.listeningClock,
                            modifier = Modifier.weight(0.58f),
                        )
                    }
                }
                item(key = "insights_expanded_ratio_fingerprint", contentType = "charts_row") {
                    Row(
                        modifier = inset.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        MusicRatioCard(
                            summary = summary,
                            deltaMetrics = uiState.insightsDeltaMetrics,
                            modifier = Modifier.weight(1f),
                        )
                        uiState.insightsFingerprint?.let { fp ->
                            ListeningFingerprintCard(
                                fingerprint = fp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                if (uiState.insightsDecades.isNotEmpty() || uiState.insightsTopGenres.isNotEmpty()) {
                    item(key = "insights_expanded_decades_genres", contentType = "decades_genres") {
                        DecadesAndGenresCard(
                            decades = uiState.insightsDecades,
                            topGenres = uiState.insightsTopGenres,
                            modifier = inset,
                        )
                    }
                }
                item(key = "insights_expanded_rankings", contentType = "rankings_grid") {
                    InsightsExpandedRankingsGrid(
                        topArtists = uiState.topArtists,
                        topTracks = uiState.topTracks,
                        topAlbums = uiState.topAlbums,
                        discovery = uiState.insightsDiscovery,
                        modifier = inset,
                    )
                }
                if (uiState.recentPlays.isNotEmpty()) {
                    item(key = "insights_recent_plays", contentType = "recent_plays") {
                        RecentPlaysLedgerCard(recentEvents = uiState.recentPlays, modifier = inset)
                    }
                }
            } else {
                item(key = "insights_comparative_hero", contentType = "comparative_hero") {
                    ComparativeHeroCard(
                        summary = summary,
                        deltaMetrics = uiState.insightsDeltaMetrics,
                        dailySeries = uiState.insightsDailySeries,
                        modifier = inset,
                    )
                }
                item(key = "insights_quick_facts", contentType = "quick_facts") {
                    QuickFactsCard(
                        summary = summary,
                        deltaMetrics = uiState.insightsDeltaMetrics,
                        modifier = inset,
                    )
                }
                item(key = "insights_kpi_band", contentType = "summary_metrics") {
                    InsightsSummaryKpiCard(summary = summary, modifier = inset)
                }
                item(key = "insights_music_ratio", contentType = "music_ratio") {
                    MusicRatioCard(
                        summary = summary,
                        deltaMetrics = uiState.insightsDeltaMetrics,
                        modifier = inset,
                    )
                }
                uiState.insightsFingerprint?.let { fp ->
                    item(key = "insights_fingerprint", contentType = "fingerprint") {
                        ListeningFingerprintCard(
                            fingerprint = fp,
                            modifier = inset,
                        )
                    }
                }
                if (uiState.insightsDecades.isNotEmpty() || uiState.insightsTopGenres.isNotEmpty()) {
                    item(key = "insights_decades_genres", contentType = "decades_genres") {
                        DecadesAndGenresCard(
                            decades = uiState.insightsDecades,
                            topGenres = uiState.insightsTopGenres,
                            modifier = inset,
                        )
                    }
                }
                item(key = "insights_clock_card", contentType = "listening_clock") {
                    ListeningClockCard(
                        streaks = uiState.listeningStreaks,
                        clock = uiState.listeningClock,
                        modifier = inset,
                    )
                }
                item(key = "insights_compact_rankings", contentType = "rankings_segmented") {
                    InsightsCompactRankingsSection(
                        topArtists = uiState.topArtists,
                        topTracks = uiState.topTracks,
                        topAlbums = uiState.topAlbums,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        discovery = uiState.insightsDiscovery,
                        modifier = inset,
                    )
                }
                if (uiState.recentPlays.isNotEmpty()) {
                    item(key = "insights_recent_plays", contentType = "recent_plays") {
                        RecentPlaysLedgerCard(recentEvents = uiState.recentPlays, modifier = inset)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsPeriodSelector(
    selected: InsightsPeriod,
    isExpanded: Boolean,
    onSelect: (InsightsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isExpanded) {
        Surface(
            modifier = modifier.fillMaxWidth().testTag("insights_period_strip_expanded"),
            shape = RoundedCornerShape(VaultRadii.Medium),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                InsightsPeriod.entries.forEach { period ->
                    val isSelected = selected == period
                    Surface(
                        onClick = { onSelect(period) },
                        shape = RoundedCornerShape(VaultRadii.Small),
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                        modifier =
                            Modifier
                                .weight(1f)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("period_${period.name}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelLarge,
                                color =
                                    if (isSelected) {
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
    } else {
        LazyRow(
            modifier = modifier.fillMaxWidth().testTag("insights_period_row"),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = InsightsPeriod.entries, key = { it.name }) { period ->
                val isSelected = selected == period
                VaultSectionChip(
                    selected = isSelected,
                    onClick = { onSelect(period) },
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .testTag("period_${period.name}"),
                ) {
                    Text(
                        text = period.label,
                        style = MaterialTheme.typography.labelLarge,
                        color =
                            if (isSelected) {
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

@Composable
private fun InsightsSummaryKpiCard(
    summary: ListeningSummary,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_kpi_band"), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.insights_summary_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            VaultStatusBadge(label = stringResource(Res.string.insights_badge_local), tone = VaultBadgeTone.VAULTED)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightMetricTile(
                    stringResource(Res.string.insights_kpi_plays),
                    summary.totalPlays.toString(),
                    modifier = Modifier.weight(1f).testTag("insights_kpi_plays"),
                )
                InsightMetricTile(
                    stringResource(Res.string.insights_kpi_listening_time),
                    formatListeningTimeHoursMins(summary.totalDurationSec),
                    modifier = Modifier.weight(1f).testTag("insights_kpi_time"),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightMetricTile(
                    stringResource(Res.string.insights_kpi_artists),
                    summary.uniqueArtists.toString(),
                    modifier = Modifier.weight(1f).testTag("insights_kpi_artists"),
                )
                InsightMetricTile(
                    stringResource(Res.string.insights_kpi_tracks),
                    summary.uniqueTracks.toString(),
                    modifier = Modifier.weight(1f).testTag("insights_kpi_tracks"),
                )
            }
        }
    }
}

@Composable
private fun PeriodicReportBannerCard(
    report: PeriodicReport,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label =
        when (report.reportType) {
            PeriodicReportType.WEEKLY -> "Weekly Report Ready"
            PeriodicReportType.MONTHLY -> "Monthly Report Ready"
        }
    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_report_banner"), contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${report.periodStart} – ${report.periodEnd} · ${report.summary.totalPlays} plays",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                androidx.compose.material3.TextButton(onClick = onOpen) {
                    Text("View")
                }
                androidx.compose.material3.TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
            }
        }
    }
}
