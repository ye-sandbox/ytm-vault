package dev.yesandbox.ytmvault.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

@Suppress("CyclomaticComplexMethod", "LongMethod")
internal fun DrawScope.drawActionGlyph(
    glyph: VaultIconGlyph,
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    when (glyph) {
        VaultIconGlyph.DOWNLOAD -> {
            drawLine(color, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.64f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.32f, h * 0.48f), Offset(w * 0.50f, h * 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.68f, h * 0.48f), Offset(w * 0.50f, h * 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.80f, h * 0.80f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.SYNC -> {
            drawArc(
                color = color,
                startAngle = -140f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size = Size(w * 0.64f, h * 0.64f),
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = 40f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size = Size(w * 0.64f, h * 0.64f),
                style = stroke,
            )
            drawLine(color, Offset(w * 0.66f, h * 0.20f), Offset(w * 0.82f, h * 0.24f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.34f, h * 0.80f), Offset(w * 0.18f, h * 0.76f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.SEARCH -> {
            drawCircle(color, w * 0.28f, Offset(w * 0.44f, h * 0.44f), style = stroke)
            drawLine(
                color = color,
                start = Offset(w * 0.65f, h * 0.65f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = stroke.width * 1.1f,
                cap = StrokeCap.Round,
            )
        }
        VaultIconGlyph.HEAL -> {
            drawCircle(color, w * 0.36f, Offset(w * 0.50f, h * 0.50f), style = stroke)
            drawLine(color, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.LINK -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.14f, h * 0.36f),
                size = Size(w * 0.42f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                style = stroke,
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.44f, h * 0.36f),
                size = Size(w * 0.42f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                style = stroke,
            )
        }
        VaultIconGlyph.TRASH -> {
            drawLine(color, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.40f, h * 0.18f), Offset(w * 0.60f, h * 0.18f), stroke.width, StrokeCap.Round)
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.26f, h * 0.32f),
                size = Size(w * 0.48f, h * 0.50f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                style = stroke,
            )
        }
        VaultIconGlyph.SHARE -> {
            drawCircle(color, w * 0.09f, Offset(w * 0.72f, h * 0.24f))
            drawCircle(color, w * 0.09f, Offset(w * 0.28f, h * 0.50f))
            drawCircle(color, w * 0.09f, Offset(w * 0.72f, h * 0.76f))
            drawLine(color, Offset(w * 0.34f, h * 0.46f), Offset(w * 0.66f, h * 0.28f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.34f, h * 0.54f), Offset(w * 0.66f, h * 0.72f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.EXPORT -> {
            drawLine(color, Offset(w * 0.50f, h * 0.64f), Offset(w * 0.50f, h * 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.32f, h * 0.36f), Offset(w * 0.50f, h * 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.68f, h * 0.36f), Offset(w * 0.50f, h * 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.80f, h * 0.80f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.IMPORT -> {
            drawLine(color, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.64f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.34f, h * 0.48f), Offset(w * 0.50f, h * 0.64f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.66f, h * 0.48f), Offset(w * 0.50f, h * 0.64f), stroke.width, StrokeCap.Round)
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.18f, h * 0.68f),
                size = Size(w * 0.64f, h * 0.16f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = stroke,
            )
        }
        VaultIconGlyph.CHEVRON_BACK -> {
            drawLine(color, Offset(w * 0.62f, h * 0.20f), Offset(w * 0.34f, h * 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.62f, h * 0.80f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.CLOSE -> {
            drawLine(color, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.CHECK -> {
            drawLine(color, Offset(w * 0.22f, h * 0.52f), Offset(w * 0.42f, h * 0.72f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.42f, h * 0.72f), Offset(w * 0.80f, h * 0.30f), stroke.width, StrokeCap.Round)
        }
        VaultIconGlyph.WARNING -> {
            val tri =
                Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.82f)
                    lineTo(w * 0.14f, h * 0.82f)
                    close()
                }
            drawPath(tri, color, style = stroke)
            drawLine(color, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.58f), stroke.width, StrokeCap.Round)
            drawCircle(color, w * 0.045f, Offset(w * 0.50f, h * 0.70f))
        }
        VaultIconGlyph.MORE_VERT -> {
            val dotRadius = w * 0.085f
            drawCircle(color, dotRadius, Offset(w * 0.50f, h * 0.24f))
            drawCircle(color, dotRadius, Offset(w * 0.50f, h * 0.50f))
            drawCircle(color, dotRadius, Offset(w * 0.50f, h * 0.76f))
        }
        VaultIconGlyph.COPY -> {
            val r = CornerRadius(w * 0.10f, w * 0.10f)
            drawRoundRect(color, Offset(w * 0.34f, h * 0.34f), Size(w * 0.48f, h * 0.50f), r, style = stroke)
            drawRoundRect(color, Offset(w * 0.18f, h * 0.16f), Size(w * 0.48f, h * 0.50f), r, style = stroke)
        }
        VaultIconGlyph.WIFI -> {
            drawArc(
                color = color,
                startAngle = -140f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(w * 0.12f, h * 0.22f),
                size = Size(w * 0.76f, h * 0.76f),
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = -135f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(w * 0.26f, h * 0.38f),
                size = Size(w * 0.48f, h * 0.48f),
                style = stroke,
            )
            drawCircle(color, w * 0.075f, Offset(w * 0.50f, h * 0.74f))
        }
        VaultIconGlyph.BELL -> {
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.24f, h * 0.18f),
                size = Size(w * 0.52f, h * 0.50f),
                style = stroke,
            )
            drawLine(color, Offset(w * 0.24f, h * 0.43f), Offset(w * 0.20f, h * 0.68f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.76f, h * 0.43f), Offset(w * 0.80f, h * 0.68f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.16f, h * 0.68f), Offset(w * 0.84f, h * 0.68f), stroke.width, StrokeCap.Round)
            drawCircle(color, w * 0.065f, Offset(w * 0.50f, h * 0.80f))
        }
        else -> Unit
    }
}
