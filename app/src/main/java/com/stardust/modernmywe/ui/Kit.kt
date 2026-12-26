package com.stardust.modernmywe.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay

/** Shared corner shapes reused across screens to avoid repeated allocations during recomposition. */
val CardShape = RoundedCornerShape(26.dp)
val TileShape = RoundedCornerShape(22.dp)
val FieldShape = RoundedCornerShape(18.dp)
val PillShape = RoundedCornerShape(50)
val SheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

/**
 * Design-pixel helper kept for any custom canvas drawing. Layout uses dp and sp so it adapts to
 * screen size and font scale.
 */
fun DrawScope.u(v: Float): Float = v * density / 3f
fun DrawScope.u(v: Int): Float = u(v.toFloat())

/** Soft ambient elevation shadow tuned for floating glass panels and pill bars. */
fun Modifier.cardShadow(shape: Shape): Modifier = this.shadow(
    elevation = 16.dp,
    shape = shape,
    clip = false,
    ambientColor = Color(0x28361050),
    spotColor = Color(0x28361050),
)

/**
 * Ambient living gradient canvas behind every screen so translucent glass cards refract soft WE
 * violet, indigo, and orchid depth instead of sitting on a flat solid backdrop.
 */
@Composable
fun AmbientBackdrop(modifier: Modifier = Modifier) {
    val c = appColors()
    Canvas(modifier.fillMaxSize()) {
        drawRect(color = c.bg)
        val w = size.width
        val h = size.height
        // Top-end luminous WE violet orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.auraPrimary, Color.Transparent),
                center = Offset(w * 0.88f, h * 0.08f),
                radius = w * 0.88f,
            ),
            radius = w * 0.88f,
            center = Offset(w * 0.88f, h * 0.08f),
        )
        // Upper-start cool indigo refraction orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.auraSecondary, Color.Transparent),
                center = Offset(w * 0.10f, h * 0.28f),
                radius = w * 0.72f,
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.10f, h * 0.28f),
        )
        // Lower-end subtle magenta warmth behind the floating glass dock
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.auraAccent, Color.Transparent),
                center = Offset(w * 0.75f, h * 0.86f),
                radius = w * 0.75f,
            ),
            radius = w * 0.75f,
            center = Offset(w * 0.75f, h * 0.86f),
        )
    }
}

/**
 * Frosted glass card surface: layered translucent vertical fill + crisp 1 dp specular rim border
 * (light catching the top-start edge) + subtle violet-tinted ambient lift in light mode.
 */
@Composable
fun Modifier.surfaceCard(shape: Shape = CardShape): Modifier {
    val c = appColors()
    val dark = LocalDarkTheme.current
    val fill = Brush.verticalGradient(listOf(c.card, c.cardBottom))
    val rim = Brush.linearGradient(listOf(c.glassBorderTop, c.glassBorderBottom))
    return if (dark) {
        this
            .background(fill, shape)
            .border(1.dp, rim, shape)
    } else {
        this
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x1C3B145C),
                spotColor = Color(0x1C3B145C),
            )
            .background(fill, shape)
            .border(1.dp, rim, shape)
    }
}

/**
 * Signature hero glass surface: adds a gentle diagonal WE violet prism wash over the frosted glass
 * so the main plan or analytics summary card stands out with modern Android depth.
 */
@Composable
fun Modifier.glassHeroCard(shape: Shape = CardShape): Modifier {
    val c = appColors()
    val dark = LocalDarkTheme.current
    val baseFill = Brush.verticalGradient(listOf(c.card, c.cardBottom))
    val prismWash = Brush.linearGradient(listOf(c.heroTintStart, Color.Transparent, c.heroTintEnd))
    val rim = Brush.linearGradient(
        listOf(
            c.glassBorderTop,
            c.primaryGlow.copy(alpha = if (dark) 0.35f else 0.24f),
            c.glassBorderBottom,
        ),
    )
    return if (dark) {
        this
            .background(baseFill, shape)
            .background(prismWash, shape)
            .border(1.1.dp, rim, shape)
    } else {
        this
            .shadow(
                elevation = 14.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x24551A7A),
                spotColor = Color(0x24551A7A),
            )
            .background(baseFill, shape)
            .background(prismWash, shape)
            .border(1.1.dp, rim, shape)
    }
}

/** Circular or pill frosted glass surface for top-bar icon buttons. */
@Composable
fun Modifier.glassIconSurface(shape: Shape = CircleShape): Modifier {
    val c = appColors()
    val rim = Brush.linearGradient(listOf(c.glassBorderTop, c.glassBorderBottom))
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.card, c.cardBottom)), shape)
        .border(1.dp, rim, shape)
}

/** A whole row or card that can be pressed: standard ripple, button role, 48 dp touch target, and optional spring micro-scale. */
@Composable
fun Clickable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.Button,
    scaleOnPress: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (scaleOnPress && pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    Box(
        modifier
            .then(if (scaleOnPress) Modifier.graphicsLayer { scaleX = scale; scaleY = scale } else Modifier)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                role = role,
                indication = rememberRipple(),
                interactionSource = interactionSource,
                onClick = onClick,
            ),
    ) { content() }
}

/**
 * Fluid staggered spring entrance for dashboard cards. Keeps motion crisp and immediately settles
 * when system animator scale is 0.
 */
@Composable
fun StaggeredEnter(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay((index.coerceAtMost(6) * 32).toLong())
        shown = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "staggerAlpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (shown) 0f else 18f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "staggerOffset",
    )
    Box(
        modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY * density
        },
    ) {
        content()
    }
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
 * A smooth luminous shimmer placeholder while a screen waits for fresh data.
 */
@Composable
fun Modifier.shimmer(shape: Shape = RoundedCornerShape(12.dp)): Modifier {
    val c = LocalColors.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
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

/** One row of a [OneUiPopupMenu]: a glyph, a label, and what pressing it does. */
@Immutable
data class PopupMenuItem(
    val label: String,
    @DrawableRes val glyph: Int,
    val danger: Boolean = false,
    /** A hairline above this row, for the actions that are not like the ones before them. */
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Frosted glass floating overflow menu with smooth spring scale-and-fade entrance anchored to its
 * trigger button corner (mirroring automatically in Arabic RTL).
 */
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
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val origin = TransformOrigin(if (rtl) 0f else 1f, 0f)
    val shape = RoundedCornerShape(24.dp)
    val drop = with(LocalDensity.current) { offsetY.roundToPx() }
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val rim = Brush.linearGradient(listOf(c.glassBorderTop, c.glassBorderBottom))

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, drop),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.88f,
                transformOrigin = origin,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
            ),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.94f, transformOrigin = origin),
        ) {
            Column(
                modifier
                    .width(236.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color(0x38200836),
                        spotColor = Color(0x38200836),
                    )
                    .clip(shape)
                    .background(c.surfaceElevated, shape)
                    .border(1.dp, rim, shape)
                    .padding(vertical = 8.dp),
            ) {
                items.forEach { item ->
                    if (item.dividerBefore) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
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
                                tint = if (item.danger) c.red else c.primarySoftInk,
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

/**
 * Unified frosted glass bottom sheet with animated scrim fade and spring slide-up entrance.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GlassBottomSheet(
    title: String? = null,
    onDismiss: () -> Unit,
    horizontalPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = appColors()
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val rim = Brush.linearGradient(listOf(c.glassBorderTop, Color.Transparent))

    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)))
                }
            }
            AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                ) + fadeIn(tween(160)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(120)),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(SheetShape)
                        .background(c.surfaceElevated, SheetShape)
                        .border(1.dp, rim, SheetShape)
                        .navigationBarsPadding()
                        .padding(top = 12.dp, bottom = 18.dp, start = horizontalPadding, end = horizontalPadding),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.5.dp)
                            .background(c.ter.copy(alpha = 0.42f), PillShape),
                    )
                    if (title != null) {
                        Spacer(Modifier.height(16.dp))
                        Body(
                            title,
                            19f,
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

/**
 * Unified frosted glass modal dialog with full-screen scrim and spring scale-in animation.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GlassDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = appColors()
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val shape = CardShape
    val rim = Brush.linearGradient(listOf(c.glassBorderTop, c.glassBorderBottom))

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(100)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)))
                }
            }
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(150)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                ),
                exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.95f),
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 26.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .shadow(20.dp, shape, clip = false, ambientColor = Color(0x40160626), spotColor = Color(0x40160626))
                        .clip(shape)
                        .background(c.surfaceElevated, shape)
                        .border(1.dp, rim, shape)
                        .padding(22.dp),
                    content = content,
                )
            }
        }
    }
}
