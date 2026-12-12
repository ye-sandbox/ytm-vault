@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_dismiss

enum class VaultBadgeTone {
    VAULTED,
    TOMBSTONED,
    QUEUED,
    INFO,
    NEUTRAL,
}

@Composable
fun VaultStatusBadge(
    label: String,
    tone: VaultBadgeTone,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current
    val (bg, fg) =
        when (tone) {
            VaultBadgeTone.VAULTED -> semantics.vaultedContainer to semantics.vaulted
            VaultBadgeTone.TOMBSTONED -> semantics.tombstonedContainer to semantics.tombstoned
            VaultBadgeTone.QUEUED -> semantics.queuedContainer to semantics.queued
            VaultBadgeTone.INFO -> semantics.infoContainer to semantics.info
            VaultBadgeTone.NEUTRAL ->
                MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(VaultRadii.Small),
        color = bg,
        border =
            BorderStroke(
                width = if (chrome.highContrast) 1.5.dp else 1.dp,
                color = fg.copy(alpha = if (chrome.highContrast) 0.72f else 0.28f),
            ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun VaultFeedbackBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    VaultCard(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("vault_feedback_banner"),
        containerColor = semantics.infoContainer,
        borderColor = semantics.info.copy(alpha = 0.4f),
        contentPadding = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.CHECK,
                size = 18.dp,
                tint = semantics.info,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("dismiss_status_button"),
            ) {
                Text(
                    text = stringResource(Res.string.action_dismiss),
                    style = MaterialTheme.typography.labelLarge,
                    color = semantics.info,
                )
            }
        }
    }
}

@Composable
fun VaultEmptyStateCard(
    icon: VaultIconGlyph,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    VaultCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 24.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(VaultRadii.Medium),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    VaultIcon(
                        glyph = icon,
                        size = 26.dp,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                VaultPrimaryButton(
                    onClick = onPrimaryAction,
                    modifier = Modifier.testTag("empty_state_primary_cta"),
                ) {
                    VaultIcon(glyph = VaultIconGlyph.SYNC, size = 16.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(primaryActionLabel)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                VaultSecondaryButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.testTag("empty_state_secondary_cta"),
                ) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}

@Composable
fun VaultSkeletonRow(modifier: Modifier = Modifier) {
    val blockColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .background(blockColor, RoundedCornerShape(VaultRadii.Small)),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.65f)
                        .height(14.dp)
                        .background(blockColor, RoundedCornerShape(VaultRadii.Hairline)),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.42f)
                        .height(11.dp)
                        .background(blockColor, RoundedCornerShape(VaultRadii.Hairline)),
            )
        }
    }
}
