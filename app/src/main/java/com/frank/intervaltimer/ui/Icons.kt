package com.frank.intervaltimer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Simple vector icons drawn with Canvas, so the app needs no icon dependency and
 * every glyph matches the design exactly. Each takes a tint color and a size.
 */

@Composable
fun PlayIcon(color: Color, size: Dp = 28.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val p = Path().apply {
        moveTo(w * 0.28f, h * 0.18f)
        lineTo(w * 0.82f, h * 0.5f)
        lineTo(w * 0.28f, h * 0.82f)
        close()
    }
    drawPath(p, color)
}

@Composable
fun PauseIcon(color: Color, size: Dp = 28.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val bw = w * 0.2f
    drawRoundRectCompat(color, Offset(w * 0.24f, h * 0.18f), bw, h * 0.64f)
    drawRoundRectCompat(color, Offset(w * 0.56f, h * 0.18f), bw, h * 0.64f)
}

@Composable
fun StopIcon(color: Color, size: Dp = 22.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    drawRoundRectCompat(color, Offset(w * 0.22f, h * 0.22f), w * 0.56f, h * 0.56f, w * 0.1f)
}

@Composable
fun SkipIcon(color: Color, size: Dp = 24.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val p = Path().apply {
        moveTo(w * 0.2f, h * 0.2f)
        lineTo(w * 0.62f, h * 0.5f)
        lineTo(w * 0.2f, h * 0.8f)
        close()
    }
    drawPath(p, color)
    drawRoundRectCompat(color, Offset(w * 0.68f, h * 0.2f), w * 0.12f, h * 0.6f, w * 0.05f)
}

@Composable
fun PlusIcon(color: Color, size: Dp = 20.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val s = w * 0.11f
    drawLine(color, Offset(w * 0.5f, h * 0.2f), Offset(w * 0.5f, h * 0.8f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), s, StrokeCap.Round)
}

@Composable
fun MinusIcon(color: Color, size: Dp = 20.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    drawLine(color, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), w * 0.11f, StrokeCap.Round)
}

@Composable
fun CloseIcon(color: Color, size: Dp = 20.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val s = w * 0.11f
    drawLine(color, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), s, StrokeCap.Round)
}

@Composable
fun BackIcon(color: Color, size: Dp = 24.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val s = w * 0.1f
    drawLine(color, Offset(w * 0.6f, h * 0.22f), Offset(w * 0.34f, h * 0.5f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.34f, h * 0.5f), Offset(w * 0.6f, h * 0.78f), s, StrokeCap.Round)
}

@Composable
fun SoundIcon(color: Color, size: Dp = 22.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val p = Path().apply {
        moveTo(w * 0.14f, h * 0.38f)
        lineTo(w * 0.3f, h * 0.38f)
        lineTo(w * 0.48f, h * 0.22f)
        lineTo(w * 0.48f, h * 0.78f)
        lineTo(w * 0.3f, h * 0.62f)
        lineTo(w * 0.14f, h * 0.62f)
        close()
    }
    drawPath(p, color)
    val s = w * 0.08f
    drawLine(color, Offset(w * 0.6f, h * 0.38f), Offset(w * 0.6f, h * 0.62f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.74f, h * 0.3f), Offset(w * 0.74f, h * 0.7f), s, StrokeCap.Round)
}

@Composable
fun MutedIcon(color: Color, size: Dp = 22.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width; val h = this.size.height
    val p = Path().apply {
        moveTo(w * 0.14f, h * 0.38f)
        lineTo(w * 0.3f, h * 0.38f)
        lineTo(w * 0.48f, h * 0.22f)
        lineTo(w * 0.48f, h * 0.78f)
        lineTo(w * 0.3f, h * 0.62f)
        lineTo(w * 0.14f, h * 0.62f)
        close()
    }
    drawPath(p, color)
    val s = w * 0.08f
    drawLine(color, Offset(w * 0.62f, h * 0.38f), Offset(w * 0.82f, h * 0.62f), s, StrokeCap.Round)
    drawLine(color, Offset(w * 0.82f, h * 0.38f), Offset(w * 0.62f, h * 0.62f), s, StrokeCap.Round)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRoundRectCompat(
    color: Color,
    topLeft: Offset,
    width: Float,
    height: Float,
    corner: Float = width * 0.4f,
) {
    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = androidx.compose.ui.geometry.Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
    )
}
