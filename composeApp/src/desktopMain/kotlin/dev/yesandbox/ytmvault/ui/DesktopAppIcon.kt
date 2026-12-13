package dev.yesandbox.ytmvault.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import dev.yesandbox.ytmvault.theme.VaultColorSchemeMode
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.theme.buildVaultColorScheme
import java.awt.AlphaComposite
import java.awt.RenderingHints
import java.awt.geom.Area
import java.awt.geom.Ellipse2D
import java.awt.geom.GeneralPath
import java.awt.geom.Rectangle2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage

/**
 * Renders the "Archive Disc" icon into a 128x128 [Painter] tinted with [preferences]
 * so the Desktop window/taskbar icon updates live whenever the user changes themes.
 */
@Composable
fun rememberThemedDesktopWindowIcon(preferences: VaultThemePreferences): Painter {
    val systemDark = isSystemInDarkTheme()
    val isDark =
        when (preferences.scheme) {
            VaultColorSchemeMode.SYSTEM -> systemDark
            VaultColorSchemeMode.DARK -> true
            VaultColorSchemeMode.LIGHT -> false
        }
    return remember(preferences, isDark) {
        val scheme =
            buildVaultColorScheme(
                palette = preferences.palette,
                accent = preferences.accent,
                isDark = isDark,
                highContrast = preferences.highContrast,
            )
        BitmapPainter(
            renderArchiveDiscBitmap(
                container = scheme.secondaryContainer,
                foreground = scheme.onSecondaryContainer,
                accent = scheme.primary,
            ).toComposeImageBitmap(),
        )
    }
}

private fun renderArchiveDiscBitmap(
    container: Color,
    foreground: Color,
    accent: Color,
    px: Int = 128,
): BufferedImage {
    val image = BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB)
    val g = image.createGraphics()
    try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

        val s = px / 100f
        g.color = java.awt.Color(container.toArgb(), true)
        g.fill(RoundRectangle2D.Float(0f, 0f, px.toFloat(), px.toFloat(), 22f * s, 22f * s))

        g.color = java.awt.Color(foreground.toArgb(), true)
        g.fill(buildSleevePath(s))
        g.composite = AlphaComposite.SrcOver
        g.fill(buildDiscArea(s, px))

        g.color = java.awt.Color(accent.toArgb(), true)
        g.fill(buildPlayPath(s))
    } finally {
        g.dispose()
    }
    return image
}

private fun buildSleevePath(s: Float): GeneralPath =
    GeneralPath().apply {
        val r = 4f * s
        moveTo(12f * s + r, 20f * s)
        lineTo(30f * s, 20f * s)
        quadTo(32.5f * s, 20f * s, 34f * s, 22.5f * s)
        lineTo(35.5f * s, 25f * s)
        quadTo(36.5f * s, 26.5f * s, 38.5f * s, 26.5f * s)
        lineTo(64f * s, 26.5f * s)
        lineTo(64f * s, 82f * s)
        lineTo(12f * s, 82f * s)
        lineTo(12f * s, 20f * s + r)
        quadTo(12f * s, 20f * s, 12f * s + r, 20f * s)
        closePath()
    }

private fun buildDiscArea(
    s: Float,
    px: Int,
): Area {
    val clipArea = Area(Rectangle2D.Float(67.5f * s, 0f, px - 67.5f * s, px.toFloat()))
    val cx = 63f * s
    val cy = 54.25f * s
    val outerR = 25.5f * s
    val innerR = 10.5f * s
    val dotR = 4f * s

    return Area(Ellipse2D.Float(cx - outerR, cy - outerR, outerR * 2f, outerR * 2f)).apply {
        subtract(Area(Ellipse2D.Float(cx - innerR, cy - innerR, innerR * 2f, innerR * 2f)))
        add(Area(Ellipse2D.Float(cx - dotR, cy - dotR, dotR * 2f, dotR * 2f)))
        intersect(clipArea)
    }
}

private fun buildPlayPath(s: Float): GeneralPath =
    GeneralPath().apply {
        val x1 = 30.5f * s
        val y1 = 41.5f * s
        val x2 = 30.5f * s
        val y2 = 67f * s
        val x3 = 50.5f * s
        val y3 = 54.25f * s
        val cr = 2.6f * s

        moveTo(x1, y1 + cr)
        quadTo(x1, y1, x1 + cr * 0.9f, y1 + cr * 0.5f)
        lineTo(x3 - cr * 0.9f, y3 - cr * 0.55f)
        quadTo(x3, y3, x3 - cr * 0.9f, y3 + cr * 0.55f)
        lineTo(x2 + cr * 0.9f, y2 - cr * 0.5f)
        quadTo(x2, y2, x2, y2 - cr)
        closePath()
    }
