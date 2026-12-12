package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_cancel
import ytm_vault.composeapp.generated.resources.sync_sheet_helper
import ytm_vault.composeapp.generated.resources.sync_sheet_input_label
import ytm_vault.composeapp.generated.resources.sync_sheet_input_placeholder
import ytm_vault.composeapp.generated.resources.sync_sheet_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSyncSheet(
    isSyncing: Boolean,
    isExpandedLayout: Boolean,
    onSyncPlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var playlistInput by rememberSaveable { mutableStateOf("") }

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
                    onSubmit = {
                        onSyncPlaylist(playlistInput)
                        onDismiss()
                    },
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
                onSubmit = {
                    onSyncPlaylist(playlistInput)
                    onDismiss()
                },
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
                enabled = input.isNotBlank() && !isSyncing,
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
                    Text("Start Additive Sync")
                }
            }
        }
    }
}
