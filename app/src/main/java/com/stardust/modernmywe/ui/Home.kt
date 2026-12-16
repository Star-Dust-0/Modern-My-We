package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.data.LineData
import java.util.Locale

private fun fmt1(v: Double) = String.format(Locale.US, "%.1f", v)
private fun fmtInt(v: Double) = String.format(Locale.US, "%,d", v.toLong())

@Composable
fun Clickable(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)) { content() }
}

@Composable
fun HomeScreen(d: LineData) {
    val soon = comingSoon()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        // Header, measured from the screen top (content is edge to edge).
        Box(Modifier.fillMaxWidth().height(252.px)) {
            Txt("My line", 27f, C.Ink, capTop = 114, weight = FontWeight.Bold, left = 5)
            Txt("${d.number}  \u200A\u00B7\u200A  ${d.operator}  \u200A\u00B7\u200A  ${d.plan}", 13f, C.Sec, capTop = 207, left = 2)
            LinesChip(d.lineCount, Modifier.align(Alignment.TopEnd).offset(y = 114.px)) { soon("Switching lines") }
        }
        // Billing cycle
        CycleCard(d, top = 252, textTop = 295, stripY = 360, dateTop = 406)
        Spacer(Modifier.height(36.px))
        // Hero
        HeroCard(d)
        Spacer(Modifier.height(36.px))
        Row(Modifier.fillMaxWidth().height(264.px)) {
            SmallStat("Minutes", d.minutes.left, d.minutes.fractionUsed, C.Green, "${fmtInt(d.minutes.used)} of ${fmtInt(d.minutes.total)} used", Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            SmallStat("Messages", d.messages.left, d.messages.fractionUsed, C.Purple, "${fmtInt(d.messages.used)} of ${fmtInt(d.messages.total)} used", Modifier.weight(1f))
        }
        Spacer(Modifier.height(36.px))
        BillCard(d) { soon("Paying bills") }
        Spacer(Modifier.height(36.px))
        d.addOn?.let { AddOnCard(it.name, it.leftGb, it.expires) { soon("Add-ons") } }
        Spacer(Modifier.height(330.px))
    }
}

@Composable
private fun LinesChip(count: Int, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Clickable(onClick, modifier.cardShadow(shape).background(C.White, shape)) {
        Row(Modifier.height(67.px).padding(start = 7.px, end = 4.px), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.px).clip(CircleShape).background(C.BlueSoft), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.text.BasicText("M", style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp3, color = C.Blue, fontWeight = FontWeight.Medium))
            }
            Spacer(Modifier.width(10.px))
            androidx.compose.foundation.text.BasicText("$count lines", style = androidx.compose.ui.text.TextStyle(fontSize = 11.5f.sp, color = C.Ink, fontWeight = FontWeight.Medium))
        }
    }
}

val Int.sp3 get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
fun CycleCard(d: LineData, top: Int, textTop: Int, stripY: Int, dateTop: Int) {
    val shape = RoundedCornerShape(96.px)
    Box(Modifier.fillMaxWidth().height(192.px).cardShadow(shape).background(C.White, shape)) {
        Txt("Day ${d.cycle.day} of ${d.cycle.length}", 14f, C.Ink, capTop = textTop - top, weight = FontWeight.SemiBold, left = 51)
        Txt("${d.cycle.daysLeft} days left", 13f, C.Blue, capTop = textTop + 3 - top, weight = FontWeight.Medium, right = 49)
        Canvas(Modifier.fillMaxSize()) { dayStrip(112f - 72f, (stripY - top).toFloat(), d.cycle.day, d.cycle.length, C.Blue, C.Dot) }
        Txt(d.cycle.startLabel, 10f, C.Ter, capTop = dateTop - top, left = 49)
        Txt(d.cycle.endLabel, 10f, C.Ter, capTop = dateTop - top, right = 50)
    }
}

@Composable
private fun HeroCard(d: LineData) {
    val shape = RoundedCornerShape(24.dp)
    val soon = comingSoon()
    Box(Modifier.fillMaxWidth().height(816.px).cardShadow(shape).background(C.White, shape)) {
        val t = 480
        Txt("Mobile data", 16f, C.Sec, capTop = 543 - t, weight = FontWeight.Medium, left = 63)
        Box(
            Modifier.align(Alignment.TopEnd).offset(x = -(62).px, y = (519 - t).px).height(78.px).width(288.px)
                .clip(RoundedCornerShape(50)).background(C.BlueSoft),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.text.BasicText(d.plan, style = androidx.compose.ui.text.TextStyle(fontSize = 12.sp3, color = C.Blue, fontWeight = FontWeight.Medium))
        }
        Canvas(Modifier.fillMaxSize()) { ring(468f, 930f - t, 493f, 58f, d.data.fractionUsed, C.Blue, C.Track) }
        Txt(fmt1(d.data.left), 46f, C.Ink, capTop = 830 - t, weight = FontWeight.Bold, centerX = 468)
        Txt("GB left", 14.2f, C.Sec, capTop = 960 - t, weight = FontWeight.Medium, centerX = 468)
        Txt("of ${d.data.total.toInt()} GB  \u200A\u00B7\u200A  resets ${d.cycle.endLabel}", 12.5f, C.Ter, capTop = 1203 - t, centerX = 468)
    }
}

@Composable
private fun SmallStat(label: String, left: Double, used: Float, color: Color, foot: String, modifier: Modifier) {
    val shape = RoundedCornerShape(24.dp)
    val t = 1332
    Box(modifier.height(264.px).cardShadow(shape).background(C.White, shape)) {
        Txt(label, 13f, C.Sec, capTop = 1377 - t, weight = FontWeight.Medium, left = 51)
        val num = fmtInt(left)
        Row(Modifier.align(Alignment.TopStart).offset(x = (48 / 3f - 1f).dp, y = (((1436 - t) / 3f) - 0.217f * 24f).dp)) {
            androidx.compose.foundation.text.BasicText(
                num,
                Modifier.alignByBaseline(),
                style = androidx.compose.ui.text.TextStyle(fontSize = 24.sp3, color = C.Ink, fontWeight = FontWeight.Bold, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)),
            )
            Spacer(Modifier.width(17.px))
            androidx.compose.foundation.text.BasicText(
                "left",
                Modifier.alignByBaseline().offset(y = 9.px),
                style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp3, color = C.Ter, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)),
            )
        }
        Canvas(Modifier.fillMaxSize()) { progressBar(48f, (1500 - t).toFloat(), 360f, 16f, used, color, C.Track) }
        Txt(foot, 10.5f, C.Ter, capTop = 1536 - t, left = 51)
    }
}

@Composable
private fun BillCard(d: LineData, onPay: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val t = 1632
    Box(Modifier.fillMaxWidth().height(222.px).cardShadow(shape).background(C.White, shape)) {
        Txt("Bill", 13f, C.Sec, capTop = 1670 - t, weight = FontWeight.Medium, left = 57)
        Txt("EGP ${String.format(Locale.US, "%,.2f", d.bill.amountEgp)}", 23f, C.Ink, capTop = 1719 - t, weight = FontWeight.Bold, left = 58)
        Txt("Due ${d.bill.due}  \u200A\u00B7\u200A  autopay is ${if (d.bill.autopay) "on" else "off"}", 12f, C.Ter, capTop = 1801 - t, left = 57)
        Clickable(onPay, Modifier.align(Alignment.TopEnd).offset(x = -(54).px, y = (1704 - t).px).width(157.px).height(82.px).clip(RoundedCornerShape(50)).background(C.Blue)) {
            Box(Modifier.matchParentSizeCompat(), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.text.BasicText("Pay", style = androidx.compose.ui.text.TextStyle(fontSize = 15.sp3, color = Color.White, fontWeight = FontWeight.Medium))
            }
        }
    }
}

fun Modifier.matchParentSizeCompat(): Modifier = this.fillMaxSize()

@Composable
private fun AddOnCard(name: String, leftGb: Double, expires: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val t = 1890
    Clickable(onClick, Modifier.fillMaxWidth().height(222.px).cardShadow(shape).background(C.White, shape)) {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(C.OrangeSoft, u(42f), androidx.compose.ui.geometry.Offset(u(162f - 72f), u(2000f - t)))
                iconBolt(161f - 72f, 2000f - t, C.Orange)
                iconChevron(948f - 72f, 2000f - t, C.Ter)
            }
            Txt(name, 15f, C.Ink, capTop = 1953 - t, weight = FontWeight.SemiBold, left = 165)
            Txt("${fmt1(leftGb)} GB left  \u200A\u00B7\u200A  expires $expires", 12.5f, C.Sec, capTop = 2016 - t, left = 164)
        }
    }
}
