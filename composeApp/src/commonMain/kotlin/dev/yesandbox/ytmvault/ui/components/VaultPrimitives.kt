@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_dismiss_banner

enum class VaultBadgeTone {
    VAULTED,
    TOMBSTONED,
    QUEUED,
    INFO,
    NEUTRAL,
}

@Composable
fun VaultCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(VaultRadii.Large),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Translucent chrome bar that strictly falls back to an opaque surface whenever
 * solidSurfaces == true or highContrast == true (!chrome.useFrostedChrome).
 */
@Composable
fun VaultFrostedChrome(
    modifier: Modifier = Modifier,
    topBorder: Boolean = false,
    bottomBorder: Boolean = false,
    content: @Composable () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val bgColor =
        if (chrome.useFrostedChrome) {
            MaterialTheme.colorScheme.background.copy(alpha = if (chrome.isDark) 0.90f else 0.93f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    Column(
        modifier = modifier.background(bgColor),
    ) {
        if (topBorder) {
            HorizontalDivider(
                thickness = chrome.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        content()
        if (bottomBorder) {
            HorizontalDivider(
                thickness = chrome.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}

@Composable
fun VaultPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingGlyph: VaultIconGlyph? = null,
    isLoading: Boolean = false,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(VaultRadii.Medium),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .vaultTactilePress(interaction, enabled = enabled, reduceMotion = chrome.reduceMotion),
    ) {
        if (isLoading) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = androidx.compose.material3.LocalContentColor.current,
            )
        } else {
            if (leadingGlyph != null) {
                VaultIcon(
                    glyph = leadingGlyph,
                    contentDescription = null,
                    size = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun VaultSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingGlyph: VaultIconGlyph? = null,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(VaultRadii.Medium),
        border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .vaultTactilePress(interaction, enabled = enabled, reduceMotion = chrome.reduceMotion),
    ) {
        if (leadingGlyph != null) {
            VaultIcon(
                glyph = leadingGlyph,
                contentDescription = null,
                size = 18.dp,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VaultStatusBadge(
    label: String,
    tone: VaultBadgeTone,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val (bg, fg) =
        when (tone) {
            VaultBadgeTone.VAULTED -> semantics.vaultedContainer to semantics.vaulted
            VaultBadgeTone.TOMBSTONED -> semantics.tombstonedContainer to semantics.tombstoned
            VaultBadgeTone.QUEUED -> semantics.queuedContainer to semantics.queued
            VaultBadgeTone.INFO -> semantics.infoContainer to semantics.info
            VaultBadgeTone.NEUTRAL ->
                MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        }
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(bg)
                .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun VaultSectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(VaultRadii.Small),
        color =
            if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border =
            BorderStroke(
                chrome.borderWidth,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier =
            modifier
                .defaultMinSize(minHeight = 40.dp)
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}

@Composable
fun VaultFeedbackBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(semantics.infoContainer)
                .border(chrome.borderWidth, semantics.info.copy(alpha = 0.45f), RoundedCornerShape(VaultRadii.Medium))
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    ) {
        VaultIcon(
            glyph = VaultIconGlyph.CHECK_VERIFIED,
            contentDescription = null,
            tint = semantics.info,
            size = 18.dp,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
            VaultIcon(
                glyph = VaultIconGlyph.CLOSE,
                contentDescription = stringResource(Res.string.cd_dismiss_banner),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 18.dp,
            )
        }
    }
}

@Composable
fun VaultEmptyStateCard(
    glyph: VaultIconGlyph,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isSecondaryAction: Boolean = false,
) {
    VaultCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(VaultRadii.Medium))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                VaultIcon(
                    glyph = glyph,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    size = 24.dp,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 380.dp),
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                if (isSecondaryAction) {
                    VaultSecondaryButton(text = actionLabel, onClick = onAction)
                } else {
                    VaultPrimaryButton(text = actionLabel, onClick = onAction)
                }
            }
        }
    }
}

@Composable
fun VaultSkeletonRow(
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = 8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(VaultRadii.Small))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.65f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(VaultRadii.Hairline))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.40f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(VaultRadii.Hairline))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
            )
        }
    }
}
