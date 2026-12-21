package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultFeedbackBanner
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultTrackRow
import dev.yesandbox.ytmvault.ui.components.isTombstoned
import dev.yesandbox.ytmvault.ui.player.PlatformBackHandler
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.badge_tombstoned
import ytm_vault.composeapp.generated.resources.library_clear_search
import ytm_vault.composeapp.generated.resources.library_downloaded_recent
import ytm_vault.composeapp.generated.resources.library_empty_body
import ytm_vault.composeapp.generated.resources.library_empty_cta
import ytm_vault.composeapp.generated.resources.library_empty_title
import ytm_vault.composeapp.generated.resources.library_idle_pane_body
import ytm_vault.composeapp.generated.resources.library_idle_pane_title
import ytm_vault.composeapp.generated.resources.library_playlists_header
import ytm_vault.composeapp.generated.resources.library_search_empty_body
import ytm_vault.composeapp.generated.resources.library_search_empty_title
import ytm_vault.composeapp.generated.resources.library_search_results_header

@Composable
fun VaultScreen(
    uiState: VaultUiState,
    activeVideoId: String?,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current

    if (!isExpandedLayout && uiState.selectedPlaylist != null) {
        PlatformBackHandler { actions.onClosePlaylist() }
        PlaylistDetailView(
            playlist = uiState.selectedPlaylist,
            tracks = uiState.selectedPlaylistTracks,
            activeVideoId = activeVideoId,
            isExpandedLayout = false,
            isSyncingPlaylist = uiState.isSyncingPlaylist,
            isHealingTracks = uiState.isHealingTracks,
            healingVideoId = uiState.healingVideoId,
            statusMessage = uiState.vaultStatusMessage,
            bottomPadding = bottomPadding,
            actions = actions,
            modifier = modifier.fillMaxSize(),
        )
        return
    }

    if (isExpandedLayout) {
        Row(modifier = modifier.fillMaxSize()) {
            VaultOverviewColumn(
                uiState = uiState,
                activeVideoId = activeVideoId,
                bottomPadding = bottomPadding,
                actions = actions,
                modifier =
                    Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
            )
            VerticalDivider(
                thickness = chrome.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Box(
                modifier =
                    Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
            ) {
                val selected = uiState.selectedPlaylist
                if (selected != null) {
                    PlaylistDetailView(
                        playlist = selected,
                        tracks = uiState.selectedPlaylistTracks,
                        activeVideoId = activeVideoId,
                        isExpandedLayout = true,
                        isSyncingPlaylist = uiState.isSyncingPlaylist,
                        isHealingTracks = uiState.isHealingTracks,
                        healingVideoId = uiState.healingVideoId,
                        statusMessage = null,
                        bottomPadding = bottomPadding,
                        actions = actions,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                    ) {
                        VaultEmptyStateCard(
                            glyph = VaultIconGlyph.LIBRARY,
                            title = stringResource(Res.string.library_idle_pane_title),
                            body = stringResource(Res.string.library_idle_pane_body),
                        )
                    }
                }
            }
        }
    } else {
        VaultOverviewColumn(
            uiState = uiState,
            activeVideoId = activeVideoId,
            bottomPadding = bottomPadding,
            actions = actions,
            modifier = modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun VaultOverviewColumn(
    uiState: VaultUiState,
    activeVideoId: String?,
    bottomPadding: Dp,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
) {
    val displayedRecentTracks =
        remember(uiState.allTracks, uiState.isTombstoneFocusFilter) {
            if (uiState.isTombstoneFocusFilter) {
                uiState.allTracks.filter { it.isTombstoned }
            } else {
                uiState.allTracks.take(6)
            }
        }

    LazyColumn(
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "search_header", contentType = "header") {
            LibrarySearchHeader(
                query = uiState.vaultSearchQuery,
                onQueryChange = actions.onSearchQueryChange,
                onOpenSyncSheet = actions.onOpenSyncSheet,
            )
        }

        val statusMsg = uiState.vaultStatusMessage
        if (statusMsg != null) {
            item(key = "status_banner", contentType = "banner") {
                VaultFeedbackBanner(
                    message = statusMsg,
                    onDismiss = actions.onDismissStatus,
                )
            }
        }

        if (uiState.vaultSearchQuery.isNotBlank()) {
            item(key = "search_results_header", contentType = "section_title") {
                Spacer(Modifier.height(12.dp))
                Text(
                    text =
                        stringResource(
                            Res.string.library_search_results_header,
                            uiState.vaultSearchResults.size,
                        ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (uiState.vaultSearchResults.isEmpty()) {
                item(key = "search_empty", contentType = "empty") {
                    VaultEmptyStateCard(
                        glyph = VaultIconGlyph.SEARCH,
                        title = stringResource(Res.string.library_search_empty_title),
                        body = stringResource(Res.string.library_search_empty_body),
                        actionLabel = stringResource(Res.string.library_clear_search),
                        onAction = { actions.onSearchQueryChange("") },
                        isSecondaryAction = true,
                    )
                }
            } else {
                itemsIndexed(
                    items = uiState.vaultSearchResults,
                    key = { _, track -> "search_${track.videoId}" },
                    contentType = { _, _ -> "track_row" },
                ) { index, track ->
                    VaultTrackRow(
                        track = track,
                        isActive = track.videoId == activeVideoId,
                        onPlay = { actions.onPlayTracks(uiState.vaultSearchResults, index) },
                        onEnqueueDownload = { actions.onEnqueueDownload(track.videoId) },
                        onAutoHeal = { actions.onHealTrack(track.videoId) },
                        onManualReplace = { actions.onOpenManualReplace(track) },
                        onRemoveLocal = { actions.onRequestRemoveLocal(track) },
                        isHealing = uiState.isHealingTracks && uiState.healingVideoId == track.videoId,
                        isHealingAny = uiState.isHealingTracks,
                    )
                }
            }
        } else if (uiState.playlists.isEmpty() && uiState.allTracks.isEmpty()) {
            item(key = "vault_empty", contentType = "empty") {
                VaultEmptyStateCard(
                    glyph = VaultIconGlyph.VAULT,
                    title = stringResource(Res.string.library_empty_title),
                    body = stringResource(Res.string.library_empty_body),
                    actionLabel = stringResource(Res.string.library_empty_cta),
                    onAction = actions.onOpenSyncSheet,
                )
            }
        } else {
            if (uiState.playlists.isNotEmpty()) {
                item(key = "continue_listening", contentType = "continue_row") {
                    Spacer(Modifier.height(10.dp))
                    ContinueListeningRow(
                        playlists = uiState.playlists,
                        onOpenPlaylist = actions.onOpenPlaylist,
                    )
                }
            }

            if (uiState.healthSummary.unavailableTracks > 0) {
                item(key = "tombstone_chip", contentType = "chip") {
                    Spacer(Modifier.height(6.dp))
                    DiscreetTombstoneChip(
                        unavailableCount = uiState.healthSummary.unavailableTracks,
                        activeFilter = uiState.isTombstoneFocusFilter,
                        onClick = actions.onOpenTombstoneFilter,
                    )
                }
            }

            if (displayedRecentTracks.isNotEmpty()) {
                item(key = "recent_header", contentType = "section_title") {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text =
                            if (uiState.isTombstoneFocusFilter) {
                                stringResource(Res.string.badge_tombstoned)
                            } else {
                                stringResource(Res.string.library_downloaded_recent)
                            },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                itemsIndexed(
                    items = displayedRecentTracks,
                    key = { _, track -> "recent_${track.videoId}" },
                    contentType = { _, _ -> "track_row" },
                ) { index, track ->
                    VaultTrackRow(
                        track = track,
                        isActive = track.videoId == activeVideoId,
                        onPlay = { actions.onPlayTracks(displayedRecentTracks, index) },
                        onEnqueueDownload = { actions.onEnqueueDownload(track.videoId) },
                        onAutoHeal = { actions.onHealTrack(track.videoId) },
                        onManualReplace = { actions.onOpenManualReplace(track) },
                        onRemoveLocal = { actions.onRequestRemoveLocal(track) },
                        isHealing = uiState.isHealingTracks && uiState.healingVideoId == track.videoId,
                        isHealingAny = uiState.isHealingTracks,
                    )
                }
            }

            item(key = "playlists_header", contentType = "section_title") {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(Res.string.library_playlists_header),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            items(
                items = uiState.playlists,
                key = { playlist -> "playlist_${playlist.id}" },
                contentType = { "playlist_card" },
            ) { playlist ->
                PlaylistCard(
                    playlist = playlist,
                    isSelected = uiState.selectedPlaylist?.id == playlist.id,
                    isPinned = playlist.id in uiState.userPreferences.pinnedPlaylistIds,
                    onClick = { actions.onOpenPlaylist(playlist) },
                    onTogglePin = { actions.onTogglePinPlaylist(playlist) },
                )
            }
        }
    }
}
