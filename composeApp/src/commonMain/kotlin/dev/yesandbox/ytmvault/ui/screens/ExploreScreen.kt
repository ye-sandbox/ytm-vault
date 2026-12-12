package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultFrostedChrome
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSkeletonRow
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.formatDuration
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.explore_action_retry
import ytm_vault.composeapp.generated.resources.explore_action_search
import ytm_vault.composeapp.generated.resources.explore_clear_search
import ytm_vault.composeapp.generated.resources.explore_empty_body
import ytm_vault.composeapp.generated.resources.explore_empty_title
import ytm_vault.composeapp.generated.resources.explore_loading_cd
import ytm_vault.composeapp.generated.resources.explore_results_header
import ytm_vault.composeapp.generated.resources.explore_row_play_cd
import ytm_vault.composeapp.generated.resources.explore_search_placeholder
import ytm_vault.composeapp.generated.resources.explore_sync_helper_note
import ytm_vault.composeapp.generated.resources.player_badge_playing
import ytm_vault.composeapp.generated.resources.player_badge_stream
import androidx.compose.foundation.lazy.grid.items as gridItems

private val ExploreExpandedThreshold = 720.dp
private val ExploreMaxSearchWidth = 720.dp
private const val EXPLORE_SKELETON_COUNT = 6

@Composable
fun ExploreScreen(
    uiState: VaultUiState,
    bottomPadding: Dp,
    onUpdateQuery: (String) -> Unit,
    onSearch: () -> Unit,
    onPlayRemoteTrack: (RemoteTrack) -> Unit,
    modifier: Modifier = Modifier,
    activePlayingVideoId: String? = null,
    isExpandedLayout: Boolean = false,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val canSearch = uiState.exploreQuery.isNotBlank() && !uiState.isSearchingExplore
    val submitSearch = {
        if (canSearch) {
            keyboardController?.hide()
            onSearch()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useExpandedGrid = isExpandedLayout || maxWidth >= ExploreExpandedThreshold
        val horizontalPadding = if (useExpandedGrid) 20.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            ExploreSearchHeader(
                query = uiState.exploreQuery,
                isSearching = uiState.isSearchingExplore,
                canSearch = canSearch,
                constrainSearchWidth = useExpandedGrid,
                horizontalPadding = horizontalPadding,
                onQueryChange = onUpdateQuery,
                onSearch = submitSearch,
            )

            if (useExpandedGrid) {
                ExploreExpandedContent(
                    uiState = uiState,
                    activePlayingVideoId = activePlayingVideoId,
                    bottomPadding = bottomPadding,
                    horizontalPadding = horizontalPadding,
                    onRetry = onSearch,
                    onPlayRemoteTrack = onPlayRemoteTrack,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                ExploreCompactContent(
                    uiState = uiState,
                    activePlayingVideoId = activePlayingVideoId,
                    bottomPadding = bottomPadding,
                    horizontalPadding = horizontalPadding,
                    onRetry = onSearch,
                    onPlayRemoteTrack = onPlayRemoteTrack,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun ExploreSearchHeader(
    query: String,
    isSearching: Boolean,
    canSearch: Boolean,
    constrainSearchWidth: Boolean,
    horizontalPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultFrostedChrome(
        bottomBorder = true,
        modifier = modifier.fillMaxWidth().testTag("explore_search_header"),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (constrainSearchWidth) {
                                Modifier.widthIn(max = ExploreMaxSearchWidth)
                            } else {
                                Modifier
                            },
                        ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(Res.string.explore_search_placeholder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadii.Medium),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        leadingIcon = {
                            VaultIcon(
                                glyph = VaultIconGlyph.SEARCH,
                                size = 18.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier =
                                        Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("explore_clear_search"),
                                ) {
                                    VaultIcon(
                                        glyph = VaultIconGlyph.CLOSE,
                                        size = 16.dp,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        contentDescription = stringResource(Res.string.explore_clear_search),
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                        modifier =
                            Modifier
                                .weight(1f)
                                .onPreviewKeyEvent { keyEvent ->
                                    val isEnter = keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter
                                    if (isEnter && keyEvent.type == KeyEventType.KeyUp) {
                                        onSearch()
                                        true
                                    } else {
                                        false
                                    }
                                }.testTag("explore_search_input"),
                    )

                    VaultPrimaryButton(
                        onClick = onSearch,
                        enabled = canSearch,
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("explore_search_button"),
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(text = stringResource(Res.string.explore_action_search))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.SYNC,
                        size = 13.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(Res.string.explore_sync_helper_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("explore_sync_helper_note"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreCompactContent(
    uiState: VaultUiState,
    activePlayingVideoId: String?,
    bottomPadding: Dp,
    horizontalPadding: Dp,
    onRetry: () -> Unit,
    onPlayRemoteTrack: (RemoteTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseAlpha = rememberSkeletonPulseAlpha(isAnimating = uiState.isSearchingExplore)

    LazyColumn(
        modifier = modifier.testTag("explore_list"),
        contentPadding =
            PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 12.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        uiState.exploreError?.let { errorMessage ->
            item(key = "explore_error", contentType = "explore_error") {
                ExploreErrorBanner(
                    message = errorMessage,
                    onRetry = onRetry,
                )
            }
        }

        when {
            uiState.isSearchingExplore -> {
                items(
                    count = EXPLORE_SKELETON_COUNT,
                    key = { index -> "explore_skeleton_$index" },
                    contentType = { "explore_skeleton" },
                ) { index ->
                    ExploreSkeletonCard(
                        pulseAlpha = pulseAlpha,
                        modifier = Modifier.testTag("explore_skeleton_$index"),
                    )
                }
            }

            uiState.exploreResults.isEmpty() && uiState.exploreError == null -> {
                item(key = "explore_idle_empty", contentType = "explore_empty") {
                    ExploreEmptyState(modifier = Modifier.padding(top = 8.dp))
                }
            }

            uiState.exploreResults.isNotEmpty() -> {
                item(key = "explore_results_header", contentType = "section_header") {
                    ExploreResultsHeader(count = uiState.exploreResults.size)
                }
                items(
                    items = uiState.exploreResults,
                    key = { it.videoId },
                    contentType = { "remote_track" },
                ) { track ->
                    RemoteTrackRow(
                        track = track,
                        isPlaying = activePlayingVideoId != null && activePlayingVideoId == track.videoId,
                        onClick = { onPlayRemoteTrack(track) },
                    )
                }
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun ExploreExpandedContent(
    uiState: VaultUiState,
    activePlayingVideoId: String?,
    bottomPadding: Dp,
    horizontalPadding: Dp,
    onRetry: () -> Unit,
    onPlayRemoteTrack: (RemoteTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseAlpha = rememberSkeletonPulseAlpha(isAnimating = uiState.isSearchingExplore)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.testTag("explore_grid"),
        contentPadding =
            PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 16.dp,
                bottom = bottomPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        uiState.exploreError?.let { errorMessage ->
            item(
                key = "explore_error",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "explore_error",
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ExploreErrorBanner(
                        message = errorMessage,
                        onRetry = onRetry,
                        modifier = Modifier.widthIn(max = ExploreMaxSearchWidth),
                    )
                }
            }
        }

        when {
            uiState.isSearchingExplore -> {
                items(
                    count = EXPLORE_SKELETON_COUNT,
                    key = { index -> "explore_skeleton_$index" },
                    contentType = { "explore_skeleton" },
                ) { index ->
                    ExploreSkeletonCard(
                        pulseAlpha = pulseAlpha,
                        modifier = Modifier.testTag("explore_skeleton_$index"),
                    )
                }
            }

            uiState.exploreResults.isEmpty() && uiState.exploreError == null -> {
                item(
                    key = "explore_idle_empty",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "explore_empty",
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExploreEmptyState(modifier = Modifier.widthIn(max = 560.dp))
                    }
                }
            }

            uiState.exploreResults.isNotEmpty() -> {
                item(
                    key = "explore_results_header",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "section_header",
                ) {
                    ExploreResultsHeader(count = uiState.exploreResults.size)
                }
                gridItems(
                    items = uiState.exploreResults,
                    key = { it.videoId },
                    contentType = { "remote_track" },
                ) { track ->
                    RemoteTrackRow(
                        track = track,
                        isPlaying = activePlayingVideoId != null && activePlayingVideoId == track.videoId,
                        onClick = { onPlayRemoteTrack(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreResultsHeader(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(Res.string.explore_results_header, count),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            modifier
                .padding(top = 2.dp, bottom = 2.dp)
                .testTag("explore_results_header"),
    )
}

@Composable
private fun ExploreEmptyState(modifier: Modifier = Modifier) {
    VaultEmptyStateCard(
        icon = VaultIconGlyph.EXPLORE,
        title = stringResource(Res.string.explore_empty_title),
        body = stringResource(Res.string.explore_empty_body),
        modifier = modifier.testTag("explore_empty_state"),
    )
}

@Composable
private fun ExploreErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    VaultCard(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("explore_error_banner"),
        containerColor = MaterialTheme.colorScheme.errorContainer,
        borderColor =
            MaterialTheme.colorScheme.error.copy(
                alpha = if (chrome.highContrast) 0.92f else 0.45f,
            ),
        shape = RoundedCornerShape(VaultRadii.Medium),
        contentPadding = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.WARNING,
                size = 18.dp,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onRetry,
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("explore_retry_button"),
            ) {
                Text(
                    text = stringResource(Res.string.explore_action_retry),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
private fun ExploreSkeletonCard(
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val loadingCd = stringResource(Res.string.explore_loading_cd)
    VaultCard(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = loadingCd },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(VaultRadii.Medium),
        contentPadding = 12.dp,
    ) {
        VaultSkeletonRow(
            modifier = Modifier.alpha(pulseAlpha),
        )
    }
}

@Suppress("LongMethod")
@Composable
private fun RemoteTrackRow(
    track: RemoteTrack,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current
    val artistsLabel = remember(track.artists) { track.artists.joinToString(", ").ifBlank { "Unknown Artist" } }
    val formattedDuration = remember(track.durationSec) { formatDuration(track.durationSec) }
    val subtitle =
        remember(artistsLabel, track.album) {
            if (!track.album.isNullOrBlank()) "$artistsLabel · ${track.album}" else artistsLabel
        }
    val playRowDescription =
        stringResource(
            Res.string.explore_row_play_cd,
            track.title,
            artistsLabel,
            formattedDuration,
        )

    VaultCard(
        onClick = onClick,
        containerColor = if (isPlaying) semantics.selected else MaterialTheme.colorScheme.surfaceContainer,
        borderColor = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        shape = RoundedCornerShape(VaultRadii.Medium),
        contentPadding = 12.dp,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = playRowDescription
                }.testTag("remote_track_${track.videoId}"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtworkThumb(
                coverPath = track.thumbnailUrl,
                fallbackTitle = track.title,
                size = 48.dp,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultStatusBadge(
                        label = stringResource(Res.string.player_badge_stream),
                        tone = VaultBadgeTone.NEUTRAL,
                    )
                    if (isPlaying) {
                        VaultStatusBadge(
                            label = stringResource(Res.string.player_badge_playing),
                            tone = VaultBadgeTone.INFO,
                        )
                    }
                    Text(
                        text = formattedDuration,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("play_remote_${track.videoId}"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color =
                        if (isPlaying) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    border =
                        BorderStroke(
                            width = chrome.borderWidth,
                            color =
                                if (isPlaying) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                        ),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        VaultIcon(
                            glyph = VaultIconGlyph.PLAY,
                            size = 16.dp,
                            tint =
                                if (isPlaying) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberSkeletonPulseAlpha(isAnimating: Boolean): Float {
    if (!isAnimating) return 0.82f

    val transition = rememberInfiniteTransition(label = "explore_skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.52f,
        targetValue = 0.96f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = VaultMotion.TablynEaseInOut),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "explore_skeleton_alpha",
    )
    return alpha
}
