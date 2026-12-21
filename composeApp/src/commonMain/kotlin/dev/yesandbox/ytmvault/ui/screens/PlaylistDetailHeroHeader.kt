package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_navigate_back
import ytm_vault.composeapp.generated.resources.nav_library
import ytm_vault.composeapp.generated.resources.playlist_last_synced
import ytm_vault.composeapp.generated.resources.playlist_not_synced
import ytm_vault.composeapp.generated.resources.playlist_stat_missing
import ytm_vault.composeapp.generated.resources.playlist_stat_tombstoned
import ytm_vault.composeapp.generated.resources.playlist_stat_tracks
import ytm_vault.composeapp.generated.resources.playlist_stat_vaulted

@Composable
fun PlaylistDetailHeroHeader(
    playlist: Playlist,
    tracks: List<Track>,
    stats: PlaylistTrackStats,
    isExpandedLayout: Boolean,
    isSyncingPlaylist: Boolean,
    isHealingTracks: Boolean,
    onClosePlaylist: () -> Unit,
    onPlayAll: () -> Unit,
    onSyncSnapshot: () -> Unit,
    onToggleSyncMode: () -> Unit,
    onQueueMissing: () -> Unit,
    onHealAllUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coverFallbackTrack =
        remember(tracks) {
            tracks.firstOrNull { !it.localCoverPath.isNullOrBlank() || !it.thumbnailUrl.isNullOrBlank() }
        }
    val resolvedCoverUrl =
        remember(playlist.coverLocalPath, coverFallbackTrack) {
            playlist.coverLocalPath?.takeIf { it.isNotBlank() }
                ?: coverFallbackTrack?.localCoverPath?.takeIf { it.isNotBlank() }
                ?: coverFallbackTrack?.thumbnailUrl?.takeIf { it.isNotBlank() }
        }
    val resolvedCoverResKey =
        remember(playlist.coverResKey, tracks) {
            playlist.coverResKey.ifBlank { tracks.firstOrNull()?.coverResKey ?: "synth_archive" }
        }
    val lastSyncedLabel =
        remember(playlist.lastSyncedAt) {
            playlist.lastSyncedAt?.takeIf { it.isNotBlank() }?.take(10)
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (!isExpandedLayout) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.offset(x = (-12).dp),
            ) {
                IconButton(
                    onClick = onClosePlaylist,
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("playlist_detail_back"),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.BACK,
                        contentDescription = stringResource(Res.string.cd_navigate_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 20.dp,
                    )
                }
                Text(
                    text = stringResource(Res.string.nav_library),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (isExpandedLayout) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TrackArtworkThumb(
                    coverResKey = resolvedCoverResKey,
                    thumbnailUrl = resolvedCoverUrl,
                    size = 112.dp,
                    contentDescription = null,
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    PlaylistMetaTextBlock(playlist = playlist, lastSyncedLabel = lastSyncedLabel)
                    PlaylistHeroActionCluster(
                        playlist = playlist,
                        stats = stats,
                        isSyncingPlaylist = isSyncingPlaylist,
                        isHealingTracks = isHealingTracks,
                        onPlayAll = onPlayAll,
                        onSyncSnapshot = onSyncSnapshot,
                        onToggleSyncMode = onToggleSyncMode,
                        onQueueMissing = onQueueMissing,
                        onHealAllUnavailable = onHealAllUnavailable,
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TrackArtworkThumb(
                    coverResKey = resolvedCoverResKey,
                    thumbnailUrl = resolvedCoverUrl,
                    size = 88.dp,
                    contentDescription = null,
                )
                PlaylistMetaTextBlock(
                    playlist = playlist,
                    lastSyncedLabel = lastSyncedLabel,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        ArchivalHealthStrip(stats = stats)

        if (!isExpandedLayout) {
            PlaylistHeroActionCluster(
                playlist = playlist,
                stats = stats,
                isSyncingPlaylist = isSyncingPlaylist,
                isHealingTracks = isHealingTracks,
                onPlayAll = onPlayAll,
                onSyncSnapshot = onSyncSnapshot,
                onToggleSyncMode = onToggleSyncMode,
                onQueueMissing = onQueueMissing,
                onHealAllUnavailable = onHealAllUnavailable,
            )
        }
    }
}

@Composable
private fun PlaylistMetaTextBlock(
    playlist: Playlist,
    lastSyncedLabel: String?,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        Text(
            text = playlist.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val description = playlist.description?.takeIf { it.isNotBlank() }
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text =
                if (lastSyncedLabel != null) {
                    stringResource(Res.string.playlist_last_synced, lastSyncedLabel)
                } else {
                    stringResource(Res.string.playlist_not_synced)
                },
            style = vaultMetricNumberStyle(sizeSp = 11f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ArchivalHealthStrip(
    stats: PlaylistTrackStats,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(
                    chrome.borderWidth,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(VaultRadii.Medium),
                ).padding(horizontal = 10.dp, vertical = 12.dp)
                .testTag("playlist_health_strip"),
    ) {
        HealthStatCell(
            stringResource(Res.string.playlist_stat_tracks),
            stats.totalCount,
            MaterialTheme.colorScheme.onSurface,
            Modifier.weight(1f),
        )
        HealthStripDivider()
        HealthStatCell(
            stringResource(Res.string.playlist_stat_vaulted),
            stats.vaultedCount,
            semantics.vaulted,
            Modifier.weight(1f),
        )
        HealthStripDivider()
        HealthStatCell(
            stringResource(Res.string.playlist_stat_missing),
            stats.missingDownloadCount,
            if (stats.missingDownloadCount > 0) semantics.queued else MaterialTheme.colorScheme.onSurfaceVariant,
            Modifier.weight(1f),
        )
        HealthStripDivider()
        HealthStatCell(
            stringResource(Res.string.playlist_stat_tombstoned),
            stats.tombstonedCount,
            if (stats.tombstonedCount > 0) semantics.tombstoned else MaterialTheme.colorScheme.onSurfaceVariant,
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun HealthStripDivider() {
    Box(
        modifier =
            Modifier
                .width(1.dp)
                .height(28.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    )
}

@Composable
private fun HealthStatCell(
    label: String,
    value: Int,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier) {
        Text(
            value.toString(),
            style = vaultMetricNumberStyle(18f, FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
