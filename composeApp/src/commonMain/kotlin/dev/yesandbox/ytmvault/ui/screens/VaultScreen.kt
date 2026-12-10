package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.theme.vaultSemanticColors
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.VaultTrackRow

/**
 * Vault health overview, FTS5 track search, playlist browser, and immutable sync trigger.
 */
@Composable
fun VaultScreen(
    uiState: VaultUiState,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
) {
    val activePlaylist = uiState.selectedPlaylist
    if (activePlaylist != null) {
        PlaylistDetailContent(
            playlist = activePlaylist,
            tracks = uiState.selectedPlaylistTracks,
            actions = actions,
            modifier = modifier,
        )
        return
    }
    VaultOverviewList(
        uiState = uiState,
        actions = actions,
        modifier = modifier,
    )
}

@Composable
private fun VaultOverviewList(
    uiState: VaultUiState,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "health_card") { VaultHealthCard(health = uiState.health) }
        if (uiState.vaultStatusMessage != null) {
            item(key = "status_banner") {
                VaultStatusBanner(message = uiState.vaultStatusMessage, onDismiss = actions.onDismissStatus)
            }
        }
        item(key = "sync_bar") {
            VaultSyncBar(isSyncing = uiState.isSyncingPlaylist, onSyncPlaylist = actions.onSyncPlaylist)
        }
        item(key = "search_bar") {
            OutlinedTextField(
                value = uiState.vaultSearchQuery,
                onValueChange = actions.onSearchQueryChange,
                label = { Text("Search Vault (FTS5)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (uiState.vaultSearchQuery.isNotBlank()) {
            vaultSearchItems(uiState.vaultSearchResults, actions)
        } else {
            vaultPlaylistItems(uiState.playlists, actions.onOpenPlaylist)
        }
    }
}

private fun LazyListScope.vaultSearchItems(
    results: List<Track>,
    actions: VaultScreenActions,
) {
    item(key = "search_header") {
        Text(text = "Search Results (${results.size})", style = MaterialTheme.typography.titleMedium)
    }
    if (results.isEmpty()) {
        item(key = "search_empty") {
            VaultEmptyStateCard(
                title = "No matching tracks",
                subtitle = "Try another title, artist, or album keyword.",
            )
        }
    } else {
        itemsIndexed(items = results, key = { _, track -> "search_${track.videoId}" }) { index, track ->
            VaultTrackRow(
                track = track,
                onPlayClick = { actions.onPlayTracks(results, index) },
                onDownloadClick = { actions.onEnqueueDownload(track.videoId) },
            )
        }
    }
}

private fun LazyListScope.vaultPlaylistItems(
    playlists: List<Playlist>,
    onOpenPlaylist: (Playlist) -> Unit,
) {
    item(key = "playlists_header") {
        Text(text = "Playlists (${playlists.size})", style = MaterialTheme.typography.titleMedium)
    }
    if (playlists.isEmpty()) {
        item(key = "playlists_empty") {
            VaultEmptyStateCard(
                title = "Your vault is empty",
                subtitle = "Paste a YouTube Music playlist ID above or search in Explore to start archiving.",
            )
        }
    } else {
        items(items = playlists, key = { it.id }) { playlist ->
            PlaylistCard(playlist = playlist, onClick = { onOpenPlaylist(playlist) })
        }
    }
}

@Composable
private fun VaultStatusBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

@Composable
private fun VaultSyncBar(
    isSyncing: Boolean,
    onSyncPlaylist: (String) -> Unit,
) {
    var browseIdInput by rememberSaveable { mutableStateOf("") }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = browseIdInput,
            onValueChange = { browseIdInput = it },
            label = { Text("YouTube Playlist ID or URL") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = {
                onSyncPlaylist(browseIdInput)
                browseIdInput = ""
            },
            enabled = browseIdInput.isNotBlank() && !isSyncing,
            modifier = Modifier.defaultMinSize(minHeight = 52.dp),
        ) {
            Text(if (isSyncing) "Syncing..." else "Sync")
        }
    }
}

@Composable
private fun VaultHealthCard(
    health: VaultHealthSummary,
    modifier: Modifier = Modifier,
) {
    val semantic = vaultSemanticColors()
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Vault Health", style = MaterialTheme.typography.titleLarge)
                VaultStatusBadge(
                    label = "${health.downloadedTracks}/${health.totalTracks} OFFLINE",
                    containerColor = semantic.vaultedContainer,
                    contentColor = semantic.vaulted,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HealthMetric(label = "Playlists", value = health.totalPlaylists.toString())
                HealthMetric(label = "Vaulted", value = health.downloadedTracks.toString())
                HealthMetric(label = "Queued", value = health.pendingJobs.toString())
                HealthMetric(label = "Tombstones", value = health.unavailableTracks.toString())
            }
        }
    }
}

@Composable
private fun HealthMetric(
    label: String,
    value: String,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 68.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = playlist.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = playlist.description?.takeIf { it.isNotBlank() } ?: "Immutable offline snapshot",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            VaultStatusBadge(
                label = playlist.syncMode.name,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
