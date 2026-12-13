package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.playlist_auto_heal_all
import ytm_vault.composeapp.generated.resources.playlist_download_missing
import ytm_vault.composeapp.generated.resources.playlist_healing_progress
import ytm_vault.composeapp.generated.resources.playlist_play_all
import ytm_vault.composeapp.generated.resources.playlist_sync_mode_auto
import ytm_vault.composeapp.generated.resources.playlist_sync_mode_manual
import ytm_vault.composeapp.generated.resources.playlist_sync_now
import ytm_vault.composeapp.generated.resources.playlist_syncing_snapshot

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistHeroActionCluster(
    playlist: Playlist,
    stats: PlaylistTrackStats,
    isSyncingPlaylist: Boolean,
    isHealingTracks: Boolean,
    onPlayAll: () -> Unit,
    onSyncSnapshot: () -> Unit,
    onToggleSyncMode: () -> Unit,
    onQueueMissing: () -> Unit,
    onHealAllUnavailable: () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val isAutoOffline = playlist.syncMode == SyncMode.AUTO_OFFLINE
    val canSyncSnapshot = !playlist.ytBrowseId.isNullOrBlank() && !isSyncingPlaylist

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VaultPrimaryButton(
            text = stringResource(Res.string.playlist_play_all),
            leadingGlyph = VaultIconGlyph.PLAY,
            enabled = stats.totalCount > 0,
            onClick = onPlayAll,
            modifier = Modifier.testTag("playlist_play_all_button"),
        )

        OutlinedButton(
            onClick = onSyncSnapshot,
            enabled = canSyncSnapshot,
            shape = RoundedCornerShape(VaultRadii.Medium),
            border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            colors =
                ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("playlist_sync_now_button"),
        ) {
            if (isSyncingPlaylist) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                VaultIcon(glyph = VaultIconGlyph.SYNC, contentDescription = null, size = 18.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text =
                    if (isSyncingPlaylist) {
                        stringResource(Res.string.playlist_syncing_snapshot)
                    } else {
                        stringResource(Res.string.playlist_sync_now)
                    },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }

        FilledTonalButton(
            onClick = onToggleSyncMode,
            shape = RoundedCornerShape(VaultRadii.Medium),
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor =
                        if (isAutoOffline) {
                            semantics.vaultedContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    contentColor = if (isAutoOffline) semantics.vaulted else MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("playlist_sync_mode_toggle"),
        ) {
            VaultIcon(
                glyph = if (isAutoOffline) VaultIconGlyph.CHECK_VERIFIED else VaultIconGlyph.SETTINGS,
                contentDescription = null,
                tint = if (isAutoOffline) semantics.vaulted else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 16.dp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text =
                    if (isAutoOffline) {
                        stringResource(Res.string.playlist_sync_mode_auto)
                    } else {
                        stringResource(Res.string.playlist_sync_mode_manual)
                    },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }

        if (stats.missingDownloadCount > 0) {
            VaultSecondaryButton(
                text = stringResource(Res.string.playlist_download_missing, stats.missingDownloadCount),
                leadingGlyph = VaultIconGlyph.DOWNLOAD,
                onClick = onQueueMissing,
                modifier = Modifier.testTag("playlist_download_missing_button"),
            )
        }

        if (stats.unvaultedTombstoneCount > 0) {
            FilledTonalButton(
                onClick = onHealAllUnavailable,
                enabled = !isHealingTracks,
                shape = RoundedCornerShape(VaultRadii.Medium),
                colors =
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = semantics.tombstonedContainer,
                        contentColor = semantics.tombstoned,
                    ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("playlist_heal_all_button"),
            ) {
                if (isHealingTracks) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = semantics.tombstoned,
                    )
                } else {
                    VaultIcon(
                        glyph = VaultIconGlyph.HEAL,
                        contentDescription = null,
                        tint = semantics.tombstoned,
                        size = 16.dp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text =
                        if (isHealingTracks) {
                            stringResource(Res.string.playlist_healing_progress)
                        } else {
                            stringResource(Res.string.playlist_auto_heal_all, stats.unvaultedTombstoneCount)
                        },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}
