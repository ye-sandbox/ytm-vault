package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.preferences.VaultUserPreferences
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.hasCustomPlaybackSettings
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_auto_open_player
import ytm_vault.composeapp.generated.resources.settings_auto_open_player_sub
import ytm_vault.composeapp.generated.resources.settings_confirm_local_removal_sub
import ytm_vault.composeapp.generated.resources.settings_confirm_local_removal_title
import ytm_vault.composeapp.generated.resources.settings_playback_title
import ytm_vault.composeapp.generated.resources.settings_reset_playback
import ytm_vault.composeapp.generated.resources.settings_show_lyrics_default
import ytm_vault.composeapp.generated.resources.settings_show_lyrics_default_sub
import ytm_vault.composeapp.generated.resources.settings_show_unavailable
import ytm_vault.composeapp.generated.resources.settings_show_unavailable_sub

@Composable
fun PlaybackSettingsCard(
    preferences: VaultUserPreferences,
    onSetAutoOpenPlayerOnPlay: (Boolean) -> Unit,
    onSetShowLyricsByDefault: (Boolean) -> Unit,
    onSetConfirmLocalRemoval: (Boolean) -> Unit,
    onSetShowUnavailableTracks: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.settings_playback_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))

        SettingsSwitchRow(
            title = stringResource(Res.string.settings_auto_open_player),
            subtitle = stringResource(Res.string.settings_auto_open_player_sub),
            checked = preferences.autoOpenPlayerOnPlay,
            onCheckedChange = onSetAutoOpenPlayerOnPlay,
            testTag = "toggle_auto_open_player",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingsSwitchRow(
            title = stringResource(Res.string.settings_show_lyrics_default),
            subtitle = stringResource(Res.string.settings_show_lyrics_default_sub),
            checked = preferences.showLyricsByDefault,
            onCheckedChange = onSetShowLyricsByDefault,
            testTag = "toggle_show_lyrics_default",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingsSwitchRow(
            title = stringResource(Res.string.settings_confirm_local_removal_title),
            subtitle = stringResource(Res.string.settings_confirm_local_removal_sub),
            checked = preferences.confirmLocalRemoval,
            onCheckedChange = onSetConfirmLocalRemoval,
            testTag = "toggle_confirm_local_removal",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingsSwitchRow(
            title = stringResource(Res.string.settings_show_unavailable),
            subtitle = stringResource(Res.string.settings_show_unavailable_sub),
            checked = preferences.showUnavailableTracks,
            onCheckedChange = onSetShowUnavailableTracks,
            testTag = "toggle_show_unavailable_tracks",
        )

        if (preferences.hasCustomPlaybackSettings) {
            Spacer(Modifier.height(12.dp))
            VaultSecondaryButton(
                text = stringResource(Res.string.settings_reset_playback),
                onClick = onResetDefaults,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("reset_playback_defaults"),
            )
        }
    }
}

/**
 * Accessible switch row (>= 48.dp height) merging title, subtitle, and toggle semantics cleanly.
 */
@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val verticalPad = if (chrome.compactDensity) 6.dp else 10.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(VaultRadii.Small))
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                ).padding(vertical = verticalPad, horizontal = 4.dp)
                .testTag(testTag),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}
