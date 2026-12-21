@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultFeedbackBanner
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultTrackRow
import dev.yesandbox.ytmvault.ui.components.isTombstoned
import dev.yesandbox.ytmvault.ui.components.isVaulted
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.playlist_empty_body
import ytm_vault.composeapp.generated.resources.playlist_empty_title
import ytm_vault.composeapp.generated.resources.playlist_sync_now

@Immutable
data class PlaylistTrackStats(
    val totalCount: Int,
    val vaultedCount: Int,
    val missingDownloadCount: Int,
    val tombstonedCount: Int,
    val unvaultedTombstoneCount: Int,
)

fun computePlaylistTrackStats(tracks: List<Track>): PlaylistTrackStats {
    var vaulted = 0
    var missing = 0
    var tombstoned = 0
    var unvaultedTombstoned = 0
    for (track in tracks) {
        if (track.isVaulted) vaulted++
        if (track.isTombstoned) {
            tombstoned++
            if (!track.isVaulted) unvaultedTombstoned++
        } else if (!track.isVaulted) {
            missing++
        }
    }
    return PlaylistTrackStats(
        totalCount = tracks.size,
        vaultedCount = vaulted,
        missingDownloadCount = missing,
        tombstonedCount = tombstoned,
        unvaultedTombstoneCount = unvaultedTombstoned,
    )
}

@Composable
fun PlaylistDetailView(
    playlist: Playlist,
    tracks: List<Track>,
    activeVideoId: String?,
    isExpandedLayout: Boolean,
    isSyncingPlaylist: Boolean,
    isHealingTracks: Boolean,
    healingVideoId: String?,
    statusMessage: String?,
    bottomPadding: Dp,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
) {
    val stats = remember(tracks) { computePlaylistTrackStats(tracks) }

    LazyColumn(
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (!isExpandedLayout && !statusMessage.isNullOrBlank()) {
            item(key = "detail_status_banner", contentType = "banner") {
                VaultFeedbackBanner(
                    message = statusMessage,
                    onDismiss = actions.onDismissStatus,
                )
            }
        }

        item(key = "detail_hero_header", contentType = "hero_header") {
            PlaylistDetailHeroHeader(
                playlist = playlist,
                tracks = tracks,
                stats = stats,
                isExpandedLayout = isExpandedLayout,
                isSyncingPlaylist = isSyncingPlaylist,
                isHealingTracks = isHealingTracks,
                onClosePlaylist = actions.onClosePlaylist,
                onPlayAll = { actions.onPlayTracks(tracks, 0) },
                onSyncSnapshot = { actions.onSyncPlaylistNow(playlist) },
                onToggleSyncMode = { actions.onTogglePlaylistSyncMode(playlist.id) },
                onQueueMissing = { actions.onDownloadMissingForPlaylist(playlist.id) },
                onHealAllUnavailable = { actions.onHealAllInPlaylist(playlist.id) },
            )
            Spacer(Modifier.height(10.dp))
        }

        if (tracks.isEmpty()) {
            item(key = "playlist_empty_state", contentType = "empty_state") {
                val canSync = !playlist.ytBrowseId.isNullOrBlank() && !isSyncingPlaylist
                VaultEmptyStateCard(
                    glyph = VaultIconGlyph.VAULT,
                    title = stringResource(Res.string.playlist_empty_title),
                    body = stringResource(Res.string.playlist_empty_body),
                    actionLabel = if (canSync) stringResource(Res.string.playlist_sync_now) else null,
                    onAction =
                        if (canSync) {
                            { actions.onSyncPlaylistNow(playlist) }
                        } else {
                            null
                        },
                )
            }
        } else {
            itemsIndexed(
                items = tracks,
                key = { _, t -> t.videoId },
                contentType = { _, _ -> "playlist_track" },
            ) { index, track ->
                val isTrackHealing =
                    isHealingTracks &&
                        (
                            healingVideoId == null &&
                                track.isTombstoned &&
                                !track.isVaulted ||
                                healingVideoId == track.videoId
                        )
                VaultTrackRow(
                    track = track,
                    isActive = track.videoId == activeVideoId,
                    onPlay = { actions.onPlayTracks(tracks, index) },
                    onEnqueueDownload = { actions.onEnqueueDownload(track.videoId) },
                    onAutoHeal = { actions.onHealTrack(track.videoId) },
                    onManualReplace = { actions.onOpenManualReplace(track) },
                    onRemoveLocal = { actions.onRequestRemoveLocal(track) },
                    isHealing = isTrackHealing,
                    isHealingAny = isHealingTracks,
                )
            }
        }
    }
}
