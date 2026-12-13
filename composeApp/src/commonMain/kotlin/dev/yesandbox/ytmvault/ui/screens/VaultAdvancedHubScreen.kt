package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.PortabilitySheetMode
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultAdvancedSection
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultFeedbackBanner
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.player.PlatformBackHandler
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.advanced_hub_back_to_settings
import ytm_vault.composeapp.generated.resources.advanced_hub_subtitle
import ytm_vault.composeapp.generated.resources.advanced_tab_diagnostics
import ytm_vault.composeapp.generated.resources.advanced_tab_overview
import ytm_vault.composeapp.generated.resources.advanced_tab_p2p
import ytm_vault.composeapp.generated.resources.advanced_tab_portability
import ytm_vault.composeapp.generated.resources.advanced_tab_queue
import ytm_vault.composeapp.generated.resources.nav_advanced_hub

@Composable
fun VaultAdvancedHubScreen(
    uiState: VaultUiState,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    settingsActions: SettingsScreenActions,
    queueActions: QueueScreenActions,
    onOpenSyncSheet: () -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier,
    initialSection: VaultAdvancedSection = VaultAdvancedSection.OVERVIEW,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    var activeSection by rememberSaveable(initialSection) { mutableStateOf(initialSection) }
    val tracksById = remember(uiState.allTracks) { uiState.allTracks.associateBy { it.videoId } }

    PlatformBackHandler { settingsActions.onCloseAdvancedHub() }

    Column(modifier = modifier.fillMaxSize().testTag("vault_advanced_hub_screen")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
        ) {
            IconButton(
                onClick = settingsActions.onCloseAdvancedHub,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("advanced_hub_back"),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.BACK,
                    contentDescription = stringResource(Res.string.advanced_hub_back_to_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    size = 20.dp,
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.nav_advanced_hub),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.advanced_hub_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("advanced_hub_section_strip"),
        ) {
            VaultAdvancedSection.entries.forEach { section ->
                FilterChip(
                    selected = activeSection == section,
                    onClick = { activeSection = section },
                    shape = RoundedCornerShape(VaultRadii.Small),
                    colors =
                        FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    label = { Text(sectionTabLabel(section), style = MaterialTheme.typography.labelLarge) },
                    modifier =
                        Modifier.defaultMinSize(minHeight = 48.dp).testTag(
                            "advanced_section_${section.name.lowercase()}",
                        ),
                )
            }
        }

        HorizontalDivider(thickness = chrome.borderWidth, color = MaterialTheme.colorScheme.outlineVariant)

        if (!uiState.vaultStatusMessage.isNullOrBlank()) {
            VaultFeedbackBanner(
                message = uiState.vaultStatusMessage,
                onDismiss = onDismissStatus,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
            )
        }

        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f).fillMaxWidth()) {
            val singleColModifier = if (isExpandedLayout) Modifier.widthIn(max = 780.dp) else Modifier
            when (activeSection) {
                VaultAdvancedSection.OVERVIEW ->
                    VaultAdvancedOverviewTab(
                        uiState = uiState,
                        bottomPadding = bottomPadding,
                        onOpenSyncSheet = onOpenSyncSheet,
                        onRunAutoHeal = settingsActions.onRunBatchAutoHeal,
                        modifier = singleColModifier,
                    )

                VaultAdvancedSection.QUEUE ->
                    QueueScreen(
                        downloadJobs = uiState.downloadJobs,
                        tracksById = tracksById,
                        isProcessingQueue = uiState.isProcessingQueue,
                        queueActions = queueActions,
                        isExpandedLayout = isExpandedLayout,
                        bottomPadding = bottomPadding,
                        isPeerServerRunning = uiState.isPeerServerRunning,
                        peerHostAddress = uiState.peerHostAddress,
                        peerPairingPin = uiState.peerPairingPin,
                        peerPairingUri = uiState.peerPairingUri.orEmpty(),
                        peerConnectInput = uiState.peerConnectInput,
                        isPeerSyncing = uiState.isPeerSyncing,
                        peerSyncStatus = uiState.peerSyncStatus,
                        onStartPeerServer = settingsActions.onStartPeerServer,
                        onStopPeerServer = settingsActions.onStopPeerServer,
                        onUpdatePeerConnectInput = settingsActions.onUpdatePeerConnectInput,
                        onSyncFromPeer = settingsActions.onSyncFromPeer,
                        modifier = if (isExpandedLayout) Modifier.widthIn(max = 1120.dp) else Modifier,
                    )

                VaultAdvancedSection.WIFI_P2P ->
                    SingleCardSectionContainer(bottomPadding, singleColModifier) {
                        WifiPeerSyncPanel(
                            isPeerServerRunning = uiState.isPeerServerRunning,
                            peerHostAddress = uiState.peerHostAddress,
                            peerPairingPin = uiState.peerPairingPin,
                            peerPairingUri = uiState.peerPairingUri.orEmpty(),
                            peerConnectInput = uiState.peerConnectInput,
                            isPeerSyncing = uiState.isPeerSyncing,
                            peerSyncStatus = uiState.peerSyncStatus,
                            onStartPeerServer = settingsActions.onStartPeerServer,
                            onStopPeerServer = settingsActions.onStopPeerServer,
                            onUpdatePeerConnectInput = settingsActions.onUpdatePeerConnectInput,
                            onSyncFromPeer = settingsActions.onSyncFromPeer,
                        )
                    }

                VaultAdvancedSection.PORTABILITY ->
                    SingleCardSectionContainer(bottomPadding, singleColModifier) {
                        PortabilitySummaryCard(
                            portabilityStatusMessage = uiState.portabilityStatusMessage,
                            onOpenExport = { settingsActions.onOpenPortabilityMode(PortabilitySheetMode.EXPORT) },
                            onOpenImport = { settingsActions.onOpenPortabilityMode(PortabilitySheetMode.IMPORT) },
                        )
                    }

                VaultAdvancedSection.DIAGNOSTICS ->
                    SingleCardSectionContainer(bottomPadding, singleColModifier) {
                        DiagnosticsSettingsCard(
                            diagnosticEntryCount = uiState.diagnosticEntryCount,
                            diagnosticsStatusMessage = uiState.diagnosticsStatusMessage,
                            onBuildDiagnosticsPayload = settingsActions.onBuildDiagnosticsPayload,
                            onExportDiagnosticsJsonl = settingsActions.onExportDiagnosticsJsonl,
                            onClearDiagnostics = settingsActions.onClearDiagnostics,
                        )
                    }
            }
        }
    }
}

@Composable
fun VaultAdvancedOverviewTab(
    uiState: VaultUiState,
    bottomPadding: Dp,
    onOpenSyncSheet: () -> Unit,
    onRunAutoHeal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(if (chrome.compactDensity) 10.dp else 14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "overview_health") { VaultHealthCard(health = uiState.healthSummary) }
        item(key = "overview_sync") {
            VaultPlaylistSyncCard(isSyncingPlaylist = uiState.isSyncingPlaylist, onOpenSyncSheet = onOpenSyncSheet)
        }
        item(key = "overview_maintenance") {
            VaultMaintenanceCard(
                unavailableCount = uiState.healthSummary.unavailableTracks,
                isHealingTracks = uiState.isHealingTracks,
                onRunAutoHeal = onRunAutoHeal,
            )
        }
    }
}

@Composable
private fun SingleCardSectionContainer(
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "section_primary_card") { content() }
    }
}

@Composable
private fun sectionTabLabel(section: VaultAdvancedSection): String =
    when (section) {
        VaultAdvancedSection.OVERVIEW -> stringResource(Res.string.advanced_tab_overview)
        VaultAdvancedSection.QUEUE -> stringResource(Res.string.advanced_tab_queue)
        VaultAdvancedSection.WIFI_P2P -> stringResource(Res.string.advanced_tab_p2p)
        VaultAdvancedSection.PORTABILITY -> stringResource(Res.string.advanced_tab_portability)
        VaultAdvancedSection.DIAGNOSTICS -> stringResource(Res.string.advanced_tab_diagnostics)
    }
