package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.advanced_diagnostics_title
import ytm_vault.composeapp.generated.resources.diagnostics_body
import ytm_vault.composeapp.generated.resources.diagnostics_clear_buffer
import ytm_vault.composeapp.generated.resources.diagnostics_copy_summary
import ytm_vault.composeapp.generated.resources.diagnostics_empty_hint
import ytm_vault.composeapp.generated.resources.diagnostics_entries_label
import ytm_vault.composeapp.generated.resources.diagnostics_export_jsonl
import ytm_vault.composeapp.generated.resources.p2p_copied_feedback

@Composable
fun DiagnosticsSettingsCard(
    diagnosticEntryCount: Int,
    diagnosticsStatusMessage: String?,
    onBuildDiagnosticsPayload: () -> String,
    onExportDiagnosticsJsonl: () -> Unit,
    onClearDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val clipboard = LocalClipboardManager.current
    var showCopied by remember { mutableStateOf(false) }

    LaunchedEffect(showCopied) {
        if (showCopied) {
            delay(1_800L)
            showCopied = false
        }
    }

    VaultCard(modifier = modifier.fillMaxWidth().testTag("diagnostics_settings_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VaultIcon(
                    glyph = VaultIconGlyph.TERMINAL,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    size = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.advanced_diagnostics_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            VaultStatusBadge(
                label = "JSONL · SANITIZED",
                tone = VaultBadgeTone.VAULTED,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.diagnostics_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VaultRadii.Small))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        chrome.borderWidth,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(VaultRadii.Small),
                    ).padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = stringResource(Res.string.diagnostics_entries_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = diagnosticEntryCount.toString(),
                style = vaultMetricNumberStyle(sizeSp = 16f, weight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("diagnostics_entry_count"),
            )
        }

        if (diagnosticEntryCount == 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.diagnostics_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!diagnosticsStatusMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = diagnosticsStatusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .background(semantics.infoContainer)
                        .border(
                            chrome.borderWidth,
                            semantics.info.copy(
                                alpha =
                                0.45f,
                            ),
                            RoundedCornerShape(VaultRadii.Small),
                        ).padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("diagnostics_status_message"),
            )
        }

        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VaultPrimaryButton(
                text =
                    if (showCopied) {
                        stringResource(Res.string.p2p_copied_feedback)
                    } else {
                        stringResource(Res.string.diagnostics_copy_summary)
                    },
                leadingGlyph = if (showCopied) VaultIconGlyph.CHECK_VERIFIED else VaultIconGlyph.COPY,
                onClick = {
                    val summary = onBuildDiagnosticsPayload()
                    clipboard.setText(AnnotatedString(summary))
                    showCopied = true
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("diagnostics_copy_summary_button"),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                VaultSecondaryButton(
                    text = stringResource(Res.string.diagnostics_export_jsonl),
                    leadingGlyph = VaultIconGlyph.EXPORT,
                    enabled = diagnosticEntryCount > 0,
                    onClick = onExportDiagnosticsJsonl,
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("diagnostics_export_jsonl_button"),
                )
                VaultSecondaryButton(
                    text = stringResource(Res.string.diagnostics_clear_buffer),
                    leadingGlyph = VaultIconGlyph.TRASH,
                    enabled = diagnosticEntryCount > 0,
                    onClick = onClearDiagnostics,
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("diagnostics_clear_buffer_button"),
                )
            }
        }
    }
}
