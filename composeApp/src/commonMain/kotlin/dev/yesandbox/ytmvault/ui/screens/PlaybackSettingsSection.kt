package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.preferences.VaultUserPreferences
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_playback_auto_open_subtitle
import ytm_vault.composeapp.generated.resources.settings_playback_auto_open_title
import ytm_vault.composeapp.generated.resources.settings_playback_confirm_removal_subtitle
import ytm_vault.composeapp.generated.resources.settings_playback_confirm_removal_title
import ytm_vault.composeapp.generated.resources.settings_playback_lyrics_default_subtitle
import ytm_vault.composeapp.generated.resources.settings_playback_lyrics_default_title
import ytm_vault.composeapp.generated.resources.settings_playback_reset
import ytm_vault.composeapp.generated.resources.settings_playback_show_unavailable_subtitle
import ytm_vault.composeapp.generated.resources.settings_playback_show_unavailable_title
import ytm_vault.composeapp.generated.resources.settings_playback_subtitle
import ytm_vault.composeapp.generated.resources.settings_playback_title

@Composable
internal fun PlaybackSettingsCard(
    preferences: VaultUserPreferences,
    onUpdatePreferences: (VaultUserPreferences) -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(
        modifier = modifier.fillMaxWidth().testTag("playback_settings_card"),
        contentPadding = 16.dp,
    ) {
        Text(
            text = stringResource(Res.string.settings_playback_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.settings_playback_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_playback_auto_open_title),
            subtitle = stringResource(Res.string.settings_playback_auto_open_subtitle),
            checked = preferences.autoOpenPlayerOnPlay,
            enabled = true,
            onCheckedChange = { onUpdatePreferences(preferences.copy(autoOpenPlayerOnPlay = it)) },
            testTag = "toggle_auto_open_player",
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_playback_lyrics_default_title),
            subtitle = stringResource(Res.string.settings_playback_lyrics_default_subtitle),
            checked = preferences.showLyricsByDefault,
            enabled = true,
            onCheckedChange = { onUpdatePreferences(preferences.copy(showLyricsByDefault = it)) },
            testTag = "toggle_show_lyrics_default",
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_playback_confirm_removal_title),
            subtitle = stringResource(Res.string.settings_playback_confirm_removal_subtitle),
            checked = preferences.confirmLocalRemoval,
            enabled = true,
            onCheckedChange = { onUpdatePreferences(preferences.copy(confirmLocalRemoval = it)) },
            testTag = "toggle_confirm_local_removal",
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_playback_show_unavailable_title),
            subtitle = stringResource(Res.string.settings_playback_show_unavailable_subtitle),
            checked = preferences.showUnavailableTracks,
            enabled = true,
            onCheckedChange = { onUpdatePreferences(preferences.copy(showUnavailableTracks = it)) },
            testTag = "toggle_show_unavailable_tracks",
        )

        if (preferences != VaultUserPreferences()) {
            Spacer(modifier = Modifier.height(14.dp))
            VaultSecondaryButton(
                onClick = { onUpdatePreferences(VaultUserPreferences()) },
                modifier = Modifier.fillMaxWidth().testTag("reset_playback_prefs_btn"),
            ) {
                Text(stringResource(Res.string.settings_playback_reset))
            }
        }
    }
}
