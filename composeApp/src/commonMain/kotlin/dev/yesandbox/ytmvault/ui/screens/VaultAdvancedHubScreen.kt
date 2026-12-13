package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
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
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.player.PlatformBackHandler

private enum class VaultAdvancedSection(
    val label: String,
) {
    OVERVIEW("Health & Sync"),
    QUEUE("Queue"),
    WIFI_P2P("Wi-Fi P2P"),
    PORTABILITY("Portability"),
    DIAGNOSTICS("Diagnostics"),
}

@Suppress("LongMethod")
@Composable
internal fun VaultAdvancedHubScreen(
    uiState: VaultUiState,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    settingsActions: SettingsScreenActions,
    queueActions: QueueScreenActions,
    onOpenPortability: (PortabilitySheetMode) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSection by rememberSaveable { mutableStateOf(VaultAdvancedSection.OVERVIEW) }
    var selectedQueueFilter by rememberSaveable { mutableStateOf(QueueJobFilter.ALL) }
    var showSyncSheet by rememberSaveable { mutableStateOf(false) }

    PlatformBackHandler(enabled = true, onBack = onClose)

    Column(modifier = modifier.fillMaxSize().testTag("vault_advanced_hub")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("vault_advanced_back_btn"),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.CHEVRON_BACK,
                    size = 20.dp,
                    contentDescription = "Back to Settings",
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Vault & Advanced",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Queue, Sync, Wi-Fi P2P, Portability, Vault Health & Diagnostics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VaultAdvancedSection.entries.forEach { section ->
                FilterChip(
                    selected = selectedSection == section,
                    onClick = { selectedSection = section },
                    label = { Text(section.label, style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(VaultRadii.Small),
                    modifier = Modifier.testTag("vault_advanced_tab_${section.name.lowercase()}"),
                )
            }
        }

        when (selectedSection) {
            VaultAdvancedSection.OVERVIEW ->
                VaultAdvancedOverviewTab(
                    uiState = uiState,
                    bottomPadding = bottomPadding,
                    onOpenSyncSheet = { showSyncSheet = true },
                    onHealAllUnavailable = settingsActions.onHealAllUnavailable,
                )
            VaultAdvancedSection.QUEUE ->
                DownloadQueueColumn(
                    uiState = uiState,
                    selectedFilter = selectedQueueFilter,
                    onSelectFilter = { selectedQueueFilter = it },
                    bottomPadding = bottomPadding,
                    actions = queueActions,
                    modifier = Modifier.fillMaxSize(),
                )
            VaultAdvancedSection.WIFI_P2P ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "wifi_p2p_panel") {
                        WifiPeerSyncPanel(uiState = uiState, actions = queueActions)
                    }
                }
            VaultAdvancedSection.PORTABILITY ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "portability_panel") {
                        PortabilitySummaryCard(
                            uiState = uiState,
                            onOpenExportSheet = { onOpenPortability(PortabilitySheetMode.EXPORT) },
                            onOpenImportSheet = { onOpenPortability(PortabilitySheetMode.IMPORT) },
                        )
                    }
                }
            VaultAdvancedSection.DIAGNOSTICS ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "diagnostics_panel") {
                        DiagnosticsSettingsCard(
                            entryCount = uiState.diagnosticEntryCount,
                            statusMessage = uiState.diagnosticsStatusMessage,
                            onBuildClipboardPayload = settingsActions.onBuildDiagnosticsPayload,
                            onExportJsonl = settingsActions.onExportDiagnosticsJsonl,
                            onClear = settingsActions.onClearDiagnostics,
                        )
                    }
                }
        }
    }

    if (showSyncSheet) {
        VaultSyncSheet(
            isSyncing = uiState.isSyncingPlaylist,
            isExpandedLayout = isExpandedLayout,
            isYouTubeAuthenticated = uiState.isYouTubeAuthenticated,
            accountPlaylists = uiState.accountPlaylists,
            isLoadingAccountPlaylists = uiState.isLoadingAccountPlaylists,
            accountPlaylistsError = uiState.accountPlaylistsError,
            onLoadAccountPlaylists = settingsActions.onLoadAccountPlaylists,
            onSyncAccountPlaylists = settingsActions.onSyncAccountPlaylists,
            onSyncPlaylist = settingsActions.onSyncPlaylist,
            onDismiss = { showSyncSheet = false },
        )
    }
}

@Composable
private fun VaultAdvancedOverviewTab(
    uiState: VaultUiState,
    bottomPadding: Dp,
    onOpenSyncSheet: () -> Unit,
    onHealAllUnavailable: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "advanced_health_card") {
            VaultHealthCard(
                health = uiState.health,
                unavailableCount = uiState.unavailableTracks.size,
                isHealingTracks = uiState.isHealingTracks,
                onHealAllUnavailable = onHealAllUnavailable,
            )
        }
        item(key = "advanced_sync_card") {
            VaultCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Text(
                    text = "Playlist Sync",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sync playlists from your YouTube Music account or by playlist URL/ID.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                VaultPrimaryButton(
                    onClick = onOpenSyncSheet,
                    enabled = !uiState.isSyncingPlaylist,
                    modifier = Modifier.fillMaxWidth().testTag("advanced_sync_playlist_btn"),
                ) {
                    if (uiState.isSyncingPlaylist) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Syncing Playlist…")
                    } else {
                        VaultIcon(glyph = VaultIconGlyph.SYNC, size = 16.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync Playlist")
                    }
                }
            }
        }
        item(key = "advanced_maintenance_card") {
            VaultMaintenanceCard(
                unavailableCount = uiState.unavailableTracks.size,
                isHealing = uiState.isHealingTracks,
                onHealAllUnavailable = onHealAllUnavailable,
            )
        }
    }
}
