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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge

@Suppress("LongMethod")
@Composable
internal fun AutomationSettingsCard(
    rules: AutomationRules,
    isRunning: Boolean,
    statusMessage: String?,
    onUpdateRules: (AutomationRules) -> Unit,
    onRunNow: () -> Unit,
    modifier: Modifier = Modifier,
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
