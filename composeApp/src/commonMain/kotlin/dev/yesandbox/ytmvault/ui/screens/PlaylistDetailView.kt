package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultFeedbackBanner
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultTrackRow
import dev.yesandbox.ytmvault.ui.components.coverPath
import dev.yesandbox.ytmvault.ui.components.isTombstoned
import dev.yesandbox.ytmvault.ui.components.isVaulted
import dev.yesandbox.ytmvault.ui.player.PlatformBackHandler
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_sync_snapshot
import ytm_vault.composeapp.generated.resources.playlist_empty_body
import ytm_vault.composeapp.generated.resources.playlist_empty_title

@Suppress("LongMethod")
@Composable
fun PlaylistDetailView(
    playlist: Playlist,
    tracks: ImmutableList<Track>,
    replacementCandidates: ImmutableList<RemoteTrack>,
    isSyncingPlaylist: Boolean,
    isHealingTracks: Boolean,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
    activeVideoId: String? = null,
    statusMessage: String? = null,
) {
    if (!isExpandedLayout) {
        PlatformBackHandler(onBack = actions.onClosePlaylist)
    }

    var replacementTarget by remember(playlist.id) { mutableStateOf<Track?>(null) }
    var removalTarget by remember(playlist.id) { mutableStateOf<Track?>(null) }

    val trackStats =
        remember(tracks) {
            if (tracks.isEmpty()) {
                PlaylistTrackStats(
                    trackCount = 0,
                    vaultedCount = 0,
                    tombstonedCount = 0,
                    unvaultedTombstoneCount = 0,
                    missingDownloadCount = 0,
                    fallbackArtwork = null,
                )
            } else {
                PlaylistTrackStats(
                    trackCount = tracks.size,
                    vaultedCount = tracks.count { it.isVaulted },
                    tombstonedCount = tracks.count { it.isTombstoned },
                    unvaultedTombstoneCount = tracks.count { it.isTombstoned && !it.isVaulted },
                    missingDownloadCount = tracks.count { !it.isVaulted && !it.isTombstoned },
                    fallbackArtwork = tracks.firstOrNull { !it.coverPath.isNullOrBlank() }?.coverPath,
                )
            }
        }

    LazyColumn(
        modifier =
            modifier
                .fillMaxSize()
                .testTag("playlist_detail_list"),
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!isExpandedLayout && statusMessage != null) {
            item(key = "detail_status_banner", contentType = "feedback_banner") {
                VaultFeedbackBanner(
                    message = statusMessage,
                    onDismiss = actions.onDismissStatus,
                )
            }
        }

        item(key = "detail_header_${playlist.id}", contentType = "playlist_detail_header") {
            PlaylistDetailHeroHeader(
                playlist = playlist,
                artworkFallbackPath = trackStats.fallbackArtwork,
                trackCount = trackStats.trackCount,
                vaultedCount = trackStats.vaultedCount,
                tombstonedCount = trackStats.tombstonedCount,
                unvaultedTombstoneCount = trackStats.unvaultedTombstoneCount,
                missingDownloadCount = trackStats.missingDownloadCount,
                isSyncingPlaylist = isSyncingPlaylist,
                isHealingTracks = isHealingTracks,
                isExpandedLayout = isExpandedLayout,
                onClosePlaylist = actions.onClosePlaylist,
                onSyncSnapshot = { playlist.ytBrowseId?.let(actions.onSyncPlaylist) },
                onToggleSyncMode = { actions.onTogglePlaylistSyncMode(playlist.id) },
                onPlayAll = { actions.onPlayTracks(tracks, 0) },
                onHealUnavailable = actions.onHealAllUnavailable,
                onVaultMissing = { actions.onQueueMissingForPlaylist(playlist.id) },
            )
        }

        if (tracks.isEmpty()) {
            item(key = "detail_empty_${playlist.id}", contentType = "empty_state") {
                val canSyncNow = !playlist.ytBrowseId.isNullOrBlank() && !isSyncingPlaylist
                VaultEmptyStateCard(
                    icon = VaultIconGlyph.VAULT,
                    title = stringResource(Res.string.playlist_empty_title),
                    body = stringResource(Res.string.playlist_empty_body),
                    primaryActionLabel = if (canSyncNow) stringResource(Res.string.action_sync_snapshot) else null,
                    onPrimaryAction =
                        if (canSyncNow) {
                            { playlist.ytBrowseId?.let(actions.onSyncPlaylist) }
                        } else {
                            null
                        },
                    modifier = Modifier.testTag("playlist_detail_empty"),
                )
            }
        } else {
            itemsIndexed(
                items = tracks,
                key = { _, t -> t.videoId },
                contentType = { _, _ -> "playlist_track" },
            ) { index, track ->
                VaultTrackRow(
                    track = track,
                    activeVideoId = activeVideoId,
                    isHealing = isHealingTracks,
                    onClick = { actions.onPlayTracks(tracks, index) },
                    onEnqueueDownload = { actions.onEnqueueDownload(track.videoId) },
                    onHealTrack = { actions.onHealTrack(track.videoId) },
                    onBindManualReplacement = { replacementTarget = track },
                    onRemoveFromPlaylist = { removalTarget = track },
                )
            }
        }
    }

    replacementTarget?.let { target ->
        ManualReplacementSheet(
            track = target,
            candidates = replacementCandidates,
            isHealingTracks = isHealingTracks,
            isExpandedLayout = isExpandedLayout,
            onAutoHeal = {
                actions.onHealTrack(target.videoId)
                replacementTarget = null
            },
            onBindReplacement = { replacementVideoId ->
                actions.onBindManualReplacement(target.videoId, replacementVideoId)
                replacementTarget = null
            },
            onDismiss = { replacementTarget = null },
        )
    }

    removalTarget?.let { target ->
        LocalRemovalConfirmDialog(
            track = target,
            playlistTitle = playlist.title,
            onConfirmRemove = {
                actions.onRemoveTrackFromPlaylist(playlist.id, target.videoId)
                removalTarget = null
            },
            onDismiss = { removalTarget = null },
        )
    }
}

private data class PlaylistTrackStats(
    val trackCount: Int,
    val vaultedCount: Int,
    val tombstonedCount: Int,
    val unvaultedTombstoneCount: Int,
    val missingDownloadCount: Int,
    val fallbackArtwork: String?,
)
