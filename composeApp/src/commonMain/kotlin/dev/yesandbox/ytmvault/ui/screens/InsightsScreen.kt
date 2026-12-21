package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.InsightsSnapshot
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.ui.InsightsScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_empty_body
import ytm_vault.composeapp.generated.resources.insights_empty_title
import ytm_vault.composeapp.generated.resources.insights_subtitle
import ytm_vault.composeapp.generated.resources.insights_title

@Composable
@Suppress("CyclomaticComplexMethod")
fun InsightsScreen(
    snapshot: InsightsSnapshot,
    pendingReportBanner: PeriodicReport?,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: InsightsScreenActions,
    modifier: Modifier = Modifier,
) {
    val horizontalPad = if (isExpandedLayout) 24.dp else 16.dp
    val hasPlays = snapshot.summary.totalPlays > 0L

    val listModifier =
        if (isExpandedLayout) {
            Modifier.fillMaxSize().widthIn(max = 1120.dp)
        } else {
            Modifier.fillMaxSize()
        }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 20.dp,
                    bottom = bottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = listModifier.testTag("insights_screen"),
        ) {
            item(key = "insights_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.insights_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.insights_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "insights_controls_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InsightsPeriodSelector(
                        selectedPeriod = snapshot.period,
                        isExpandedLayout = isExpandedLayout,
                        onSelectPeriod = actions.onSelectPeriod,
                    )
                    InsightsSourceFilterBar(
                        selectedFilter = snapshot.sourceFilter,
                        onSelectSourceFilter = actions.onSelectSourceFilter,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            if (pendingReportBanner != null) {
                item(key = "periodic_report_banner") {
                    PeriodicReportBannerCard(
                        report = pendingReportBanner,
                        onOpenReport = actions.onOpenPeriodicReport,
                        onDismiss = actions.onDismissReportBanner,
                    )
                }
            }

            if (!hasPlays) {
                item(key = "empty_summary_kpi") {
                    InsightsSummaryKpiCard(summary = snapshot.summary)
                }
                item(key = "empty_insights_state") {
                    VaultEmptyStateCard(
                        glyph = VaultIconGlyph.INSIGHTS,
                        title = stringResource(Res.string.insights_empty_title),
                        body = stringResource(Res.string.insights_empty_body),
                        modifier = Modifier.testTag("insights_empty_state"),
                    )
                }
            } else if (isExpandedLayout) {
                item(key = "expanded_hero_and_facts") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ComparativeHeroCard(
                            totalPlays = snapshot.summary.totalPlays,
                            deltaMetrics = snapshot.deltaMetrics,
                            dailySeries = snapshot.dailySeries,
                            modifier = Modifier.weight(0.55f),
                        )
                        QuickFactsCard(
                            avgDailyPlays = snapshot.avgDailyPlays,
                            mostActiveDayLabel = snapshot.mostActiveDayLabel,
                            mostActiveDayPlays = snapshot.mostActiveDayPlays,
                            uniqueAlbums = snapshot.topAlbums.size,
                            deltaMetrics = snapshot.deltaMetrics,
                            modifier = Modifier.weight(0.45f),
                        )
                    }
                }

                item(key = "expanded_summary_and_clock") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        InsightsSummaryKpiCard(
                            summary = snapshot.summary,
                            modifier = Modifier.weight(0.42f),
                        )
                        ListeningClockCard(
                            streaks = snapshot.streaks,
                            clock = snapshot.clock,
                            modifier = Modifier.weight(0.58f),
                        )
                    }
                }

                item(key = "expanded_ratio_and_fingerprint") {
                    val fp = snapshot.fingerprint
                    if (fp != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            MusicRatioCard(
                                ratios = snapshot.ratios,
                                deltaMetrics = snapshot.deltaMetrics,
                                modifier = Modifier.weight(1f),
                            )
                            ListeningFingerprintCard(
                                fingerprint = fp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        MusicRatioCard(
                            ratios = snapshot.ratios,
                            deltaMetrics = snapshot.deltaMetrics,
                        )
                    }
                }

                if (snapshot.decades.isNotEmpty() || snapshot.genres.isNotEmpty()) {
                    item(key = "expanded_decades_genres") {
                        DecadesAndGenresCard(
                            decades = snapshot.decades,
                            genres = snapshot.genres,
                        )
                    }
                }

                item(key = "expanded_rankings") {
                    snapshot.discovery?.let { discovery ->
                        InsightsExpandedRankingsGrid(
                            discovery = discovery,
                            topArtists = snapshot.topArtists,
                            topTracks = snapshot.topTracks,
                            topAlbums = snapshot.topAlbums,
                        )
                    }
                }

                if (snapshot.recentPlays.isNotEmpty()) {
                    item(key = "expanded_recent_plays") {
                        RecentPlaysLedgerCard(recentPlays = snapshot.recentPlays)
                    }
                }
            } else {
                item(key = "compact_hero") {
                    ComparativeHeroCard(
                        totalPlays = snapshot.summary.totalPlays,
                        deltaMetrics = snapshot.deltaMetrics,
                        dailySeries = snapshot.dailySeries,
                    )
                }
                item(key = "compact_quick_facts") {
                    QuickFactsCard(
                        avgDailyPlays = snapshot.avgDailyPlays,
                        mostActiveDayLabel = snapshot.mostActiveDayLabel,
                        mostActiveDayPlays = snapshot.mostActiveDayPlays,
                        uniqueAlbums = snapshot.topAlbums.size,
                        deltaMetrics = snapshot.deltaMetrics,
                    )
                }
                item(key = "compact_summary_kpi") {
                    InsightsSummaryKpiCard(summary = snapshot.summary)
                }
                item(key = "compact_listening_clock") {
                    ListeningClockCard(
                        streaks = snapshot.streaks,
                        clock = snapshot.clock,
                    )
                }
                item(key = "compact_music_ratio") {
                    MusicRatioCard(
                        ratios = snapshot.ratios,
                        deltaMetrics = snapshot.deltaMetrics,
                    )
                }
                snapshot.fingerprint?.let { fp ->
                    item(key = "compact_fingerprint") {
                        ListeningFingerprintCard(fingerprint = fp)
                    }
                }
                if (snapshot.decades.isNotEmpty() || snapshot.genres.isNotEmpty()) {
                    item(key = "compact_decades_genres") {
                        DecadesAndGenresCard(
                            decades = snapshot.decades,
                            genres = snapshot.genres,
                        )
                    }
                }
                item(key = "compact_rankings") {
                    snapshot.discovery?.let { discovery ->
                        InsightsCompactRankingsSection(
                            discovery = discovery,
                            topArtists = snapshot.topArtists,
                            topTracks = snapshot.topTracks,
                            topAlbums = snapshot.topAlbums,
                        )
                    }
                }
                if (snapshot.recentPlays.isNotEmpty()) {
                    item(key = "compact_recent_plays") {
                        RecentPlaysLedgerCard(recentPlays = snapshot.recentPlays)
                    }
                }
            }
        }
    }
}
