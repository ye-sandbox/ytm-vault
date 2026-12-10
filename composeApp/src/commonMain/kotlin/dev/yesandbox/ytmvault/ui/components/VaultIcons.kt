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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Authorial geometric Canvas icons avoiding prohibited `material-icons-extended` dependencies.
 */
@Composable
fun PlayIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val path =
            Path().apply {
                moveTo(this@Canvas.size.width * 0.24f, this@Canvas.size.height * 0.16f)
                lineTo(this@Canvas.size.width * 0.84f, this@Canvas.size.height * 0.50f)
                lineTo(this@Canvas.size.width * 0.24f, this@Canvas.size.height * 0.84f)
                close()
            }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun PauseIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val barWidth = this.size.width * 0.22f
        val barHeight = this.size.height * 0.64f
        val top = this.size.height * 0.18f
        val radius = CornerRadius(barWidth * 0.35f, barWidth * 0.35f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(this.size.width * 0.22f, top),
            size = Size(barWidth, barHeight),
            cornerRadius = radius,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(this.size.width * 0.56f, top),
            size = Size(barWidth, barHeight),
            cornerRadius = radius,
        )
    }
}

@Composable
fun SkipNextIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val path =
            Path().apply {
                moveTo(this@Canvas.size.width * 0.18f, this@Canvas.size.height * 0.20f)
                lineTo(this@Canvas.size.width * 0.64f, this@Canvas.size.height * 0.50f)
                lineTo(this@Canvas.size.width * 0.18f, this@Canvas.size.height * 0.80f)
                close()
            }
        drawPath(path = path, color = tint)
        drawRoundRect(
            color = tint,
            topLeft = Offset(this.size.width * 0.72f, this.size.height * 0.20f),
            size = Size(this.size.width * 0.12f, this.size.height * 0.60f),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }
}

@Composable
fun SkipPreviousIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        drawRoundRect(
            color = tint,
            topLeft = Offset(this.size.width * 0.16f, this.size.height * 0.20f),
            size = Size(this.size.width * 0.12f, this.size.height * 0.60f),
            cornerRadius = CornerRadius(2f, 2f),
        )
        val path =
            Path().apply {
                moveTo(this@Canvas.size.width * 0.82f, this@Canvas.size.height * 0.20f)
                lineTo(this@Canvas.size.width * 0.36f, this@Canvas.size.height * 0.50f)
                lineTo(this@Canvas.size.width * 0.82f, this@Canvas.size.height * 0.80f)
                close()
            }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun DownloadIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = this.size.width * 0.11f, cap = StrokeCap.Round)
        val cx = this.size.width * 0.5f
        drawLine(
            color = tint,
            start = Offset(cx, this.size.height * 0.18f),
            end = Offset(cx, this.size.height * 0.64f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        val arrow =
            Path().apply {
                moveTo(this@Canvas.size.width * 0.28f, this@Canvas.size.height * 0.46f)
                lineTo(cx, this@Canvas.size.height * 0.68f)
                lineTo(this@Canvas.size.width * 0.72f, this@Canvas.size.height * 0.46f)
            }
        drawPath(path = arrow, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(this.size.width * 0.20f, this.size.height * 0.84f),
            end = Offset(this.size.width * 0.80f, this.size.height * 0.84f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}
