package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.Icon
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * The approved renders are 1080 x 2400 px at density 3.0. Icons and rings are still drawn in
 * those design pixels; layout is expressed in dp and sp so it adapts to the screen and the font size.
 */
fun DrawScope.u(v: Float): Float = v * density / 3f
fun DrawScope.u(v: Int): Float = u(v.toFloat())

/** Soft card shadow tuned against the render. */
fun Modifier.cardShadow(shape: Shape): Modifier = this.shadow(
    elevation = 14.dp,
    shape = shape,
    clip = false,
    ambientColor = Color(0x331B2A50),
    spotColor = Color(0x331B2A50),
)

/** A whole row or card that can be pressed: standard ripple, a button role, and a 48 dp target. */
@Composable
fun Clickable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.Button,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                role = role,
                indication = rememberRipple(),
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick,
            ),
    ) { content() }
}

/** A text size in sp, for the few places that need the unit itself. */
val Int.sp3 get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

/** One line of text in the app's own type scale; sizes are sp, so the system font size applies. */
@Composable
fun Body(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign = TextAlign.Start,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            fontSize = size.sp,
            color = color,
            fontWeight = weight,
            textAlign = align,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Direction-aware glyphs (back, chevron) flip with the layout direction. */
@Composable
fun Modifier.mirrorInRtl(): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return if (rtl) this.scale(scaleX = -1f, scaleY = 1f) else this
}

/**
 * A forward chevron: the same glyph the One UI back arrow uses, turned to point the way the reader
 * goes. The layout direction already flips the drawing, so the rotation is only needed in LTR.
 */
@Composable
fun Modifier.forwardChevron(): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return this.rotate(if (rtl) 0f else 180f)
}

/**
 * A quiet placeholder that breathes while a screen waits for its data, so a slow refresh shows a
 * shape where the content will be instead of an empty card.
 */
@Composable
fun Modifier.shimmer(shape: Shape = RoundedCornerShape(12.dp)): Modifier {
    val c = LocalColors.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    return this.background(c.fieldBg.copy(alpha = alpha), shape)
}

/** The four bottom-bar glyphs, in a fixed 24 dp box whatever the screen size. */
@Composable
fun NavGlyph(index: Int, color: Color, modifier: Modifier = Modifier) {
    val res = when (index) {
        0 -> Oui.home
        1 -> Oui.speed
        2 -> Oui.document
        else -> Oui.contact
    }
    Icon(painterResource(res), contentDescription = null, tint = color, modifier = modifier.size(24.dp))
}
