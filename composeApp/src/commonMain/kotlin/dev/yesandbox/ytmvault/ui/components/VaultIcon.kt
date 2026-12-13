@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class VaultIconGlyph {
    VAULT,
    LIBRARY,
    EXPLORE,
    INSIGHTS,
    SETTINGS,
    SEARCH,
    SYNC,
    DOWNLOAD,
    CHECK_VERIFIED,
    TOMBSTONE,
    HEAL,
    PLAY,
    PAUSE,
    NEXT,
    PREVIOUS,
    SHUFFLE,
    REPEAT,
    REPEAT_ONE,
    LYRICS,
    QUEUE,
    MORE,
    CLOSE,
    BACK,
    ACTIVITY,
    PIN,
    PALETTE,
    WIFI_P2P,
    EXPORT,
    CHEVRON_RIGHT,
    CHEVRON_DOWN,
    REPLACE,
    TRASH,
    WARNING,
    PERSON,
    AUTOMATION,
    COPY,
    LOCK,
    BELL,
    TERMINAL,
}

@Composable
fun VaultIcon(
    glyph: VaultIconGlyph,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 20.dp,
) {
    val canvasModifier =
        if (contentDescription != null) {
            modifier.size(size).semantics {
                this.contentDescription = contentDescription
                this.role = Role.Image
            }
        } else {
            modifier.size(size)
        }

    Canvas(modifier = canvasModifier) {
        val strokeWidth = (this.size.minDimension * 0.095f).coerceAtLeast(1.6f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawVaultGlyph(glyph, tint, stroke)
    }
}

@Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
private fun DrawScope.drawVaultGlyph(
    glyph: VaultIconGlyph,
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    when (glyph) {
        VaultIconGlyph.VAULT -> {
            val r = w * 0.43f
            val hex =
                Path().apply {
                    for (i in 0..5) {
                        val angle = (i * 60.0 - 90.0) * PI / 180.0
                        val x = cx + (r * cos(angle)).toFloat()
                        val y = cy + (r * sin(angle)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
            drawPath(hex, color = color, style = stroke)
            val play =
                Path().apply {
                    moveTo(w * 0.42f, h * 0.34f)
                    lineTo(w * 0.67f, cy)
                    lineTo(w * 0.42f, h * 0.66f)
                    close()
                }
            drawPath(play, color = color)
        }

        VaultIconGlyph.LIBRARY -> {
            drawRoundRect(
                color,
                Offset(w * 0.16f, h * 0.16f),
                Size(w * 0.28f, h * 0.28f),
                CornerRadius(w * 0.06f),
                style = stroke,
            )
            drawRoundRect(
                color,
                Offset(w * 0.56f, h * 0.16f),
                Size(w * 0.28f, h * 0.28f),
                CornerRadius(w * 0.06f),
                style = stroke,
            )
            drawRoundRect(
                color,
                Offset(w * 0.16f, h * 0.56f),
                Size(w * 0.28f, h * 0.28f),
                CornerRadius(w * 0.06f),
                style = stroke,
            )
            drawRoundRect(
                color,
                Offset(w * 0.56f, h * 0.56f),
                Size(w * 0.28f, h * 0.28f),
                CornerRadius(w * 0.06f),
                style = stroke,
            )
        }

        VaultIconGlyph.EXPLORE -> {
            drawCircle(color, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
            val needle =
                Path().apply {
                    moveTo(w * 0.64f, h * 0.36f)
                    lineTo(w * 0.54f, h * 0.56f)
                    lineTo(w * 0.36f, h * 0.64f)
                    lineTo(w * 0.46f, h * 0.44f)
                    close()
                }
            drawPath(needle, color = color, style = stroke)
        }

        VaultIconGlyph.INSIGHTS -> {
            drawLine(
                color,
                Offset(w * 0.20f, h * 0.78f),
                Offset(w * 0.20f, h * 0.52f),
                stroke.width * 1.3f,
                StrokeCap.Round,
            )
            drawLine(
                color,
                Offset(w * 0.40f, h * 0.78f),
                Offset(w * 0.40f, h * 0.34f),
                stroke.width * 1.3f,
                StrokeCap.Round,
            )
            drawLine(
                color,
                Offset(w * 0.60f, h * 0.78f),
                Offset(w * 0.60f, h * 0.46f),
                stroke.width * 1.3f,
                StrokeCap.Round,
            )
            drawLine(
                color,
                Offset(w * 0.80f, h * 0.78f),
                Offset(w * 0.80f, h * 0.22f),
                stroke.width * 1.3f,
                StrokeCap.Round,
            )
        }

        VaultIconGlyph.SETTINGS -> {
            drawCircle(color, radius = w * 0.16f, center = Offset(cx, cy), style = stroke)
            drawCircle(color, radius = w * 0.33f, center = Offset(cx, cy), style = stroke)
            for (i in 0..3) {
                val angle = i * 90.0 * PI / 180.0
                val x1 = cx + (w * 0.33f * cos(angle)).toFloat()
                val y1 = cy + (w * 0.33f * sin(angle)).toFloat()
                val x2 = cx + (w * 0.44f * cos(angle)).toFloat()
                val y2 = cy + (w * 0.44f * sin(angle)).toFloat()
                drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke.width, StrokeCap.Round)
            }
        }

        VaultIconGlyph.SEARCH -> {
            drawCircle(color, radius = w * 0.29f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
            drawLine(color, Offset(w * 0.66f, h * 0.66f), Offset(w * 0.84f, h * 0.84f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.SYNC -> {
            drawArc(
                color,
                startAngle = -140f,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size =
                    Size(
                        w * 0.64f,
                        h * 0.64f,
                    ),
                style = stroke,
            )
            drawLine(color, Offset(w * 0.66f, h * 0.22f), Offset(w * 0.82f, h * 0.22f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.82f, h * 0.22f), Offset(w * 0.82f, h * 0.38f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.DOWNLOAD -> {
            drawLine(color, Offset(cx, h * 0.18f), Offset(cx, h * 0.64f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.32f, h * 0.48f), Offset(cx, h * 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.68f, h * 0.48f), Offset(cx, h * 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.22f, h * 0.82f), Offset(w * 0.78f, h * 0.82f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.CHECK_VERIFIED -> {
            drawCircle(color, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
            val check =
                Path().apply {
                    moveTo(w * 0.33f, h * 0.51f)
                    lineTo(w * 0.45f, h * 0.63f)
                    lineTo(w * 0.68f, h * 0.38f)
                }
            drawPath(check, color = color, style = stroke)
        }

        VaultIconGlyph.TOMBSTONE, VaultIconGlyph.WARNING -> {
            val tri =
                Path().apply {
                    moveTo(cx, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.80f)
                    lineTo(w * 0.16f, h * 0.80f)
                    close()
                }
            drawPath(tri, color = color, style = stroke)
            drawLine(color, Offset(cx, h * 0.40f), Offset(cx, h * 0.58f), stroke.width, StrokeCap.Round)
            drawCircle(color, radius = stroke.width * 0.65f, center = Offset(cx, h * 0.69f))
        }

        VaultIconGlyph.HEAL -> {
            val spark =
                Path().apply {
                    moveTo(cx, h * 0.14f)
                    lineTo(w * 0.58f, h * 0.42f)
                    lineTo(w * 0.86f, cy)
                    lineTo(w * 0.58f, h * 0.58f)
                    lineTo(cx, h * 0.86f)
                    lineTo(w * 0.42f, h * 0.58f)
                    lineTo(w * 0.14f, cy)
                    lineTo(w * 0.42f, h * 0.42f)
                    close()
                }
            drawPath(spark, color = color, style = stroke)
        }

        VaultIconGlyph.PLAY -> {
            val p =
                Path().apply {
                    moveTo(w * 0.30f, h * 0.20f)
                    lineTo(w * 0.80f, cy)
                    lineTo(w * 0.30f, h * 0.80f)
                    close()
                }
            drawPath(p, color = color)
        }

        VaultIconGlyph.PAUSE -> {
            drawRoundRect(color, Offset(w * 0.26f, h * 0.22f), Size(w * 0.17f, h * 0.56f), CornerRadius(w * 0.05f))
            drawRoundRect(color, Offset(w * 0.57f, h * 0.22f), Size(w * 0.17f, h * 0.56f), CornerRadius(w * 0.05f))
        }

        VaultIconGlyph.NEXT -> {
            val p =
                Path().apply {
                    moveTo(w * 0.22f, h * 0.24f)
                    lineTo(w * 0.62f, cy)
                    lineTo(w * 0.22f, h * 0.76f)
                    close()
                }
            drawPath(p, color = color)
            drawLine(
                color,
                Offset(w * 0.74f, h * 0.25f),
                Offset(w * 0.74f, h * 0.75f),
                stroke.width * 1.2f,
                StrokeCap.Round,
            )
        }

        VaultIconGlyph.PREVIOUS -> {
            drawLine(
                color,
                Offset(w * 0.26f, h * 0.25f),
                Offset(w * 0.26f, h * 0.75f),
                stroke.width * 1.2f,
                StrokeCap.Round,
            )
            val p =
                Path().apply {
                    moveTo(w * 0.78f, h * 0.24f)
                    lineTo(w * 0.38f, cy)
                    lineTo(w * 0.78f, h * 0.76f)
                    close()
                }
            drawPath(p, color = color)
        }

        VaultIconGlyph.SHUFFLE -> {
            drawLine(color, Offset(w * 0.18f, h * 0.30f), Offset(w * 0.42f, h * 0.30f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.42f, h * 0.30f), Offset(w * 0.64f, h * 0.70f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.64f, h * 0.70f), Offset(w * 0.82f, h * 0.70f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.18f, h * 0.70f), Offset(w * 0.42f, h * 0.70f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.42f, h * 0.70f), Offset(w * 0.64f, h * 0.30f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.64f, h * 0.30f), Offset(w * 0.82f, h * 0.30f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.REPEAT, VaultIconGlyph.REPEAT_ONE -> {
            drawRoundRect(
                color,
                Offset(w * 0.18f, h * 0.28f),
                Size(w * 0.64f, h * 0.44f),
                CornerRadius(w * 0.12f),
                style = stroke,
            )
            if (glyph == VaultIconGlyph.REPEAT_ONE) {
                drawLine(color, Offset(cx, h * 0.40f), Offset(cx, h * 0.60f), stroke.width, StrokeCap.Round)
            }
        }

        VaultIconGlyph.LYRICS -> {
            drawLine(color, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.20f, h * 0.72f), Offset(w * 0.54f, h * 0.72f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.QUEUE -> {
            drawLine(color, Offset(w * 0.18f, h * 0.28f), Offset(w * 0.82f, h * 0.28f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.18f, h * 0.72f), Offset(w * 0.56f, h * 0.72f), stroke.width, StrokeCap.Round)
            drawCircle(color, radius = stroke.width * 0.9f, center = Offset(w * 0.76f, h * 0.72f))
        }

        VaultIconGlyph.MORE -> {
            val r = stroke.width * 0.72f
            drawCircle(color, radius = r, center = Offset(cx, h * 0.26f))
            drawCircle(color, radius = r, center = Offset(cx, cy))
            drawCircle(color, radius = r, center = Offset(cx, h * 0.74f))
        }

        VaultIconGlyph.CLOSE -> {
            drawLine(color, Offset(w * 0.26f, h * 0.26f), Offset(w * 0.74f, h * 0.74f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.74f, h * 0.26f), Offset(w * 0.26f, h * 0.74f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.BACK -> {
            drawLine(color, Offset(w * 0.76f, cy), Offset(w * 0.24f, cy), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.44f, h * 0.28f), Offset(w * 0.24f, cy), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.44f, h * 0.72f), Offset(w * 0.24f, cy), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.ACTIVITY -> {
            val wave =
                Path().apply {
                    moveTo(w * 0.14f, cy)
                    lineTo(w * 0.30f, cy)
                    lineTo(w * 0.42f, h * 0.24f)
                    lineTo(w * 0.58f, h * 0.76f)
                    lineTo(w * 0.70f, cy)
                    lineTo(w * 0.86f, cy)
                }
            drawPath(wave, color = color, style = stroke)
        }

        VaultIconGlyph.PIN -> {
            drawCircle(color, radius = w * 0.22f, center = Offset(cx, h * 0.36f), style = stroke)
            drawLine(color, Offset(cx, h * 0.58f), Offset(cx, h * 0.84f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.PALETTE -> {
            drawCircle(color, radius = w * 0.36f, center = Offset(cx, cy), style = stroke)
            drawCircle(color, radius = stroke.width * 0.75f, center = Offset(w * 0.38f, h * 0.40f))
            drawCircle(color, radius = stroke.width * 0.75f, center = Offset(w * 0.60f, h * 0.38f))
            drawCircle(color, radius = stroke.width * 0.75f, center = Offset(w * 0.44f, h * 0.62f))
        }

        VaultIconGlyph.WIFI_P2P -> {
            drawArc(color, -140f, 100f, false, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.72f), style = stroke)
            drawArc(color, -140f, 100f, false, Offset(w * 0.28f, h * 0.38f), Size(w * 0.44f, h * 0.44f), style = stroke)
            drawCircle(color, radius = stroke.width * 0.85f, center = Offset(cx, h * 0.76f))
        }

        VaultIconGlyph.EXPORT -> {
            drawLine(color, Offset(cx, h * 0.64f), Offset(cx, h * 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.32f, h * 0.36f), Offset(cx, h * 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.68f, h * 0.36f), Offset(cx, h * 0.18f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.22f, h * 0.82f), Offset(w * 0.78f, h * 0.82f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.CHEVRON_RIGHT -> {
            drawLine(color, Offset(w * 0.38f, h * 0.24f), Offset(w * 0.64f, cy), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.64f, cy), Offset(w * 0.38f, h * 0.76f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.CHEVRON_DOWN -> {
            drawLine(color, Offset(w * 0.24f, h * 0.38f), Offset(cx, h * 0.64f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(cx, h * 0.64f), Offset(w * 0.76f, h * 0.38f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.REPLACE -> {
            drawLine(color, Offset(w * 0.22f, h * 0.34f), Offset(w * 0.78f, h * 0.34f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.62f, h * 0.20f), Offset(w * 0.78f, h * 0.34f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.78f, h * 0.66f), Offset(w * 0.22f, h * 0.66f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.38f, h * 0.80f), Offset(w * 0.22f, h * 0.66f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.TRASH -> {
            drawLine(color, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), stroke.width, StrokeCap.Round)
            drawRoundRect(
                color,
                Offset(w * 0.28f, h * 0.28f),
                Size(w * 0.44f, h * 0.54f),
                CornerRadius(w * 0.06f),
                style = stroke,
            )
            drawLine(color, Offset(w * 0.40f, h * 0.18f), Offset(w * 0.60f, h * 0.18f), stroke.width, StrokeCap.Round)
        }

        VaultIconGlyph.PERSON -> {
            drawCircle(color, radius = w * 0.17f, center = Offset(cx, h * 0.32f), style = stroke)
            drawArc(
                color = color,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.54f),
                size = Size(w * 0.64f, h * 0.48f),
                style = stroke,
            )
        }

        VaultIconGlyph.AUTOMATION -> {
            val bolt =
                Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.26f, h * 0.54f)
                    lineTo(w * 0.49f, h * 0.54f)
                    lineTo(w * 0.44f, h * 0.86f)
                    lineTo(w * 0.74f, h * 0.46f)
                    lineTo(w * 0.51f, h * 0.46f)
                    close()
                }
            drawPath(bolt, color = color, style = stroke)
        }

        VaultIconGlyph.COPY -> {
            drawRoundRect(
                color,
                Offset(w * 0.32f, h * 0.30f),
                Size(w * 0.48f, h * 0.52f),
                CornerRadius(w * 0.07f),
                style = stroke,
            )
            val back =
                Path().apply {
                    moveTo(w * 0.22f, h * 0.64f)
                    lineTo(w * 0.22f, h * 0.22f)
                    lineTo(w * 0.62f, h * 0.22f)
                }
            drawPath(back, color = color, style = stroke)
        }

        VaultIconGlyph.LOCK -> {
            drawRoundRect(
                color,
                Offset(w * 0.22f, h * 0.46f),
                Size(w * 0.56f, h * 0.38f),
                CornerRadius(w * 0.08f),
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.32f, h * 0.18f),
                size = Size(w * 0.36f, h * 0.52f),
                style = stroke,
            )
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
            drawCircle(color, radius = stroke.width * 0.8f, center = Offset(cx, h * 0.82f))
        }

        VaultIconGlyph.TERMINAL -> {
            drawRoundRect(
                color,
                Offset(w * 0.14f, h * 0.20f),
                Size(w * 0.72f, h * 0.60f),
                CornerRadius(w * 0.10f),
                style = stroke,
            )
            drawLine(color, Offset(w * 0.28f, h * 0.40f), Offset(w * 0.42f, h * 0.50f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.42f, h * 0.50f), Offset(w * 0.28f, h * 0.60f), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.50f, h * 0.60f), Offset(w * 0.70f, h * 0.60f), stroke.width, StrokeCap.Round)
        }
    }
}
