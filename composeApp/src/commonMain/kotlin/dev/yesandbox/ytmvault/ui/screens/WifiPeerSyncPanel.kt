package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.p2p_badge_hosting
import ytm_vault.composeapp.generated.resources.p2p_client_input_label
import ytm_vault.composeapp.generated.resources.p2p_client_input_placeholder
import ytm_vault.composeapp.generated.resources.p2p_client_section_title
import ytm_vault.composeapp.generated.resources.p2p_host_section_body
import ytm_vault.composeapp.generated.resources.p2p_host_section_title
import ytm_vault.composeapp.generated.resources.p2p_pair_and_sync
import ytm_vault.composeapp.generated.resources.p2p_start_host
import ytm_vault.composeapp.generated.resources.p2p_stop_host
import ytm_vault.composeapp.generated.resources.p2p_syncing

@Composable
@Suppress("CyclomaticComplexMethod")
fun WifiPeerSyncPanel(
    isPeerServerRunning: Boolean,
    peerHostAddress: String,
    peerPairingPin: String,
    peerPairingUri: String,
    peerConnectInput: String,
    isPeerSyncing: Boolean,
    peerSyncStatus: String?,
    onStartPeerServer: () -> Unit,
    onStopPeerServer: () -> Unit,
    onUpdatePeerConnectInput: (String) -> Unit,
    onSyncFromPeer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current

    VaultCard(modifier = modifier.fillMaxWidth().testTag("wifi_peer_sync_panel")) {
        // Host Mode section
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.p2p_host_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (isPeerServerRunning) {
                VaultStatusBadge(
                    label = stringResource(Res.string.p2p_badge_hosting),
                    tone = VaultBadgeTone.VAULTED,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.p2p_host_section_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        if (isPeerServerRunning) {
            VaultSecondaryButton(
                text = stringResource(Res.string.p2p_stop_host),
                leadingGlyph = VaultIconGlyph.WIFI_P2P,
                onClick = onStopPeerServer,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("p2p_stop_host_button"),
            )
            if (peerHostAddress.isNotBlank() && peerPairingUri.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                PeerPairingDetailsBox(
                    hostAddress = peerHostAddress,
                    pairingPin = peerPairingPin,
                    pairingUri = peerPairingUri,
                )
            }
        } else {
            VaultPrimaryButton(
                text = stringResource(Res.string.p2p_start_host),
                leadingGlyph = VaultIconGlyph.WIFI_P2P,
                onClick = onStartPeerServer,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("p2p_start_host_button"),
            )
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(
            thickness = chrome.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Spacer(Modifier.height(16.dp))

        // Client Mode section
        Text(
            text = stringResource(Res.string.p2p_client_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = peerConnectInput,
            onValueChange = onUpdatePeerConnectInput,
            enabled = !isPeerSyncing,
            singleLine = true,
            textStyle = vaultMetricNumberStyle(sizeSp = 12f),
            label = { Text(stringResource(Res.string.p2p_client_input_label)) },
            placeholder = { Text(stringResource(Res.string.p2p_client_input_placeholder)) },
            shape = RoundedCornerShape(VaultRadii.Medium),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions =
                KeyboardActions(
                    onDone = {
                        if (peerConnectInput.isNotBlank() && !isPeerSyncing) {
                            onSyncFromPeer()
                        }
                    },
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("p2p_pairing_uri_input"),
        )
        Spacer(Modifier.height(10.dp))
        VaultPrimaryButton(
            text =
                if (isPeerSyncing) {
                    stringResource(Res.string.p2p_syncing)
                } else {
                    stringResource(Res.string.p2p_pair_and_sync)
                },
            leadingGlyph = VaultIconGlyph.SYNC,
            isLoading = isPeerSyncing,
            enabled = peerConnectInput.isNotBlank() && !isPeerSyncing,
            onClick = onSyncFromPeer,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("p2p_pair_and_sync_button"),
        )

        if (!peerSyncStatus.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            val isError =
                peerSyncStatus.contains("mismatch", ignoreCase = true) ||
                    peerSyncStatus.contains("invalid", ignoreCase = true) ||
                    peerSyncStatus.contains("error", ignoreCase = true) ||
                    peerSyncStatus.contains("aborted", ignoreCase = true)
            val containerColor = if (isError) semantics.tombstonedContainer else semantics.infoContainer
            val accentColor = if (isError) semantics.tombstoned else semantics.info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .background(containerColor)
                        .border(
                            chrome.borderWidth,
                            accentColor.copy(
                                alpha =
                                0.5f,
                            ),
                            RoundedCornerShape(VaultRadii.Small),
                        ).padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("p2p_status_banner"),
            ) {
                VaultIcon(
                    glyph = if (isError) VaultIconGlyph.WARNING else VaultIconGlyph.CHECK_VERIFIED,
                    contentDescription = null,
                    tint = accentColor,
                    size = 18.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = peerSyncStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
