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

private fun DrawScope.strokeStyle(w: Float) = Stroke(width = u(w), cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Icons are drawn around (cx, cy) in design px, matching the render's bounding boxes. */
fun DrawScope.iconHome(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 20), u(cy - 2)); lineTo(u(cx), u(cy - 21)); lineTo(u(cx + 20), u(cy - 2))
        lineTo(u(cx + 20), u(cy + 21)); lineTo(u(cx + 8), u(cy + 21)); lineTo(u(cx + 8), u(cy + 8))
        lineTo(u(cx - 8), u(cy + 8)); lineTo(u(cx - 8), u(cy + 21)); lineTo(u(cx - 20), u(cy + 21)); close()
    }
    drawPath(p, color, style = strokeStyle(4.5f))
}

fun DrawScope.iconChart(cx: Float, cy: Float, color: Color) {
    val w = 4.5f
    drawLine(color, Offset(u(cx - 14), u(cy + 18)), Offset(u(cx - 14), u(cy + 4)), u(w), StrokeCap.Round)
    drawLine(color, Offset(u(cx), u(cy + 18)), Offset(u(cx), u(cy - 18)), u(w), StrokeCap.Round)
    drawLine(color, Offset(u(cx + 14), u(cy + 18)), Offset(u(cx + 14), u(cy - 6)), u(w), StrokeCap.Round)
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
        cubicTo(u(cx - 17), u(cy - 3), u(cx + 17), u(cy - 3), u(cx + 17), u(cy + 18))
    }
    drawPath(p, color, style = strokeStyle(4.5f))
}



fun DrawScope.iconBack(cx: Float, cy: Float, color: Color) {
    val p = Path().apply { moveTo(u(cx + 9), u(cy - 19)); lineTo(u(cx - 9), u(cy)); lineTo(u(cx + 9), u(cy + 19)) }
    drawPath(p, color, style = strokeStyle(4.5f))
}


/** The small chevron a One UI dropdown carries; it points down in both languages. */
fun DrawScope.iconChevron(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 12), u(cy - 5)); lineTo(u(cx), u(cy + 8)); lineTo(u(cx + 12), u(cy - 5))
    }
    drawPath(p, color, style = strokeStyle(3.5f))
}

fun DrawScope.iconEye(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 18), u(cy)); cubicTo(u(cx - 10), u(cy - 21), u(cx + 10), u(cy - 21), u(cx + 18), u(cy))
        cubicTo(u(cx + 10), u(cy + 21), u(cx - 10), u(cy + 21), u(cx - 18), u(cy))
    }
    drawPath(p, color, style = strokeStyle(3f))
    drawCircle(color, u(4.5f), Offset(u(cx), u(cy)))
}



/** A desktop screen, for the WE OneHome option. */
fun DrawScope.iconMonitor(cx: Float, cy: Float, color: Color) {
    drawRoundRect(
        color, Offset(u(cx - 15f), u(cy - 13f)), Size(u(30f), u(21f)), CornerRadius(u(3f)),
        style = strokeStyle(2.4f),
    )
    drawLine(color, Offset(u(cx), u(cy + 8f)), Offset(u(cx), u(cy + 13f)), u(2.4f), StrokeCap.Round)
    drawLine(color, Offset(u(cx - 8f), u(cy + 13f)), Offset(u(cx + 8f), u(cy + 13f)), u(2.4f), StrokeCap.Round)
}

/** A handset, for the landline option. */
fun DrawScope.iconHandset(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 13f), u(cy - 9f))
        cubicTo(u(cx - 13f), u(cy + 6f), u(cx + 1f), u(cy + 13f), u(cx + 12f), u(cy + 8f))
        lineTo(u(cx + 9f), u(cy + 1f))
        lineTo(u(cx + 1f), u(cy + 3f))
        lineTo(u(cx - 3f), u(cy - 2f))
        lineTo(u(cx + 1f), u(cy - 7f))
        lineTo(u(cx - 6f), u(cy - 12f))
        close()
    }
    drawPath(p, color, style = strokeStyle(2.4f))
}

/** Wi-Fi arcs, for the home-internet option. */
fun DrawScope.iconWifi(cx: Float, cy: Float, color: Color) {
    for (i in 0..2) {
        val r = u(5f + i * 6f)
        drawArc(
            color, 215f, 110f, false,
            Offset(u(cx) - r, u(cy + 5f) - r),
            Size(2 * r, 2 * r),
            style = strokeStyle(2.4f),
        )
    }
    drawCircle(color, u(2f), Offset(u(cx), u(cy + 5f)))
}

/** The tick that marks the chosen row in a list. */
fun DrawScope.iconCheck(cx: Float, cy: Float, color: Color) {
    val p = Path().apply {
        moveTo(u(cx - 8f), u(cy + 1f)); lineTo(u(cx - 2f), u(cy + 7f)); lineTo(u(cx + 8f), u(cy - 6f))
    }
    drawPath(p, color, style = strokeStyle(2.8f))
}

/**
 * The glyph for one service-type option, chosen from the option's own words so nothing is keyed to
 * a hardcoded list: the portal's names are the input, in whatever language it sent them.
 */
fun DrawScope.serviceGlyph(label: String, color: Color) {
    val l = label.lowercase()
    when {
        l.contains("onehome") || l.contains("home") || l.contains("منزلي") -> iconMonitor(27f, 27f, color)
        l.contains("land") || l.contains("أرضي") || l.contains("ارضى") || l.contains("خط") -> iconHandset(27f, 27f, color)
        l.contains("internet") || l.contains("إنترنت") || l.contains("انترنت") -> iconWifi(27f, 27f, color)
        else -> iconMonitor(27f, 27f, color)
    }
}
