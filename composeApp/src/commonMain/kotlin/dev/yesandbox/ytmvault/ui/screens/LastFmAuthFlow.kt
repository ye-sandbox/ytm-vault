package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_lastfm_api_key
import ytm_vault.composeapp.generated.resources.settings_lastfm_api_secret
import ytm_vault.composeapp.generated.resources.settings_lastfm_approval_label
import ytm_vault.composeapp.generated.resources.settings_lastfm_copy_url
import ytm_vault.composeapp.generated.resources.settings_lastfm_step1_cta
import ytm_vault.composeapp.generated.resources.settings_lastfm_step2_cta

@Composable
fun LastFmAuthFlow(
    isBusy: Boolean,
    pendingToken: String?,
    approvalUrl: String?,
    onRequestToken: (apiKey: String, apiSecret: String) -> Unit,
    onCompleteSession: (apiKey: String, apiSecret: String, token: String) -> Unit,
    modifier: Modifier = Modifier,
    initialApiKey: String = "",
    initialApiSecret: String = "",
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val clipboard = LocalClipboardManager.current
    var apiKey by rememberSaveable { mutableStateOf(initialApiKey) }
    var apiSecret by rememberSaveable { mutableStateOf(initialApiSecret) }
    var copiedNotice by rememberSaveable { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            singleLine = true,
            enabled = !isBusy,
            label = { Text(stringResource(Res.string.settings_lastfm_api_key)) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("lastfm_api_key_input"),
        )

        OutlinedTextField(
            value = apiSecret,
            onValueChange = { apiSecret = it },
            singleLine = true,
            enabled = !isBusy,
            visualTransformation = PasswordVisualTransformation(),
            label = { Text(stringResource(Res.string.settings_lastfm_api_secret)) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("lastfm_api_secret_input"),
        )

        VaultSecondaryButton(
            text = stringResource(Res.string.settings_lastfm_step1_cta),
            enabled = !isBusy && apiKey.isNotBlank() && apiSecret.isNotBlank(),
            onClick = {
                copiedNotice = false
                onRequestToken(apiKey, apiSecret)
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("lastfm_request_token_button"),
        )

        val enterAnim =
            if (chrome.reduceMotion) {
                fadeIn(tween(VaultMotion.DURATION_QUICK))
            } else {
                expandVertically(tween(VaultMotion.DURATION_BASE, easing = VaultMotion.TablynEaseOut)) +
                    fadeIn(tween(VaultMotion.DURATION_FAST))
            }
        val exitAnim =
            if (chrome.reduceMotion) {
                fadeOut(tween(VaultMotion.DURATION_QUICK))
            } else {
                shrinkVertically(tween(VaultMotion.DURATION_BASE, easing = VaultMotion.TablynEaseOut)) +
                    fadeOut(tween(VaultMotion.DURATION_QUICK))
            }

        AnimatedVisibility(
            visible = !approvalUrl.isNullOrBlank() && !pendingToken.isNullOrBlank(),
            enter = enterAnim,
            exit = exitAnim,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(VaultRadii.Medium),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_lastfm_approval_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = approvalUrl.orEmpty(),
                                style = vaultMetricNumberStyle(sizeSp = 11f),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            VaultSecondaryButton(
                                text =
                                    if (copiedNotice) "Copied" else stringResource(Res.string.settings_lastfm_copy_url),
                                leadingGlyph = VaultIconGlyph.COPY,
                                onClick = {
                                    clipboard.setText(AnnotatedString(approvalUrl.orEmpty()))
                                    copiedNotice = true
                                },
                                modifier = Modifier.testTag("lastfm_copy_approval_url"),
                            )
                        }
                    }
                }

                VaultPrimaryButton(
                    text = stringResource(Res.string.settings_lastfm_step2_cta),
                    enabled = !isBusy && !pendingToken.isNullOrBlank(),
                    isLoading = isBusy,
                    onClick = {
                        onCompleteSession(apiKey, apiSecret, pendingToken.orEmpty())
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("lastfm_complete_session_button"),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
