package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.peer_sync_action_pair_sync
import ytm_vault.composeapp.generated.resources.peer_sync_action_start_host
import ytm_vault.composeapp.generated.resources.peer_sync_action_stop_host
import ytm_vault.composeapp.generated.resources.peer_sync_action_syncing
import ytm_vault.composeapp.generated.resources.peer_sync_client_heading
import ytm_vault.composeapp.generated.resources.peer_sync_host_heading
import ytm_vault.composeapp.generated.resources.peer_sync_input_label
import ytm_vault.composeapp.generated.resources.peer_sync_input_placeholder
import ytm_vault.composeapp.generated.resources.peer_sync_subtitle
import ytm_vault.composeapp.generated.resources.peer_sync_title

@Suppress("LongMethod")
@Composable
fun WifiPeerSyncPanel(
    uiState: VaultUiState,
    actions: QueueScreenActions,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current
    var copiedRecently by remember { mutableStateOf(false) }

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(1_800L)
            copiedRecently = false
        }
    }

    VaultCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = 16.dp,
        modifier = modifier.fillMaxWidth().testTag("wifi_peer_sync_panel"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VaultIcon(glyph = VaultIconGlyph.WIFI, size = 20.dp, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.peer_sync_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.peer_sync_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (uiState.isPeerServerRunning) {
                VaultStatusBadge(label = "HOSTING", tone = VaultBadgeTone.VAULTED)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(Res.string.peer_sync_host_heading),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (uiState.isPeerServerRunning) {
            FilledTonalButton(
                onClick = actions.onStopPeerServer,
                shape = RoundedCornerShape(VaultRadii.Medium),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                colors =
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("peer_stop_server_button"),
            ) {
                VaultIcon(glyph = VaultIconGlyph.CLOSE, size = 15.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.peer_sync_action_stop_host))
            }
            Spacer(modifier = Modifier.height(10.dp))
            PeerPairingDetailsBox(
                endpointLabel = uiState.peerEndpointLabel.orEmpty(),
                pin = uiState.peerPin.orEmpty(),
                pairingUri = uiState.peerPairingUri.orEmpty(),
                copiedRecently = copiedRecently,
                onCopyUri = {
                    val uri = uiState.peerPairingUri.orEmpty()
                    if (uri.isNotBlank()) {
                        clipboard.setText(AnnotatedString(uri))
                        copiedRecently = true
                    }
                },
            )
        } else {
            VaultPrimaryButton(
                onClick = actions.onStartPeerServer,
                modifier = Modifier.fillMaxWidth().testTag("peer_start_server_button"),
            ) {
                VaultIcon(glyph = VaultIconGlyph.SHARE, size = 16.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.peer_sync_action_start_host))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(Res.string.peer_sync_client_heading),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        val canSync = !uiState.isPeerSyncing && uiState.peerConnectInput.isNotBlank()
        OutlinedTextField(
            value = uiState.peerConnectInput,
            onValueChange = actions.onUpdatePeerConnectInput,
            label = { Text(stringResource(Res.string.peer_sync_input_label)) },
            placeholder = {
                Text(
                    text = stringResource(Res.string.peer_sync_input_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(VaultRadii.Medium),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (canSync) actions.onSyncFromPeer() }),
            modifier = Modifier.fillMaxWidth().testTag("peer_connect_input"),
        )
        Spacer(modifier = Modifier.height(10.dp))
        VaultPrimaryButton(
            onClick = actions.onSyncFromPeer,
            enabled = canSync,
            modifier = Modifier.fillMaxWidth().testTag("peer_pair_sync_button"),
        ) {
            if (uiState.isPeerSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.peer_sync_action_syncing))
            } else {
                VaultIcon(glyph = VaultIconGlyph.SYNC, size = 16.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.peer_sync_action_pair_sync))
            }
        }
        uiState.peerSyncStatus?.takeIf { it.isNotBlank() }?.let { status ->
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(VaultRadii.Small),
                color = semantics.infoContainer,
                border = BorderStroke(chrome.borderWidth, semantics.info.copy(alpha = 0.3f)),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("peer_sync_status_banner"),
            ) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }
    }
}
