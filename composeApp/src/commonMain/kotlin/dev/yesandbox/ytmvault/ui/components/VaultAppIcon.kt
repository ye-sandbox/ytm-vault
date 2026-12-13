package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Dynamic 3-layer "Archive Disc" brand icon for ytm-vault.
 *
 * Colors adapt automatically to the active [MaterialTheme.colorScheme]:
 * - [containerColor]: rounded badge / background layer
 * - [foregroundColor]: archive sleeve and emerging vinyl disc
 * - [accentColor]: central play triangle
 */
@Composable
fun VaultAppIcon(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    contentDescription: String? = null,
    showContainer: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    foregroundColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val semanticsModifier =
        if (contentDescription != null) {
            modifier.semantics {
                this.contentDescription = contentDescription
                this.role = Role.Image
            }
        } else {
            modifier
        }

    Canvas(modifier = semanticsModifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 100f

        if (showContainer) {
            drawRoundRect(
                color = containerColor,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(22f * s, 22f * s),
            )
        }

        // Archive sleeve (left) with top folder tab
        val sleevePath =
            Path().apply {
                val r = 4f * s
                moveTo(12f * s + r, 20f * s)
                lineTo(30f * s, 20f * s)
                quadraticTo(32.5f * s, 20f * s, 34f * s, 22.5f * s)
                lineTo(35.5f * s, 25f * s)
                quadraticTo(36.5f * s, 26.5f * s, 38.5f * s, 26.5f * s)
                lineTo(64f * s, 26.5f * s)
                lineTo(64f * s, 82f * s)
                lineTo(12f * s, 82f * s)
                lineTo(12f * s, 20f * s + r)
                quadraticTo(12f * s, 20f * s, 12f * s + r, 20f * s)
                close()
            }
        drawPath(path = sleevePath, color = foregroundColor)

        // Emerging vinyl disc (right of sleeve, separated by 3.5-unit gap)
        val discCenter = Offset(63f * s, 54.25f * s)
        clipRect(
            left = 67.5f * s,
            top = 0f,
            right = w,
            bottom = h,
        ) {
            drawCircle(
                color = foregroundColor,
                radius = 25.5f * s,
                center = discCenter,
            )
            // Cutout label ring matching container/background
            drawCircle(
                color = if (showContainer) containerColor else Color.Transparent,
                radius = 10.5f * s,
                center = discCenter,
            )
            // Small spindle dot
            drawCircle(
                color = foregroundColor,
                radius = 4f * s,
                center = discCenter,
            )
        }

        // Central play triangle with softly rounded corners
        val playPath =
            Path().apply {
                val x1 = 30.5f * s
                val y1 = 41.5f * s
                val x2 = 30.5f * s
                val y2 = 67f * s
                val x3 = 50.5f * s
                val y3 = 54.25f * s
                val cr = 2.6f * s

                // Start slightly below top-left vertex
                moveTo(x1, y1 + cr)
                quadraticTo(x1, y1, x1 + cr * 0.9f, y1 + cr * 0.5f)
                lineTo(x3 - cr * 0.9f, y3 - cr * 0.55f)
                quadraticTo(x3, y3, x3 - cr * 0.9f, y3 + cr * 0.55f)
                lineTo(x2 + cr * 0.9f, y2 - cr * 0.5f)
                quadraticTo(x2, y2, x2, y2 - cr)
                close()
            }
        drawPath(path = playPath, color = accentColor)
    }
}
