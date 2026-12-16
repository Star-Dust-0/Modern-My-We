package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.UnitTab

@Composable
fun UsageScreen(d: LineData, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(200.px)) {
            Clickable(onBack, Modifier.offset(x = (-24).dp, y = 100.px).height(110.px).width(160.px)) {
                Canvas(Modifier.fillMaxSize()) { iconBack(97f, 156f - 100f, C.Ink) }
            }
            Txt("Usage details", 22f, C.Ink, capTop = 126, weight = FontWeight.Bold, left = 160 - 72)
        }
        d.units.forEachIndexed { i, tab ->
            if (i > 0) Spacer(Modifier.height(CardGap))
            UnitsCard(tab, detailed = true)
        }
        if (d.units.isEmpty()) InfoCard("Usage") { Body("The portal returned no usage for this line.", 13f, C.Sec) }
        if (d.recharges.isNotEmpty()) {
            Spacer(Modifier.height(CardGap))
            RechargesCard(d)
        }
        Spacer(Modifier.height(330.px))
    }
}
