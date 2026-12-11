package dev.yesandbox.ytmvault.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance

/**
 * Returns the semantic status colors matching the active light or dark [MaterialTheme].
 */
@Composable
fun vaultSemanticColors(): VaultSemanticColors =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        VaultDarkSemanticColors
    } else {
        VaultLightSemanticColors
    }

/**
 * Root Material 3 theme for ytm-vault across Android and Desktop targets.
 * Dynamic color is intentionally disabled to preserve Tablyn semantic tokens.
 */
@Composable
fun VaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) VaultDarkColorScheme else VaultLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VaultTypography,
        shapes = VaultShapes,
        content = content,
    )
}
