package com.stardust.modernmywe.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R

/**
 * Floating frosted-glass pill navigation dock with a spring-animated sliding liquid-glass capsule
 * behind the active destination. Mirrors automatically in Arabic right-to-left layout.
 */
@Composable
fun BottomPill(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = appColors()
    val dark = LocalDarkTheme.current
    val shape = PillShape
    val labels = listOf(
        stringResource(R.string.tab_home),
        stringResource(R.string.tab_usage),
        stringResource(R.string.tab_recharges),
        stringResource(R.string.tab_account),
    )
    val glyphs = listOf(Oui.home, Oui.speed, Oui.document, Oui.more)
    val dockFill = Brush.verticalGradient(
        listOf(
            c.navBg,
            c.navBg.copy(alpha = if (dark) 0.94f else 0.96f),
        ),
    )
    val dockRim = Brush.linearGradient(
        listOf(
            c.navBorder,
            c.glassBorderBottom,
        ),
    )
    val indicatorFill = Brush.linearGradient(
        listOf(
            c.primarySoft,
            c.primary.copy(alpha = if (dark) 0.30f else 0.14f),
        ),
    )
    val indicatorRim = Brush.linearGradient(
        listOf(
            c.glassBorderTop.copy(alpha = if (dark) 0.35f else 0.85f),
            c.primaryGlow.copy(alpha = if (dark) 0.25f else 0.18f),
        ),
    )

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(68.dp)
            .cardShadow(shape)
            .clip(shape)
            .background(dockFill, shape)
            .border(1.dp, dockRim, shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        val safeSelected = selected.coerceIn(0, 3)
        val slotWidth = maxWidth / 4f
        val indicatorOffset by animateDpAsState(
            targetValue = slotWidth * safeSelected,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
            label = "navPillSlide",
        )

        // Sliding liquid-glass indicator capsule
        Box(
            Modifier
                .offset(x = indicatorOffset)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(PillShape)
                .background(indicatorFill, PillShape)
                .border(0.9.dp, indicatorRim, PillShape),
        )

        Row(
            Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in 0..3) {
                val active = i == safeSelected
                val ink by animateColorAsState(
                    targetValue = if (active) c.primarySoftInk else c.sec,
                    animationSpec = tween(200),
                    label = "navInk",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (active) 1.08f else 0.96f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 480f),
                    label = "navIconScale",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(PillShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Clickable(
                        onClick = { onSelect(i) },
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics {
                                contentDescription = labels[i]
                                this.selected = active
                            },
                    ) {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                painterResource(glyphs[i]),
                                contentDescription = null,
                                tint = ink,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                            )
                            Spacer(Modifier.height(2.dp))
                            Body(
                                labels[i],
                                11f,
                                ink,
                                if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
