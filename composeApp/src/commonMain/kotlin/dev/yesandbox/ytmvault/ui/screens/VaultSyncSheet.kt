package dev.yesandbox.ytmvault.ui.screens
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteAccountPlaylist
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.AccountPlaylistSelection
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.sync_account_empty
import ytm_vault.composeapp.generated.resources.sync_account_header
import ytm_vault.composeapp.generated.resources.sync_cancel
import ytm_vault.composeapp.generated.resources.sync_in_progress
import ytm_vault.composeapp.generated.resources.sync_loading_account
import ytm_vault.composeapp.generated.resources.sync_manual_label
import ytm_vault.composeapp.generated.resources.sync_manual_placeholder
import ytm_vault.composeapp.generated.resources.sync_mode_metadata_only
import ytm_vault.composeapp.generated.resources.sync_mode_offline_vault
import ytm_vault.composeapp.generated.resources.sync_refresh_account
import ytm_vault.composeapp.generated.resources.sync_sheet_subtitle
import ytm_vault.composeapp.generated.resources.sync_sheet_title
import ytm_vault.composeapp.generated.resources.sync_submit_manual
import ytm_vault.composeapp.generated.resources.sync_submit_selected
import ytm_vault.composeapp.generated.resources.sync_unauthenticated_hint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSyncSheet(
    isExpandedLayout: Boolean,
    isYouTubeAuthenticated: Boolean,
    accountPlaylists: List<RemoteAccountPlaylist>,
    isLoadingAccountPlaylists: Boolean,
    accountPlaylistsError: String?,
    isSyncing: Boolean,
    onLoadAccountPlaylists: () -> Unit,
    onSubmitSync: (List<AccountPlaylistSelection>, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnLoadAccountPlaylists by rememberUpdatedState(onLoadAccountPlaylists)
    LaunchedEffect(isYouTubeAuthenticated) {
        if (isYouTubeAuthenticated && accountPlaylists.isEmpty() && !isLoadingAccountPlaylists) {
            currentOnLoadAccountPlaylists()
        }
    }

    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Text(
                    text = stringResource(Res.string.sync_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                VaultSyncSheetBody(
                    isYouTubeAuthenticated = isYouTubeAuthenticated,
                    accountPlaylists = accountPlaylists,
                    isLoadingAccountPlaylists = isLoadingAccountPlaylists,
                    accountPlaylistsError = accountPlaylistsError,
                    isSyncing = isSyncing,
                    onLoadAccountPlaylists = onLoadAccountPlaylists,
                    onSubmitSync = onSubmitSync,
                    onDismiss = onDismiss,
                )
            },
            confirmButton = {},
            modifier = modifier,
        )
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.sync_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                VaultSyncSheetBody(
                    isYouTubeAuthenticated = isYouTubeAuthenticated,
                    accountPlaylists = accountPlaylists,
                    isLoadingAccountPlaylists = isLoadingAccountPlaylists,
                    accountPlaylistsError = accountPlaylistsError,
                    isSyncing = isSyncing,
                    onLoadAccountPlaylists = onLoadAccountPlaylists,
                    onSubmitSync = onSubmitSync,
                    onDismiss = onDismiss,
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun VaultSyncSheetBody(
    isYouTubeAuthenticated: Boolean,
    accountPlaylists: List<RemoteAccountPlaylist>,
    isLoadingAccountPlaylists: Boolean,
    accountPlaylistsError: String?,
    isSyncing: Boolean,
    onLoadAccountPlaylists: () -> Unit,
    onSubmitSync: (List<AccountPlaylistSelection>, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var manualInput by remember { mutableStateOf("") }
    val selectedMap = remember { mutableStateMapOf<String, Boolean>() }

    val selectedCount = selectedMap.size
    val canSubmit = (selectedCount > 0 || manualInput.isNotBlank()) && !isSyncing

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.sync_sheet_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AccountPlaylistsPickerSection(
            isAuthenticated = isYouTubeAuthenticated,
            playlists = accountPlaylists,
            isLoading = isLoadingAccountPlaylists,
            errorMessage = accountPlaylistsError,
            isSyncing = isSyncing,
            selectedOfflineMap = selectedMap,
            onRefresh = onLoadAccountPlaylists,
            onToggleSelect = { browseId ->
                if (selectedMap.containsKey(browseId)) {
                    selectedMap.remove(browseId)
                } else {
                    selectedMap[browseId] = true
                }
            },
            onToggleOfflineMode = { browseId ->
                selectedMap[browseId] = !(selectedMap[browseId] ?: true)
            },
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        OutlinedTextField(
            value = manualInput,
            onValueChange = { manualInput = it },
            enabled = !isSyncing,
            singleLine = true,
            label = { Text(stringResource(Res.string.sync_manual_label)) },
            placeholder = { Text(stringResource(Res.string.sync_manual_placeholder)) },
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("sync_manual_url_input"),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            VaultSecondaryButton(
                text = stringResource(Res.string.sync_cancel),
                onClick = onDismiss,
                enabled = !isSyncing,
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("sync_cancel_button"),
            )
            if (isSyncing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1.4f),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.sync_in_progress),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                val submitLabel =
                    if (selectedCount > 0) {
                        stringResource(Res.string.sync_submit_selected, selectedCount)
                    } else {
                        stringResource(Res.string.sync_submit_manual)
                    }
                VaultPrimaryButton(
                    text = submitLabel,
                    leadingGlyph = VaultIconGlyph.SYNC,
                    enabled = canSubmit,
                    onClick = {
                        val selections =
                            accountPlaylists
                                .filter { selectedMap.containsKey(it.browseId) }
                                .map {
                                    AccountPlaylistSelection(
                                        browseId = it.browseId,
                                        downloadOffline = selectedMap[it.browseId] ?: true,
                                    )
                                }
                        onSubmitSync(selections, manualInput.trim())
                    },
                    modifier =
                        Modifier
                            .weight(1.4f)
                            .testTag("sync_submit_button"),
                )
            }
        }
    }
}

@Composable
private fun AccountPlaylistsPickerSection(
    isAuthenticated: Boolean,
    playlists: List<RemoteAccountPlaylist>,
    isLoading: Boolean,
    errorMessage: String?,
    isSyncing: Boolean,
    selectedOfflineMap: Map<String, Boolean>,
    onRefresh: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleOfflineMode: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.sync_account_header),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (isAuthenticated) {
                TextButton(
                    onClick = onRefresh,
                    enabled = !isLoading && !isSyncing,
                    modifier = Modifier.testTag("sync_refresh_account"),
                ) {
                    Text(stringResource(Res.string.sync_refresh_account))
                }
            }
        }

        when {
            !isAuthenticated -> {
                Text(
                    text = stringResource(Res.string.sync_unauthenticated_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            isLoading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(Res.string.sync_loading_account),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            errorMessage != null -> {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            playlists.isEmpty() -> {
                Text(
                    text = stringResource(Res.string.sync_account_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                ) {
                    items(playlists, key = { it.browseId }) { item ->
                        val isChecked = selectedOfflineMap.containsKey(item.browseId)
                        val offlineMode = selectedOfflineMap[item.browseId] ?: true
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Checkbox(
                                checked = isChecked,
                                enabled = !isSyncing,
                                onCheckedChange = { onToggleSelect(item.browseId) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.subtitle.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isChecked) {
                                FilterChip(
                                    selected = offlineMode,
                                    enabled = !isSyncing,
                                    onClick = { onToggleOfflineMode(item.browseId) },
                                    label = {
                                        Text(
                                            text =
                                                if (offlineMode) {
                                                    stringResource(Res.string.sync_mode_offline_vault)
                                                } else {
                                                    stringResource(Res.string.sync_mode_metadata_only)
                                                },
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
