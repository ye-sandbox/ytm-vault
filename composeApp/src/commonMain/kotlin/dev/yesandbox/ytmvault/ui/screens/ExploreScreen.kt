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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.PlayIcon
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.formatDurationSec

/**
 * YouTube Music search and instant stream playback screen backed by `YouTubeMediaProvider`.
 */
@Composable
fun ExploreScreen(
    uiState: VaultUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPlayRemoteTrack: (RemoteTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "explore_search") {
            ExploreSearchBar(
                query = uiState.exploreQuery,
                isSearching = uiState.isSearchingExplore,
                onQueryChange = onQueryChange,
                onSearch = onSearch,
            )
        }
        if (uiState.exploreError != null) {
            item(key = "explore_error") {
                ExploreErrorBanner(message = uiState.exploreError)
            }
        }
        if (uiState.exploreResults.isEmpty()) {
            item(key = "explore_empty") {
                VaultEmptyStateCard(
                    title = "Explore YouTube Music",
                    subtitle =
                        "Search songs, albums, or artists to stream immediately or sync playlists " +
                            "into your immutable offline vault.",
                )
            }
        } else {
            items(items = uiState.exploreResults, key = { it.videoId }) { track ->
                RemoteTrackRow(track = track, onPlayClick = { onPlayRemoteTrack(track) })
            }
        }
    }
}

@Composable
private fun ExploreSearchBar(
    query: String,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("Search YouTube Music") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = onSearch,
            enabled = query.isNotBlank() && !isSearching,
            modifier = Modifier.defaultMinSize(minHeight = 52.dp),
        ) {
            Text(if (isSearching) "..." else "Search")
        }
    }
}

@Composable
private fun ExploreErrorBanner(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        )
    }
}

@Composable
private fun RemoteTrackRow(
    track: RemoteTrack,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .clickable(onClick = onPlayClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackArtworkThumb(
                localCoverPath = null,
                thumbnailUrl = track.thumbnailUrl,
                title = track.title,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        buildString {
                            append(track.artists.joinToString(", ").ifBlank { "Unknown Artist" })
                            if (track.durationSec > 0) {
                                append(" · ")
                                append(formatDurationSec(track.durationSec))
                            }
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PlayIcon(tint = MaterialTheme.colorScheme.primary)
        }
    }
}
