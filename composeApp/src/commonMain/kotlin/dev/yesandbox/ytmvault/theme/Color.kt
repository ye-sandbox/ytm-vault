package dev.yesandbox.ytmvault.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure-Kotlin OKLCH -> Oklab -> sRGB color constructor.
 * Uses kotlin.math.PI (no java.lang.Math.toRadians) so it remains KMP-safe.
 */
fun oklch(
    l: Float,
    c: Float,
    hDeg: Float,
    alpha: Float = 1f,
): Color {
    val clampedL = l.coerceIn(0f, 1f)
    val clampedC = c.coerceIn(0f, 0.4f)
    val rad = hDeg.toDouble() * (PI / 180.0)
    val a = (clampedC * cos(rad)).toFloat().coerceIn(-0.4f, 0.4f)
    val b = (clampedC * sin(rad)).toFloat().coerceIn(-0.4f, 0.4f)
    return Color(
        red = clampedL,
        green = a,
        blue = b,
        alpha = alpha.coerceIn(0f, 1f),
        colorSpace = ColorSpaces.Oklab,
    ).convert(ColorSpaces.Srgb)
}

enum class VaultColorSchemeMode(
    val label: String,
) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
    ;

    val displayName: String get() = label
}

enum class VaultPalette(
    val label: String,
    val caption: String,
) {
    TABLYN("Tablyn", "Signature architectural slate"),
    NORD("Nord", "Arctic polar calm"),
    DRACULA("Dracula", "Velvet twilight plum"),
    CATPPUCCIN("Catppuccin", "Mocha & latte pastel"),
    SOLARIZED("Solarized", "Precision cyan-sand"),
    GRUVBOX("Gruvbox", "Warm retro ochre"),
    TOKYONIGHT("Tokyo Night", "Midnight neon indigo"),
    ONEDARK("One Dark", "Balanced studio graphite"),
    GITHUB("GitHub", "Crisp ink & snow"),
    ROSEPINE("Rosé Pine", "Soho dusk rosewood"),
    KANAGAWA("Kanagawa", "Sumi ink & wave gold"),
    EVERFOREST("Everforest", "Botanical moss & bark"),
    FLEXOKI("Flexoki", "Inky warm editorial"),
    AYU("Ayu", "Mirage obsidian & sand"),
    MONOKAI("Monokai", "Classic studio charcoal"),
    PAPER("Paper", "Warm newsprint minimalism"),
    CONTRAST("Contrast", "WCAG AAA razor contrast"),
    COLORBLIND("Colorblind", "Okabe-Ito safe contrast"),
    ;

    val displayName: String get() = label
    val subtitle: String get() = caption
}

enum class VaultBrandAccent(
    val label: String,
    val hueDeg: Float,
    val chroma: Float,
) {
    NEUTRAL("Neutral", 250f, 0.015f),
    BLUE("Blue", 248f, 0.165f),
    EMERALD("Emerald", 156f, 0.155f),
    VIOLET("Violet", 286f, 0.165f),
    AMBER("Amber", 72f, 0.155f),
    ROSE("Rose", 8f, 0.165f),
    TEAL("Teal", 188f, 0.140f),
    ;

    val displayName: String get() = label
}

@Immutable
data class VaultSemanticColors(
    val hover: Color,
    val selected: Color,
    val subtle: Color,
    val vaulted: Color,
    val vaultedContainer: Color,
    val tombstoned: Color,
    val tombstonedContainer: Color,
    val queued: Color,
    val queuedContainer: Color,
    val info: Color,
    val infoContainer: Color,
)

@Suppress("ktlint:compose:compositionlocal-allowlist")
val LocalVaultSemanticColors =
    staticCompositionLocalOf {
        buildSemanticColors(
            isDark = true,
            accent = VaultBrandAccent.EMERALD,
            highContrast = false,
            colorblind = false,
        )
    }

@Suppress("CyclomaticComplexMethod")
internal fun buildSemanticColors(
    isDark: Boolean,
    accent: VaultBrandAccent,
    highContrast: Boolean,
    colorblind: Boolean,
): VaultSemanticColors {
    val vaultedHue = if (colorblind) 196f else 156f
    val tombstonedHue = if (colorblind) 56f else 36f
    val queuedHue = if (colorblind) 265f else 245f
    val infoHue = 215f

    return if (isDark) {
        VaultSemanticColors(
            hover = oklch(if (highContrast) 0.24f else 0.23f, 0.01f, accent.hueDeg, 0.85f),
            selected = oklch(0.28f, accent.chroma * 0.42f, accent.hueDeg),
            subtle = oklch(0.20f, 0.008f, accent.hueDeg),
            vaulted = oklch(if (highContrast) 0.84f else 0.76f, 0.155f, vaultedHue),
            vaultedContainer = oklch(if (highContrast) 0.20f else 0.23f, 0.065f, vaultedHue),
            tombstoned = oklch(if (highContrast) 0.85f else 0.78f, 0.155f, tombstonedHue),
            tombstonedContainer = oklch(if (highContrast) 0.21f else 0.24f, 0.070f, tombstonedHue),
            queued = oklch(if (highContrast) 0.84f else 0.75f, 0.145f, queuedHue),
            queuedContainer = oklch(if (highContrast) 0.20f else 0.24f, 0.065f, queuedHue),
            info = oklch(0.76f, 0.125f, infoHue),
            infoContainer = oklch(0.23f, 0.055f, infoHue),
        )
    } else {
        VaultSemanticColors(
            hover = oklch(0.92f, 0.01f, accent.hueDeg, 0.85f),
            selected = oklch(0.90f, accent.chroma * 0.30f, accent.hueDeg),
            subtle = oklch(0.95f, 0.006f, accent.hueDeg),
            vaulted = oklch(if (highContrast) 0.36f else 0.44f, 0.145f, vaultedHue),
            vaultedContainer = oklch(if (highContrast) 0.94f else 0.92f, 0.055f, vaultedHue),
            tombstoned = oklch(if (highContrast) 0.40f else 0.48f, 0.145f, tombstonedHue),
            tombstonedContainer = oklch(if (highContrast) 0.95f else 0.93f, 0.060f, tombstonedHue),
            queued = oklch(if (highContrast) 0.38f else 0.46f, 0.145f, queuedHue),
            queuedContainer = oklch(if (highContrast) 0.94f else 0.92f, 0.050f, queuedHue),
            info = oklch(0.46f, 0.125f, infoHue),
            infoContainer = oklch(0.92f, 0.045f, infoHue),
        )
    }
}
