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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.data.Allowance
import com.stardust.modernmywe.data.LineData
import java.util.Locale

private fun f1(v: Double) = String.format(Locale.US, "%.1f", v)
private fun fi(v: Double) = String.format(Locale.US, "%,d", v.toLong())

@Composable
fun UsageScreen(d: LineData, onBack: () -> Unit) {
    val soon = comingSoon()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(228.px)) {
            Clickable(onBack, Modifier.offset(x = (-24).dp, y = 100.px).height(110.px).width(160.px)) {
                Canvas(Modifier.fillMaxSize()) { iconBack(97f, 156f - 100f, C.Ink) }
            }
            Txt("Usage details", 22f, C.Ink, capTop = 126, weight = FontWeight.Bold, left = 160 - 72)
        }
        CycleCard(d, top = 228, textTop = 271, stripY = 336, dateTop = 376)
        Spacer(Modifier.height(30.px))
        MobileDataCard(d)
        Spacer(Modifier.height(30.px))
        CallsCard(d)
        Spacer(Modifier.height(30.px))
        WhereCard(d) { soon("The full app list") }
        Spacer(Modifier.height(330.px))
    }
}

private fun Modifier.width(w: androidx.compose.ui.unit.Dp) = this.then(Modifier.androidx_widthImpl(w))
@Composable
private fun MobileDataCard(d: LineData) {
    val shape = RoundedCornerShape(24.dp)
    val t = 450
    Box(Modifier.fillMaxWidth().height(738.px).cardShadow(shape).background(C.White, shape)) {
        Txt("Mobile data", 19f, C.Ink, capTop = 509 - t, weight = FontWeight.Bold, left = 63)
        Canvas(Modifier.fillMaxSize()) {
            ring(262f - 72f, 714f - t, 253f, 38f, d.data.fractionUsed, C.Blue, C.Track)
            drawRect(C.Divider, Offset(u(60f), u(900f - t)), Size(u(816f), u(2f)))
            val tops = d.last15Days
            for (i in tops.indices) {
                val x = 133f - 72f + i * 55f
                drawRoundRect(C.BarTrack, Offset(u(x), u(978f - t)), Size(u(44f), u(150f)), CornerRadius(u(12f)))
                val h = tops[i].toFloat()
                val col = if (i == tops.lastIndex) C.Ink else C.Blue
                drawRoundRect(col, Offset(u(x), u(1128f - t - h)), Size(u(44f), u(h)), CornerRadius(u(12f)))
            }
        }
        val pct = (d.data.fractionUsed * 100).toInt()
        Txt("$pct%", 18f, C.Ink, capTop = 682 - t, weight = FontWeight.Bold, centerX = 258 - 72 + 0)
        Txt("used", 10f, C.Ter, capTop = 741 - t, centerX = 258 - 72)
        Txt("${f1(d.data.used)} GB used", 25f, C.Ink, capTop = 656 - t, weight = FontWeight.Bold, left = 446 - 72)
        Txt("${f1(d.data.left)} GB left of ${d.data.total.toInt()} GB", 14f, C.Sec, capTop = 745 - t, left = 447 - 72)
        Txt("Average ${f1(d.avgGbPerDay)} GB a day", 13f, C.Ter, capTop = 798 - t, left = 445 - 72)
        Txt("LAST 15 DAYS", 10f, C.Ter, capTop = 932 - t, weight = FontWeight.Medium, left = 134 - 72, letterSpacing = 0.8f)
        Txt("2 Dec", 10f, C.Ter, capTop = 1159 - t, left = 133 - 72)
        Txt("9 Dec", 10f, C.Ter, capTop = 1159 - t, centerX = 540 - 72)
        Txt("Today", 10f, C.Sec, capTop = 1158 - t, weight = FontWeight.Bold, right = 1008 - 946)
    }
}

@Composable
private fun CallsCard(d: LineData) {
    val shape = RoundedCornerShape(24.dp)
    val t = 1218
    Box(Modifier.fillMaxWidth().height(570.px).cardShadow(shape).background(C.White, shape)) {
        Txt("Calls and messages", 19f, C.Ink, capTop = 1271 - t, weight = FontWeight.Bold, left = 62)
        row(d.minutes, "Minutes", "min", C.Green, labelTop = 1371 - t, barY = 1422 - t, subTop = 1446 - t)
        row(d.messages, "Messages", "SMS", C.Purple, labelTop = 1515 - t, barY = 1566 - t, subTop = 1590 - t)
        row(d.intlMinutes, "International minutes", "min", C.Orange, labelTop = 1657 - t, barY = 1710 - t, subTop = 1734 - t)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.row(a: Allowance, name: String, unit: String, color: Color, labelTop: Int, barY: Int, subTop: Int) {
    Txt(name, 14f, C.Ink, capTop = labelTop, weight = FontWeight.SemiBold, left = 63)
    Txt("${fi(a.used)} of ${fi(a.total)} $unit", 13f, C.Sec, capTop = labelTop - 2, right = 1008 - 945)
    Canvas(Modifier.fillMaxSize()) { progressBar(60f, barY.toFloat(), 816f, 13f, a.fractionUsed, color, C.BarTrackStrong) }
    Txt("${fi(a.left)} left", 13f, C.Ter, capTop = subTop, left = 63)
}

@Composable
private fun WhereCard(d: LineData, onSeeAll: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val t = 1818
    Box(Modifier.fillMaxWidth().height(282.px).cardShadow(shape).background(C.White, shape)) {
        Txt("Where it went", 17.5f, C.Ink, capTop = 1863 - t, weight = FontWeight.Bold, left = 61)
        Clickable(onSeeAll, Modifier.align(Alignment.TopEnd).offset(x = -(55).px, y = (1857 - t).px).height(60.px).width(140.px)) {}
        Txt("See all", 13f, C.Blue, capTop = 1867 - t, weight = FontWeight.Medium, right = 1008 - 944)
        val tops = listOf(1933, 1998, 2059)
        d.topApps.take(3).forEachIndexed { i, app ->
            Txt(app.name, 14.5f, C.Ink, capTop = tops[i] - t, left = 62)
            Txt("${f1(app.gb)} GB", 13f, C.Sec, capTop = tops[i] + 1 - t, right = 1008 - 945)
        }
    }
}

