package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.theme.vaultSemanticColors
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge

/**
 * Lazy Download Queue & Auto-Heal control screen.
 */
@Composable
fun QueueScreen(
    uiState: VaultUiState,
    actions: QueueScreenActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "queue_controls") {
            QueueControlsCard(uiState = uiState, actions = actions)
        }
        item(key = "wifi_peer_sync") {
            WifiPeerSyncCard(uiState = uiState, actions = actions)
        }
        if (uiState.downloadJobs.isEmpty()) {
            item(key = "queue_empty") {
                VaultEmptyStateCard(
                    title = "No download jobs",
                    subtitle = "Sync a playlist or tap the download button on any track to queue offline audio.",
                )
            }
        } else {
            items(items = uiState.downloadJobs, key = { it.id }) { job ->
                DownloadJobCard(
                    job = job,
                    onPause = { actions.onPauseJob(job.id) },
                    onResume = { actions.onResumeJob(job.id) },
                )
            }
        }
    }
}

@Composable
private fun QueueControlsCard(
    uiState: VaultUiState,
    actions: QueueScreenActions,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "Lazy Download Queue", style = MaterialTheme.typography.titleLarge)
            Text(
                text =
                    "Single-concurrency jittered downloader (2-6s) with Auto-Heal fallback. " +
                        "${uiState.health.pendingJobs} pending · " +
                        "${uiState.health.pausedJobs} paused · " +
                        "${uiState.health.failedJobs} failed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = actions.onRunNext,
                    enabled = !uiState.isProcessingQueue && uiState.health.pendingJobs > 0,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(if (uiState.isProcessingQueue) "Downloading..." else "Run Next")
                }
                FilledTonalButton(
                    onClick = actions.onPauseAll,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Pause All")
                }
                FilledTonalButton(
                    onClick = actions.onResumeAll,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Resume All")
                }
            }
        }
    }
}

@Composable
private fun DownloadJobCard(
    job: DownloadJob,
    onPause: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DownloadJobDetails(job = job, modifier = Modifier.weight(1f))
            DownloadJobActionButton(status = job.status, onPause = onPause, onResume = onResume)
        }
    }
}

@Composable
private fun DownloadJobDetails(
    job: DownloadJob,
    modifier: Modifier = Modifier,
) {
    val semantic = vaultSemanticColors()
    val (containerColor, contentColor) =
        when (job.status) {
            DownloadStatus.DONE -> semantic.vaultedContainer to semantic.vaulted
            DownloadStatus.FAILED -> semantic.tombstonedContainer to semantic.tombstoned
            DownloadStatus.RUNNING, DownloadStatus.PENDING -> semantic.queuedContainer to semantic.queued
            DownloadStatus.PAUSED ->
                MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = job.videoId, style = MaterialTheme.typography.titleMedium)
            VaultStatusBadge(label = job.status.name, containerColor = containerColor, contentColor = contentColor)
        }
        Text(
            text = "Attempts: ${job.attempts} · Priority: ${job.priority}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val lastError = job.lastError
        if (!lastError.isNullOrBlank()) {
            Text(
                text = lastError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DownloadJobActionButton(
    status: DownloadStatus,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    when (status) {
        DownloadStatus.PENDING, DownloadStatus.FAILED -> {
            TextButton(onClick = onPause, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Pause")
            }
        }
        DownloadStatus.PAUSED -> {
            TextButton(onClick = onResume, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Resume")
            }
        }
        DownloadStatus.RUNNING, DownloadStatus.DONE -> Unit
    }
}

@Composable
private fun WifiPeerSyncCard(
    uiState: VaultUiState,
    actions: QueueScreenActions,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = "Wi-Fi P2P Vault Sync", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Pair Android, Windows, and Linux vaults over LAN using a short-lived PIN or QR pairing URI.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PeerServerShareSection(uiState = uiState, actions = actions)
            PeerClientConnectSection(uiState = uiState, actions = actions)
        }
    }
}

@Composable
private fun PeerServerShareSection(
    uiState: VaultUiState,
    actions: QueueScreenActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (uiState.isPeerServerRunning) {
                FilledTonalButton(
                    onClick = actions.onStopPeerServer,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Stop Sharing")
                }
            } else {
                Button(
                    onClick = actions.onStartPeerServer,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Share Vault on LAN")
                }
            }
        }
        if (uiState.isPeerServerRunning) {
            Text(
                text = "Endpoint: ${uiState.peerEndpointLabel.orEmpty()} · PIN: ${uiState.peerPin.orEmpty()}",
                style = MaterialTheme.typography.labelLarge,
            )
            uiState.peerPairingUri?.let { uri ->
                Text(
                    text = uri,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PeerClientConnectSection(
    uiState: VaultUiState,
    actions: QueueScreenActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = uiState.peerConnectInput,
            onValueChange = actions.onUpdatePeerConnectInput,
            label = { Text("Peer Pairing URI (ytmvault://pair?...)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = actions.onSyncFromPeer,
            enabled = !uiState.isPeerSyncing && uiState.peerConnectInput.isNotBlank(),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text(if (uiState.isPeerSyncing) "Syncing Peer..." else "Pair & Sync")
        }
        uiState.peerSyncStatus?.let { status ->
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
