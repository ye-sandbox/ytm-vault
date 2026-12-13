package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import ytm_vault.composeapp.generated.resources.settings_lb_body
import ytm_vault.composeapp.generated.resources.settings_lb_disconnect
import ytm_vault.composeapp.generated.resources.settings_lb_save_token
import ytm_vault.composeapp.generated.resources.settings_lb_title
import ytm_vault.composeapp.generated.resources.settings_lb_token_label

@Composable
fun ListenBrainzAccountSettingsCard(
    isConnected: Boolean,
    isBusy: Boolean,
    statusMessage: String?,
    onSaveToken: (String) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
    initialToken: String = "",
) {
    var tokenInput by rememberSaveable { mutableStateOf(initialToken) }

    VaultCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.settings_lb_title),
                style = MaterialTheme.typography.titleMedium,
            )
            VaultStatusBadge(
                label =
                    if (isConnected) {
                        "@connected"
                    } else {
                        stringResource(Res.string.settings_account_disconnected)
                    },
                tone = if (isConnected) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("listenbrainz_status_pill"),
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.settings_lb_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isBusy) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("listenbrainz_busy_indicator"),
            )
        }

        if (!statusMessage.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("listenbrainz_status_message"),
            )
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = tokenInput,
            onValueChange = { tokenInput = it },
            singleLine = true,
            enabled = !isBusy,
            visualTransformation = PasswordVisualTransformation(),
            label = { Text(stringResource(Res.string.settings_lb_token_label)) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("listenbrainz_token_input"),
        )

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VaultPrimaryButton(
                text = stringResource(Res.string.settings_lb_save_token),
                leadingGlyph = VaultIconGlyph.LOCK,
                enabled = !isBusy && tokenInput.isNotBlank(),
                isLoading = isBusy,
                onClick = { onSaveToken(tokenInput) },
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("listenbrainz_save_token_button"),
            )
            if (isConnected) {
                VaultSecondaryButton(
                    text = stringResource(Res.string.settings_lb_disconnect),
                    enabled = !isBusy,
                    onClick = {
                        tokenInput = ""
                        onDisconnect()
                    },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("listenbrainz_disconnect_button"),
                )
            }
        }
    }
}
