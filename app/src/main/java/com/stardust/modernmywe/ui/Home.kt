package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.data.AddOn
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.UnitTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun fmtNum(v: Double): String =
    if (v == Math.floor(v) && Math.abs(v) < 1e12) String.format(Locale.US, "%,d", v.toLong()) else String.format(Locale.US, "%,.1f", v)

fun fmtMoney(v: Double): String = String.format(Locale.US, "%,.2f", v)
fun fmtDay(ms: Long): String = SimpleDateFormat("d MMM", Locale.ENGLISH).format(Date(ms))
fun fmtDayYear(ms: Long): String = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(ms))

@Composable
fun Clickable(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Box(modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)) { content() }
}

val Int.sp3 get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
fun HomeScreen(d: LineData, refreshing: Boolean, onRefresh: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(230.px)) {
            Txt("My We", 27f, C.Ink, capTop = 114, weight = FontWeight.Bold, left = 5)
            Clickable(onRefresh, Modifier.align(Alignment.TopEnd).offset(y = 100.px).height(80.px).width(200.px)) {
                Txt(if (refreshing) "Refreshing\u2026" else "Refresh", 13f, C.Blue, capTop = 28, weight = FontWeight.Medium, right = 0)
            }
        }
        LineCard(d)
        for (tab in d.units) {
            Spacer(Modifier.height(CardGap))
            UnitsCard(tab)
        }
        Spacer(Modifier.height(CardGap))
        BalanceCard(d)
        if (d.addOns.isNotEmpty()) {
            Spacer(Modifier.height(CardGap))
            AddOnsCard(d.addOns)
        }
        Spacer(Modifier.height(330.px))
    }
}
