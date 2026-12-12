package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.offlineRatio
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_auto_heal_all

@Suppress("LongMethod")
@Composable
fun VaultHealthCard(
    health: VaultHealthSummary,
    unavailableCount: Int,
    isHealingTracks: Boolean,
    onHealAllUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current

    VaultCard(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("vault_health_strip"),
        contentPadding = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Vault Integrity",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${health.downloadedTracks} local audio track(s) archived",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            VaultStatusBadge(
                label = "${health.downloadedTracks}/${health.totalTracks} OFFLINE",
                tone = VaultBadgeTone.VAULTED,
                modifier = Modifier.testTag("vault_offline_ratio_pill"),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { health.offlineRatio },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(VaultRadii.Hairline)),
            color = semantics.vaulted,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HealthMetricCell(
                label = "Playlists",
                value = health.totalPlaylists.toString(),
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            HealthMetricCell(
                label = "Vaulted",
                value = health.downloadedTracks.toString(),
                valueColor = semantics.vaulted,
                modifier = Modifier.weight(1f),
            )
            HealthMetricCell(
                label = "Queued",
                value = health.pendingJobs.toString(),
                valueColor = semantics.queued,
                modifier = Modifier.weight(1f),
            )
            HealthMetricCell(
                label = "Tombstoned",
                value = health.unavailableTracks.toString(),
                valueColor =
                    if (health.unavailableTracks > 0) {
                        semantics.tombstoned
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.weight(1f),
            )
        }

        if (unavailableCount > 0) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(VaultRadii.Medium),
                color = semantics.tombstonedContainer,
                border =
                    BorderStroke(
                        chrome.borderWidth,
                        semantics.tombstoned.copy(alpha = if (chrome.highContrast) 0.8f else 0.35f),
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("tombstone_recovery_callout"),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(32.dp)
                                .background(
                                    semantics.tombstoned.copy(alpha = 0.16f),
                                    RoundedCornerShape(VaultRadii.Small),
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.WARNING,
                            size = 18.dp,
                            tint = semantics.tombstoned,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$unavailableCount tombstoned track(s) preserved",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Removed on YouTube, kept safe locally. Match via title, artist & duration (±5s).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    VaultSecondaryButton(
                        onClick = onHealAllUnavailable,
                        enabled = !isHealingTracks,
                        modifier = Modifier.testTag("auto_heal_all_button"),
                    ) {
                        if (isHealingTracks) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Healing…")
                        } else {
                            VaultIcon(glyph = VaultIconGlyph.HEAL, size = 15.dp, tint = semantics.tombstoned)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(Res.string.action_auto_heal_all))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(VaultRadii.Small),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = vaultMetricNumberStyle(),
                color = valueColor,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
