package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.advanced_health_failed
import ytm_vault.composeapp.generated.resources.advanced_health_paused
import ytm_vault.composeapp.generated.resources.advanced_health_pending
import ytm_vault.composeapp.generated.resources.advanced_health_playlists
import ytm_vault.composeapp.generated.resources.advanced_health_title
import ytm_vault.composeapp.generated.resources.advanced_health_tracks
import ytm_vault.composeapp.generated.resources.advanced_health_unavailable
import ytm_vault.composeapp.generated.resources.advanced_health_vaulted
import ytm_vault.composeapp.generated.resources.advanced_maintenance_body
import ytm_vault.composeapp.generated.resources.advanced_maintenance_healing
import ytm_vault.composeapp.generated.resources.advanced_maintenance_healthy_badge
import ytm_vault.composeapp.generated.resources.advanced_maintenance_run_heal
import ytm_vault.composeapp.generated.resources.advanced_maintenance_title
import ytm_vault.composeapp.generated.resources.advanced_maintenance_unavailable_badge
import ytm_vault.composeapp.generated.resources.advanced_sync_card_body
import ytm_vault.composeapp.generated.resources.advanced_sync_card_cta
import ytm_vault.composeapp.generated.resources.advanced_sync_card_title
import ytm_vault.composeapp.generated.resources.sync_in_progress

@Composable
fun VaultHealthCard(
    health: VaultHealthSummary,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val offlinePercent =
        if (health.totalTracks > 0) {
            ((health.downloadedTracks * 100f) / health.totalTracks).toInt()
        } else {
            0
        }

    VaultCard(modifier = modifier.fillMaxWidth().testTag("vault_health_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.advanced_health_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            VaultStatusBadge(
                label = "$offlinePercent% VAULTED",
                tone = if (health.unavailableTracks > 0) VaultBadgeTone.QUEUED else VaultBadgeTone.VAULTED,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HealthKpiTile(
                label = stringResource(Res.string.advanced_health_playlists),
                value = health.totalPlaylists.toString(),
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            HealthKpiTile(
                label = stringResource(Res.string.advanced_health_tracks),
                value = health.totalTracks.toString(),
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            HealthKpiTile(
                label = stringResource(Res.string.advanced_health_vaulted),
                value = health.downloadedTracks.toString(),
                accent = semantics.vaulted,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HealthKpiTile(
                label = stringResource(Res.string.advanced_health_unavailable),
                value = health.unavailableTracks.toString(),
                accent =
                    if (health.unavailableTracks > 0) {
                        semantics.tombstoned
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.weight(1f),
            )
            HealthKpiTile(
                label = stringResource(Res.string.advanced_health_pending),
                value = health.pendingJobs.toString(),
                accent = if (health.pendingJobs > 0) semantics.queued else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HealthKpiTile(
                label = stringResource(Res.string.advanced_health_failed),
                value = health.failedJobs.toString(),
                accent =
                    if (health.failedJobs > 0) semantics.tombstoned else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            HealthKpiTile(
                label = stringResource(Res.string.advanced_health_paused),
                value = health.pausedJobs.toString(),
                accent = if (health.pausedJobs > 0) semantics.queued else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HealthKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            modifier
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (chrome.highContrast) {
                        Modifier.border(
                            chrome.borderWidth,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(VaultRadii.Small),
                        )
                    } else {
                        Modifier
                    },
                ).padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent),
            )
            Text(
                text = value,
                style = vaultMetricNumberStyle(sizeSp = 17f, weight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VaultPlaylistSyncCard(
    isSyncingPlaylist: Boolean,
    onOpenSyncSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("vault_playlist_sync_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.advanced_sync_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            VaultStatusBadge(
                label = if (isSyncingPlaylist) stringResource(Res.string.sync_in_progress) else "ADDITIVE",
                tone = if (isSyncingPlaylist) VaultBadgeTone.QUEUED else VaultBadgeTone.INFO,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.advanced_sync_card_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        VaultPrimaryButton(
            text =
                if (isSyncingPlaylist) {
                    stringResource(Res.string.sync_in_progress)
                } else {
                    stringResource(Res.string.advanced_sync_card_cta)
                },
            leadingGlyph = VaultIconGlyph.SYNC,
            isLoading = isSyncingPlaylist,
            enabled = !isSyncingPlaylist,
            onClick = onOpenSyncSheet,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("advanced_open_sync_sheet"),
        )
    }
}

@Composable
fun VaultMaintenanceCard(
    unavailableCount: Int,
    isHealingTracks: Boolean,
    onRunAutoHeal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("vault_maintenance_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.advanced_maintenance_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            VaultStatusBadge(
                label =
                    if (unavailableCount > 0) {
                        stringResource(Res.string.advanced_maintenance_unavailable_badge, unavailableCount)
                    } else {
                        stringResource(Res.string.advanced_maintenance_healthy_badge)
                    },
                tone = if (unavailableCount > 0) VaultBadgeTone.TOMBSTONED else VaultBadgeTone.VAULTED,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.advanced_maintenance_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isHealingTracks) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VaultRadii.Hairline)),
            )
        }
        Spacer(Modifier.height(12.dp))
        VaultPrimaryButton(
            text =
                if (isHealingTracks) {
                    stringResource(Res.string.advanced_maintenance_healing)
                } else {
                    stringResource(Res.string.advanced_maintenance_run_heal)
                },
            leadingGlyph = VaultIconGlyph.HEAL,
            isLoading = isHealingTracks,
            enabled = unavailableCount > 0 && !isHealingTracks,
            onClick = onRunAutoHeal,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("advanced_run_auto_heal"),
        )
    }
}
