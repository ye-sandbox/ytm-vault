package dev.yesandbox.ytmvault.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Converts polar OKLCH coordinates to sRGB [Color] via [ColorSpaces.Oklab] for KMP `commonMain`.
 */
fun oklch(
    l: Float,
    c: Float,
    hDeg: Float,
    alpha: Float = 1f,
): Color {
    val hRad = hDeg * (PI / 180.0)
    return Color(
        red = l,
        green = (c * cos(hRad)).toFloat(),
        blue = (c * sin(hRad)).toFloat(),
        alpha = alpha,
        colorSpace = ColorSpaces.Oklab,
    ).convert(ColorSpaces.Srgb)
}

private val VaultEmerald = Color(0xFF1DB989)
private val VaultOnEmerald = Color(0xFF002116)
private val VaultEmeraldContainer = Color(0xFF00513A)
private val VaultOnEmeraldContainer = Color(0xFF8EF7CE)

private val VaultSlate = Color(0xFFB3CCC1)
private val VaultSlateContainer = Color(0xFF354B42)
private val VaultAmber = Color(0xFFF2B84B)
private val VaultAmberContainer = Color(0xFF473308)
private val VaultCrimson = Color(0xFFFF6B6B)
private val VaultCrimsonContainer = Color(0xFF4C181B)

private val VaultDarkSurface = Color(0xFF0B100E)
private val VaultDarkSurfaceContainerLow = Color(0xFF121917)
private val VaultDarkSurfaceContainer = Color(0xFF19211E)
private val VaultDarkSurfaceContainerHigh = Color(0xFF222C28)
private val VaultDarkOnSurface = Color(0xFFE3E8E5)
private val VaultDarkOnSurfaceVariant = Color(0xFFA6B2AC)
private val VaultDarkOutline = Color(0xFF4B5751)

private val VaultLightPrimary = Color(0xFF006B4E)
private val VaultLightPrimaryContainer = Color(0xFF8EF7CE)
private val VaultLightOnPrimaryContainer = Color(0xFF002116)
private val VaultLightSecondary = Color(0xFF476358)
private val VaultLightSecondaryContainer = Color(0xFFCBE8DB)
private val VaultLightSurface = Color(0xFFF5FAF7)
private val VaultLightSurfaceContainerLow = Color(0xFFEDF3EF)
private val VaultLightSurfaceContainer = Color(0xFFE4ECE7)
private val VaultLightSurfaceContainerHigh = Color(0xFFD9E3DD)
private val VaultLightOnSurface = Color(0xFF151C19)
private val VaultLightOnSurfaceVariant = Color(0xFF44524B)
private val VaultLightOutline = Color(0xFF74847C)

/**
 * Semantic status colors for vault health, tombstones, and download queue states.
 */
@Immutable
data class VaultSemanticColors(
    val vaulted: Color,
    val vaultedContainer: Color,
    val tombstoned: Color,
    val tombstonedContainer: Color,
    val queued: Color,
    val queuedContainer: Color,
)

val VaultDarkSemanticColors =
    VaultSemanticColors(
        vaulted = VaultEmerald,
        vaultedContainer = VaultEmeraldContainer,
        tombstoned = VaultCrimson,
        tombstonedContainer = VaultCrimsonContainer,
        queued = VaultAmber,
        queuedContainer = VaultAmberContainer,
    )

val VaultLightSemanticColors =
    VaultSemanticColors(
        vaulted = VaultLightPrimary,
        vaultedContainer = VaultLightPrimaryContainer,
        tombstoned = Color(0xFFB3261E),
        tombstonedContainer = Color(0xFFF9DEDC),
        queued = Color(0xFF9A5B00),
        queuedContainer = Color(0xFFFFE5BA),
    )

/**
 * Authorial dark color scheme for the ytm-vault offline library experience.
 */
val VaultDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = VaultEmerald,
        onPrimary = VaultOnEmerald,
        primaryContainer = VaultEmeraldContainer,
        onPrimaryContainer = VaultOnEmeraldContainer,
        secondary = VaultSlate,
        secondaryContainer = VaultSlateContainer,
        tertiary = VaultAmber,
        error = VaultCrimson,
        errorContainer = VaultCrimsonContainer,
        background = VaultDarkSurface,
        surface = VaultDarkSurface,
        surfaceContainerLow = VaultDarkSurfaceContainerLow,
        surfaceContainer = VaultDarkSurfaceContainer,
        surfaceContainerHigh = VaultDarkSurfaceContainerHigh,
        onSurface = VaultDarkOnSurface,
        onSurfaceVariant = VaultDarkOnSurfaceVariant,
        outline = VaultDarkOutline,
    )

/**
 * Authorial light color scheme for the ytm-vault offline library experience.
 */
val VaultLightColorScheme: ColorScheme =
    lightColorScheme(
        primary = VaultLightPrimary,
        onPrimary = Color.White,
        primaryContainer = VaultLightPrimaryContainer,
        onPrimaryContainer = VaultLightOnPrimaryContainer,
        secondary = VaultLightSecondary,
        secondaryContainer = VaultLightSecondaryContainer,
        background = VaultLightSurface,
        surface = VaultLightSurface,
        surfaceContainerLow = VaultLightSurfaceContainerLow,
        surfaceContainer = VaultLightSurfaceContainer,
        surfaceContainerHigh = VaultLightSurfaceContainerHigh,
        onSurface = VaultLightOnSurface,
        onSurfaceVariant = VaultLightOnSurfaceVariant,
        outline = VaultLightOutline,
    )
