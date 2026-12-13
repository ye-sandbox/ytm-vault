package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LinearProgressIndicator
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
import dev.yesandbox.ytmvault.auth.YouTubeLoginDialog
import dev.yesandbox.ytmvault.theme.VaultBrandAccent
import dev.yesandbox.ytmvault.theme.VaultColorSchemeMode
import dev.yesandbox.ytmvault.theme.VaultPalette
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.ui.QueueScreenActions
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_maintenance_body
import ytm_vault.composeapp.generated.resources.settings_maintenance_healing
import ytm_vault.composeapp.generated.resources.settings_maintenance_pending_count
import ytm_vault.composeapp.generated.resources.settings_maintenance_run_heal
import ytm_vault.composeapp.generated.resources.settings_maintenance_title

private val SettingsExpandedThreshold = 720.dp
private val SettingsMaxGridWidth = 1120.dp

@Suppress("LongMethod", "LongParameterList")
@Composable
fun SettingsScreen(
    uiState: VaultUiState,
    themePreferences: VaultThemePreferences,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: SettingsScreenActions,
    onSetScheme: (VaultColorSchemeMode) -> Unit,
    onSetPalette: (VaultPalette) -> Unit,
    onSetAccent: (VaultBrandAccent) -> Unit,
    onSetSolidSurfaces: (Boolean) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    queueActions: QueueScreenActions = QueueScreenActions({}, {}, {}, {}, {}),
) {
    var showPaletteBrowser by rememberSaveable { mutableStateOf(false) }
    var showYouTubeLoginDialog by rememberSaveable { mutableStateOf(false) }
    var portabilityMode by rememberSaveable { mutableStateOf<PortabilitySheetMode?>(null) }

    val appearanceCard: @Composable () -> Unit = {
        AppearanceSettingsCard(
            preferences = themePreferences,
            onSetScheme = onSetScheme,
            onSetPalette = onSetPalette,
            onSetAccent = onSetAccent,
            onSetSolidSurfaces = onSetSolidSurfaces,
            onSetHighContrast = onSetHighContrast,
            onOpenPaletteBrowser = { showPaletteBrowser = true },
        )
    }
    val automationCard: @Composable () -> Unit = {
        AutomationSettingsCard(
            rules = uiState.automationRules,
            isRunning = uiState.isRunningAutomation,
            statusMessage = uiState.automationStatusMessage,
            onUpdateRules = actions.onUpdateAutomationRules,
            onRunNow = actions.onRunAutomationNow,
            periodicReports = uiState.periodicReports,
            isGeneratingReport = uiState.isGeneratingReport,
            onGenerateReport = actions.onGeneratePeriodicReport,
            onOpenReport = actions.onOpenPeriodicReport,
        )
    }
    val ytCard: @Composable () -> Unit = {
        YouTubeAccountSettingsCard(
            uiState = uiState,
            onOpenLoginDialog = { showYouTubeLoginDialog = true },
            onLogout = actions.onYouTubeLogout,
        )
    }
    val lastFmCard: @Composable () -> Unit = { LastFmAccountSettingsCard(uiState = uiState, actions = actions) }
    val listenBrainzCard: @Composable () -> Unit = {
        ListenBrainzAccountSettingsCard(uiState = uiState, actions = actions)
    }
    val vaultAdvancedCard: @Composable () -> Unit = {
        VaultAdvancedEntryCard(
            pendingJobs = uiState.health.pendingJobs,
            unavailableCount = uiState.unavailableTracks.size,
            onOpenHub = actions.onOpenVaultAdvancedHub,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = isExpandedLayout || maxWidth >= SettingsExpandedThreshold
        val padding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding)

        if (uiState.isVaultAdvancedHubOpen) {
            VaultAdvancedHubScreen(
                uiState = uiState,
                isExpandedLayout = isExpanded,
                bottomPadding = bottomPadding,
                settingsActions = actions,
                queueActions = queueActions,
                onOpenPortability = { mode -> portabilityMode = mode },
                onClose = actions.onCloseVaultAdvancedHub,
            )
        } else if (isExpanded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .widthIn(max = SettingsMaxGridWidth)
                            .testTag("settings_expanded_grid"),
                    contentPadding = padding,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "settings_two_column_grid", contentType = "settings_grid") {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.Top) {
                            Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) {
                                appearanceCard()
                                automationCard()
                            }
                            Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) {
                                ytCard()
                                lastFmCard()
                                listenBrainzCard()
                                vaultAdvancedCard()
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("settings_compact_list"),
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "appearance_card", contentType = "appearance") { appearanceCard() }
                item(key = "automation_card", contentType = "automation") { automationCard() }
                item(key = "yt_account_card", contentType = "yt_account") { ytCard() }
                item(key = "lastfm_account_card", contentType = "lastfm_account") { lastFmCard() }
                item(key = "listenbrainz_account_card", contentType = "listenbrainz_account") { listenBrainzCard() }
                item(key = "vault_advanced_card", contentType = "vault_advanced") { vaultAdvancedCard() }
            }
        }

        if (showPaletteBrowser) {
            PaletteBrowserSheet(
                selectedPalette = themePreferences.palette,
                accent = themePreferences.accent,
                isExpandedLayout = isExpanded,
                onSelectPalette = onSetPalette,
                onDismiss = { showPaletteBrowser = false },
            )
        }
        if (showYouTubeLoginDialog) {
            YouTubeLoginDialog(
                onResult = { result ->
                    showYouTubeLoginDialog = false
                    actions.onYouTubeLoginResult(result)
                },
            )
        }
        portabilityMode?.let { activeMode ->
            PortabilityModalSheet(
                mode = activeMode,
                playlists = uiState.playlists,
                isExpandedLayout = isExpanded,
                isBusy = uiState.isPortabilityBusy,
                onConfirmExport = actions.onExportPlaylist,
                onConfirmImport = actions.onImportPlaylist,
                onDismiss = { portabilityMode = null },
            )
        }
    }
}

@Composable
private fun VaultAdvancedEntryCard(
    pendingJobs: Int,
    unavailableCount: Int,
    onOpenHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("vault_advanced_entry_card"), contentPadding = 16.dp) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                text = "Vault & Advanced",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            VaultIcon(
                glyph = VaultIconGlyph.VAULT,
                size = 18.dp,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Queue, Sync, Wi-Fi P2P, Portability, Vault Health & Diagnostics",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (pendingJobs > 0 || unavailableCount > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$pendingJobs queued • $unavailableCount unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        VaultSecondaryButton(
            onClick = onOpenHub,
            modifier = Modifier.fillMaxWidth().testTag("open_vault_advanced_btn"),
        ) {
            VaultIcon(glyph = VaultIconGlyph.QUEUE, size = 16.dp)
            Spacer(Modifier.width(8.dp))
            Text("Open Vault & Advanced")
        }
    }
}

@Composable
internal fun VaultMaintenanceCard(
    unavailableCount: Int,
    isHealing: Boolean,
    onHealAllUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth().testTag("maintenance_card"), contentPadding = 16.dp) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.settings_maintenance_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            VaultStatusBadge(
                unavailableCount.toString(),
                if (unavailableCount > 0) VaultBadgeTone.TOMBSTONED else VaultBadgeTone.VAULTED,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.settings_maintenance_pending_count, unavailableCount),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("maintenance_unavailable_count"),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(Res.string.settings_maintenance_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isHealing) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth().testTag("maintenance_healing_indicator"))
        }
        Spacer(Modifier.height(12.dp))
        VaultPrimaryButton(
            onClick = onHealAllUnavailable,
            enabled = !isHealing && unavailableCount > 0,
            modifier = Modifier.fillMaxWidth().testTag("maintenance_heal_all_btn"),
        ) {
            VaultIcon(VaultIconGlyph.HEAL, size = 16.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(
                    if (isHealing) {
                        Res.string.settings_maintenance_healing
                    } else {
                        Res.string.settings_maintenance_run_heal
                    },
                ),
            )
        }
    }
}
