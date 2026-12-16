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
        Box(Modifier.fillMaxWidth().height(228.px)) {
            Clickable(onBack, Modifier.offset(x = (-24).dp, y = 100.px).height(110.px).width(160.px)) {
                Canvas(Modifier.fillMaxSize()) { iconBack(97f, 156f - 100f, C.Ink) }
            }
            Txt("Usage details", 22f, C.Ink, capTop = 126, weight = FontWeight.Bold, left = 160 - 72)
        }
        RenewalCard(d)
        for (tab in d.units) {
            Spacer(Modifier.height(30.px))
            UnitDetailCard(tab)
        }
        if (d.recharges.isNotEmpty()) {
            Spacer(Modifier.height(30.px))
            RechargeCard(d)
        }
        Spacer(Modifier.height(330.px))
    }
}

@Composable
private fun UnitDetailCard(tab: UnitTab) {
    val shape = RoundedCornerShape(24.dp)
    val t = 450
    Box(Modifier.fillMaxWidth().height(430.px).cardShadow(shape).background(C.White, shape)) {
        Txt(tab.name, 18f, C.Ink, capTop = 509 - t, weight = FontWeight.Bold, left = 63)
        Canvas(Modifier.fillMaxSize()) { ring(262f - 72f, 714f - t, 253f, 38f, tab.fractionUsed, C.Blue, C.Track) }
        val pct = (tab.fractionUsed * 100).toInt()
        Txt("$pct%", 18f, C.Ink, capTop = 682 - t, weight = FontWeight.Bold, centerX = 258 - 72)
        Txt("used", 10f, C.Ter, capTop = 741 - t, centerX = 258 - 72)
        Txt("${fmtNum(tab.used)} used", 24f, C.Ink, capTop = 656 - t, weight = FontWeight.Bold, left = 446 - 72)
        Txt("${fmtNum(tab.remain)} left of ${fmtNum(tab.total)}", 13f, C.Sec, capTop = 745 - t, left = 447 - 72)
        tab.expireMillis?.let { Txt("Expires ${fmtDayYear(it)}", 12f, C.Ter, capTop = 798 - t, left = 445 - 72) }
        tab.offeringName?.let { Txt(it, 10.5f, C.Ter, capTop = 872 - t, left = 63) }
    }
}

@Composable
private fun RechargeCard(d: LineData) {
    val shape = RoundedCornerShape(24.dp)
    val rows = d.recharges.take(10)
    val h = 150 + rows.size * 120
    Box(Modifier.fillMaxWidth().height(h.px).cardShadow(shape).background(C.White, shape)) {
        Txt("Recharge history", 18f, C.Ink, capTop = 53, weight = FontWeight.Bold, left = 62)
        rows.forEachIndexed { i, r ->
            val y = 150 + i * 120
            Txt(fmtDayYear(r.atMillis), 14f, C.Ink, capTop = y, weight = FontWeight.SemiBold, left = 63)
            r.balanceAfterEgp?.let { Txt("Balance after EGP ${fmtMoney(it)}", 11f, C.Ter, capTop = y + 48, left = 63) }
            Txt("+ EGP ${fmtMoney(r.amountEgp)}", 14f, C.Green, capTop = y + 4, weight = FontWeight.SemiBold, right = 63)
        }
    }
}
