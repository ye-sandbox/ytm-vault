package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSectionChip
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.dateRangeLabel
import dev.yesandbox.ytmvault.ui.components.notified
import dev.yesandbox.ytmvault.ui.components.totalPlays
import dev.yesandbox.ytmvault.ui.components.type
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_report_monthly_ready
import ytm_vault.composeapp.generated.resources.insights_report_plays_summary
import ytm_vault.composeapp.generated.resources.insights_report_weekly_ready
import ytm_vault.composeapp.generated.resources.insights_source_all
import ytm_vault.composeapp.generated.resources.insights_source_local
import ytm_vault.composeapp.generated.resources.settings_reports_empty
import ytm_vault.composeapp.generated.resources.settings_reports_generate_monthly
import ytm_vault.composeapp.generated.resources.settings_reports_generate_weekly
import ytm_vault.composeapp.generated.resources.settings_reports_monthly_toggle
import ytm_vault.composeapp.generated.resources.settings_reports_monthly_toggle_sub
import ytm_vault.composeapp.generated.resources.settings_reports_recent_header
import ytm_vault.composeapp.generated.resources.settings_reports_section_title
import ytm_vault.composeapp.generated.resources.settings_reports_source_label
import ytm_vault.composeapp.generated.resources.settings_reports_weekly_toggle
import ytm_vault.composeapp.generated.resources.settings_reports_weekly_toggle_sub

@Composable
fun PeriodicReportsSettingsSection(
    weeklyEnabled: Boolean,
    monthlyEnabled: Boolean,
    sourceFilter: InsightsSourceFilter,
    isGeneratingReport: Boolean,
    reports: List<PeriodicReport>,
    onToggleWeeklyReport: (Boolean) -> Unit,
    onToggleMonthlyReport: (Boolean) -> Unit,
    onSelectSourceFilter: (InsightsSourceFilter) -> Unit,
    onGenerateReport: (PeriodicReportType) -> Unit,
    onOpenReport: (PeriodicReport) -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.settings_reports_section_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (isGeneratingReport) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_reports_weekly_toggle),
            subtitle = stringResource(Res.string.settings_reports_weekly_toggle_sub),
            checked = weeklyEnabled,
            onCheckedChange = onToggleWeeklyReport,
            testTag = "toggle_weekly_reports",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingsSwitchRow(
            title = stringResource(Res.string.settings_reports_monthly_toggle),
            subtitle = stringResource(Res.string.settings_reports_monthly_toggle_sub),
            checked = monthlyEnabled,
            onCheckedChange = onToggleMonthlyReport,
            testTag = "toggle_monthly_reports",
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(Res.string.settings_reports_source_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VaultSectionChip(
                label = stringResource(Res.string.insights_source_all),
                selected = sourceFilter == InsightsSourceFilter.ALL_SOURCES,
                onClick = { onSelectSourceFilter(InsightsSourceFilter.ALL_SOURCES) },
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("report_source_all"),
            )
            VaultSectionChip(
                label = stringResource(Res.string.insights_source_local),
                selected = sourceFilter == InsightsSourceFilter.LOCAL_ONLY,
                onClick = { onSelectSourceFilter(InsightsSourceFilter.LOCAL_ONLY) },
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("report_source_local"),
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VaultSecondaryButton(
                text = stringResource(Res.string.settings_reports_generate_weekly),
                enabled = !isGeneratingReport,
                onClick = { onGenerateReport(PeriodicReportType.WEEKLY) },
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("generate_weekly_report_button"),
            )
            VaultSecondaryButton(
                text = stringResource(Res.string.settings_reports_generate_monthly),
                enabled = !isGeneratingReport,
                onClick = { onGenerateReport(PeriodicReportType.MONTHLY) },
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("generate_monthly_report_button"),
            )
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(Res.string.settings_reports_recent_header),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))

        if (reports.isEmpty()) {
            Text(
                text = stringResource(Res.string.settings_reports_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                reports.forEach { report ->
                    val label =
                        if (report.type == PeriodicReportType.WEEKLY) {
                            stringResource(Res.string.insights_report_weekly_ready)
                        } else {
                            stringResource(Res.string.insights_report_monthly_ready)
                        }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(VaultRadii.Small))
                                .clickable { onOpenReport(report) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("settings_report_${report.id}"),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text =
                                    stringResource(
                                        Res.string.insights_report_plays_summary,
                                        report.dateRangeLabel,
                                        report.totalPlays,
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!report.notified) {
                            VaultStatusBadge(label = "NEW", tone = VaultBadgeTone.INFO)
                            Spacer(Modifier.width(8.dp))
                        }
                        VaultIcon(
                            glyph = VaultIconGlyph.CHEVRON_RIGHT,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 18.dp,
                        )
                    }
                }
            }
        }
    }
}
