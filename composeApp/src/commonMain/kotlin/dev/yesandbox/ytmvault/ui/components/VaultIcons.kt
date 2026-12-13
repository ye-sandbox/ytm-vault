@file:Suppress("MatchingDeclarationName", "TooManyFunctions", "CyclomaticComplexMethod")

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class VaultIconGlyph {
    VAULT,
    EXPLORE,
    QUEUE,
    INSIGHTS,
    SETTINGS,
    PLAY,
    PAUSE,
    SKIP_NEXT,
    SKIP_PREVIOUS,
    SHUFFLE,
    REPEAT,
    REPEAT_ONE,
    DOWNLOAD,
    SYNC,
    SEARCH,
    HEAL,
    LINK,
    TRASH,
    SHARE,
    EXPORT,
    IMPORT,
    CHEVRON_BACK,
    CLOSE,
    CHECK,
    WARNING,
    MORE_VERT,
    COPY,
    WIFI,
    BELL,
    LYRICS,
}

@Composable
fun VaultIcon(
    glyph: VaultIconGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = LocalContentColor.current,
    filled: Boolean = false,
    contentDescription: String? = null,
) {
    val semanticsMod =
        if (contentDescription != null) {
            modifier.semantics { this.contentDescription = contentDescription }
        } else {
            modifier
        }
    Canvas(modifier = semanticsMod.size(size)) {
        val strokeWidth = this.size.minDimension * 0.088f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            VaultIconGlyph.VAULT -> drawVaultGlyph(tint, stroke, filled)
            VaultIconGlyph.EXPLORE -> drawExploreGlyph(tint, stroke, filled)
            VaultIconGlyph.QUEUE -> drawQueueGlyph(tint, stroke)
            VaultIconGlyph.LYRICS -> drawLyricsGlyph(tint, stroke)
            VaultIconGlyph.INSIGHTS -> drawInsightsGlyph(tint, stroke, filled)
            VaultIconGlyph.SETTINGS -> drawSettingsGlyph(tint, stroke)
            VaultIconGlyph.PLAY -> drawPlayGlyph(tint)
            VaultIconGlyph.PAUSE -> drawPauseGlyph(tint)
            VaultIconGlyph.SKIP_NEXT -> drawSkipNextGlyph(tint, stroke)
            VaultIconGlyph.SKIP_PREVIOUS -> drawSkipPrevGlyph(tint, stroke)
            VaultIconGlyph.SHUFFLE -> drawShuffleGlyph(tint, stroke)
            VaultIconGlyph.REPEAT -> drawRepeatGlyph(tint, stroke, one = false)
            VaultIconGlyph.REPEAT_ONE -> drawRepeatGlyph(tint, stroke, one = true)
            else -> drawActionGlyph(glyph, tint, stroke)
        }
    }
}

private fun DrawScope.drawVaultGlyph(
    color: Color,
    stroke: Stroke,
    filled: Boolean,
) {
    val w = size.width
    val h = size.height
    val inset = w * 0.14f
    val rectSize = Size(w - inset * 2, h - inset * 2)
    val radius = CornerRadius(w * 0.18f, w * 0.18f)
    if (filled) {
        drawRoundRect(color.copy(alpha = 0.22f), Offset(inset, inset), rectSize, radius)
    }
    drawRoundRect(color, Offset(inset, inset), rectSize, radius, style = stroke)
    val center = Offset(w * 0.5f, h * 0.5f)
    drawCircle(color, radius = w * 0.19f, center = center, style = stroke)
    drawCircle(color, radius = w * 0.055f, center = center)
    drawLine(color, Offset(w * 0.5f, h * 0.22f), Offset(w * 0.5f, h * 0.31f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.5f, h * 0.69f), Offset(w * 0.5f, h * 0.78f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawExploreGlyph(
    color: Color,
    stroke: Stroke,
    filled: Boolean,
) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    if (filled) drawCircle(color.copy(alpha = 0.18f), w * 0.37f, center)
    drawCircle(color, w * 0.37f, center, style = stroke)
    val needle =
        Path().apply {
            moveTo(w * 0.66f, h * 0.34f)
            lineTo(w * 0.55f, h * 0.55f)
            lineTo(w * 0.34f, h * 0.66f)
            lineTo(w * 0.45f, h * 0.45f)
            close()
        }
    drawPath(needle, color)
}

private fun DrawScope.drawQueueGlyph(
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    drawLine(color, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.64f, h * 0.50f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.52f, h * 0.72f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.76f, h * 0.52f), Offset(w * 0.76f, h * 0.80f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.66f, h * 0.70f), Offset(w * 0.76f, h * 0.80f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.86f, h * 0.70f), Offset(w * 0.76f, h * 0.80f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawLyricsGlyph(
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.16f, h * 0.18f),
        size = Size(w * 0.68f, h * 0.56f),
        cornerRadius = CornerRadius(w * 0.12f, h * 0.12f),
        style = stroke,
    )
    drawLine(color, Offset(w * 0.30f, h * 0.38f), Offset(w * 0.70f, h * 0.38f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.30f, h * 0.54f), Offset(w * 0.56f, h * 0.54f), stroke.width, StrokeCap.Round)
    val tail =
        Path().apply {
            moveTo(w * 0.30f, h * 0.74f)
            lineTo(w * 0.24f, h * 0.86f)
            lineTo(w * 0.44f, h * 0.74f)
        }
    drawPath(tail, color, style = stroke)
}

private fun DrawScope.drawInsightsGlyph(
    color: Color,
    stroke: Stroke,
    filled: Boolean,
) {
    val w = size.width
    val h = size.height
    val barW = w * 0.15f
    val r = CornerRadius(w * 0.05f, w * 0.05f)
    val style = if (filled) null else stroke
    val bars = listOf(0.18f to 0.54f, 0.425f to 0.28f, 0.67f to 0.40f)
    bars.forEach { (x, top) ->
        val rectTop = h * top
        val rectH = h * 0.84f - rectTop
        if (style == null) {
            drawRoundRect(color, Offset(w * x, rectTop), Size(barW, rectH), r)
        } else {
            drawRoundRect(color, Offset(w * x, rectTop), Size(barW, rectH), r, style = style)
        }
    }
}

private fun DrawScope.drawSettingsGlyph(
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    val rows = listOf(0.28f to 0.34f, 0.50f to 0.66f, 0.72f to 0.44f)
    rows.forEach { (y, knobX) ->
        drawLine(color, Offset(w * 0.16f, h * y), Offset(w * 0.84f, h * y), stroke.width, StrokeCap.Round)
        drawCircle(color, w * 0.09f, Offset(w * knobX, h * y))
    }
}

private fun DrawScope.drawPlayGlyph(color: Color) {
    val w = size.width
    val h = size.height
    val path =
        Path().apply {
            moveTo(w * 0.28f, h * 0.20f)
            lineTo(w * 0.80f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.80f)
            close()
        }
    drawPath(path, color)
}

private fun DrawScope.drawPauseGlyph(color: Color) {
    val w = size.width
    val h = size.height
    val r = CornerRadius(w * 0.06f, w * 0.06f)
    drawRoundRect(color, Offset(w * 0.25f, h * 0.20f), Size(w * 0.18f, h * 0.60f), r)
    drawRoundRect(color, Offset(w * 0.57f, h * 0.20f), Size(w * 0.18f, h * 0.60f), r)
}

private fun DrawScope.drawSkipNextGlyph(
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    val tri =
        Path().apply {
            moveTo(w * 0.22f, h * 0.22f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.22f, h * 0.78f)
            close()
        }
    drawPath(tri, color)
    drawLine(color, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), stroke.width * 1.15f, StrokeCap.Round)
}

private fun DrawScope.drawSkipPrevGlyph(
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    val tri =
        Path().apply {
            moveTo(w * 0.78f, h * 0.22f)
            lineTo(w * 0.36f, h * 0.50f)
            lineTo(w * 0.78f, h * 0.78f)
            close()
        }
    drawPath(tri, color)
    drawLine(color, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), stroke.width * 1.15f, StrokeCap.Round)
}

private fun DrawScope.drawShuffleGlyph(
    color: Color,
    stroke: Stroke,
) {
    val w = size.width
    val h = size.height
    drawLine(color, Offset(w * 0.18f, h * 0.30f), Offset(w * 0.42f, h * 0.30f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.42f, h * 0.30f), Offset(w * 0.64f, h * 0.70f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.64f, h * 0.70f), Offset(w * 0.82f, h * 0.70f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.18f, h * 0.70f), Offset(w * 0.42f, h * 0.70f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.42f, h * 0.70f), Offset(w * 0.64f, h * 0.30f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.64f, h * 0.30f), Offset(w * 0.82f, h * 0.30f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawRepeatGlyph(
    color: Color,
    stroke: Stroke,
    one: Boolean,
) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.18f, h * 0.26f),
        size = Size(w * 0.64f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = stroke,
    )
    if (one) {
        drawCircle(color, w * 0.08f, Offset(w * 0.50f, h * 0.50f))
    }
}
