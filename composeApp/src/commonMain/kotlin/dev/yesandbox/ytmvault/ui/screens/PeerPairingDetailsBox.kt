package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.p2p_copied_feedback
import ytm_vault.composeapp.generated.resources.p2p_copy_uri
import ytm_vault.composeapp.generated.resources.p2p_details_endpoint
import ytm_vault.composeapp.generated.resources.p2p_details_pin
import ytm_vault.composeapp.generated.resources.p2p_details_uri

@Composable
fun PeerPairingDetailsBox(
    hostAddress: String,
    pairingPin: String,
    pairingUri: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val clipboard = LocalClipboardManager.current
    var showCopied by remember { mutableStateOf(false) }

    LaunchedEffect(showCopied) {
        if (showCopied) {
            delay(1_800L)
            showCopied = false
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(
                    chrome.borderWidth,
                    semantics.vaulted.copy(
                        alpha =
                        0.45f,
                    ),
                    RoundedCornerShape(VaultRadii.Medium),
                ).padding(12.dp)
                .testTag("peer_pairing_details_box"),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1.3f)) {
                Text(
                    text = stringResource(Res.string.p2p_details_endpoint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = hostAddress,
                    style = vaultMetricNumberStyle(sizeSp = 13f, weight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(0.7f),
            ) {
                Text(
                    text = stringResource(Res.string.p2p_details_pin),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = pairingPin,
                    style = vaultMetricNumberStyle(sizeSp = 15f, weight = FontWeight.Bold),
                    color = semantics.vaulted,
                    maxLines = 1,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.p2p_details_uri),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = pairingUri,
                style = vaultMetricNumberStyle(sizeSp = 11f),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }

        VaultSecondaryButton(
            text =
                if (showCopied) {
                    stringResource(Res.string.p2p_copied_feedback)
                } else {
                    stringResource(Res.string.p2p_copy_uri)
                },
            leadingGlyph = if (showCopied) VaultIconGlyph.CHECK_VERIFIED else VaultIconGlyph.COPY,
            onClick = {
                clipboard.setText(AnnotatedString(pairingUri))
                showCopied = true
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("peer_copy_uri_button"),
        )
    }
}
