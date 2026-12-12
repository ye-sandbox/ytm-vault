package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultTactilePress

@Composable
fun VaultCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    shape: Shape = RoundedCornerShape(VaultRadii.Large),
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val resolvedBorder =
        if (chrome.highContrast) {
            MaterialTheme.colorScheme.outline
        } else {
            borderColor
        }
    val stroke = BorderStroke(chrome.borderWidth, resolvedBorder)

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.vaultTactilePress(interactionSource),
            shape = shape,
            color = containerColor,
            border = stroke,
            interactionSource = interactionSource,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = stroke,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}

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
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (chrome.isDark) 0.90f else 0.92f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val dividerColor =
        if (chrome.highContrast) {
            MaterialTheme.colorScheme.outline
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }

    Column(modifier = modifier.background(bgColor)) {
        if (topBorder) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(chrome.borderWidth)
                        .background(dividerColor),
            )
        }
        content()
        if (bottomBorder) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(chrome.borderWidth)
                        .background(dividerColor),
            )
        }
    }
}

@Composable
fun VaultPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(VaultRadii.Medium),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .vaultTactilePress(interactionSource, enabled),
        content = content,
    )
}

@Composable
fun VaultSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(VaultRadii.Medium),
        border =
            BorderStroke(
                chrome.borderWidth,
                if (chrome.highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .vaultTactilePress(interactionSource, enabled),
        content = content,
    )
}

@Composable
fun VaultSectionChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(VaultRadii.Small)
    val bg =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = bg,
        border = BorderStroke(chrome.borderWidth, border),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                .clip(shape)
                .vaultTactilePress(interactionSource),
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            content()
        }
    }
}
