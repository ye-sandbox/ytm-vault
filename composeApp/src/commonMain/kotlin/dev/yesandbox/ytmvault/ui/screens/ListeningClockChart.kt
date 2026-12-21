package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.ListeningClock
import dev.yesandbox.ytmvault.domain.ListeningStreaks
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.hourCounts
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_clock_chart
import ytm_vault.composeapp.generated.resources.insights_clock_24h
import ytm_vault.composeapp.generated.resources.insights_clock_weekday
import ytm_vault.composeapp.generated.resources.insights_listening_clock
import ytm_vault.composeapp.generated.resources.insights_streak_active
import ytm_vault.composeapp.generated.resources.insights_streak_current
import ytm_vault.composeapp.generated.resources.insights_streak_longest

private val WEEKDAY_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun ListeningClockCard(
    streaks: ListeningStreaks,
    clock: ListeningClock,
    modifier: Modifier = Modifier,
) {
    val peakHour = clock.peakHour
    val peakWeekday = clock.peakWeekday
    val peakDayName = peakWeekday?.let { WEEKDAY_SHORT.getOrElse(it.coerceIn(0, 6)) { "Mon" } } ?: "—"
    val peakSummary =
        if (peakHour != null && peakWeekday != null) {
            "${peakHour.toString().padStart(2, '0')}:00 · $peakDayName"
        } else {
            "—"
        }
    val clockCd =
        stringResource(
            Res.string.cd_clock_chart,
            peakHour ?: 0,
            peakDayName,
            streaks.currentStreakDays,
        )

    VaultCard(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("insights_listening_clock"),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.insights_listening_clock),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = peakSummary,
                style = vaultMetricNumberStyle(sizeSp = 12f, weight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            StreakTile(
                label = stringResource(Res.string.insights_streak_current),
                value = "${streaks.currentStreakDays}d",
                modifier = Modifier.weight(1f),
            )
            StreakTile(
                label = stringResource(Res.string.insights_streak_longest),
                value = "${streaks.longestStreakDays}d",
                modifier = Modifier.weight(1f),
            )
            StreakTile(
                label = stringResource(Res.string.insights_streak_active),
                value = "${streaks.activeDaysCount}d",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(14.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = clockCd },
        ) {
            Text(
                text = stringResource(Res.string.insights_clock_24h),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            HourlyDistributionCanvas(
                hourCounts = clock.hourCounts,
                peakHour = peakHour ?: -1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(68.dp),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf("00h", "06h", "12h", "18h", "23h").forEach { tick ->
                    Text(
                        text = tick,
                        style = vaultMetricNumberStyle(sizeSp = 11f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.insights_clock_weekday),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            WeekdayDistributionCanvas(
                weekdayCounts = clock.weekdayCounts.map { it.toInt() },
                peakWeekday = peakWeekday ?: -1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
            ) {
                WEEKDAY_SHORT.forEachIndexed { idx, day ->
                    Text(
                        text = day,
                        style =
                            vaultMetricNumberStyle(
                                sizeSp = 11f,
                                weight = if (idx == clock.peakWeekday) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                        color =
                            if (idx == clock.peakWeekday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier =
            modifier
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 10.dp, vertical = 8.dp),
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
            style = vaultMetricNumberStyle(sizeSp = 16f, weight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun HourlyDistributionCanvas(
    hourCounts: List<Int>,
    peakHour: Int,
    modifier: Modifier = Modifier,
) {
    val peakColor = MaterialTheme.colorScheme.primary
    val activeColor = LocalVaultSemanticColors.current.info.copy(alpha = 0.72f)
    val idleColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(modifier = modifier) {
        val counts = if (hourCounts.size == 24) hourCounts else List(24) { hourCounts.getOrElse(it) { 0 } }
        val maxCount = (counts.maxOrNull() ?: 1).coerceAtLeast(1)
        val slotW = size.width / 24f
        val barW = (slotW * 0.64f).coerceAtLeast(3f)

        counts.forEachIndexed { hour, count ->
            val ratio = count.toFloat() / maxCount
            val barH = (size.height * ratio).coerceAtLeast(if (count > 0) 6f else 3f)
            val left = hour * slotW + (slotW - barW) / 2f
            val color =
                when {
                    count == 0 -> idleColor
                    hour == peakHour -> peakColor
                    else -> activeColor
                }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }
    }
}

@Composable
private fun WeekdayDistributionCanvas(
    weekdayCounts: List<Int>,
    peakWeekday: Int,
    modifier: Modifier = Modifier,
) {
    val peakColor = MaterialTheme.colorScheme.primary
    val activeColor = LocalVaultSemanticColors.current.vaulted.copy(alpha = 0.75f)
    val idleColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(modifier = modifier) {
        val counts = if (weekdayCounts.size == 7) weekdayCounts else List(7) { weekdayCounts.getOrElse(it) { 0 } }
        val maxCount = (counts.maxOrNull() ?: 1).coerceAtLeast(1)
        val slotW = size.width / 7f
        val barW = (slotW * 0.46f).coerceAtLeast(10f)

        counts.forEachIndexed { dayIdx, count ->
            val ratio = count.toFloat() / maxCount
            val barH = (size.height * ratio).coerceAtLeast(if (count > 0) 8f else 4f)
            val left = dayIdx * slotW + (slotW - barW) / 2f
            val color =
                when {
                    count == 0 -> idleColor
                    dayIdx == peakWeekday -> peakColor
                    else -> activeColor
                }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(6f, 6f),
            )
        }
    }
}
