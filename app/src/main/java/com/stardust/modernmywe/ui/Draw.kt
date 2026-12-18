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
