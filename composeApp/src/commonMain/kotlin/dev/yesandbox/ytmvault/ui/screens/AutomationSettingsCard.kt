package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Suppress("LongMethod")
@Composable
internal fun AutomationSettingsCard(
    rules: AutomationRules,
    isRunning: Boolean,
    statusMessage: String?,
    onUpdateRules: (AutomationRules) -> Unit,
    onRunNow: () -> Unit,
    modifier: Modifier = Modifier,
    periodicReports: ImmutableList<PeriodicReport> = persistentListOf(),
    isGeneratingReport: Boolean = false,
    onGenerateReport: (PeriodicReportType) -> Unit = {},
    onOpenReport: (PeriodicReport) -> Unit = {},
) {
    VaultCard(
        modifier = modifier.fillMaxWidth().testTag("automation_settings_card"),
        contentPadding = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Background Automation",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Keep playlists, offline audio, metadata, and lyrics fresh automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            VaultStatusBadge(
                label = if (rules.wifiOnly) "WI-FI ONLY" else "ANY NETWORK",
                tone = if (rules.wifiOnly) VaultBadgeTone.VAULTED else VaultBadgeTone.INFO,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        AutomationRuleRow(
            title = "Auto-Sync Playlists",
            subtitle = "Sync offline-enabled playlists in the background",
            checked = rules.autoSync,
            onCheckedChange = { onUpdateRules(rules.copy(autoSync = it)) },
            tag = "automation_toggle_sync",
        )
        AutomationRuleRow(
            title = "Auto-Download Audio",
            subtitle = "Download missing tracks for offline playback",
            checked = rules.autoDownload,
            onCheckedChange = { onUpdateRules(rules.copy(autoDownload = it)) },
            tag = "automation_toggle_download",
        )
        AutomationRuleRow(
            title = "Auto-Enrich Metadata & Lyrics",
            subtitle = "Fetch album tags, HD covers, and synced lyrics",
            checked = rules.autoEnrichMetadataAndLyrics,
            onCheckedChange = { onUpdateRules(rules.copy(autoEnrichMetadataAndLyrics = it)) },
            tag = "automation_toggle_enrich",
        )
        AutomationRuleRow(
            title = "Silent Auto-Heal",
            subtitle = "Replace unavailable tracks quietly in the background",
            checked = rules.silentAutoHeal,
            onCheckedChange = { onUpdateRules(rules.copy(silentAutoHeal = it)) },
            tag = "automation_toggle_heal",
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        AutomationRuleRow(
            title = "Wi-Fi Only",
            subtitle = "Pause sync, downloads, and enrichment on metered data",
            checked = rules.wifiOnly,
            onCheckedChange = { onUpdateRules(rules.copy(wifiOnly = it)) },
            tag = "automation_toggle_wifi",
        )
        AutomationRuleRow(
            title = "Battery-Friendly",
            subtitle = "Defer background work when battery is low",
            checked = rules.batteryFriendly,
            onCheckedChange = { onUpdateRules(rules.copy(batteryFriendly = it)) },
            tag = "automation_toggle_battery",
        )

        statusMessage?.takeIf { it.isNotBlank() }?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("automation_status_message"),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        VaultSecondaryButton(
            onClick = onRunNow,
            enabled = !isRunning,
            modifier = Modifier.fillMaxWidth().testTag("automation_run_now_btn"),
        ) {
            if (isRunning) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Running Automation…")
            } else {
                VaultIcon(glyph = VaultIconGlyph.SYNC, size = 16.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run Automation Now")
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        PeriodicReportsSettingsSection(
            rules = rules,
            periodicReports = periodicReports,
            isGeneratingReport = isGeneratingReport,
            onUpdateRules = onUpdateRules,
            onGenerateReport = onGenerateReport,
            onOpenReport = onOpenReport,
        )
    }
}

@Suppress("LongMethod")
@Composable
private fun PeriodicReportsSettingsSection(
    rules: AutomationRules,
    periodicReports: ImmutableList<PeriodicReport>,
    isGeneratingReport: Boolean,
    onUpdateRules: (AutomationRules) -> Unit,
    onGenerateReport: (PeriodicReportType) -> Unit,
    onOpenReport: (PeriodicReport) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Periodic Listening Reports",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Automatic weekly and monthly listening summaries with local notifications.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))

        AutomationRuleRow(
            title = "Weekly Report",
            subtitle = "Generate a summary every week",
            checked = rules.weeklyReportEnabled,
            onCheckedChange = { onUpdateRules(rules.copy(weeklyReportEnabled = it)) },
            tag = "reports_toggle_weekly",
        )
        AutomationRuleRow(
            title = "Monthly Report",
            subtitle = "Generate a summary every month",
            checked = rules.monthlyReportEnabled,
            onCheckedChange = { onUpdateRules(rules.copy(monthlyReportEnabled = it)) },
            tag = "reports_toggle_monthly",
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Report Source",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        InsightsSourceFilterBar(
            selected = rules.reportSourceFilter,
            onSelect = { onUpdateRules(rules.copy(reportSourceFilter = it)) },
        )

        if (rules.weeklyReportEnabled || rules.monthlyReportEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            NotificationPermissionCard(hasDownloadJobs = true)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VaultSecondaryButton(
                onClick = { onGenerateReport(PeriodicReportType.WEEKLY) },
                enabled = !isGeneratingReport,
                modifier = Modifier.weight(1f).testTag("reports_generate_weekly_btn"),
            ) {
                Text(if (isGeneratingReport) "Generating…" else "Generate Weekly")
            }
            VaultSecondaryButton(
                onClick = { onGenerateReport(PeriodicReportType.MONTHLY) },
                enabled = !isGeneratingReport,
                modifier = Modifier.weight(1f).testTag("reports_generate_monthly_btn"),
            ) {
                Text("Generate Monthly")
            }
        }

        if (periodicReports.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Report History",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                periodicReports.take(5).forEach { report ->
                    Surface(
                        onClick = { onOpenReport(report) },
                        shape = RoundedCornerShape(VaultRadii.Small),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().testTag("report_history_${report.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val typeLabel =
                                    if (report.reportType == PeriodicReportType.WEEKLY) "Weekly" else "Monthly"
                                val srcLabel =
                                    if (report.sourceFilter == InsightsSourceFilter.LOCAL_ONLY) {
                                        "Local only"
                                    } else {
                                        "Local + External"
                                    }
                                Text(
                                    text = "$typeLabel · ${report.periodStart} → ${report.periodEnd}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val topArtist = report.summary.topArtistName
                                val topSuffix = if (topArtist != null) " · Top: $topArtist" else ""
                                Text(
                                    text = "${report.summary.totalPlays} plays · $srcLabel$topSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutomationRuleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}
