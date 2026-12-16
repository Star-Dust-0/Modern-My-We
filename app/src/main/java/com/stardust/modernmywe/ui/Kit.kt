package com.stardust.modernmywe.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText

/**
 * Design units. The approved renders are 1080 x 2400 px, which is 360 x 800 dp at density 3.0.
 * Every number in the UI is a pixel measured from the render, divided by 3.
 */
val Int.px: Dp get() = (this / 3f).dp
val Float.px: Dp get() = (this / 3f).dp

/** Design px to real px inside a DrawScope. */
fun DrawScope.u(v: Float): Float = v * density / 3f
fun DrawScope.u(v: Int): Float = u(v.toFloat())

object C {
    val Bg = Color(0xFFF4F5F8)
    val BgBottom = Color(0xFFEEF0F5)
    val Ink = Color(0xFF101114)
    val Sec = Color(0xFF6C6F78)
    val Ter = Color(0xFF9A9DA5)
    val Blue = Color(0xFF3E7BFA)
    val BlueSoft = Color(0xFFE9F0FF)
    val Green = Color(0xFF17B26A)
    val Purple = Color(0xFF5B4AE6)
    val Orange = Color(0xFFE89816)
    val OrangeSoft = Color(0xFFFFF1DC)
    val Track = Color(0xFFE9EAEF)
    val BarTrack = Color(0xFFF6F7FB)
    val Dot = Color(0xFFDCDEE4)
    val NavIcon = Color(0xFF989BA4)
    val Divider = Color(0xFFEDEEF2)
    val BarTrackStrong = Color(0xFFEBECF1)
    val FieldBg = Color(0xFFF6F7FA)
    val FieldBorder = Color(0xFFE8E9EE)
    val Red = Color(0xFFD92D20)
    val White = Color.White
}

/** Soft card shadow tuned against the render. */
fun Modifier.cardShadow(shape: Shape): Modifier = this.shadow(
    elevation = 14.dp,
    shape = shape,
    clip = false,
    ambientColor = Color(0x331B2A50),
    spotColor = Color(0x331B2A50),
)

/**
 * Text placed by the ink position measured in the render.
 * [capTop] is the top of the capital letters in design px from the container top.
 * [left] / [right] / [centerX] place the ink edge; only one is used.
 */
@Composable
fun BoxScope.Txt(
    text: String,
    size: Float,
    color: Color,
    capTop: Int,
    weight: FontWeight = FontWeight.Normal,
    left: Int? = null,
    right: Int? = null,
    centerX: Int? = null,
    containerWidthPx: Int = 936,
    letterSpacing: Float = 0f,
    dx: Float = 0f,
    dy: Float = 0f,
    maxWidthPx: Int? = null,
) {
    val y = (capTop / 3f + dy + 0.4f) - 0.217f * size
    val mod = when {
        right != null -> Modifier.align(Alignment.TopEnd).offset(x = -(right / 3f + dx).dp, y = y.dp)
        centerX != null -> Modifier.align(Alignment.TopCenter).offset(x = ((centerX - containerWidthPx / 2f) / 3f + dx).dp, y = y.dp)
        else -> Modifier.align(Alignment.TopStart).offset(x = ((left ?: 0) / 3f + dx - 0.04f * size).dp, y = y.dp)
    }
    BasicText(
        text = text,
        modifier = if (maxWidthPx != null) mod.widthIn(max = (maxWidthPx / 3f).dp) else mod,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        style = TextStyle(
            fontSize = size.sp,
            color = color,
            fontWeight = weight,
            letterSpacing = letterSpacing.sp,
            textAlign = TextAlign.Start,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        softWrap = false,
        maxLines = 1,
    )
}

@Composable
fun comingSoon(): (String) -> Unit {
    val ctx = LocalContext.current
    return { what -> Toast.makeText(ctx, "$what isn't available in this version yet", Toast.LENGTH_SHORT).show() }
}

fun Offset.scaled(f: Float) = Offset(x * f, y * f)
