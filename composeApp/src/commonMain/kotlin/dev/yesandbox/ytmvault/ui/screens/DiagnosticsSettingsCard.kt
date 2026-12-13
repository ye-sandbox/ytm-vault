package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_diagnostics_body
import ytm_vault.composeapp.generated.resources.settings_diagnostics_clear
import ytm_vault.composeapp.generated.resources.settings_diagnostics_copied
import ytm_vault.composeapp.generated.resources.settings_diagnostics_copy
import ytm_vault.composeapp.generated.resources.settings_diagnostics_count
import ytm_vault.composeapp.generated.resources.settings_diagnostics_export
import ytm_vault.composeapp.generated.resources.settings_diagnostics_title

@Composable
internal fun DiagnosticsSettingsCard(
    entryCount: Int,
    statusMessage: String?,
    onBuildClipboardPayload: () -> String,
    onExportJsonl: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf(false) }

    VaultCard(modifier = modifier.fillMaxWidth().testTag("diagnostics_card"), contentPadding = 16.dp) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.settings_diagnostics_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            VaultStatusBadge(
                entryCount.toString(),
                if (entryCount > 0) VaultBadgeTone.TOMBSTONED else VaultBadgeTone.VAULTED,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.settings_diagnostics_count, entryCount),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("diagnostics_entry_count"),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(Res.string.settings_diagnostics_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val feedback =
            when {
                copiedNotice -> stringResource(Res.string.settings_diagnostics_copied)
                !statusMessage.isNullOrBlank() -> statusMessage
                else -> null
            }
        if (feedback != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = feedback,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("diagnostics_status_message"),
            )
        }
        Spacer(Modifier.height(12.dp))
        VaultPrimaryButton(
            onClick = {
                clipboard.setText(AnnotatedString(onBuildClipboardPayload()))
                copiedNotice = true
            },
            modifier = Modifier.fillMaxWidth().testTag("diagnostics_copy_btn"),
        ) {
            Text(stringResource(Res.string.settings_diagnostics_copy))
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = {
                    copiedNotice = false
                    onExportJsonl()
                },
                enabled = entryCount > 0,
                modifier = Modifier.weight(1f).testTag("diagnostics_export_btn"),
            ) {
                Text(stringResource(Res.string.settings_diagnostics_export))
            }
            TextButton(
                onClick = {
                    copiedNotice = false
                    onClear()
                },
                enabled = entryCount > 0,
                modifier = Modifier.testTag("diagnostics_clear_btn"),
            ) {
                Text(stringResource(Res.string.settings_diagnostics_clear))
            }
        }
    }
}
