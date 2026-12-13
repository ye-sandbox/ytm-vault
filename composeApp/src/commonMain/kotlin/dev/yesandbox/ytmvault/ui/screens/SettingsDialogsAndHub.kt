package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_advanced_entry_body
import ytm_vault.composeapp.generated.resources.settings_advanced_entry_title
import ytm_vault.composeapp.generated.resources.settings_open_advanced

@Composable
fun VaultAdvancedEntryCard(
    health: VaultHealthSummary,
    onOpenVaultAdvancedHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.settings_advanced_entry_title),
                style = MaterialTheme.typography.titleMedium,
            )
            VaultStatusBadge(
                label = "${health.downloadedTracks} OFFLINE",
                tone = VaultBadgeTone.VAULTED,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.settings_advanced_entry_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            EntryStatCell("Queued", "${health.pendingJobs}")
            EntryStatCell("Unavailable", "${health.unavailableTracks}")
            EntryStatCell("Vaulted", "${health.downloadedTracks}/${health.totalTracks}")
        }
        Spacer(Modifier.height(16.dp))
        VaultPrimaryButton(
            text = stringResource(Res.string.settings_open_advanced),
            leadingGlyph = VaultIconGlyph.VAULT,
            onClick = onOpenVaultAdvancedHub,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("open_advanced_hub"),
        )
    }
}

@Composable
private fun EntryStatCell(
    label: String,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = vaultMetricNumberStyle(sizeSp = 16f))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
