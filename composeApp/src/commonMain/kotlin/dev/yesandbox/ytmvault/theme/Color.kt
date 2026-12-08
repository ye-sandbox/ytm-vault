package dev.yesandbox.ytmvault.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val VaultEmerald = Color(0xFF1DB989)
private val VaultOnEmerald = Color(0xFF002116)
private val VaultEmeraldContainer = Color(0xFF00513A)
private val VaultOnEmeraldContainer = Color(0xFF8EF7CE)

private val VaultSlate = Color(0xFFB3CCC1)
private val VaultSlateContainer = Color(0xFF354B42)
private val VaultDarkSurface = Color(0xFF0E1412)
private val VaultDarkSurfaceContainer = Color(0xFF19211E)
private val VaultDarkOnSurface = Color(0xFFE0E4E1)
private val VaultDarkOutline = Color(0xFF8A938E)

private val VaultLightPrimary = Color(0xFF006B4E)
private val VaultLightPrimaryContainer = Color(0xFF8EF7CE)
private val VaultLightOnPrimaryContainer = Color(0xFF002116)
private val VaultLightSurface = Color(0xFFF6FAF7)
private val VaultLightSurfaceContainer = Color(0xFFEBF1ED)
private val VaultLightOnSurface = Color(0xFF171D1B)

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
        background = VaultDarkSurface,
        surface = VaultDarkSurface,
        surfaceContainer = VaultDarkSurfaceContainer,
        onSurface = VaultDarkOnSurface,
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
        background = VaultLightSurface,
        surface = VaultLightSurface,
        surfaceContainer = VaultLightSurfaceContainer,
        onSurface = VaultLightOnSurface,
    )
