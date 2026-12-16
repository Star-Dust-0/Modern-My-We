package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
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

/** Ring: [fraction] drawn clockwise from 12 o'clock over a full track. */
fun DrawScope.ring(cx: Float, cy: Float, outerD: Float, stroke: Float, fraction: Float, color: Color, track: Color) {
    val r = outerD / 2f - stroke / 2f
    val tl = Offset(u(cx - r), u(cy - r))
    val sz = Size(u(2 * r), u(2 * r))
    drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(width = u(stroke)))
    drawArc(color, -90f, 360f * fraction, false, tl, sz, style = Stroke(width = u(stroke), cap = StrokeCap.Round))
}

/** Billing cycle strip: finished days as pills, today wider, future days as dots. */
fun DrawScope.dayStrip(x0: Float, centerY: Float, day: Int, length: Int, active: Color, dot: Color) {
    val pitch = 29f
    for (i in 1..length) {
        val x = x0 + (i - 1) * pitch
        when {
            i < day -> drawRoundRect(active, Offset(u(x), u(centerY - 18)), Size(u(16f), u(36f)), CornerRadius(u(8f)))
            i == day -> drawRoundRect(active, Offset(u(x - 3f), u(centerY - 18)), Size(u(22f), u(36f)), CornerRadius(u(11f)))
            else -> drawCircle(dot, u(9f), Offset(u(x + 9f), u(centerY + 9f)))
        }
    }
}

fun DrawScope.progressBar(x: Float, y: Float, w: Float, h: Float, fraction: Float, color: Color, track: Color) {
    drawRoundRect(track, Offset(u(x), u(y)), Size(u(w), u(h)), CornerRadius(u(h / 2)))
    drawRoundRect(color, Offset(u(x), u(y)), Size(u(w * fraction), u(h)), CornerRadius(u(h / 2)))
}

private fun DrawScope.strokeStyle(w: Float) = Stroke(width = u(w), cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Icons are drawn around (cx, cy) in design px, matching the render's bounding boxes. */
fun DrawScope.iconHome(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 19), u(cy - 2)); lineTo(u(cx), u(cy - 19)); lineTo(u(cx + 19), u(cy - 2))
        lineTo(u(cx + 19), u(cy + 19)); lineTo(u(cx + 8), u(cy + 19)); lineTo(u(cx + 8), u(cy + 8))
        lineTo(u(cx - 8), u(cy + 8)); lineTo(u(cx - 8), u(cy + 19)); lineTo(u(cx - 19), u(cy + 19)); close()
    }
    drawPath(p, color, style = strokeStyle(4.5f))
}

fun DrawScope.iconChart(cx: Float, cy: Float, color: Color) {
    drawLine(color, Offset(u(cx - 22), u(cy + 14)), Offset(u(cx + 22), u(cy + 14)), u(4.5f), StrokeCap.Round)
    val bars = listOf(-13f to 14f, 0f to 26f, 13f to 18f)
    for ((dx, h) in bars) {
        drawRoundRect(color, Offset(u(cx + dx - 4.5f), u(cy + 14 - h)), Size(u(9f), u(h - 2)), CornerRadius(u(4.5f)))
    }
}

fun DrawScope.iconDoc(cx: Float, cy: Float, color: Color) {
    drawRoundRect(color, Offset(u(cx - 16), u(cy - 22)), Size(u(32f), u(44f)), CornerRadius(u(7f)), style = strokeStyle(4.5f))
    for (i in 0..2) {
        drawLine(color, Offset(u(cx - 7), u(cy - 10 + i * 10)), Offset(u(cx + 7), u(cy - 10 + i * 10)), u(4f), StrokeCap.Round)
    }
}

fun DrawScope.iconPerson(cx: Float, cy: Float, color: Color) {
    drawCircle(color, u(8.5f), Offset(u(cx), u(cy - 10)), style = strokeStyle(4.5f))
    val p = Path().apply {
        moveTo(u(cx - 17), u(cy + 18))
        cubicTo(u(cx - 17), u(cy + 5), u(cx + 17), u(cy + 5), u(cx + 17), u(cy + 18))
    }
    drawPath(p, color, style = strokeStyle(4.5f))
}

fun DrawScope.iconBolt(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx + 3), u(cy - 19)); lineTo(u(cx - 11), u(cy + 3)); lineTo(u(cx - 1), u(cy + 3))
        lineTo(u(cx - 4), u(cy + 19)); lineTo(u(cx + 11), u(cy - 5)); lineTo(u(cx + 1), u(cy - 5)); close()
    }
    drawPath(p, color)
}

fun DrawScope.iconChevron(cx: Float, cy: Float, color: Color) {
    val p = Path().apply { moveTo(u(cx - 5), u(cy - 11)); lineTo(u(cx + 5), u(cy)); lineTo(u(cx - 5), u(cy + 11)) }
    drawPath(p, color, style = strokeStyle(3.5f))
}

fun DrawScope.iconBack(cx: Float, cy: Float, color: Color) {
    val p = Path().apply { moveTo(u(cx + 9), u(cy - 19)); lineTo(u(cx - 9), u(cy)); lineTo(u(cx + 9), u(cy + 19)) }
    drawPath(p, color, style = strokeStyle(4.5f))
}

fun DrawScope.iconSim(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 10), u(cy - 17)); lineTo(u(cx + 4), u(cy - 17)); lineTo(u(cx + 11), u(cy - 10))
        lineTo(u(cx + 11), u(cy + 17)); lineTo(u(cx - 10), u(cy + 17)); close()
    }
    drawPath(p, color, style = strokeStyle(3.2f))
    drawRoundRect(color, Offset(u(cx - 4), u(cy + 1)), Size(u(9f), u(9f)), CornerRadius(u(1.5f)), style = strokeStyle(2.6f))
}

fun DrawScope.iconEye(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 18), u(cy)); cubicTo(u(cx - 10), u(cy - 13), u(cx + 10), u(cy - 13), u(cx + 18), u(cy))
        cubicTo(u(cx + 10), u(cy + 13), u(cx - 10), u(cy + 13), u(cx - 18), u(cy))
    }
    drawPath(p, color, style = strokeStyle(3f))
    drawCircle(color, u(4.5f), Offset(u(cx), u(cy)))
}

fun DrawScope.iconPhoneLogo(cx: Float, cy: Float, color: Color) {
    drawRoundRect(color, Offset(u(cx - 20), u(cy - 30)), Size(u(40f), u(60f)), CornerRadius(u(9f)), style = strokeStyle(5.5f))
    drawRoundRect(color, Offset(u(cx - 7), u(cy - 6)), Size(u(14f), u(14f)), CornerRadius(u(2.5f)), style = strokeStyle(4.5f))
}
