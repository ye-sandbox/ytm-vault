package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.MusicRatioMetrics
import dev.yesandbox.ytmvault.domain.PeriodDeltaMetrics
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.albumConcentrationDeltaPercent
import dev.yesandbox.ytmvault.ui.components.playsPerArtistDeltaPercent
import dev.yesandbox.ytmvault.ui.components.playsPerTrackDeltaPercent
import dev.yesandbox.ytmvault.ui.components.totalPlays
import dev.yesandbox.ytmvault.ui.components.uniqueAlbumsDeltaPercent
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_fact_avg_daily
import ytm_vault.composeapp.generated.resources.insights_fact_most_active
import ytm_vault.composeapp.generated.resources.insights_fact_unique_albums
import ytm_vault.composeapp.generated.resources.insights_kpi_artists
import ytm_vault.composeapp.generated.resources.insights_kpi_listening_time
import ytm_vault.composeapp.generated.resources.insights_kpi_plays
import ytm_vault.composeapp.generated.resources.insights_kpi_tracks
import ytm_vault.composeapp.generated.resources.insights_quick_facts_title
import ytm_vault.composeapp.generated.resources.insights_ratio_album_focus
import ytm_vault.composeapp.generated.resources.insights_ratio_per_artist
import ytm_vault.composeapp.generated.resources.insights_ratio_per_track
import ytm_vault.composeapp.generated.resources.insights_ratios_title
import ytm_vault.composeapp.generated.resources.insights_summary_local_badge
import ytm_vault.composeapp.generated.resources.insights_summary_title
import kotlin.math.roundToInt

private fun formatOneDecimal(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    val whole = tenths / 10
    val frac = kotlin.math.abs(tenths % 10)
    return "$whole.$frac"
}

@Composable
fun QuickFactsCard(
    avgDailyPlays: Float,
    mostActiveDayLabel: String,
    mostActiveDayPlays: Int,
    uniqueAlbums: Int,
    deltaMetrics: PeriodDeltaMetrics?,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_quick_facts")) {
        Text(
            text = stringResource(Res.string.insights_quick_facts_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        MetricFactRow(
            label = stringResource(Res.string.insights_fact_avg_daily),
            value = formatOneDecimal(avgDailyPlays),
            deltaPercent = deltaMetrics?.playsDeltaPercent?.roundToInt(),
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        MetricFactRow(
            label = stringResource(Res.string.insights_fact_most_active),
            value = "$mostActiveDayLabel · $mostActiveDayPlays",
            deltaPercent = null,
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        MetricFactRow(
            label = stringResource(Res.string.insights_fact_unique_albums),
            value = uniqueAlbums.toString(),
            deltaPercent = deltaMetrics?.uniqueAlbumsDeltaPercent,
        )
    }
}

@Composable
fun InsightsSummaryKpiCard(
    summary: ListeningSummary,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_summary_kpi")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.insights_summary_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            VaultStatusBadge(
                label = stringResource(Res.string.insights_summary_local_badge),
                tone = VaultBadgeTone.VAULTED,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            KpiMetricBox(
                label = stringResource(Res.string.insights_kpi_plays),
                value = summary.totalPlays.toString(),
                modifier = Modifier.weight(1f),
            )
            KpiMetricBox(
                label = stringResource(Res.string.insights_kpi_listening_time),
                value = formatListeningDuration(summary.totalDurationSec),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            KpiMetricBox(
                label = stringResource(Res.string.insights_kpi_artists),
                value = summary.uniqueArtists.toString(),
                modifier = Modifier.weight(1f),
            )
            KpiMetricBox(
                label = stringResource(Res.string.insights_kpi_tracks),
                value = summary.uniqueTracks.toString(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun MusicRatioCard(
    ratios: MusicRatioMetrics,
    deltaMetrics: PeriodDeltaMetrics?,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_music_ratio")) {
        Text(
            text = stringResource(Res.string.insights_ratios_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        MetricFactRow(
            label = stringResource(Res.string.insights_ratio_per_artist),
            value = "${formatOneDecimal(ratios.playsPerArtist)}x",
            deltaPercent = deltaMetrics?.playsPerArtistDeltaPercent,
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        MetricFactRow(
            label = stringResource(Res.string.insights_ratio_per_track),
            value = "${formatOneDecimal(ratios.playsPerTrack)}x",
            deltaPercent = deltaMetrics?.playsPerTrackDeltaPercent,
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        MetricFactRow(
            label = stringResource(Res.string.insights_ratio_album_focus),
            value = "${ratios.albumConcentrationPercent}%",
            deltaPercent = deltaMetrics?.albumConcentrationDeltaPercent,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(VaultRadii.Hairline))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth((ratios.albumConcentrationPercent / 100f).coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(VaultRadii.Hairline))
                        .background(semantics.info),
            )
        }
    }
}

@Composable
private fun MetricFactRow(
    label: String,
    value: String,
    deltaPercent: Int?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = value,
                style = vaultMetricNumberStyle(sizeSp = 15f, weight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            InsightsDeltaBadge(deltaPercent = deltaPercent)
        }
    }
}

@Composable
private fun KpiMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            modifier
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = vaultMetricNumberStyle(sizeSp = 20f, weight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
