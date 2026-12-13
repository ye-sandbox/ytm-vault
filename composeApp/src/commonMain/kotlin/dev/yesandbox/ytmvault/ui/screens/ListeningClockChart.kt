package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.ListeningClock
import dev.yesandbox.ytmvault.domain.ListeningStreaks
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultCard
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_chart_hourly_label
import ytm_vault.composeapp.generated.resources.insights_chart_weekday_label
import ytm_vault.composeapp.generated.resources.insights_clock_hourly_cd
import ytm_vault.composeapp.generated.resources.insights_clock_mode_bars
import ytm_vault.composeapp.generated.resources.insights_clock_mode_radial
import ytm_vault.composeapp.generated.resources.insights_clock_title
import ytm_vault.composeapp.generated.resources.insights_clock_weekday_cd
import ytm_vault.composeapp.generated.resources.insights_metric_active_days
import ytm_vault.composeapp.generated.resources.insights_metric_current_streak
import ytm_vault.composeapp.generated.resources.insights_metric_longest_streak
import ytm_vault.composeapp.generated.resources.insights_metric_peak_window
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val WeekdayShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val WeekdayFull = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

internal fun weekdayShortName(index: Int): String = WeekdayShort.getOrElse(index) { WeekdayShort.first() }

internal fun formatClockHour(hour: Int): String = "${hour.coerceIn(0, 23).toString().padStart(2, '0')}:00"

private enum class ClockChartMode { BARS, RADIAL }

@Suppress("LongMethod")
@Composable
fun ListeningClockCard(
    streaks: ListeningStreaks,
    clock: ListeningClock,
    modifier: Modifier = Modifier,
) {
    val hasHourly = clock.hourlyCounts.isNotEmpty() && clock.hourlyCounts.any { it > 0L }
    val hasWeekday = clock.weekdayCounts.isNotEmpty() && clock.weekdayCounts.any { it > 0L }
    val peakHour = clock.peakHour ?: 0
    val peakWeekday = clock.peakWeekday ?: 0
    val peakWindow =
        if (hasHourly || hasWeekday) {
            "${formatClockHour(peakHour)} · ${weekdayShortName(peakWeekday)}"
        } else {
            "—"
        }

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_clock_card"), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.insights_clock_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (hasHourly || hasWeekday) {
                Text(
                    text = peakWindow,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightMetricTile(
                    label = stringResource(Res.string.insights_metric_current_streak),
                    value = "${streaks.currentStreakDays}d",
                    highlighted = streaks.currentStreakDays > 0,
                    modifier = Modifier.weight(1f).testTag("insights_metric_current_streak"),
                )
                InsightMetricTile(
                    label = stringResource(Res.string.insights_metric_longest_streak),
                    value = "${streaks.longestStreakDays}d",
                    modifier = Modifier.weight(1f).testTag("insights_metric_longest_streak"),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightMetricTile(
                    label = stringResource(Res.string.insights_metric_active_days),
                    value = streaks.activeDaysCount.toString(),
                    modifier = Modifier.weight(1f).testTag("insights_metric_active_days"),
                )
                InsightMetricTile(
                    label = stringResource(Res.string.insights_metric_peak_window),
                    value = peakWindow,
                    highlighted = hasHourly || hasWeekday,
                    modifier = Modifier.weight(1f).testTag("insights_metric_peak_window"),
                )
            }
        }
        if (hasHourly) {
            Spacer(modifier = Modifier.height(16.dp))
            HourlyListeningClockChart(hourlyCounts = clock.hourlyCounts, peakHour = peakHour)
        }
        if (hasWeekday) {
            Spacer(modifier = Modifier.height(14.dp))
            WeekdayListeningStrip(weekdayCounts = clock.weekdayCounts, peakWeekday = peakWeekday)
        }
    }
}

@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
private fun HourlyListeningClockChart(
    hourlyCounts: ImmutableList<Long>,
    peakHour: Int,
) {
    val highContrast = LocalVaultThemeChromeConfig.current.highContrast
    val primary = MaterialTheme.colorScheme.primary
    val active = primary.copy(alpha = if (highContrast) 0.64f else 0.44f)
    val idle = MaterialTheme.colorScheme.surfaceContainerHighest
    val guide = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (highContrast) 0.72f else 0.45f)
    var chartMode by rememberSaveable { mutableStateOf(ClockChartMode.RADIAL) }

    val buckets = hourlyCounts.take(24)
    val safePeak = peakHour.coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
    val peakPlays = buckets.getOrElse(safePeak) { 0L }
    val chartCd =
        stringResource(
            Res.string.insights_clock_hourly_cd,
            buckets.sum().toInt(),
            formatClockHour(safePeak),
            peakPlays.toInt(),
        )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.insights_chart_hourly_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ClockChartMode.entries.forEach { mode ->
                    val selected = chartMode == mode
                    Surface(
                        onClick = { chartMode = mode },
                        shape = RoundedCornerShape(VaultRadii.Small),
                        color =
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        modifier = Modifier.testTag("insights_clock_mode_${mode.name.lowercase()}"),
                    ) {
                        Text(
                            text =
                                stringResource(
                                    when (mode) {
                                        ClockChartMode.BARS -> Res.string.insights_clock_mode_bars
                                        ClockChartMode.RADIAL -> Res.string.insights_clock_mode_radial
                                    },
                                ),
                            style = MaterialTheme.typography.labelSmall,
                            color =
                                if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (chartMode == ClockChartMode.RADIAL) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier =
                        Modifier
                            .size(164.dp)
                            .semantics { contentDescription = chartCd }
                            .testTag("insights_hourly_radial_chart"),
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val innerR = size.minDimension * 0.24f
                    val maxOuterR = size.minDimension * 0.46f
                    val maxVal = (buckets.maxOrNull() ?: 0L).coerceAtLeast(1L)

                    drawCircle(
                        color = guide,
                        radius = innerR,
                        center = center,
                        style = Stroke(1.dp.toPx()),
                    )
                    drawCircle(
                        color = guide.copy(alpha = 0.35f),
                        radius = maxOuterR,
                        center = center,
                        style = Stroke(1.dp.toPx()),
                    )

                    buckets.forEachIndexed { hour, plays ->
                        val angle = (-PI / 2.0) + (hour.toDouble() / 24.0) * (2.0 * PI)
                        val isPeak = hour == safePeak && plays > 0L
                        val len =
                            if (plays > 0L) {
                                (maxOuterR - innerR) * (plays.toFloat() / maxVal.toFloat()).coerceAtLeast(0.15f)
                            } else {
                                4.dp.toPx()
                            }
                        val start =
                            Offset(
                                x = center.x + (innerR * cos(angle)).toFloat(),
                                y = center.y + (innerR * sin(angle)).toFloat(),
                            )
                        val end =
                            Offset(
                                x = center.x + ((innerR + len) * cos(angle)).toFloat(),
                                y = center.y + ((innerR + len) * sin(angle)).toFloat(),
                            )
                        drawLine(
                            color =
                                when {
                                    isPeak -> primary
                                    plays > 0L -> active
                                    else -> idle
                                },
                            start = start,
                            end = end,
                            strokeWidth = if (isPeak) 6.dp.toPx() else 4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatClockHour(safePeak),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "$peakPlays",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .semantics { contentDescription = chartCd }
                        .testTag("insights_hourly_chart"),
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val maxVal = (buckets.maxOrNull() ?: 0L).coerceAtLeast(1L)
                val gap = 3.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count.toFloat()).coerceAtLeast(2f)
                val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                drawLine(guide, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1.dp.toPx())
                buckets.forEachIndexed { hour, plays ->
                    val x = hour * (barW + gap)
                    val isPeak = hour == safePeak && plays > 0L
                    val h =
                        if (plays > 0L) {
                            (size.height * (plays.toFloat() / maxVal.toFloat())).coerceAtLeast(10.dp.toPx())
                        } else {
                            4.dp.toPx()
                        }
                    if (isPeak) {
                        drawRoundRect(primary.copy(alpha = 0.14f), Offset(x, 0f), Size(barW, size.height), corner)
                    }
                    drawRoundRect(
                        color =
                            when {
                                isPeak -> primary
                                plays > 0L -> active
                                else -> idle
                            },
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = corner,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("00", "06", "12", "18").forEach { mark ->
                    Text(
                        mark,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekdayListeningStrip(
    weekdayCounts: ImmutableList<Long>,
    peakWeekday: Int,
) {
    val highContrast = LocalVaultThemeChromeConfig.current.highContrast
    val primary = MaterialTheme.colorScheme.primary
    val active = primary.copy(alpha = if (highContrast) 0.64f else 0.44f)
    val track = MaterialTheme.colorScheme.surfaceContainerHigh

    val buckets = List(7) { idx -> weekdayCounts.getOrElse(idx) { 0L } }
    val safePeak = peakWeekday.coerceIn(0, 6)
    val stripCd = stringResource(Res.string.insights_clock_weekday_cd, WeekdayFull[safePeak], buckets[safePeak].toInt())

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(Res.string.insights_chart_weekday_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .semantics { contentDescription = stripCd }
                    .testTag("insights_weekday_chart"),
        ) {
            val maxVal = (buckets.maxOrNull() ?: 0L).coerceAtLeast(1L)
            val gap = 8.dp.toPx()
            val barW = ((size.width - gap * 6f) / 7f).coerceAtLeast(4f)
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            buckets.forEachIndexed { idx, plays ->
                val x = idx * (barW + gap)
                drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), corner)
                if (plays > 0L) {
                    val h = (size.height * (plays.toFloat() / maxVal.toFloat())).coerceAtLeast(8.dp.toPx())
                    drawRoundRect(
                        if (idx == safePeak) primary else active,
                        Offset(x, size.height - h),
                        Size(barW, h),
                        corner,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeekdayShort.forEachIndexed { idx, label ->
                val isPeak = idx == safePeak && buckets[idx] > 0L
                Text(
                    text = label,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isPeak) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    color = if (isPeak) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
