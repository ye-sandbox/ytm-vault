package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteAccountPlaylist
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.AccountPlaylistSelection
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_cancel
import ytm_vault.composeapp.generated.resources.sync_sheet_account_connect_hint
import ytm_vault.composeapp.generated.resources.sync_sheet_account_empty
import ytm_vault.composeapp.generated.resources.sync_sheet_account_header
import ytm_vault.composeapp.generated.resources.sync_sheet_account_loading
import ytm_vault.composeapp.generated.resources.sync_sheet_account_refresh
import ytm_vault.composeapp.generated.resources.sync_sheet_helper
import ytm_vault.composeapp.generated.resources.sync_sheet_input_label
import ytm_vault.composeapp.generated.resources.sync_sheet_input_placeholder
import ytm_vault.composeapp.generated.resources.sync_sheet_manual_divider
import ytm_vault.composeapp.generated.resources.sync_sheet_mode_metadata
import ytm_vault.composeapp.generated.resources.sync_sheet_mode_offline
import ytm_vault.composeapp.generated.resources.sync_sheet_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSyncSheet(
    isSyncing: Boolean,
    isExpandedLayout: Boolean,
    onSyncPlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isYouTubeAuthenticated: Boolean = false,
    accountPlaylists: ImmutableList<RemoteAccountPlaylist> = persistentListOf(),
    isLoadingAccountPlaylists: Boolean = false,
    accountPlaylistsError: String? = null,
    onLoadAccountPlaylists: () -> Unit = {},
    onSyncAccountPlaylists: (List<AccountPlaylistSelection>) -> Unit = {},
) {
    var playlistInput by rememberSaveable { mutableStateOf("") }
    var selectedStates by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var downloadOfflineStates by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }

    val onToggleSelect: (String) -> Unit = { browseId ->
        val nextSelected = !(selectedStates[browseId] ?: false)
        selectedStates = selectedStates + (browseId to nextSelected)
        if (nextSelected && !downloadOfflineStates.containsKey(browseId)) {
            downloadOfflineStates = downloadOfflineStates + (browseId to true)
        }
    }
    val onToggleDownloadMode: (String) -> Unit = { browseId ->
        val current = downloadOfflineStates[browseId] ?: true
        downloadOfflineStates = downloadOfflineStates + (browseId to !current)
    }

    val currentOnLoadAccountPlaylists by rememberUpdatedState(onLoadAccountPlaylists)
    LaunchedEffect(isYouTubeAuthenticated) {
        if (isYouTubeAuthenticated && accountPlaylists.isEmpty() && !isLoadingAccountPlaylists) {
            currentOnLoadAccountPlaylists()
        }
    }

    val selections =
        accountPlaylists.mapNotNull { playlist ->
            if (selectedStates[playlist.browseId] == true) {
                AccountPlaylistSelection(
                    browseId = playlist.browseId,
                    downloadOffline = downloadOfflineStates[playlist.browseId] ?: true,
                )
            } else {
                null
            }
        }

    val onSubmit = {
        if (selections.isNotEmpty()) {
            onSyncAccountPlaylists(selections)
        }
        if (playlistInput.isNotBlank()) {
            onSyncPlaylist(playlistInput)
        }
        onDismiss()
    }

    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            confirmButton = {},
            text = {
                SyncSheetContent(
                    input = playlistInput,
                    onInputChange = { playlistInput = it },
                    isSyncing = isSyncing,
                    isYouTubeAuthenticated = isYouTubeAuthenticated,
                    accountPlaylists = accountPlaylists,
                    isLoadingAccountPlaylists = isLoadingAccountPlaylists,
                    accountPlaylistsError = accountPlaylistsError,
                    selectedStates = selectedStates,
                    downloadOfflineStates = downloadOfflineStates,
                    selectedCount = selections.size,
                    onToggleSelect = onToggleSelect,
                    onToggleDownloadMode = onToggleDownloadMode,
                    onRefreshAccountPlaylists = onLoadAccountPlaylists,
                    onSubmit = onSubmit,
                    onDismiss = onDismiss,
                )
            },
        )
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
            modifier = modifier,
        ) {
            SyncSheetContent(
                input = playlistInput,
                onInputChange = { playlistInput = it },
                isSyncing = isSyncing,
                isYouTubeAuthenticated = isYouTubeAuthenticated,
                accountPlaylists = accountPlaylists,
                isLoadingAccountPlaylists = isLoadingAccountPlaylists,
                accountPlaylistsError = accountPlaylistsError,
                selectedStates = selectedStates,
                downloadOfflineStates = downloadOfflineStates,
                selectedCount = selections.size,
                onToggleSelect = onToggleSelect,
                onToggleDownloadMode = onToggleDownloadMode,
                onRefreshAccountPlaylists = onLoadAccountPlaylists,
                onSubmit = onSubmit,
                onDismiss = onDismiss,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun SyncSheetContent(
    input: String,
    onInputChange: (String) -> Unit,
    isSyncing: Boolean,
    isYouTubeAuthenticated: Boolean,
    accountPlaylists: ImmutableList<RemoteAccountPlaylist>,
    isLoadingAccountPlaylists: Boolean,
    accountPlaylistsError: String?,
    selectedStates: Map<String, Boolean>,
    downloadOfflineStates: Map<String, Boolean>,
    selectedCount: Int,
    onToggleSelect: (String) -> Unit,
    onToggleDownloadMode: (String) -> Unit,
    onRefreshAccountPlaylists: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.SYNC,
                size = 22.dp,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(Res.string.sync_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = stringResource(Res.string.sync_sheet_helper),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AccountPlaylistsPickerSection(
            isYouTubeAuthenticated = isYouTubeAuthenticated,
            accountPlaylists = accountPlaylists,
            isLoading = isLoadingAccountPlaylists,
            error = accountPlaylistsError,
            enabled = !isSyncing,
            selectedStates = selectedStates,
            downloadOfflineStates = downloadOfflineStates,
            onToggleSelect = onToggleSelect,
            onToggleDownloadMode = onToggleDownloadMode,
            onRefresh = onRefreshAccountPlaylists,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = stringResource(Res.string.sync_sheet_manual_divider),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            label = { Text(stringResource(Res.string.sync_sheet_input_label)) },
            placeholder = { Text(stringResource(Res.string.sync_sheet_input_placeholder)) },
            singleLine = true,
            enabled = !isSyncing,
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("sync_playlist_input"),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VaultSecondaryButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).testTag("sync_sheet_cancel"),
            ) {
                Text(stringResource(Res.string.action_cancel))
            }
            VaultPrimaryButton(
                onClick = onSubmit,
                enabled = (selectedCount > 0 || input.isNotBlank()) && !isSyncing,
                modifier = Modifier.weight(1.3f).testTag("sync_sheet_submit"),
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Syncing…")
                } else {
                    VaultIcon(glyph = VaultIconGlyph.SYNC, size = 16.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    val label =
                        if (selectedCount > 0) {
                            "Sync Selected ($selectedCount)"
                        } else {
                            "Start Additive Sync"
                        }
                    Text(label)
                }
            }
        }
    }
}

@Composable
private fun AccountPlaylistsPickerSection(
    isYouTubeAuthenticated: Boolean,
    accountPlaylists: ImmutableList<RemoteAccountPlaylist>,
    isLoading: Boolean,
    error: String?,
    enabled: Boolean,
    selectedStates: Map<String, Boolean>,
    downloadOfflineStates: Map<String, Boolean>,
    onToggleSelect: (String) -> Unit,
    onToggleDownloadMode: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    if (!isYouTubeAuthenticated) {
        Text(
            text = stringResource(Res.string.sync_sheet_account_connect_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("sync_account_connect_hint"),
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.sync_sheet_account_header),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onRefresh,
                enabled = enabled && !isLoading,
                modifier = Modifier.testTag("sync_account_refresh_btn"),
            ) {
                Text(stringResource(Res.string.sync_sheet_account_refresh))
            }
        }

        when {
            isLoading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp).testTag("sync_account_loading"),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(Res.string.sync_sheet_account_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            error != null -> {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("sync_account_error"),
                )
            }
            accountPlaylists.isEmpty() -> {
                Text(
                    text = stringResource(Res.string.sync_sheet_account_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("sync_account_empty"),
                )
            }
            else -> {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .testTag("sync_account_playlists_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(items = accountPlaylists, key = { it.browseId }) { playlist ->
                        val isSelected = selectedStates[playlist.browseId] == true
                        val downloadOffline = downloadOfflineStates[playlist.browseId] ?: true
                        AccountPlaylistRow(
                            playlist = playlist,
                            isSelected = isSelected,
                            downloadOffline = downloadOffline,
                            enabled = enabled,
                            onToggleSelect = { onToggleSelect(playlist.browseId) },
                            onToggleDownloadMode = { onToggleDownloadMode(playlist.browseId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountPlaylistRow(
    playlist: RemoteAccountPlaylist,
    isSelected: Boolean,
    downloadOffline: Boolean,
    enabled: Boolean,
    onToggleSelect: () -> Unit,
    onToggleDownloadMode: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color =
            if (isSelected) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onToggleSelect)
                .testTag("account_playlist_row_${playlist.browseId}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                enabled = enabled,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                playlist.subtitle?.let { subtitle ->
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isSelected) {
                FilterChip(
                    selected = downloadOffline,
                    onClick = onToggleDownloadMode,
                    enabled = enabled,
                    label = {
                        Text(
                            text =
                                stringResource(
                                    if (downloadOffline) {
                                        Res.string.sync_sheet_mode_offline
                                    } else {
                                        Res.string.sync_sheet_mode_metadata
                                    },
                                ),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    modifier = Modifier.testTag("account_playlist_mode_${playlist.browseId}"),
                )
            }
        }
    }
}
