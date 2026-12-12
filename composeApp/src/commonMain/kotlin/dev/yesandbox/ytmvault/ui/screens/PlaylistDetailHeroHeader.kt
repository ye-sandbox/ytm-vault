package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSectionChip
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_back_to_vault
import ytm_vault.composeapp.generated.resources.action_close_playlist
import ytm_vault.composeapp.generated.resources.action_heal_unavailable
import ytm_vault.composeapp.generated.resources.action_healing
import ytm_vault.composeapp.generated.resources.action_play_all
import ytm_vault.composeapp.generated.resources.action_sync_snapshot
import ytm_vault.composeapp.generated.resources.action_syncing_snapshot
import ytm_vault.composeapp.generated.resources.action_vault_missing
import ytm_vault.composeapp.generated.resources.playlist_last_synced

@Suppress("LongMethod", "LongParameterList")
@Composable
internal fun PlaylistDetailHeroHeader(
    playlist: Playlist,
    artworkFallbackPath: String?,
    trackCount: Int,
    vaultedCount: Int,
    tombstonedCount: Int,
    unvaultedTombstoneCount: Int,
    missingDownloadCount: Int,
    isSyncingPlaylist: Boolean,
    isHealingTracks: Boolean,
    isExpandedLayout: Boolean,
    onClosePlaylist: () -> Unit,
    onSyncSnapshot: () -> Unit,
    onToggleSyncMode: () -> Unit,
    onPlayAll: () -> Unit,
    onHealUnavailable: () -> Unit,
    onVaultMissing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val accentWash = MaterialTheme.colorScheme.primary.copy(alpha = if (chrome.isDark) 0.10f else 0.06f)
    val coverPath = playlist.coverLocalPath ?: artworkFallbackPath

    VaultCard(
        contentPadding = 16.dp,
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("playlist_detail_hero"),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (!chrome.highContrast) {
                            drawRect(
                                brush =
                                    Brush.linearGradient(
                                        colors = listOf(accentWash, Color.Transparent),
                                        start = Offset.Zero,
                                        end = Offset(size.width * 0.75f, size.height),
                                    ),
                            )
                        }
                    },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeroTopBarRow(
                isExpandedLayout = isExpandedLayout,
                canSyncSnapshot = !playlist.ytBrowseId.isNullOrBlank(),
                isSyncingPlaylist = isSyncingPlaylist,
                onClosePlaylist = onClosePlaylist,
                onSyncSnapshot = onSyncSnapshot,
            )

            if (isExpandedLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    TrackArtworkThumb(
                        coverPath = coverPath,
                        fallbackTitle = playlist.title,
                        size = 112.dp,
                        cornerRadius = VaultRadii.Medium,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HeroTitleAndDescription(playlist = playlist, maxDescLines = 2)
                        HeroMetaChipRow(
                            playlist = playlist,
                            trackCount = trackCount,
                            vaultedCount = vaultedCount,
                            tombstonedCount = tombstonedCount,
                            onToggleSyncMode = onToggleSyncMode,
                        )
                        HeroActionButtons(
                            isExpandedLayout = true,
                            hasTracks = trackCount > 0,
                            unvaultedTombstoneCount = unvaultedTombstoneCount,
                            missingDownloadCount = missingDownloadCount,
                            isHealingTracks = isHealingTracks,
                            onPlayAll = onPlayAll,
                            onHealUnavailable = onHealUnavailable,
                            onVaultMissing = onVaultMissing,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtworkThumb(
                        coverPath = coverPath,
                        fallbackTitle = playlist.title,
                        size = 92.dp,
                        cornerRadius = VaultRadii.Medium,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HeroTitleAndDescription(playlist = playlist, maxDescLines = 3)
                    }
                }
                HeroMetaChipRow(
                    playlist = playlist,
                    trackCount = trackCount,
                    vaultedCount = vaultedCount,
                    tombstonedCount = tombstonedCount,
                    onToggleSyncMode = onToggleSyncMode,
                )
                HeroActionButtons(
                    isExpandedLayout = false,
                    hasTracks = trackCount > 0,
                    unvaultedTombstoneCount = unvaultedTombstoneCount,
                    missingDownloadCount = missingDownloadCount,
                    isHealingTracks = isHealingTracks,
                    onPlayAll = onPlayAll,
                    onHealUnavailable = onHealUnavailable,
                    onVaultMissing = onVaultMissing,
                )
            }
        }
    }
}

@Composable
private fun HeroTopBarRow(
    isExpandedLayout: Boolean,
    canSyncSnapshot: Boolean,
    isSyncingPlaylist: Boolean,
    onClosePlaylist: () -> Unit,
    onSyncSnapshot: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isExpandedLayout) {
            IconButton(
                onClick = onClosePlaylist,
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("playlist_detail_back"),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.CLOSE,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = stringResource(Res.string.action_close_playlist),
                )
            }
        } else {
            TextButton(
                onClick = onClosePlaylist,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("playlist_detail_back"),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.CHEVRON_BACK,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.action_back_to_vault),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (canSyncSnapshot) {
            FilledTonalButton(
                onClick = onSyncSnapshot,
                enabled = !isSyncingPlaylist,
                shape = RoundedCornerShape(VaultRadii.Medium),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("playlist_sync_snapshot"),
            ) {
                if (isSyncingPlaylist) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.action_syncing_snapshot))
                } else {
                    VaultIcon(glyph = VaultIconGlyph.SYNC, size = 16.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.action_sync_snapshot))
                }
            }
        }
    }
}

@Composable
private fun HeroTitleAndDescription(
    playlist: Playlist,
    maxDescLines: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = playlist.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        playlist.description?.takeIf { it.isNotBlank() }?.let { desc ->
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = maxDescLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroMetaChipRow(
    playlist: Playlist,
    trackCount: Int,
    vaultedCount: Int,
    tombstonedCount: Int,
    onToggleSyncMode: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        VaultSectionChip(
            selected = playlist.syncMode == SyncMode.AUTO_OFFLINE,
            onClick = onToggleSyncMode,
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("playlist_sync_mode_chip"),
        ) {
            Text(playlist.syncMode.name, style = MaterialTheme.typography.labelSmall)
        }
        if (playlist.autoHealEnabled) {
            VaultStatusBadge(
                label = "AUTO-HEAL ON",
                tone = VaultBadgeTone.INFO,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        VaultStatusBadge(
            label = "$vaultedCount/$trackCount VAULTED",
            tone = VaultBadgeTone.VAULTED,
            modifier =
                Modifier
                    .align(Alignment.CenterVertically)
                    .testTag("playlist_vaulted_count"),
        )
        if (tombstonedCount > 0) {
            VaultStatusBadge(
                label = "$tombstonedCount TOMBSTONED",
                tone = VaultBadgeTone.TOMBSTONED,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        playlist.lastSyncedAt?.takeIf { it.isNotBlank() }?.let { syncedAt ->
            Text(
                text = stringResource(Res.string.playlist_last_synced, syncedAt.take(10)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroActionButtons(
    isExpandedLayout: Boolean,
    hasTracks: Boolean,
    unvaultedTombstoneCount: Int,
    missingDownloadCount: Int,
    isHealingTracks: Boolean,
    onPlayAll: () -> Unit,
    onHealUnavailable: () -> Unit,
    onVaultMissing: () -> Unit,
) {
    if (isExpandedLayout) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayAllButton(enabled = hasTracks, onClick = onPlayAll)
            if (unvaultedTombstoneCount > 0) {
                HealUnavailableButton(
                    count = unvaultedTombstoneCount,
                    isHealing = isHealingTracks,
                    onClick = onHealUnavailable,
                )
            }
            if (missingDownloadCount > 0) {
                VaultMissingButton(onClick = onVaultMissing)
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayAllButton(enabled = hasTracks, onClick = onPlayAll, modifier = Modifier.fillMaxWidth())
            if (unvaultedTombstoneCount > 0 || missingDownloadCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (unvaultedTombstoneCount > 0) {
                        HealUnavailableButton(
                            count = unvaultedTombstoneCount,
                            isHealing = isHealingTracks,
                            onClick = onHealUnavailable,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (missingDownloadCount > 0) {
                        VaultMissingButton(onClick = onVaultMissing, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayAllButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultPrimaryButton(onClick = onClick, enabled = enabled, modifier = modifier.testTag("playlist_play_all")) {
        VaultIcon(glyph = VaultIconGlyph.PLAY, size = 16.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(Res.string.action_play_all))
    }
}

@Composable
private fun HealUnavailableButton(
    count: Int,
    isHealing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current
    OutlinedButton(
        onClick = onClick,
        enabled = !isHealing,
        shape = RoundedCornerShape(VaultRadii.Medium),
        border = BorderStroke(chrome.borderWidth, semantics.tombstoned.copy(alpha = 0.6f)),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = semantics.tombstonedContainer,
                contentColor = semantics.tombstoned,
            ),
        modifier = modifier.defaultMinSize(48.dp, 48.dp).testTag("playlist_heal_unavailable"),
    ) {
        if (isHealing) {
            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
        } else {
            VaultIcon(glyph = VaultIconGlyph.HEAL, size = 16.dp, tint = semantics.tombstoned)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text =
                if (isHealing) {
                    stringResource(Res.string.action_healing)
                } else {
                    "${stringResource(Res.string.action_heal_unavailable)} ($count)"
                },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VaultMissingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultSecondaryButton(onClick = onClick, modifier = modifier.testTag("playlist_queue_missing")) {
        VaultIcon(glyph = VaultIconGlyph.DOWNLOAD, size = 16.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(Res.string.action_vault_missing),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
