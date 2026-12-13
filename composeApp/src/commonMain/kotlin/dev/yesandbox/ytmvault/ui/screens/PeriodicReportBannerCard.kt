package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.dateRangeLabel
import dev.yesandbox.ytmvault.ui.components.totalPlays
import dev.yesandbox.ytmvault.ui.components.type
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_report_dismiss
import ytm_vault.composeapp.generated.resources.insights_report_monthly_ready
import ytm_vault.composeapp.generated.resources.insights_report_plays_summary
import ytm_vault.composeapp.generated.resources.insights_report_view
import ytm_vault.composeapp.generated.resources.insights_report_weekly_ready

@Composable
fun PeriodicReportBannerCard(
    report: PeriodicReport,
    onOpenReport: (PeriodicReport) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val headline =
        if (report.type == PeriodicReportType.WEEKLY) {
            stringResource(Res.string.insights_report_weekly_ready)
        } else {
            stringResource(Res.string.insights_report_monthly_ready)
        }

    Surface(
        shape = RoundedCornerShape(VaultRadii.Large),
        color = semantics.infoContainer,
        border = BorderStroke(chrome.borderWidth, semantics.info.copy(alpha = 0.45f)),
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("periodic_report_banner"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(VaultRadii.Small))
                            .background(semantics.info.copy(alpha = 0.16f)),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.INSIGHTS,
                        contentDescription = null,
                        tint = semantics.info,
                        size = 20.dp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text =
                            stringResource(
                                Res.string.insights_report_plays_summary,
                                report.dateRangeLabel,
                                report.totalPlays,
                            ),
                        style = vaultMetricNumberStyle(sizeSp = 12f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                VaultPrimaryButton(
                    text = stringResource(Res.string.insights_report_view),
                    onClick = { onOpenReport(report) },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("periodic_report_view"),
                )
                VaultSecondaryButton(
                    text = stringResource(Res.string.insights_report_dismiss),
                    onClick = onDismiss,
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("periodic_report_dismiss"),
                )
            }
        }
    }
}
