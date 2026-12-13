package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_accounts_advanced_toggle
import ytm_vault.composeapp.generated.resources.settings_accounts_configure
import ytm_vault.composeapp.generated.resources.settings_accounts_hide_setup
import ytm_vault.composeapp.generated.resources.settings_lastfm_connected_pill
import ytm_vault.composeapp.generated.resources.settings_lastfm_disconnect
import ytm_vault.composeapp.generated.resources.settings_lastfm_disconnected_pill
import ytm_vault.composeapp.generated.resources.settings_lastfm_flush
import ytm_vault.composeapp.generated.resources.settings_lastfm_import_history
import ytm_vault.composeapp.generated.resources.settings_lastfm_import_user_label
import ytm_vault.composeapp.generated.resources.settings_lastfm_import_user_placeholder
import ytm_vault.composeapp.generated.resources.settings_lastfm_progress_summary
import ytm_vault.composeapp.generated.resources.settings_lastfm_title
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_body
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_connected_body
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_connected_pill
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_disconnect
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_disconnected_pill
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_save
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_title
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_token_label
import ytm_vault.composeapp.generated.resources.settings_listenbrainz_token_placeholder
import ytm_vault.composeapp.generated.resources.settings_yt_connect
import ytm_vault.composeapp.generated.resources.settings_yt_connected_body
import ytm_vault.composeapp.generated.resources.settings_yt_connected_pill
import ytm_vault.composeapp.generated.resources.settings_yt_disconnected_body
import ytm_vault.composeapp.generated.resources.settings_yt_disconnected_pill
import ytm_vault.composeapp.generated.resources.settings_yt_reconnect
import ytm_vault.composeapp.generated.resources.settings_yt_sign_out
import ytm_vault.composeapp.generated.resources.settings_yt_title

@Composable
fun YouTubeAccountSettingsCard(
    uiState: VaultUiState,
    onOpenLoginDialog: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = uiState.isYouTubeAuthenticated
    val authUser = uiState.youTubeAuthUser ?: "0"

    VaultCard(modifier = modifier.fillMaxWidth().testTag("yt_account_card"), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.settings_yt_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            VaultStatusBadge(
                label =
                    if (isConnected) {
                        stringResource(Res.string.settings_yt_connected_pill, authUser)
                    } else {
                        stringResource(Res.string.settings_yt_disconnected_pill)
                    },
                tone = if (isConnected) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("yt_status_pill"),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text =
                stringResource(
                    if (isConnected) {
                        Res.string.settings_yt_connected_body
                    } else {
                        Res.string.settings_yt_disconnected_body
                    },
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VaultPrimaryButton(
                onClick = onOpenLoginDialog,
                modifier = Modifier.weight(1f).testTag("settings_login_btn"),
            ) {
                Text(
                    stringResource(
                        if (isConnected) Res.string.settings_yt_reconnect else Res.string.settings_yt_connect,
                    ),
                )
            }
            if (isConnected) {
                VaultSecondaryButton(
                    onClick = onLogout,
                    modifier = Modifier.weight(1f).testTag("settings_signout_btn"),
                ) {
                    Text(stringResource(Res.string.settings_yt_sign_out))
                }
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
fun LastFmAccountSettingsCard(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
) {
    var apiKey by rememberSaveable { mutableStateOf("") }
    var apiSecret by rememberSaveable { mutableStateOf("") }
    var importUsername by rememberSaveable { mutableStateOf("") }
    var copiedUrl by rememberSaveable { mutableStateOf(false) }
    var showSetup by rememberSaveable { mutableStateOf(false) }
    var showAdvancedTools by rememberSaveable { mutableStateOf(false) }

    VaultCard(modifier = modifier.fillMaxWidth().testTag("lastfm_account_card"), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.settings_lastfm_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            VaultStatusBadge(
                label =
                    if (uiState.isLastFmConnected) {
                        stringResource(Res.string.settings_lastfm_connected_pill, uiState.lastFmUsername.orEmpty())
                    } else {
                        stringResource(Res.string.settings_lastfm_disconnected_pill)
                    },
                tone = if (uiState.isLastFmConnected) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("lastfm_status_pill"),
            )
        }

        uiState.lastFmStatusMessage?.let { status ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("lastfm_status_msg"),
            )
        }

        if (uiState.isLastFmBusy && uiState.lastFmImportProgress == null) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag("lastfm_busy_indicator"))
        }

        Spacer(modifier = Modifier.height(12.dp))
        if (!uiState.isLastFmConnected) {
            val isSetupVisible = showSetup || uiState.lastFmAuthApprovalUrl != null
            VaultSecondaryButton(
                onClick = { showSetup = !isSetupVisible },
                modifier = Modifier.fillMaxWidth().testTag("lastfm_toggle_setup_btn"),
            ) {
                Text(
                    stringResource(
                        if (isSetupVisible) {
                            Res.string.settings_accounts_hide_setup
                        } else {
                            Res.string.settings_accounts_configure
                        },
                    ),
                )
            }
            AnimatedVisibility(visible = isSetupVisible) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LastFmDisconnectedFlow(
                        apiKey = apiKey,
                        apiSecret = apiSecret,
                        onApiKeyChange = { apiKey = it },
                        onApiSecretChange = { apiSecret = it },
                        approvalUrl = uiState.lastFmAuthApprovalUrl,
                        pendingToken = uiState.pendingLastFmAuthToken,
                        isBusy = uiState.isLastFmBusy,
                        copiedUrl = copiedUrl,
                        onCopiedUrl = { copiedUrl = true },
                        onBeginAuth = {
                            copiedUrl = false
                            actions.onBeginLastFmAuth(apiKey, apiSecret)
                        },
                        onCompleteAuth = { tok -> actions.onCompleteLastFmAuth(apiKey, apiSecret, tok) },
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VaultPrimaryButton(
                    onClick = actions.onFlushLastFmScrobbles,
                    enabled = !uiState.isLastFmBusy,
                    modifier = Modifier.weight(1f).testTag("lastfm_flush_btn"),
                ) { Text(stringResource(Res.string.settings_lastfm_flush), maxLines = 1) }
                VaultSecondaryButton(
                    onClick = actions.onDisconnectLastFm,
                    enabled = !uiState.isLastFmBusy,
                    modifier = Modifier.weight(1f).testTag("lastfm_disconnect_btn"),
                ) { Text(stringResource(Res.string.settings_lastfm_disconnect), maxLines = 1) }
            }
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = { showAdvancedTools = !showAdvancedTools },
                modifier = Modifier.testTag("lastfm_toggle_advanced_btn"),
            ) {
                Text(stringResource(Res.string.settings_accounts_advanced_toggle))
            }
            AnimatedVisibility(visible = showAdvancedTools) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = importUsername,
                        onValueChange = { importUsername = it },
                        enabled = !uiState.isLastFmBusy,
                        label = { Text(stringResource(Res.string.settings_lastfm_import_user_label)) },
                        placeholder = { Text(stringResource(Res.string.settings_lastfm_import_user_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadii.Medium),
                        modifier = Modifier.fillMaxWidth().testTag("lastfm_import_username_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    VaultSecondaryButton(
                        onClick = {
                            actions.onImportLastFmHistory(
                                importUsername.trim().ifBlank { null },
                                null,
                                3,
                            )
                        },
                        enabled = !uiState.isLastFmBusy,
                        modifier = Modifier.fillMaxWidth().testTag("lastfm_import_btn"),
                    ) { Text(stringResource(Res.string.settings_lastfm_import_history), maxLines = 1) }
                }
            }
        }

        uiState.lastFmImportProgress?.let { p ->
            Spacer(modifier = Modifier.height(12.dp))
            val fraction = (p.page.toFloat() / p.totalPages.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().testTag("lastfm_import_progress_bar"),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text =
                    stringResource(
                        Res.string.settings_lastfm_progress_summary,
                        p.page,
                        p.totalPages,
                        p.importedCount,
                        p.skippedCount,
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("lastfm_import_progress_text"),
            )
        }
    }
}

@Suppress("LongMethod")
@Composable
fun ListenBrainzAccountSettingsCard(
    uiState: VaultUiState,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
) {
    var tokenInput by rememberSaveable { mutableStateOf("") }
    var showSetup by rememberSaveable { mutableStateOf(false) }

    VaultCard(modifier = modifier.fillMaxWidth().testTag("listenbrainz_account_card"), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.settings_listenbrainz_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            VaultStatusBadge(
                label =
                    stringResource(
                        if (uiState.isListenBrainzConnected) {
                            Res.string.settings_listenbrainz_connected_pill
                        } else {
                            Res.string.settings_listenbrainz_disconnected_pill
                        },
                    ),
                tone = if (uiState.isListenBrainzConnected) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("listenbrainz_status_pill"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text =
                stringResource(
                    if (uiState.isListenBrainzConnected) {
                        Res.string.settings_listenbrainz_connected_body
                    } else {
                        Res.string.settings_listenbrainz_body
                    },
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        uiState.listenBrainzStatusMessage?.let { status ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("listenbrainz_status_msg"),
            )
        }

        if (uiState.isListenBrainzBusy) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag("listenbrainz_busy_indicator"))
        }

        Spacer(modifier = Modifier.height(12.dp))
        if (!uiState.isListenBrainzConnected) {
            VaultSecondaryButton(
                onClick = { showSetup = !showSetup },
                modifier = Modifier.fillMaxWidth().testTag("listenbrainz_toggle_setup_btn"),
            ) {
                Text(
                    stringResource(
                        if (showSetup) {
                            Res.string.settings_accounts_hide_setup
                        } else {
                            Res.string.settings_accounts_configure
                        },
                    ),
                )
            }
            AnimatedVisibility(visible = showSetup) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        enabled = !uiState.isListenBrainzBusy,
                        label = { Text(stringResource(Res.string.settings_listenbrainz_token_label)) },
                        placeholder = { Text(stringResource(Res.string.settings_listenbrainz_token_placeholder)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadii.Medium),
                        modifier = Modifier.fillMaxWidth().testTag("listenbrainz_token_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    VaultPrimaryButton(
                        onClick = {
                            val toSave = tokenInput
                            tokenInput = ""
                            actions.onSaveListenBrainzToken(toSave)
                        },
                        enabled = !uiState.isListenBrainzBusy && tokenInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("listenbrainz_save_btn"),
                    ) { Text(stringResource(Res.string.settings_listenbrainz_save)) }
                }
            }
        } else {
            VaultSecondaryButton(
                onClick = actions.onDisconnectListenBrainz,
                enabled = !uiState.isListenBrainzBusy,
                modifier = Modifier.fillMaxWidth().testTag("listenbrainz_disconnect_btn"),
            ) { Text(stringResource(Res.string.settings_listenbrainz_disconnect)) }
        }
    }
}
