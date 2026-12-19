package com.stardust.modernmywe.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R

/**
 * The floating pill bar: four equal tabs, a glyph and its name, and an inner pill on the active one.
 * It mirrors by itself in a right-to-left language.
 */
@Composable
fun BottomPill(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = appColors()
    val shape = RoundedCornerShape(50)
    val labels = listOf(
        stringResource(R.string.tab_home),
        stringResource(R.string.tab_usage),
        stringResource(R.string.tab_recharges),
        stringResource(R.string.tab_account),
    )
    val glyphs = listOf(Oui.home, Oui.speed, Oui.document, Oui.more)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(68.dp)
            .cardShadow(shape)
            .background(c.navBg, shape)
            .border(1.dp, if (c.navBorder == Color.Transparent) Color.Transparent else c.navBorder, shape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0..3) {
            val active = i == selected
            val slot by animateColorAsState(
                targetValue = if (active) c.primarySoft else Color.Transparent,
                label = "navSlot",
            )
            val ink by animateColorAsState(
                targetValue = if (active) c.primarySoftInk else c.sec,
                label = "navInk",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(slot),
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
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        Icon(
                            painterResource(glyphs[i]),
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Body(labels[i], 11f, ink, FontWeight.Medium)
                    }
                }
            }
        }
    }
}
