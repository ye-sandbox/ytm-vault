package dev.yesandbox.ytmvault.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
internal data class PaletteLadder(
    val sidebar: Color,
    val canvas: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val lineStrong: Color,
    val danger: Color,
    val dangerInk: Color,
    val dangerSoft: Color,
)

@Immutable
data class PaletteSwatchPreview(
    val canvas: Color,
    val surface: Color,
    val ink: Color,
    val accent: Color,
)

internal fun paletteLadderFor(
    palette: VaultPalette,
    isDark: Boolean,
): PaletteLadder {
    val spec = PALETTE_SPECS.getValue(palette)
    return if (isDark) {
        PaletteLadder(
            sidebar = oklch(spec.darkSidebarL, spec.c * 0.9f, spec.h),
            canvas = oklch(spec.darkCanvasL, spec.c, spec.h),
            surface = oklch(spec.darkSurfaceL, spec.c * 1.05f, spec.h),
            surfaceRaised = oklch(spec.darkRaisedL, spec.c * 1.1f, spec.h),
            ink = oklch(spec.darkInkL, spec.inkC, spec.h),
            muted = oklch(spec.darkMutedL, spec.mutedC, spec.h),
            line = oklch(spec.darkLineL, spec.c * 1.15f, spec.h),
            lineStrong = oklch(spec.darkLineStrongL, spec.c * 1.3f, spec.h),
            danger = oklch(0.68f, 0.19f, 24f),
            dangerInk = oklch(0.14f, 0.02f, 24f),
            dangerSoft = oklch(0.24f, 0.075f, 24f),
        )
    } else {
        PaletteLadder(
            sidebar = oklch(spec.lightSidebarL, spec.lightC * 1.1f, spec.h),
            canvas = oklch(spec.lightCanvasL, spec.lightC, spec.h),
            surface = oklch(spec.lightSurfaceL, spec.lightC * 0.85f, spec.h),
            surfaceRaised = oklch(spec.lightRaisedL, spec.lightC * 0.65f, spec.h),
            ink = oklch(spec.lightInkL, spec.inkC, spec.h),
            muted = oklch(spec.lightMutedL, spec.mutedC, spec.h),
            line = oklch(spec.lightLineL, spec.lightC * 1.25f, spec.h),
            lineStrong = oklch(spec.lightLineStrongL, spec.lightC * 1.4f, spec.h),
            danger = oklch(0.54f, 0.20f, 24f),
            dangerInk = oklch(0.98f, 0.01f, 24f),
            dangerSoft = oklch(0.92f, 0.055f, 24f),
        )
    }
}

@Suppress("LongMethod")
fun buildVaultColorScheme(
    palette: VaultPalette,
    accent: VaultBrandAccent,
    isDark: Boolean,
    highContrast: Boolean,
): ColorScheme {
    val activePalette = if (highContrast) VaultPalette.CONTRAST else palette
    val ladder = paletteLadderFor(activePalette, isDark)
    val accentColor = accentPrimaryColor(accent, isDark, highContrast)
    val onAccent = accentOnPrimaryColor(accent, isDark)
    val accentContainer = accentContainerColor(accent, isDark, highContrast)
    val onAccentContainer =
        if (isDark) {
            oklch(0.93f, accent.chroma * 0.35f, accent.hueDeg)
        } else {
            oklch(0.22f, accent.chroma * 0.55f, accent.hueDeg)
        }
    val selected =
        if (isDark) {
            oklch(0.26f, accent.chroma * 0.36f, accent.hueDeg)
        } else {
            oklch(0.90f, accent.chroma * 0.26f, accent.hueDeg)
        }
    val tertiary = oklch(if (isDark) 0.74f else 0.48f, 0.11f, (accent.hueDeg + 42f) % 360f)
    val tertiaryContainer = oklch(if (isDark) 0.25f else 0.92f, 0.05f, (accent.hueDeg + 42f) % 360f)

    return if (isDark) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = oklch(0.75f, accent.chroma * 0.45f, accent.hueDeg),
            onSecondary = oklch(0.16f, 0.01f, accent.hueDeg),
            secondaryContainer = selected,
            onSecondaryContainer = ladder.ink,
            tertiary = tertiary,
            onTertiary = oklch(0.14f, 0.01f, accent.hueDeg),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = ladder.ink,
            background = ladder.canvas,
            onBackground = ladder.ink,
            surface = ladder.canvas,
            onSurface = ladder.ink,
            surfaceVariant = ladder.surfaceRaised,
            onSurfaceVariant = ladder.muted,
            surfaceContainerLowest = ladder.sidebar,
            surfaceContainerLow = ladder.sidebar,
            surfaceContainer = ladder.surface,
            surfaceContainerHigh = ladder.surfaceRaised,
            surfaceContainerHighest = ladder.surfaceRaised,
            outline = ladder.lineStrong,
            outlineVariant = ladder.line,
            error = ladder.danger,
            onError = ladder.dangerInk,
            errorContainer = ladder.dangerSoft,
            onErrorContainer = oklch(0.92f, 0.06f, 24f),
            inverseSurface = oklch(0.94f, 0.008f, accent.hueDeg),
            inverseOnSurface = oklch(0.15f, 0.01f, accent.hueDeg),
            inversePrimary = accentPrimaryColor(accent, isDark = false, highContrast = highContrast),
            scrim = oklch(0.05f, 0f, 0f, 0.72f),
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = oklch(0.45f, accent.chroma * 0.45f, accent.hueDeg),
            onSecondary = oklch(0.98f, 0.01f, accent.hueDeg),
            secondaryContainer = selected,
            onSecondaryContainer = ladder.ink,
            tertiary = tertiary,
            onTertiary = oklch(0.98f, 0.01f, accent.hueDeg),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = ladder.ink,
            background = ladder.canvas,
            onBackground = ladder.ink,
            surface = ladder.canvas,
            onSurface = ladder.ink,
            surfaceVariant = ladder.surfaceRaised,
            onSurfaceVariant = ladder.muted,
            surfaceContainerLowest = ladder.surfaceRaised,
            surfaceContainerLow = ladder.sidebar,
            surfaceContainer = ladder.surface,
            surfaceContainerHigh = ladder.surfaceRaised,
            surfaceContainerHighest = ladder.surfaceRaised,
            outline = ladder.lineStrong,
            outlineVariant = ladder.line,
            error = ladder.danger,
            onError = ladder.dangerInk,
            errorContainer = ladder.dangerSoft,
            onErrorContainer = oklch(0.28f, 0.14f, 24f),
            inverseSurface = oklch(0.18f, 0.01f, accent.hueDeg),
            inverseOnSurface = oklch(0.94f, 0.008f, accent.hueDeg),
            inversePrimary = accentPrimaryColor(accent, isDark = true, highContrast = highContrast),
            scrim = oklch(0.08f, 0f, 0f, 0.56f),
        )
    }
}

fun accentSwatchColor(
    accent: VaultBrandAccent,
    isDark: Boolean,
): Color = accentPrimaryColor(accent, isDark = isDark, highContrast = false)

fun palettePreviewFor(
    palette: VaultPalette,
    accent: VaultBrandAccent,
    isDark: Boolean,
): PaletteSwatchPreview {
    val ladder = paletteLadderFor(palette, isDark)
    return PaletteSwatchPreview(
        canvas = ladder.canvas,
        surface = ladder.surfaceRaised,
        ink = ladder.ink,
        accent = accentPrimaryColor(accent, isDark, highContrast = palette == VaultPalette.CONTRAST),
    )
}

private fun accentPrimaryColor(
    accent: VaultBrandAccent,
    isDark: Boolean,
    highContrast: Boolean,
): Color =
    when {
        accent == VaultBrandAccent.NEUTRAL && isDark -> oklch(if (highContrast) 0.96f else 0.88f, 0.01f, 250f)
        accent == VaultBrandAccent.NEUTRAL -> oklch(if (highContrast) 0.14f else 0.24f, 0.01f, 250f)
        isDark -> oklch(if (highContrast) 0.82f else 0.74f, accent.chroma, accent.hueDeg)
        else -> oklch(if (highContrast) 0.38f else 0.48f, accent.chroma * 0.95f, accent.hueDeg)
    }

private fun accentOnPrimaryColor(
    accent: VaultBrandAccent,
    isDark: Boolean,
): Color =
    if (isDark) {
        oklch(0.13f, 0.015f, accent.hueDeg)
    } else {
        oklch(0.985f, 0.006f, accent.hueDeg)
    }

private fun accentContainerColor(
    accent: VaultBrandAccent,
    isDark: Boolean,
    highContrast: Boolean,
): Color =
    if (isDark) {
        oklch(if (highContrast) 0.22f else 0.25f, accent.chroma * 0.46f, accent.hueDeg)
    } else {
        oklch(if (highContrast) 0.93f else 0.91f, accent.chroma * 0.34f, accent.hueDeg)
    }

private data class PaletteSpec(
    val h: Float,
    val c: Float,
    val lightC: Float,
    val darkSidebarL: Float = 0.135f,
    val darkCanvasL: Float = 0.165f,
    val darkSurfaceL: Float = 0.205f,
    val darkRaisedL: Float = 0.245f,
    val darkInkL: Float = 0.935f,
    val darkMutedL: Float = 0.705f,
    val darkLineL: Float = 0.285f,
    val darkLineStrongL: Float = 0.38f,
    val lightSidebarL: Float = 0.935f,
    val lightCanvasL: Float = 0.968f,
    val lightSurfaceL: Float = 0.988f,
    val lightRaisedL: Float = 1.0f,
    val lightInkL: Float = 0.18f,
    val lightMutedL: Float = 0.46f,
    val lightLineL: Float = 0.865f,
    val lightLineStrongL: Float = 0.74f,
    val inkC: Float = 0.008f,
    val mutedC: Float = 0.014f,
)

private val PALETTE_SPECS: Map<VaultPalette, PaletteSpec> =
    mapOf(
        VaultPalette.TABLYN to PaletteSpec(h = 250f, c = 0.010f, lightC = 0.008f),
        VaultPalette.NORD to
            PaletteSpec(
                h = 238f,
                c = 0.024f,
                lightC = 0.014f,
                darkCanvasL = 0.22f,
                darkSidebarL = 0.185f,
                darkSurfaceL = 0.255f,
                darkRaisedL = 0.295f,
            ),
        VaultPalette.DRACULA to
            PaletteSpec(
                h = 278f,
                c = 0.028f,
                lightC = 0.016f,
                darkCanvasL = 0.19f,
                darkSidebarL = 0.155f,
                darkSurfaceL = 0.23f,
                darkRaisedL = 0.275f,
            ),
        VaultPalette.CATPPUCCIN to
            PaletteSpec(
                h = 266f,
                c = 0.026f,
                lightC = 0.016f,
                darkCanvasL = 0.18f,
                darkSidebarL = 0.145f,
                darkSurfaceL = 0.22f,
                darkRaisedL = 0.265f,
            ),
        VaultPalette.SOLARIZED to
            PaletteSpec(
                h = 205f,
                c = 0.030f,
                lightC = 0.024f,
                darkCanvasL = 0.19f,
                darkSidebarL = 0.155f,
                lightCanvasL = 0.945f,
                lightSidebarL = 0.91f,
            ),
        VaultPalette.GRUVBOX to
            PaletteSpec(
                h = 68f,
                c = 0.018f,
                lightC = 0.024f,
                darkCanvasL = 0.20f,
                darkSidebarL = 0.16f,
                lightCanvasL = 0.94f,
                lightSidebarL = 0.90f,
            ),
        VaultPalette.TOKYONIGHT to
            PaletteSpec(
                h = 262f,
                c = 0.032f,
                lightC = 0.018f,
                darkCanvasL = 0.16f,
                darkSidebarL = 0.13f,
                darkSurfaceL = 0.20f,
                darkRaisedL = 0.245f,
            ),
        VaultPalette.ONEDARK to
            PaletteSpec(
                h = 255f,
                c = 0.018f,
                lightC = 0.010f,
                darkCanvasL = 0.21f,
                darkSidebarL = 0.175f,
                darkSurfaceL = 0.245f,
                darkRaisedL = 0.285f,
            ),
        VaultPalette.GITHUB to
            PaletteSpec(
                h = 246f,
                c = 0.014f,
                lightC = 0.006f,
                darkCanvasL = 0.14f,
                darkSidebarL = 0.115f,
                darkSurfaceL = 0.185f,
                darkRaisedL = 0.225f,
            ),
        VaultPalette.ROSEPINE to
            PaletteSpec(
                h = 290f,
                c = 0.026f,
                lightC = 0.020f,
                darkCanvasL = 0.17f,
                darkSidebarL = 0.14f,
                lightCanvasL = 0.96f,
                lightSidebarL = 0.925f,
            ),
        VaultPalette.KANAGAWA to
            PaletteSpec(
                h = 270f,
                c = 0.022f,
                lightC = 0.022f,
                darkCanvasL = 0.175f,
                darkSidebarL = 0.145f,
                lightCanvasL = 0.935f,
                lightSidebarL = 0.90f,
            ),
        VaultPalette.EVERFOREST to
            PaletteSpec(
                h = 152f,
                c = 0.020f,
                lightC = 0.020f,
                darkCanvasL = 0.21f,
                darkSidebarL = 0.175f,
                lightCanvasL = 0.945f,
                lightSidebarL = 0.91f,
            ),
        VaultPalette.FLEXOKI to
            PaletteSpec(
                h = 72f,
                c = 0.012f,
                lightC = 0.018f,
                darkCanvasL = 0.13f,
                darkSidebarL = 0.105f,
                lightCanvasL = 0.965f,
                lightSidebarL = 0.93f,
            ),
        VaultPalette.AYU to
            PaletteSpec(
                h = 248f,
                c = 0.024f,
                lightC = 0.012f,
                darkCanvasL = 0.155f,
                darkSidebarL = 0.125f,
                darkSurfaceL = 0.195f,
                darkRaisedL = 0.235f,
            ),
        VaultPalette.MONOKAI to
            PaletteSpec(
                h = 92f,
                c = 0.014f,
                lightC = 0.014f,
                darkCanvasL = 0.205f,
                darkSidebarL = 0.17f,
                darkSurfaceL = 0.245f,
                darkRaisedL = 0.285f,
            ),
        VaultPalette.PAPER to
            PaletteSpec(
                h = 84f,
                c = 0.006f,
                lightC = 0.010f,
                darkCanvasL = 0.155f,
                darkSidebarL = 0.13f,
                lightCanvasL = 0.978f,
                lightSidebarL = 0.945f,
            ),
        VaultPalette.CONTRAST to
            PaletteSpec(
                h = 250f,
                c = 0.0f,
                lightC = 0.0f,
                darkSidebarL = 0.05f,
                darkCanvasL = 0.08f,
                darkSurfaceL = 0.13f,
                darkRaisedL = 0.18f,
                darkInkL = 0.99f,
                darkMutedL = 0.84f,
                darkLineL = 0.56f,
                darkLineStrongL = 0.78f,
                lightSidebarL = 0.94f,
                lightCanvasL = 0.99f,
                lightSurfaceL = 1.0f,
                lightRaisedL = 1.0f,
                lightInkL = 0.06f,
                lightMutedL = 0.28f,
                lightLineL = 0.44f,
                lightLineStrongL = 0.22f,
                inkC = 0.0f,
                mutedC = 0.0f,
            ),
        VaultPalette.COLORBLIND to
            PaletteSpec(
                h = 232f,
                c = 0.014f,
                lightC = 0.010f,
                darkInkL = 0.96f,
                darkMutedL = 0.78f,
                lightInkL = 0.14f,
                lightMutedL = 0.38f,
            ),
    )

@Immutable
data class VaultPaletteBundle(
    val colorScheme: ColorScheme,
    val semanticColors: VaultSemanticColors,
) {
    val previewSwatches: List<Color>
        get() = listOf(colorScheme.background, colorScheme.surfaceContainer, colorScheme.onSurface, colorScheme.primary)
}

fun buildVaultPaletteBundle(
    palette: VaultPalette,
    accent: VaultBrandAccent,
    isDark: Boolean,
    highContrast: Boolean,
): VaultPaletteBundle =
    VaultPaletteBundle(
        colorScheme =
            buildVaultColorScheme(
                isDark = isDark,
                palette = palette,
                accent = accent,
                highContrast = highContrast,
            ),
        semanticColors =
            buildSemanticColors(
                isDark = isDark,
                highContrast = highContrast,
                colorblind = palette == VaultPalette.COLORBLIND,
                accent = accent,
            ),
    )
