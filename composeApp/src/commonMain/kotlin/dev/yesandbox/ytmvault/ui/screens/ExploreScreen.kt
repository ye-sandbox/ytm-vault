package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.ui.ExploreScreenActions
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.explore_results_header
import androidx.compose.foundation.lazy.grid.items as gridItems

private const val EXPLORE_SKELETON_COUNT = 6

@Composable
fun ExploreScreen(
    query: String,
    results: List<RemoteTrack>,
    isSearchingExplore: Boolean,
    exploreError: String?,
    activePlayingVideoId: String?,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: ExploreScreenActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        ExploreSearchHeader(
            query = query,
            isSearchingExplore = isSearchingExplore,
            isExpandedLayout = isExpandedLayout,
            onQueryChange = actions.onUpdateExploreQuery,
            onSearch = actions.onSearchExplore,
        )

        if (isExpandedLayout) {
            ExploreExpandedContent(
                results = results,
                isSearchingExplore = isSearchingExplore,
                exploreError = exploreError,
                activePlayingVideoId = activePlayingVideoId,
                bottomPadding = bottomPadding,
                onRetry = actions.onSearchExplore,
                onPlayRemoteTrack = actions.onPlayRemoteTrack,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            )
        } else {
            ExploreCompactContent(
                results = results,
                isSearchingExplore = isSearchingExplore,
                exploreError = exploreError,
                activePlayingVideoId = activePlayingVideoId,
                bottomPadding = bottomPadding,
                onRetry = actions.onSearchExplore,
                onPlayRemoteTrack = actions.onPlayRemoteTrack,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ExploreCompactContent(
    results: List<RemoteTrack>,
    isSearchingExplore: Boolean,
    exploreError: String?,
    activePlayingVideoId: String?,
    bottomPadding: Dp,
    onRetry: () -> Unit,
    onPlayRemoteTrack: (RemoteTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseAlpha = if (isSearchingExplore) rememberSkeletonPulseAlpha() else 1f

    LazyColumn(
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("explore_compact_list"),
    ) {
        if (exploreError != null) {
            item(key = "explore_error", contentType = "error") {
                ExploreErrorBanner(message = exploreError, onRetry = onRetry)
            }
        }

        if (isSearchingExplore) {
            items(
                count = EXPLORE_SKELETON_COUNT,
                key = { idx -> "explore_skel_$idx" },
                contentType = { "skeleton" },
            ) {
                ExploreSkeletonCard(pulseAlpha = pulseAlpha)
            }
        } else if (results.isNotEmpty()) {
            item(key = "explore_results_count", contentType = "section_header") {
                ExploreResultsCountHeader(count = results.size)
            }
            items(
                items = results,
                key = { it.videoId },
                contentType = { "remote_track" },
            ) { track ->
                RemoteTrackRow(
                    track = track,
                    isPlaying = track.videoId == activePlayingVideoId,
                    onPlay = { onPlayRemoteTrack(track) },
                )
            }
        } else if (exploreError == null) {
            item(key = "explore_empty", contentType = "empty") {
                ExploreEmptyState()
            }
        }
    }
}

@Composable
private fun ExploreExpandedContent(
    results: List<RemoteTrack>,
    isSearchingExplore: Boolean,
    exploreError: String?,
    activePlayingVideoId: String?,
    bottomPadding: Dp,
    onRetry: () -> Unit,
    onPlayRemoteTrack: (RemoteTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseAlpha = if (isSearchingExplore) rememberSkeletonPulseAlpha() else 1f

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding =
            PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = bottomPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("explore_expanded_grid"),
    ) {
        if (exploreError != null) {
            item(
                key = "explore_error",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "error",
            ) {
                ExploreErrorBanner(message = exploreError, onRetry = onRetry)
            }
        }

        if (isSearchingExplore) {
            items(
                count = EXPLORE_SKELETON_COUNT,
                key = { idx -> "explore_skel_$idx" },
                contentType = { "skeleton" },
            ) {
                ExploreSkeletonCard(pulseAlpha = pulseAlpha)
            }
        } else if (results.isNotEmpty()) {
            item(
                key = "explore_results_count",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "section_header",
            ) {
                ExploreResultsCountHeader(count = results.size)
            }
            gridItems(
                items = results,
                key = { it.videoId },
                contentType = { "remote_track" },
            ) { track ->
                RemoteTrackRow(
                    track = track,
                    isPlaying = track.videoId == activePlayingVideoId,
                    onPlay = { onPlayRemoteTrack(track) },
                )
            }
        } else if (exploreError == null) {
            item(
                key = "explore_empty",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty",
            ) {
                ExploreEmptyState()
            }
        }
    }
}

@Composable
private fun ExploreResultsCountHeader(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(Res.string.explore_results_header, count),
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.testTag("explore_results_header"),
    )
}
