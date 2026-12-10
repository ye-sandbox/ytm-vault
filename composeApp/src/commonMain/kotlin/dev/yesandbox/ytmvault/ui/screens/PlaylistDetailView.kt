package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultTrackRow

/**
 * Playlist track listing with Play All, Sync Snapshot, and per-track download actions.
 */
@Composable
fun PlaylistDetailContent(
    playlist: Playlist,
    tracks: List<Track>,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "detail_header") {
            PlaylistDetailHeader(
                playlist = playlist,
                trackCount = tracks.size,
                onBack = actions.onClosePlaylist,
                onSync = { playlist.ytBrowseId?.let(actions.onSyncPlaylist) },
                onPlayAll = { actions.onPlayTracks(tracks, 0) },
            )
        }
        if (tracks.isEmpty()) {
            item(key = "detail_empty") {
                VaultEmptyStateCard(
                    title = "No tracks in playlist",
                    subtitle = "Sync this playlist or import tracks to populate it.",
                )
            }
        } else {
            itemsIndexed(items = tracks, key = { _, track -> track.videoId }) { index, track ->
                VaultTrackRow(
                    track = track,
                    onPlayClick = { actions.onPlayTracks(tracks, index) },
                    onDownloadClick = { actions.onEnqueueDownload(track.videoId) },
                )
            }
        }
    }
}

@Composable
private fun PlaylistDetailHeader(
    playlist: Playlist,
    trackCount: Int,
    onBack: () -> Unit,
    onSync: () -> Unit,
    onPlayAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("← Back to Vault")
            }
            if (playlist.ytBrowseId != null) {
                FilledTonalButton(onClick = onSync, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text("Sync Snapshot")
                }
            }
        }
        Text(text = playlist.title, style = MaterialTheme.typography.headlineMedium)
        Button(
            onClick = onPlayAll,
            enabled = trackCount > 0,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text("Play All ($trackCount)")
        }
    }
}
