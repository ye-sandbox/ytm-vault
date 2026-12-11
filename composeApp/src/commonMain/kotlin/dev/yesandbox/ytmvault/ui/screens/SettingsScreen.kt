package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.auth.YouTubeLoginDialog
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultExportFormat
import dev.yesandbox.ytmvault.ui.VaultUiState

/**
 * Accounts (YouTube Music & Last.fm), Portability, and Vault Maintenance settings.
 */
@Composable
fun SettingsScreen(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
) {
    var showYouTubeLogin by rememberSaveable { mutableStateOf(false) }

    if (showYouTubeLogin) {
        YouTubeLoginDialog(
            onResult = { result ->
                showYouTubeLogin = false
                actions.onYouTubeLoginResult(result)
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ytm_account") {
            YouTubeAccountCard(
                uiState = uiState,
                onConnectClick = { showYouTubeLogin = true },
                onLogoutClick = actions.onYouTubeLogout,
            )
        }
        item(key = "lastfm_account") {
            LastFmAccountCard(uiState = uiState, actions = actions)
        }
        item(key = "portability") {
            PortabilityCard(uiState = uiState, actions = actions)
        }
        item(key = "maintenance") {
            MaintenanceCard(uiState = uiState, actions = actions)
        }
    }
}

@Composable
private fun YouTubeAccountCard(
    uiState: VaultUiState,
    onConnectClick: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "YouTube Music Session", style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                    if (uiState.isYouTubeAuthenticated) {
                        "Authenticated (AuthUser: ${uiState.youTubeAuthUser ?: "0"})"
                    } else {
                        "Not connected (public playlists only)"
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onConnectClick) {
                    Text(text = if (uiState.isYouTubeAuthenticated) "Reconnect" else "Connect YTM")
                }
                if (uiState.isYouTubeAuthenticated) {
                    TextButton(onClick = onLogoutClick) { Text(text = "Sign out") }
                }
            }
        }
    }
}

@Composable
private fun LastFmAccountCard(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Last.fm Scrobbler & History", style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (uiState.isLastFmConnected) "Connected as ${uiState.lastFmUsername}" else "Not connected",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            uiState.lastFmStatusMessage?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodySmall)
            }
            if (!uiState.isLastFmConnected) {
                LastFmConnectForm(uiState = uiState, actions = actions)
            } else {
                LastFmConnectedActions(uiState = uiState, actions = actions)
            }
        }
    }
}

@Composable
private fun LastFmConnectForm(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
) {
    var apiKey by rememberSaveable { mutableStateOf("") }
    var apiSecret by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("API Key") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = apiSecret,
            onValueChange = { apiSecret = it },
            label = { Text("API Secret") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { actions.onBeginLastFmAuth(apiKey, apiSecret) },
                enabled = !uiState.isLastFmBusy,
            ) {
                Text("Get Auth URL")
            }
            if (uiState.pendingLastFmAuthToken != null) {
                FilledTonalButton(
                    onClick = { actions.onCompleteLastFmAuth(apiKey, apiSecret, "") },
                    enabled = !uiState.isLastFmBusy,
                ) {
                    Text("Complete Auth")
                }
            }
        }
        uiState.lastFmAuthApprovalUrl?.let { url ->
            Text(text = "Approve: $url", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun LastFmConnectedActions(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
) {
    var importUser by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = importUser,
            onValueChange = { importUser = it },
            label = { Text("Import username (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { actions.onFlushLastFmScrobbles() },
                enabled = !uiState.isLastFmBusy,
            ) {
                Text("Flush Scrobbles")
            }
            FilledTonalButton(
                onClick = {
                    actions.onImportLastFmHistory(
                        importUser.ifBlank { null },
                        null,
                        5,
                    )
                },
                enabled = !uiState.isLastFmBusy,
            ) {
                Text("Import History")
            }
            TextButton(onClick = actions.onDisconnectLastFm) { Text("Disconnect") }
        }
    }
}

@Composable
private fun PortabilityCard(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
) {
    var pathInput by rememberSaveable { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Portability (Export / Import)", style = MaterialTheme.typography.titleMedium)
            uiState.portabilityStatusMessage?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(
                value = pathInput,
                onValueChange = { pathInput = it },
                label = { Text("File path (.ytvault.json / .zip / .m3u8 / .csv)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            val firstPlaylistId = uiState.playlists.firstOrNull()?.id
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (firstPlaylistId != null) {
                            actions.onExportPlaylist(firstPlaylistId, VaultExportFormat.JSON, pathInput)
                        }
                    },
                    enabled = !uiState.isPortabilityBusy && firstPlaylistId != null && pathInput.isNotBlank(),
                ) {
                    Text("Export JSON")
                }
                FilledTonalButton(
                    onClick = { actions.onImportPlaylist(VaultExportFormat.JSON, pathInput) },
                    enabled = !uiState.isPortabilityBusy && pathInput.isNotBlank(),
                ) {
                    Text("Import JSON")
                }
            }
        }
    }
}

@Composable
private fun MaintenanceCard(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Vault Maintenance & Auto-Heal", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Unavailable tracks pending heal: ${uiState.unavailableTracks.size}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = actions.onHealAllUnavailable,
                enabled = !uiState.isHealingTracks && uiState.unavailableTracks.isNotEmpty(),
            ) {
                Text("Run Auto-Heal All")
            }
        }
    }
}
