package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.InsightsPeriod
import dev.yesandbox.ytmvault.ui.components.VaultSectionChip
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_period_1m
import ytm_vault.composeapp.generated.resources.insights_period_1y
import ytm_vault.composeapp.generated.resources.insights_period_3m
import ytm_vault.composeapp.generated.resources.insights_period_6m
import ytm_vault.composeapp.generated.resources.insights_period_7d
import ytm_vault.composeapp.generated.resources.insights_period_overall
import ytm_vault.composeapp.generated.resources.insights_source_all
import ytm_vault.composeapp.generated.resources.insights_source_all_sub
import ytm_vault.composeapp.generated.resources.insights_source_local
import ytm_vault.composeapp.generated.resources.insights_source_local_sub

@Composable
fun InsightsPeriodSelector(
    selectedPeriod: InsightsPeriod,
    isExpandedLayout: Boolean,
    onSelectPeriod: (InsightsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    if (!isExpandedLayout) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            items(InsightsPeriod.entries, key = { it.name }) { period ->
                VaultSectionChip(
                    label = periodLabel(period),
                    selected = selectedPeriod == period,
                    onClick = { onSelectPeriod(period) },
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .testTag("insights_period_${period.name.lowercase()}"),
                )
            }
        }
    } else {
        // Strict nested radii: outer (12dp) = inner (8dp) + padding (4dp)
        Surface(
            shape = RoundedCornerShape(VaultRadii.Medium),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().padding(4.dp),
            ) {
                InsightsPeriod.entries.forEach { period ->
                    val isSelected = selectedPeriod == period
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(VaultRadii.Small))
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                ).vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(),
                                    role = Role.Tab,
                                    onClick = { onSelectPeriod(period) },
                                ).semantics { selected = isSelected }
                                .testTag("insights_period_${period.name.lowercase()}"),
                    ) {
                        Text(
                            text = periodLabel(period),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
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
fun InsightsSourceFilterBar(
    selectedFilter: InsightsSourceFilter,
    onSelectSourceFilter: (InsightsSourceFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().padding(4.dp),
        ) {
            SourceFilterSegment(
                title = stringResource(Res.string.insights_source_all),
                subtitle = stringResource(Res.string.insights_source_all_sub),
                selected = selectedFilter == InsightsSourceFilter.ALL_SOURCES,
                onClick = { onSelectSourceFilter(InsightsSourceFilter.ALL_SOURCES) },
                modifier = Modifier.weight(1f).testTag("insights_source_all"),
            )
            SourceFilterSegment(
                title = stringResource(Res.string.insights_source_local),
                subtitle = stringResource(Res.string.insights_source_local_sub),
                selected = selectedFilter == InsightsSourceFilter.LOCAL_ONLY,
                onClick = { onSelectSourceFilter(InsightsSourceFilter.LOCAL_ONLY) },
                modifier = Modifier.weight(1f).testTag("insights_source_local"),
            )
        }
    }
}

@Composable
private fun SourceFilterSegment(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                ).vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    role = Role.Tab,
                    onClick = onClick,
                ).semantics { this.selected = selected }
                .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color =
                if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color =
                if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Colorblind-safe period-over-period delta badge.
 * Always prefixes explicit +/- signs and omits itself cleanly when deltaPercent == null.
 */
@Composable
fun InsightsDeltaBadge(
    deltaPercent: Int?,
    modifier: Modifier = Modifier,
) {
    if (deltaPercent == null) return
    val semantics = LocalVaultSemanticColors.current
    val (bg, fg, label) =
        when {
            deltaPercent > 0 -> Triple(semantics.vaultedContainer, semantics.vaulted, "+$deltaPercent%")
            deltaPercent < 0 -> Triple(semantics.tombstonedContainer, semantics.tombstoned, "$deltaPercent%")
            else ->
                Triple(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    "0%",
                )
        }
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(bg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = vaultMetricNumberStyle(sizeSp = 11f, weight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun periodLabel(period: InsightsPeriod): String =
    when (period) {
        InsightsPeriod.LAST_7D -> stringResource(Res.string.insights_period_7d)
        InsightsPeriod.LAST_1M -> stringResource(Res.string.insights_period_1m)
        InsightsPeriod.LAST_3M -> stringResource(Res.string.insights_period_3m)
        InsightsPeriod.LAST_6M -> stringResource(Res.string.insights_period_6m)
        InsightsPeriod.LAST_1Y -> stringResource(Res.string.insights_period_1y)
        InsightsPeriod.OVERALL -> stringResource(Res.string.insights_period_overall)
    }

fun formatListeningDuration(totalSec: Long): String {
    val safeMin = (totalSec / 60L).coerceAtLeast(0L)
    val hrs = safeMin / 60L
    val mins = safeMin % 60L
    return if (hrs > 0L) "${hrs}h ${mins}m" else "${mins}m"
}
