package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.ui.VaultScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultFeedbackBanner
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultTrackRow
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_clear_search
import ytm_vault.composeapp.generated.resources.action_sync_first_playlist
import ytm_vault.composeapp.generated.resources.search_empty_body
import ytm_vault.composeapp.generated.resources.search_empty_title
import ytm_vault.composeapp.generated.resources.select_playlist_hint_body
import ytm_vault.composeapp.generated.resources.select_playlist_hint_title
import ytm_vault.composeapp.generated.resources.vault_empty_body
import ytm_vault.composeapp.generated.resources.vault_empty_title

@Composable
fun VaultScreen(
    uiState: VaultUiState,
    activeVideoId: String?,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: VaultScreenActions,
    modifier: Modifier = Modifier,
) {
    var showSyncSheet by rememberSaveable { mutableStateOf(false) }

    if (!isExpandedLayout && uiState.selectedPlaylist != null) {
        PlaylistDetailView(
            playlist = uiState.selectedPlaylist,
            tracks = uiState.selectedPlaylistTracks,
            replacementCandidates = uiState.exploreResults,
            isSyncingPlaylist = uiState.isSyncingPlaylist,
            isHealingTracks = uiState.isHealingTracks,
            isExpandedLayout = false,
            bottomPadding = bottomPadding,
            actions = actions,
            activeVideoId = activeVideoId,
            statusMessage = uiState.vaultStatusMessage,
            modifier = modifier,
        )
    } else if (isExpandedLayout) {
        Row(modifier = modifier.fillMaxSize()) {
            VaultOverviewColumn(
                uiState = uiState,
                activeVideoId = activeVideoId,
                bottomPadding = bottomPadding,
                actions = actions,
                onOpenSyncSheet = { showSyncSheet = true },
                modifier = Modifier.weight(0.42f).fillMaxHeight(),
            )
            Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                val selected = uiState.selectedPlaylist
                if (selected != null) {
                    PlaylistDetailView(
                        playlist = selected,
                        tracks = uiState.selectedPlaylistTracks,
                        replacementCandidates = uiState.exploreResults,
                        isSyncingPlaylist = uiState.isSyncingPlaylist,
                        isHealingTracks = uiState.isHealingTracks,
                        isExpandedLayout = true,
                        bottomPadding = bottomPadding,
                        actions = actions,
                        activeVideoId = activeVideoId,
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        VaultEmptyStateCard(
                            icon = VaultIconGlyph.VAULT,
                            title = stringResource(Res.string.select_playlist_hint_title),
                            body = stringResource(Res.string.select_playlist_hint_body),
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
            onOpenSyncSheet = { showSyncSheet = true },
            modifier = modifier.fillMaxSize(),
        )
    }

    if (showSyncSheet) {
        VaultSyncSheet(
            isSyncing = uiState.isSyncingPlaylist,
            isExpandedLayout = isExpandedLayout,
            isYouTubeAuthenticated = uiState.isYouTubeAuthenticated,
            accountPlaylists = uiState.accountPlaylists,
            isLoadingAccountPlaylists = uiState.isLoadingAccountPlaylists,
            accountPlaylistsError = uiState.accountPlaylistsError,
            onLoadAccountPlaylists = actions.onLoadAccountPlaylists,
            onSyncAccountPlaylists = actions.onSyncAccountPlaylists,
            onSyncPlaylist = actions.onSyncPlaylist,
            onDismiss = { showSyncSheet = false },
        )
    }
}

@Suppress("LongMethod")
@Composable
private fun VaultOverviewColumn(
    uiState: VaultUiState,
    activeVideoId: String?,
    bottomPadding: Dp,
    actions: VaultScreenActions,
    onOpenSyncSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.testTag("vault_overview_list"),
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "vault_search_and_sync", contentType = "search_header") {
            VaultSearchAndSyncHeader(
                query = uiState.vaultSearchQuery,
                isSyncing = uiState.isSyncingPlaylist,
                onQueryChange = actions.onSearchQueryChange,
                onOpenSyncSheet = onOpenSyncSheet,
            )
        }

        uiState.vaultStatusMessage?.let { status ->
            item(key = "vault_status_banner", contentType = "feedback_banner") {
                VaultFeedbackBanner(
                    message = status,
                    onDismiss = actions.onDismissStatus,
                )
            }
        }

        item(key = "vault_health_card", contentType = "health_strip") {
            VaultHealthCard(
                health = uiState.health,
                unavailableCount = uiState.unavailableTracks.size,
                isHealingTracks = uiState.isHealingTracks,
                onHealAllUnavailable = actions.onHealAllUnavailable,
            )
        }

        if (uiState.vaultSearchQuery.isNotBlank()) {
            item(key = "search_section_header", contentType = "section_header") {
                Text(
                    text = "Search Results (${uiState.vaultSearchResults.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (uiState.vaultSearchResults.isEmpty()) {
                item(key = "search_empty_card", contentType = "empty_state") {
                    VaultEmptyStateCard(
                        icon = VaultIconGlyph.SEARCH,
                        title = stringResource(Res.string.search_empty_title),
                        body = stringResource(Res.string.search_empty_body),
                        secondaryActionLabel = stringResource(Res.string.action_clear_search),
                        onSecondaryAction = { actions.onSearchQueryChange("") },
                    )
                }
            } else {
                itemsIndexed(
                    items = uiState.vaultSearchResults,
                    key = { _, t -> "search_${t.videoId}" },
                    contentType = { _, _ -> "track_row" },
                ) { index, track ->
                    VaultTrackRow(
                        track = track,
                        isActive = track.videoId == activeVideoId,
                        onClick = { actions.onPlayTracks(uiState.vaultSearchResults, index) },
                        onEnqueueDownload = { actions.onEnqueueDownload(track.videoId) },
                        onHealTrack = { actions.onHealTrack(track.videoId) },
                    )
                }
            }
        } else {
            item(key = "playlists_section_header", contentType = "section_header") {
                Text(
                    text = "Playlists (${uiState.playlists.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (uiState.playlists.isEmpty()) {
                item(key = "vault_empty_card", contentType = "empty_state") {
                    VaultEmptyStateCard(
                        icon = VaultIconGlyph.VAULT,
                        title = stringResource(Res.string.vault_empty_title),
                        body = stringResource(Res.string.vault_empty_body),
                        primaryActionLabel = stringResource(Res.string.action_sync_first_playlist),
                        onPrimaryAction = onOpenSyncSheet,
                    )
                }
            } else {
                items(
                    items = uiState.playlists,
                    key = { pl -> "playlist_${pl.id}" },
                    contentType = { "playlist_card" },
                ) { playlist ->
                    PlaylistCard(
                        playlist = playlist,
                        isSelected = uiState.selectedPlaylist?.id == playlist.id,
                        onClick = { actions.onOpenPlaylist(playlist) },
                    )
                }
            }
        }
    }
}
