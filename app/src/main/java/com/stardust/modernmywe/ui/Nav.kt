package com.stardust.modernmywe.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R

/**
 * Clean floating Android navigation pill: translucent neutral surface, 1 dp hairline border,
 * and a spring-sliding soft WE purple active capsule. Mirrors automatically in Arabic RTL.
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

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(64.dp)
            .floatingShadow(shape, dark)
            .clip(shape)
            .background(c.navBg, shape)
            .border(1.dp, c.navBorder, shape)
            .padding(horizontal = 5.dp, vertical = 5.dp),
    ) {
        val safeSelected = selected.coerceIn(0, 3)
        val slotWidth = maxWidth / 4f
        val indicatorOffset by animateDpAsState(
            targetValue = slotWidth * safeSelected,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
            label = "navPillSlide",
        )

        Box(
            Modifier
                .offset(x = indicatorOffset)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(PillShape)
                .background(c.primarySoft),
        )

        Row(
            Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in 0..3) {
                val active = i == safeSelected
                val ink by animateColorAsState(
                    targetValue = if (active) c.primarySoftInk else c.sec,
                    animationSpec = tween(180),
                    label = "navInk",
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
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Body(
                                labels[i],
                                11f,
                                ink,
                                if (active) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
