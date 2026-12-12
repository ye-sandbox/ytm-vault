package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_lastfm_api_key_label
import ytm_vault.composeapp.generated.resources.settings_lastfm_api_secret_label
import ytm_vault.composeapp.generated.resources.settings_lastfm_approval_heading
import ytm_vault.composeapp.generated.resources.settings_lastfm_approval_hint
import ytm_vault.composeapp.generated.resources.settings_lastfm_begin_auth
import ytm_vault.composeapp.generated.resources.settings_lastfm_complete_auth
import ytm_vault.composeapp.generated.resources.settings_lastfm_copied
import ytm_vault.composeapp.generated.resources.settings_lastfm_copy_url
import ytm_vault.composeapp.generated.resources.settings_lastfm_open_url

@Suppress("LongMethod", "LongParameterList")
@Composable
internal fun LastFmDisconnectedFlow(
    apiKey: String,
    apiSecret: String,
    onApiKeyChange: (String) -> Unit,
    onApiSecretChange: (String) -> Unit,
    approvalUrl: String?,
    pendingToken: String?,
    isBusy: Boolean,
    copiedUrl: Boolean,
    onCopiedUrl: () -> Unit,
    onBeginAuth: () -> Unit,
    onCompleteAuth: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val chrome = LocalVaultThemeChromeConfig.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            enabled = !isBusy,
            label = { Text(stringResource(Res.string.settings_lastfm_api_key_label)) },
            singleLine = true,
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier = Modifier.fillMaxWidth().testTag("lastfm_api_key_input"),
        )
        OutlinedTextField(
            value = apiSecret,
            onValueChange = onApiSecretChange,
            enabled = !isBusy,
            label = { Text(stringResource(Res.string.settings_lastfm_api_secret_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier = Modifier.fillMaxWidth().testTag("lastfm_api_secret_input"),
        )
        VaultPrimaryButton(
            onClick = onBeginAuth,
            enabled = !isBusy && apiKey.isNotBlank() && apiSecret.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("lastfm_begin_auth_btn"),
        ) { Text(stringResource(Res.string.settings_lastfm_begin_auth)) }

        if (!approvalUrl.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VaultRadii.Medium),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("lastfm_approval_box"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(Res.string.settings_lastfm_approval_heading),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        approvalUrl,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(Res.string.settings_lastfm_approval_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VaultSecondaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(approvalUrl))
                                onCopiedUrl()
                            },
                            modifier = Modifier.weight(1f).testTag("lastfm_copy_url_btn"),
                        ) {
                            VaultIcon(glyph = VaultIconGlyph.COPY, size = 15.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(
                                    if (copiedUrl) {
                                        Res.string.settings_lastfm_copied
                                    } else {
                                        Res.string.settings_lastfm_copy_url
                                    },
                                ),
                            )
                        }
                        VaultSecondaryButton(
                            onClick = { runCatching { uriHandler.openUri(approvalUrl) } },
                            modifier = Modifier.weight(1f).testTag("lastfm_open_url_btn"),
                        ) {
                            VaultIcon(glyph = VaultIconGlyph.LINK, size = 15.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(Res.string.settings_lastfm_open_url))
                        }
                    }
                }
            }
        }

        if (!pendingToken.isNullOrBlank()) {
            VaultPrimaryButton(
                onClick = { onCompleteAuth(pendingToken) },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().testTag("lastfm_complete_auth_btn"),
            ) { Text(stringResource(Res.string.settings_lastfm_complete_auth)) }
        }
    }
}
