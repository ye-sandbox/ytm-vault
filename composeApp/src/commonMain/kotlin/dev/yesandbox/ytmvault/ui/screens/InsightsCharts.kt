package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DailyPlayBucket
import dev.yesandbox.ytmvault.domain.PeriodDeltaMetrics
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.label
import dev.yesandbox.ytmvault.ui.components.plays
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_comparative_chart
import ytm_vault.composeapp.generated.resources.insights_hero_current_legend
import ytm_vault.composeapp.generated.resources.insights_hero_plays_suffix
import ytm_vault.composeapp.generated.resources.insights_hero_previous_legend
import ytm_vault.composeapp.generated.resources.insights_hero_title
import kotlin.math.roundToInt

@Composable
fun ComparativeHeroCard(
    totalPlays: Long,
    deltaMetrics: PeriodDeltaMetrics?,
    dailySeries: List<DailyPlayBucket>,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val prevColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val deltaText =
        deltaMetrics?.playsDeltaPercent?.let { d ->
            val sign = if (d > 0) "+" else ""
            " Change versus previous period: $sign$d percent."
        } ?: ""
    val chartCd = stringResource(Res.string.cd_comparative_chart, totalPlays, deltaText)

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_comparative_hero")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.insights_hero_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            InsightsDeltaBadge(deltaPercent = deltaMetrics?.playsDeltaPercent?.roundToInt())
        }
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = totalPlays.toString(),
                style = vaultMetricNumberStyle(sizeSp = 34f, weight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.insights_hero_plays_suffix),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .semantics { contentDescription = chartCd },
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                val buckets = dailySeries.ifEmpty { listOf(DailyPlayBucket("", "—", 0L, 0L)) }
                val maxVal = buckets.maxOf { maxOf(it.plays.toLong(), it.previousPlays) }.toInt().coerceAtLeast(1)
                val slotW = size.width / buckets.size
                val barW = (slotW * 0.46f).coerceAtLeast(6f)
                val topPad = 8f
                val chartH = (size.height - topPad - 4f).coerceAtLeast(12f)

                drawLine(gridColor, Offset(0f, topPad), Offset(size.width, topPad), 1f)
                drawLine(gridColor, Offset(0f, topPad + chartH * 0.5f), Offset(size.width, topPad + chartH * 0.5f), 1f)
                drawLine(gridColor, Offset(0f, size.height - 2f), Offset(size.width, size.height - 2f), 1f)

                val prevPath = Path()
                var hasPrev = false
                buckets.forEachIndexed { idx, bucket ->
                    val cx = idx * slotW + slotW / 2f
                    val curRatio = bucket.plays.toFloat() / maxVal
                    val curH = (chartH * curRatio).coerceAtLeast(if (bucket.plays > 0) 6f else 2f)
                    drawRoundRect(
                        color = if (bucket.plays > 0) primary else gridColor,
                        topLeft = Offset(cx - barW / 2f, size.height - 2f - curH),
                        size = Size(barW, curH),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    if (deltaMetrics != null) {
                        val py = size.height - 2f - (chartH * (bucket.previousPlays.toFloat() / maxVal))
                        if (!hasPrev) {
                            prevPath.moveTo(cx, py)
                            hasPrev = true
                        } else {
                            prevPath.lineTo(cx, py)
                        }
                        drawCircle(prevColor, radius = 3.2f, center = Offset(cx, py))
                    }
                }
                if (hasPrev && buckets.size > 1) {
                    drawPath(
                        path = prevPath,
                        color = prevColor,
                        style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        HeroAxisLabelsRow(dailySeries = dailySeries)
        if (deltaMetrics != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(primary, stringResource(Res.string.insights_hero_current_legend))
                LegendDot(prevColor, stringResource(Res.string.insights_hero_previous_legend))
            }
        }
    }
}

@Composable
private fun HeroAxisLabelsRow(dailySeries: List<DailyPlayBucket>) {
    if (dailySeries.isEmpty()) return
    val isExactGrid = dailySeries.size <= 7
    val labels =
        if (isExactGrid) {
            dailySeries.map { it.label }
        } else {
            listOf(
                dailySeries.first().label,
                dailySeries[dailySeries.size / 2].label,
                dailySeries.last().label,
            )
        }
    Row(modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { idx, lbl ->
            val align =
                when {
                    isExactGrid -> TextAlign.Center
                    idx == 0 -> TextAlign.Start
                    idx == labels.lastIndex -> TextAlign.End
                    else -> TextAlign.Center
                }
            Text(
                text = lbl,
                style = vaultMetricNumberStyle(sizeSp = 11f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = align,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
