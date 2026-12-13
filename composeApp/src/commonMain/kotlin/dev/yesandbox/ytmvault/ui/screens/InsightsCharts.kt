@file:Suppress("TooManyFunctions", "MagicNumber")

package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DailyPlayBucket
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningFingerprint
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.PeriodDeltaMetrics
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultCard
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_decades_title
import ytm_vault.composeapp.generated.resources.insights_fingerprint_title
import ytm_vault.composeapp.generated.resources.insights_fp_concentration
import ytm_vault.composeapp.generated.resources.insights_fp_consistency
import ytm_vault.composeapp.generated.resources.insights_fp_discovery
import ytm_vault.composeapp.generated.resources.insights_fp_replay
import ytm_vault.composeapp.generated.resources.insights_fp_variety
import ytm_vault.composeapp.generated.resources.insights_genres_title
import ytm_vault.composeapp.generated.resources.insights_hero_title
import ytm_vault.composeapp.generated.resources.insights_hero_vs_prev
import ytm_vault.composeapp.generated.resources.insights_kpi_artists
import ytm_vault.composeapp.generated.resources.insights_kpi_listening_time
import ytm_vault.composeapp.generated.resources.insights_kpi_plays
import ytm_vault.composeapp.generated.resources.insights_kpi_tracks
import ytm_vault.composeapp.generated.resources.insights_music_ratio_title
import ytm_vault.composeapp.generated.resources.insights_quick_avg_daily
import ytm_vault.composeapp.generated.resources.insights_quick_facts_title
import ytm_vault.composeapp.generated.resources.insights_quick_most_active
import ytm_vault.composeapp.generated.resources.insights_ratio_albums
import ytm_vault.composeapp.generated.resources.insights_source_all
import ytm_vault.composeapp.generated.resources.insights_source_local_only
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun formatDeltaPercent(delta: Double?): String? {
    delta ?: return null
    val rounded = delta.roundToInt()
    return when {
        rounded > 0 -> "+$rounded%"
        rounded < 0 -> "$rounded%"
        else -> "0%"
    }
}

private fun formatDecimalOne(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    val whole = tenths / 10
    val frac = kotlin.math.abs(tenths % 10)
    return "$whole.$frac"
}

@Composable
fun InsightsSourceFilterBar(
    selected: InsightsSourceFilter,
    onSelect: (InsightsSourceFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("insights_source_filter_bar"),
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            InsightsSourceFilter.entries.forEach { filter ->
                val isSelected = selected == filter
                val label =
                    stringResource(
                        when (filter) {
                            InsightsSourceFilter.LOCAL_ONLY -> Res.string.insights_source_local_only
                            InsightsSourceFilter.ALL_SOURCES -> Res.string.insights_source_all
                        },
                    )
                Surface(
                    onClick = { onSelect(filter) },
                    shape = RoundedCornerShape(VaultRadii.Small),
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                            .testTag("insights_source_${filter.name}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
fun ComparativeHeroCard(
    summary: ListeningSummary,
    deltaMetrics: PeriodDeltaMetrics?,
    dailySeries: ImmutableList<DailyPlayBucket>,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val prevColor = MaterialTheme.colorScheme.outlineVariant
    val deltaLabel = formatDeltaPercent(deltaMetrics?.playsDeltaPercent)

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_comparative_hero"), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.insights_hero_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${summary.totalPlays} ${stringResource(Res.string.insights_kpi_plays)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (deltaLabel != null) {
                        val isPositive = (deltaMetrics?.playsDeltaPercent ?: 0.0) >= 0.0
                        Surface(
                            shape = RoundedCornerShape(VaultRadii.Small),
                            color =
                                if (isPositive) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                        ) {
                            Text(
                                text = "$deltaLabel ${stringResource(Res.string.insights_hero_vs_prev)}",
                                style = MaterialTheme.typography.labelSmall,
                                color =
                                    if (isPositive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        if (dailySeries.isNotEmpty()) {
            val displayBuckets =
                if (dailySeries.size > 31) {
                    dailySeries.chunked((dailySeries.size + 29) / 30).map { chunk ->
                        DailyPlayBucket(
                            dateIso = chunk.first().dateIso,
                            label = chunk.first().label,
                            currentPlays = chunk.sumOf { it.currentPlays },
                            previousPlays = chunk.sumOf { it.previousPlays },
                        )
                    }
                } else {
                    dailySeries
                }
            val maxPlays =
                displayBuckets
                    .maxOfOrNull { maxOf(it.currentPlays, it.previousPlays) }
                    ?.coerceAtLeast(1L) ?: 1L

            Spacer(modifier = Modifier.height(14.dp))
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .testTag("insights_daily_comparison_chart"),
            ) {
                val count = displayBuckets.size.coerceAtLeast(1)
                val groupGap = 4.dp.toPx()
                val groupWidth = ((size.width - groupGap * (count - 1)) / count.toFloat()).coerceAtLeast(4f)
                val barGap = 1.5.dp.toPx()
                val barWidth = ((groupWidth - barGap) / 2f).coerceAtLeast(2f)
                val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())

                displayBuckets.forEachIndexed { idx, bucket ->
                    val groupX = idx * (groupWidth + groupGap)
                    if (bucket.previousPlays > 0L) {
                        val prevH =
                            (size.height * (bucket.previousPlays.toFloat() / maxPlays.toFloat()))
                                .coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = prevColor,
                            topLeft = Offset(groupX, size.height - prevH),
                            size = Size(barWidth, prevH),
                            cornerRadius = corner,
                        )
                    }
                    val currH =
                        if (bucket.currentPlays > 0L) {
                            (size.height * (bucket.currentPlays.toFloat() / maxPlays.toFloat()))
                                .coerceAtLeast(6.dp.toPx())
                        } else {
                            2.dp.toPx()
                        }
                    drawRoundRect(
                        color = if (bucket.currentPlays > 0L) primary else prevColor.copy(alpha = 0.35f),
                        topLeft = Offset(groupX + barWidth + barGap, size.height - currH),
                        size = Size(barWidth, currH),
                        cornerRadius = corner,
                    )
                }
            }
            if (displayBuckets.size >= 2) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = displayBuckets.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = displayBuckets.last().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun QuickFactsCard(
    summary: ListeningSummary,
    deltaMetrics: PeriodDeltaMetrics?,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_quick_facts"), contentPadding = 16.dp) {
        Text(
            text = stringResource(Res.string.insights_quick_facts_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val timeDelta = formatDeltaPercent(deltaMetrics?.durationDeltaPercent)
            val avgDelta = formatDeltaPercent(deltaMetrics?.avgDailyPlaysDeltaPercent)
            val activeDelta = formatDeltaPercent(deltaMetrics?.mostActiveDayDeltaPercent)

            QuickFactTile(
                label = stringResource(Res.string.insights_kpi_listening_time),
                value = formatListeningTimeHoursMins(summary.totalDurationSec),
                delta = timeDelta,
                modifier = Modifier.weight(1f),
            )
            QuickFactTile(
                label = stringResource(Res.string.insights_quick_avg_daily),
                value = formatDecimalOne(deltaMetrics?.avgDailyPlaysCurrent ?: 0.0),
                delta = avgDelta,
                modifier = Modifier.weight(1f),
            )
            val activeDate = deltaMetrics?.mostActiveDayDate
            QuickFactTile(
                label = stringResource(Res.string.insights_quick_most_active),
                value =
                    if (activeDate != null) {
                        "${activeDate.takeLast(5)} (${deltaMetrics.mostActiveDayPlays})"
                    } else {
                        "—"
                    },
                delta = activeDelta,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickFactTile(
    label: String,
    value: String,
    delta: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(VaultRadii.Small),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (delta != null) {
                Text(
                    text = delta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
fun MusicRatioCard(
    summary: ListeningSummary,
    deltaMetrics: PeriodDeltaMetrics?,
    modifier: Modifier = Modifier,
) {
    val tracksColor = MaterialTheme.colorScheme.primary
    val albumsColor = MaterialTheme.colorScheme.secondary
    val artistsColor = MaterialTheme.colorScheme.tertiary
    val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest

    val tracksCount = summary.uniqueTracks
    val albumsCount = deltaMetrics?.currentUniqueAlbums ?: 0L
    val artistsCount = summary.uniqueArtists
    val maxCount = maxOf(tracksCount, albumsCount, artistsCount, 1L).toFloat()

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_music_ratio"), contentPadding = 16.dp) {
        Text(
            text = stringResource(Res.string.insights_music_ratio_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Canvas(modifier = Modifier.size(116.dp)) {
                val strokeW = 10.dp.toPx()
                val gap = 4.dp.toPx()
                val rings =
                    listOf(
                        Triple(tracksCount.toFloat() / maxCount, tracksColor, 0),
                        Triple(albumsCount.toFloat() / maxCount, albumsColor, 1),
                        Triple(artistsCount.toFloat() / maxCount, artistsColor, 2),
                    )
                rings.forEach { (ratio, color, ringIdx) ->
                    val inset = strokeW / 2f + ringIdx * (strokeW + gap)
                    val diameter = (size.minDimension - inset * 2f).coerceAtLeast(4f)
                    val topLeft = Offset(inset, inset)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = trackBg,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                    if (ratio > 0f) {
                        drawArc(
                            color = color,
                            startAngle = -90f,
                            sweepAngle = (ratio.coerceIn(0.05f, 1f)) * 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RatioLegendRow(
                    color = tracksColor,
                    label = stringResource(Res.string.insights_kpi_tracks),
                    count = tracksCount,
                    delta = formatDeltaPercent(deltaMetrics?.tracksDeltaPercent),
                )
                RatioLegendRow(
                    color = albumsColor,
                    label = stringResource(Res.string.insights_ratio_albums),
                    count = albumsCount,
                    delta = formatDeltaPercent(deltaMetrics?.albumsDeltaPercent),
                )
                RatioLegendRow(
                    color = artistsColor,
                    label = stringResource(Res.string.insights_kpi_artists),
                    count = artistsCount,
                    delta = formatDeltaPercent(deltaMetrics?.artistsDeltaPercent),
                )
            }
        }
    }
}

@Composable
private fun RatioLegendRow(
    color: Color,
    label: String,
    count: Long,
    delta: String?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (delta != null) {
            Text(
                text = delta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Suppress("LongMethod")
@Composable
fun ListeningFingerprintCard(
    fingerprint: ListeningFingerprint,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val axes =
        listOf(
            stringResource(Res.string.insights_fp_consistency) to fingerprint.consistency,
            stringResource(Res.string.insights_fp_discovery) to fingerprint.discovery,
            stringResource(Res.string.insights_fp_variety) to fingerprint.variety,
            stringResource(Res.string.insights_fp_concentration) to fingerprint.concentration,
            stringResource(Res.string.insights_fp_replay) to fingerprint.replay,
        )

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_fingerprint_card"), contentPadding = 16.dp) {
        Text(
            text = stringResource(Res.string.insights_fingerprint_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Canvas(modifier = Modifier.size(132.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.44f
                val stepAngle = (2.0 * PI) / 5.0

                listOf(0.33f, 0.66f, 1f).forEach { scale ->
                    val ringPath = Path()
                    for (i in 0 until 5) {
                        val angle = -PI / 2.0 + i * stepAngle
                        val pt =
                            Offset(
                                x = center.x + (radius * scale * cos(angle)).toFloat(),
                                y = center.y + (radius * scale * sin(angle)).toFloat(),
                            )
                        if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                    }
                    ringPath.close()
                    drawPath(ringPath, color = gridColor, style = Stroke(width = 1.dp.toPx()))
                }

                val dataPath = Path()
                axes.forEachIndexed { i, (_, value) ->
                    val angle = -PI / 2.0 + i * stepAngle
                    val r = radius * value.coerceIn(0.08f, 1f)
                    val pt =
                        Offset(
                            x = center.x + (r * cos(angle)).toFloat(),
                            y = center.y + (r * sin(angle)).toFloat(),
                        )
                    drawLine(
                        color = gridColor,
                        start = center,
                        end =
                            Offset(
                                x = center.x + (radius * cos(angle)).toFloat(),
                                y = center.y + (radius * sin(angle)).toFloat(),
                            ),
                        strokeWidth = 1.dp.toPx(),
                    )
                    if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                }
                dataPath.close()
                drawPath(dataPath, color = primary.copy(alpha = 0.25f))
                drawPath(dataPath, color = primary, style = Stroke(width = 2.dp.toPx()))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                axes.forEach { (label, score) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${(score * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DecadesAndGenresCard(
    decades: ImmutableList<DecadeStat>,
    topGenres: ImmutableList<GenreStat>,
    modifier: Modifier = Modifier,
) {
    if (decades.isEmpty() && topGenres.isEmpty()) return

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_decades_genres_card"), contentPadding = 16.dp) {
        if (decades.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.insights_decades_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            val maxDecade = decades.maxOf { it.playCount }.coerceAtLeast(1L)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                decades.take(6).forEach { stat ->
                    HorizontalStatBarRow(
                        label = stat.decadeLabel,
                        count = stat.playCount,
                        ratio = stat.playCount.toFloat() / maxDecade.toFloat(),
                        barColor = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
        if (decades.isNotEmpty() && topGenres.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
        }
        if (topGenres.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.insights_genres_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            val maxGenre = topGenres.maxOf { it.playCount }.coerceAtLeast(1L)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                topGenres.take(6).forEach { stat ->
                    HorizontalStatBarRow(
                        label = stat.genre,
                        count = stat.playCount,
                        ratio = stat.playCount.toFloat() / maxGenre.toFloat(),
                        barColor = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalStatBarRow(
    label: String,
    count: Long,
    ratio: Float,
    barColor: Color,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
            val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            drawRoundRect(color = trackColor, size = size, cornerRadius = corner)
            drawRoundRect(
                color = barColor,
                size = Size(width = (size.width * ratio.coerceIn(0.04f, 1f)), height = size.height),
                cornerRadius = corner,
            )
        }
    }
}
