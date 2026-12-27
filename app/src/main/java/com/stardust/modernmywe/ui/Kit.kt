package com.stardust.modernmywe.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.Icon
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

/** Material 3 shape scale shared across the app. */
val CardShape = RoundedCornerShape(20.dp)
val TileShape = RoundedCornerShape(16.dp)
val FieldShape = RoundedCornerShape(14.dp)
val PillShape = RoundedCornerShape(50)
val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

fun DrawScope.u(v: Float): Float = v * density / 3f
fun DrawScope.u(v: Int): Float = u(v.toFloat())

/** Restrained elevation shadow used only for floating chrome in light theme. */
fun Modifier.floatingShadow(shape: Shape, dark: Boolean): Modifier =
    if (dark) this else this.shadow(
        elevation = 10.dp,
        shape = shape,
        clip = false,
        ambientColor = Color(0x16000000),
        spotColor = Color(0x16000000),
    )

/**
 * Clean tonal card surface: pure white with a 1 dp neutral hairline in light mode, tonal
 * surfaceContainer with a subtle hairline in dark mode. Zero shadows on flat cards.
 */
@Composable
fun Modifier.surfaceCard(shape: Shape = CardShape): Modifier {
    val c = appColors()
    return this
        .background(c.card, shape)
        .border(1.dp, c.divider, shape)
}

/** Clean circular surface for header icon actions. */
@Composable
fun Modifier.headerIconSurface(shape: Shape = CircleShape): Modifier {
    val c = appColors()
    return this
        .clip(shape)
        .background(c.card, shape)
        .border(1.dp, c.divider, shape)
}

/** Standard interactive target: Material ripple, semantic role, and 48 dp minimum touch area. */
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

val Int.sp3 get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

/** Typography primitive with tabular numerals (`tnum`) so live counters and balances stay aligned. */
@Composable
fun Body(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign = TextAlign.Start,
    tabular: Boolean = false,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            fontSize = size.sp,
            color = color,
            fontWeight = weight,
            textAlign = align,
            fontFeatureSettings = if (tabular) "tnum" else null,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Direction-aware glyphs flip with the layout direction. */
@Composable
fun Modifier.mirrorInRtl(): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return if (rtl) this.scale(scaleX = -1f, scaleY = 1f) else this
}

/** Forward chevron turned 180 deg from the auto-mirrored One UI back glyph. */
@Composable
fun Modifier.forwardChevron(): Modifier = this.rotate(180f)

/** Quiet shimmer placeholder while data is loading. */
@Composable
fun Modifier.shimmer(shape: Shape = RoundedCornerShape(10.dp)): Modifier {
    val c = LocalColors.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    return this.background(c.fieldBg.copy(alpha = alpha), shape)
}

@Immutable
data class PopupMenuItem(
    val label: String,
    @DrawableRes val glyph: Int,
    val danger: Boolean = false,
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit,
)

/** Clean anchored overflow menu with crisp entrance animation. */
@Composable
fun OneUiPopupMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<PopupMenuItem>,
    modifier: Modifier = Modifier,
    offsetY: Dp = 0.dp,
) {
    if (!expanded) return
    val c = appColors()
    val dark = LocalDarkTheme.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val origin = TransformOrigin(if (rtl) 0f else 1f, 0f)
    val shape = RoundedCornerShape(18.dp)
    val drop = with(LocalDensity.current) { offsetY.roundToPx() }
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, drop),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(140)) + scaleIn(
                initialScale = 0.92f,
                transformOrigin = origin,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
            ),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.96f, transformOrigin = origin),
        ) {
            Column(
                modifier
                    .width(224.dp)
                    .floatingShadow(shape, dark)
                    .clip(shape)
                    .background(c.surfaceElevated, shape)
                    .border(1.dp, c.divider, shape)
                    .padding(vertical = 6.dp),
            ) {
                items.forEach { item ->
                    if (item.dividerBefore) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .height(1.dp)
                                .background(c.divider),
                        )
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

/** Standard Material 3 modal bottom sheet: 28 dp top corners, 32x4 drag handle, smooth slide-up. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppBottomSheet(
    title: String? = null,
    onDismiss: () -> Unit,
    horizontalPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = appColors()
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(110)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)))
                }
            }
            AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow),
                ) + fadeIn(tween(140)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(100)),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(SheetShape)
                        .background(c.surfaceElevated, SheetShape)
                        .border(1.dp, c.divider, SheetShape)
                        .navigationBarsPadding()
                        .padding(top = 12.dp, bottom = 18.dp, start = horizontalPadding, end = horizontalPadding),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 4.dp)
                            .background(c.ter.copy(alpha = 0.4f), PillShape),
                    )
                    if (title != null) {
                        Spacer(Modifier.height(16.dp))
                        Body(
                            title,
                            18f,
                            c.ink,
                            FontWeight.Bold,
                            modifier = if (horizontalPadding == 0.dp) Modifier.padding(horizontal = 20.dp) else Modifier,
                        )
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Spacer(Modifier.height(14.dp))
                    }
                    content()
                }
            }
        }
    }
}

/** Standard Material 3 modal dialog: 28 dp corners, 24 dp padding, full-screen scrim. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = appColors()
    val dark = LocalDarkTheme.current
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val shape = RoundedCornerShape(28.dp)

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(100)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.50f)))
                }
            }
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(140)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
                ),
                exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.96f),
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .floatingShadow(shape, dark)
                        .clip(shape)
                        .background(c.surfaceElevated, shape)
                        .border(1.dp, c.divider, shape)
                        .padding(24.dp),
                    content = content,
                )
            }
        }
    }
}
