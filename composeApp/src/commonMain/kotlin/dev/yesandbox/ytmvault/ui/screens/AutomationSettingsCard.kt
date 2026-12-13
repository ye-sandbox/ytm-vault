package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_auto_download_audio
import ytm_vault.composeapp.generated.resources.settings_auto_download_audio_sub
import ytm_vault.composeapp.generated.resources.settings_auto_enrich_metadata
import ytm_vault.composeapp.generated.resources.settings_auto_enrich_metadata_sub
import ytm_vault.composeapp.generated.resources.settings_auto_heal_silent
import ytm_vault.composeapp.generated.resources.settings_auto_heal_silent_sub
import ytm_vault.composeapp.generated.resources.settings_auto_sync_playlists
import ytm_vault.composeapp.generated.resources.settings_auto_sync_playlists_sub
import ytm_vault.composeapp.generated.resources.settings_automation
import ytm_vault.composeapp.generated.resources.settings_automation_any_badge
import ytm_vault.composeapp.generated.resources.settings_automation_wifi_badge
import ytm_vault.composeapp.generated.resources.settings_constraint_battery
import ytm_vault.composeapp.generated.resources.settings_constraint_battery_sub
import ytm_vault.composeapp.generated.resources.settings_constraint_wifi
import ytm_vault.composeapp.generated.resources.settings_constraint_wifi_sub
import ytm_vault.composeapp.generated.resources.settings_constraints_header
import ytm_vault.composeapp.generated.resources.settings_run_automation_now
import ytm_vault.composeapp.generated.resources.settings_running_automation

@Composable
fun AutomationSettingsCard(
    rules: AutomationRules,
    isRunningAutomation: Boolean,
    automationStatusMessage: String?,
    isGeneratingReport: Boolean,
    periodicReports: List<PeriodicReport>,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        VaultCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.settings_automation),
                    style = MaterialTheme.typography.titleMedium,
                )
                VaultStatusBadge(
                    label =
                        if (rules.wifiOnly) {
                            stringResource(Res.string.settings_automation_wifi_badge)
                        } else {
                            stringResource(Res.string.settings_automation_any_badge)
                        },
                    tone = if (rules.wifiOnly) VaultBadgeTone.VAULTED else VaultBadgeTone.INFO,
                    modifier = Modifier.testTag("automation_network_badge"),
                )
            }

            Spacer(Modifier.height(8.dp))
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_auto_sync_playlists),
                subtitle = stringResource(Res.string.settings_auto_sync_playlists_sub, 24),
                checked = rules.autoSync,
                onCheckedChange = actions.onSetAutoSyncPlaylists,
                testTag = "toggle_auto_sync_playlists",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsSwitchRow(
                title = stringResource(Res.string.settings_auto_download_audio),
                subtitle = stringResource(Res.string.settings_auto_download_audio_sub, 160),
                checked = rules.autoDownload,
                onCheckedChange = actions.onSetAutoDownloadAudio,
                testTag = "toggle_auto_download_audio",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsSwitchRow(
                title = stringResource(Res.string.settings_auto_enrich_metadata),
                subtitle = stringResource(Res.string.settings_auto_enrich_metadata_sub),
                checked = rules.autoEnrichMetadataAndLyrics,
                onCheckedChange = actions.onSetAutoEnrichMetadata,
                testTag = "toggle_auto_enrich_metadata",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsSwitchRow(
                title = stringResource(Res.string.settings_auto_heal_silent),
                subtitle = stringResource(Res.string.settings_auto_heal_silent_sub),
                checked = rules.silentAutoHeal,
                onCheckedChange = actions.onSetAutoHealTombstones,
                testTag = "toggle_auto_heal",
            )

            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(Res.string.settings_constraints_header),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp),
            )
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_constraint_wifi),
                subtitle = stringResource(Res.string.settings_constraint_wifi_sub),
                checked = rules.wifiOnly,
                onCheckedChange = actions.onSetWifiOnly,
                testTag = "toggle_wifi_only",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsSwitchRow(
                title = stringResource(Res.string.settings_constraint_battery),
                subtitle = stringResource(Res.string.settings_constraint_battery_sub),
                checked = rules.batteryFriendly,
                onCheckedChange = actions.onSetBatteryFriendly,
                testTag = "toggle_battery_friendly",
            )

            if (!automationStatusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = automationStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag("automation_status_message"),
                )
            }

            Spacer(Modifier.height(12.dp))
            VaultPrimaryButton(
                text =
                    if (isRunningAutomation) {
                        stringResource(Res.string.settings_running_automation)
                    } else {
                        stringResource(Res.string.settings_run_automation_now)
                    },
                leadingGlyph = VaultIconGlyph.AUTOMATION,
                enabled = !isRunningAutomation,
                isLoading = isRunningAutomation,
                onClick = actions.onRunAutomationNow,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("run_automation_now_button"),
            )
        }

        PeriodicReportsSettingsSection(
            weeklyEnabled = rules.weeklyReportEnabled,
            monthlyEnabled = rules.monthlyReportEnabled,
            sourceFilter = rules.reportSourceFilter,
            isGeneratingReport = isGeneratingReport,
            reports = periodicReports,
            onToggleWeeklyReport = actions.onSetWeeklyReportsEnabled,
            onToggleMonthlyReport = actions.onSetMonthlyReportsEnabled,
            onSelectSourceFilter = actions.onSetReportSourceFilter,
            onGenerateReport = actions.onGeneratePeriodicReport,
            onOpenReport = actions.onOpenPeriodicReport,
        )
    }
}
