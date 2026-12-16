package com.stardust.modernmywe.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Floating pill bar: 696 x 166 px, four 174 px slots, active capsule 139 x 121 px. */
@Composable
fun BottomPill(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    val slot = 174
    val activeX by animateDpAsState((15 + selected * slot).px, spring(stiffness = 600f), label = "navX")
    Box(modifier.width(696.px).height(166.px).cardShadow(shape).background(C.White, shape)) {
        Box(Modifier.offset(x = activeX, y = 23.px).width(139.px).height(121.px).background(C.BlueSoft, RoundedCornerShape(50)))
        Canvas(Modifier.fillMaxSize()) {
            val cy = 83f
            val colors = List(4) { if (it == selected) C.Blue else C.NavIcon }
            iconHome(87f, cy, colors[0])
            iconChart(87f + slot, cy, colors[1])
            iconDoc(87f + 2 * slot, cy, colors[2])
            iconPerson(87f + 3 * slot, cy, colors[3])
        }
        for (i in 0..3) {
            Clickable({ onSelect(i) }, Modifier.offset(x = (i * slot).px).width(slot.px).fillMaxSize()) {}
        }
    }
}
