package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_account_disconnected
import ytm_vault.composeapp.generated.resources.settings_yt_body_connected
import ytm_vault.composeapp.generated.resources.settings_yt_body_disconnected
import ytm_vault.composeapp.generated.resources.settings_yt_connect
import ytm_vault.composeapp.generated.resources.settings_yt_connected_pill
import ytm_vault.composeapp.generated.resources.settings_yt_reconnect
import ytm_vault.composeapp.generated.resources.settings_yt_sign_out
import ytm_vault.composeapp.generated.resources.settings_yt_title

@Composable
fun YouTubeAccountSettingsCard(
    isConnected: Boolean,
    accountLabel: String?,
    onOpenLogin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val authUser = accountLabel?.takeIf { it.isNotBlank() } ?: "Personal Session"
    VaultCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.settings_yt_title),
                style = MaterialTheme.typography.titleMedium,
            )
            VaultStatusBadge(
                label =
                    if (isConnected) {
                        stringResource(Res.string.settings_yt_connected_pill, 0)
                    } else {
                        stringResource(Res.string.settings_account_disconnected)
                    },
                tone = if (isConnected) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("yt_account_status_pill"),
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text =
                if (isConnected) {
                    stringResource(
                        Res.string.settings_yt_body_connected,
                        authUser,
                    )
                } else {
                    stringResource(Res.string.settings_yt_body_disconnected)
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VaultPrimaryButton(
                text =
                    if (isConnected) {
                        stringResource(Res.string.settings_yt_reconnect)
                    } else {
                        stringResource(Res.string.settings_yt_connect)
                    },
                leadingGlyph = VaultIconGlyph.PERSON,
                onClick = onOpenLogin,
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("yt_connect_button"),
            )
            if (isConnected) {
                VaultSecondaryButton(
                    text = stringResource(Res.string.settings_yt_sign_out),
                    onClick = onSignOut,
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("yt_disconnect_button"),
                )
            }
        }
    }
}
