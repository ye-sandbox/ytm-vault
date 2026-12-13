package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.scrobbler.LastFmImportProgress
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.currentPage
import dev.yesandbox.ytmvault.ui.components.fraction
import dev.yesandbox.ytmvault.ui.components.totalCount
import dev.yesandbox.ytmvault.ui.components.username
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_account_disconnected
import ytm_vault.composeapp.generated.resources.settings_lastfm_body_connected
import ytm_vault.composeapp.generated.resources.settings_lastfm_body_disconnected
import ytm_vault.composeapp.generated.resources.settings_lastfm_disconnect
import ytm_vault.composeapp.generated.resources.settings_lastfm_flush_cta
import ytm_vault.composeapp.generated.resources.settings_lastfm_import_start
import ytm_vault.composeapp.generated.resources.settings_lastfm_import_toggle
import ytm_vault.composeapp.generated.resources.settings_lastfm_import_username
import ytm_vault.composeapp.generated.resources.settings_lastfm_title

@Composable
fun LastFmAccountSettingsCard(
    isConnected: Boolean,
    lastFmUsername: String?,
    isBusy: Boolean,
    statusMessage: String?,
    pendingToken: String?,
    approvalUrl: String?,
    importProgress: LastFmImportProgress?,
    onRequestToken: (apiKey: String, apiSecret: String) -> Unit,
    onCompleteSession: (apiKey: String, apiSecret: String, token: String) -> Unit,
    onFlushScrobbles: () -> Unit,
    onImportHistory: (username: String) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
    initialImportExpanded: Boolean = false,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    var importExpanded by rememberSaveable { mutableStateOf(initialImportExpanded || importProgress != null) }
    var importUsername by rememberSaveable(lastFmUsername) {
        mutableStateOf(lastFmUsername.orEmpty())
    }

    VaultCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.settings_lastfm_title),
                style = MaterialTheme.typography.titleMedium,
            )
            VaultStatusBadge(
                label =
                    if (isConnected) {
                        "@${lastFmUsername.orEmpty().ifBlank { "connected" }}"
                    } else {
                        stringResource(Res.string.settings_account_disconnected)
                    },
                tone = if (isConnected) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("lastfm_status_pill"),
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text =
                if (isConnected) {
                    stringResource(Res.string.settings_lastfm_body_connected)
                } else {
                    stringResource(Res.string.settings_lastfm_body_disconnected)
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isBusy) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("lastfm_busy_indicator"),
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
                        .testTag("lastfm_status_message"),
            )
        }

        Spacer(Modifier.height(12.dp))
        if (!isConnected) {
            LastFmAuthFlow(
                isBusy = isBusy,
                pendingToken = pendingToken,
                approvalUrl = approvalUrl,
                onRequestToken = onRequestToken,
                onCompleteSession = onCompleteSession,
            )
        } else {
            VaultPrimaryButton(
                text =
                    stringResource(
                        Res.string.settings_lastfm_flush_cta,
                        0,
                    ),
                leadingGlyph = VaultIconGlyph.SYNC,
                enabled = !isBusy,
                onClick = onFlushScrobbles,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("lastfm_flush_scrobbles_button"),
            )

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .clickable { importExpanded = !importExpanded }
                        .padding(vertical = 8.dp)
                        .testTag("lastfm_import_toggle"),
            ) {
                Text(
                    text = stringResource(Res.string.settings_lastfm_import_toggle),
                    style = MaterialTheme.typography.titleSmall,
                )
                VaultIcon(
                    glyph = VaultIconGlyph.CHEVRON_DOWN,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 18.dp,
                    modifier = Modifier.rotate(if (importExpanded) 180f else 0f),
                )
            }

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
                visible = importExpanded,
                enter = enterAnim,
                exit = exitAnim,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp),
                ) {
                    OutlinedTextField(
                        value = importUsername,
                        onValueChange = { importUsername = it },
                        singleLine = true,
                        enabled = !isBusy,
                        label = { Text(stringResource(Res.string.settings_lastfm_import_username)) },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag("lastfm_import_username_input"),
                    )

                    if (importProgress != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text =
                                        "@${importProgress.username} · " +
                                            "Page ${importProgress.currentPage}/${importProgress.totalPages}",
                                    style = vaultMetricNumberStyle(sizeSp = 11f),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${importProgress.importedCount}/${importProgress.totalCount}",
                                    style = vaultMetricNumberStyle(sizeSp = 11f),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { importProgress.fraction },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .testTag("lastfm_import_progress_bar"),
                            )
                        }
                    }

                    VaultSecondaryButton(
                        text = stringResource(Res.string.settings_lastfm_import_start),
                        enabled = !isBusy && importUsername.isNotBlank(),
                        onClick = { onImportHistory(importUsername) },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag("lastfm_import_start_button"),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            VaultSecondaryButton(
                text = stringResource(Res.string.settings_lastfm_disconnect),
                enabled = !isBusy,
                onClick = onDisconnect,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("lastfm_disconnect_button"),
            )
        }
    }
}
