package com.stardust.modernmywe.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.Icon
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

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
 * goes. The glyph is auto-mirrored, so it already points right in Arabic and left in English; half
 * a turn makes it point forward in both.
 */
@Composable
fun Modifier.forwardChevron(): Modifier = this.rotate(180f)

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

/**
 * One surface for every card in the app: rounded, with the shadow the light theme needs to lift a
 * white card off a near-white background, and the hairline the dark theme needs to separate a
 * #161618 card from a #000000 screen. One rule, so no card drifts from the others.
 */
@Composable
fun Modifier.surfaceCard(shape: Shape = RoundedCornerShape(24.dp)): Modifier {
    val c = appColors()
    return if (LocalDarkTheme.current) {
        this.background(c.card, shape).border(0.8.dp, c.fieldBorder.copy(alpha = 0.65f), shape)
    } else {
        this.shadow(
            elevation = 8.dp,
            shape = shape,
            clip = false,
            ambientColor = Color(0x181B1028),
            spotColor = Color(0x181B1028),
        ).background(c.card, shape)
    }
}

/** One row of a [OneUiPopupMenu]: a glyph, a label, and what pressing it does. */
data class PopupMenuItem(
    val label: String,
    @DrawableRes val glyph: Int,
    val danger: Boolean = false,
    /** A hairline above this row, for the actions that are not like the ones before them. */
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * The app's own overflow menu: a floating rounded panel in the One UI shape, not Material's stock
 * dropdown. Home and the sign-in screen both use this one, so the two menus are the same object.
 *
 * It is placed by the layout it is declared in: put it inside the same box as the button that opens
 * it and it hangs off that button's corner, growing from that corner as it appears.
 */
@Composable
fun OneUiPopupMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<PopupMenuItem>,
    modifier: Modifier = Modifier,
    /** How far below the anchor's top edge the panel starts: the anchor's own height, usually. */
    offsetY: androidx.compose.ui.unit.Dp = 0.dp,
) {
    if (!expanded) return
    val c = appColors()
    val dark = LocalDarkTheme.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val origin = TransformOrigin(if (rtl) 0f else 1f, 0f)
    val shape = RoundedCornerShape(22.dp)
    val drop = with(androidx.compose.ui.platform.LocalDensity.current) { offsetY.roundToPx() }
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, drop),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.92f, transformOrigin = origin),
            exit = fadeOut(tween(80)) + scaleOut(targetScale = 0.96f, transformOrigin = origin),
        ) {
            Column(
                modifier
                    .width(228.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color(0x33000000),
                        spotColor = Color(0x33000000),
                    )
                    .clip(shape)
                    .background(c.surfaceElevated, shape)
                    .border(1.dp, if (dark) c.fieldBorder else c.divider, shape)
                    .padding(vertical = 8.dp),
            ) {
                items.forEach { item ->
                    if (item.dividerBefore) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.divider))
                    }
                    Clickable(
                        onClick = { onDismiss(); item.onClick() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painterResource(item.glyph),
                                contentDescription = null,
                                tint = if (item.danger) c.red else c.sec,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Body(item.label, 14.5f, if (item.danger) c.red else c.ink, FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}
