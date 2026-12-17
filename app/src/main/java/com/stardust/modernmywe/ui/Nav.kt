package com.stardust.modernmywe.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R

/**
 * The floating pill bar. Four equal slots share the width, so it fits a small phone, a foldable and
 * a landscape screen alike, and it mirrors by itself in a right-to-left language.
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
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(58.dp)
            .cardShadow(shape)
            .background(c.card, shape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0..3) {
            val active = i == selected
            val slot by animateColorAsState(
                targetValue = if (active) c.blueSoft else Color.Transparent,
                label = "navSlot",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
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
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        NavGlyph(i, if (active) c.blue else c.navIcon)
                    }
                }
            }
        }
    }
}
