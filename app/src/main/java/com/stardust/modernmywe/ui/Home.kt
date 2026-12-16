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
    val soon = comingSoon()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(252.px)) {
            Txt("My line", 27f, C.Ink, capTop = 114, weight = FontWeight.Bold, left = 5)
            val sub = listOfNotNull(d.number, "WE", d.plan?.name).joinToString("  \u00B7  ")
            Txt(sub, 13f, C.Sec, capTop = 207, left = 2)
            if (d.lineCount > 1) LinesChip(d.lineCount, Modifier.align(Alignment.TopEnd).offset(y = 114.px)) { soon("Switching lines") }
            else Clickable(onRefresh, Modifier.align(Alignment.TopEnd).offset(y = 114.px).height(67.px).width(160.px)) {
                Txt(if (refreshing) "Refreshing\u2026" else "Refresh", 13f, C.Blue, capTop = 24, weight = FontWeight.Medium, right = 0)
            }
        }
        RenewalCard(d)
        Spacer(Modifier.height(36.px))
        for (tab in d.units) {
            UnitHero(tab, d)
            Spacer(Modifier.height(36.px))
        }
        if (d.units.isEmpty()) {
            EmptyCard("The portal returned no usage for this line.")
            Spacer(Modifier.height(36.px))
        }
        BalanceCard(d)
        for (a in d.addOns) {
            Spacer(Modifier.height(36.px))
            AddOnCard(a) { soon("Add-ons") }
        }
        Spacer(Modifier.height(330.px))
    }
}

@Composable
private fun LinesChip(count: Int, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Clickable(onClick, modifier.cardShadow(shape).background(C.White, shape)) {
        Row(Modifier.height(67.px).padding(start = 7.px, end = 2.px), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.px).clip(CircleShape).background(C.BlueSoft), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.text.BasicText("M", style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp3, color = C.Blue, fontWeight = FontWeight.Medium))
            }
            Spacer(Modifier.width(6.px))
            androidx.compose.foundation.text.BasicText("$count lines", style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp3, color = C.Ink, fontWeight = FontWeight.Medium))
        }
    }
}

/** Plan renewal, replacing the old billing-cycle strip. Only what the portal returns is shown. */
@Composable
fun RenewalCard(d: LineData) {
    val shape = RoundedCornerShape(96.px)
    val plan = d.plan
    Box(Modifier.fillMaxWidth().height(150.px).cardShadow(shape).background(C.White, shape)) {
        val title = when {
            plan?.daysToRenewal != null -> "Renews in ${plan.daysToRenewal} days"
            plan != null -> "Plan ${plan.name}"
            else -> "Plan"
        }
        Txt(title, 14f, C.Ink, capTop = 47, weight = FontWeight.SemiBold, left = 51)
        plan?.renewalMillis?.let { Txt(fmtDayYear(it), 13f, C.Blue, capTop = 50, weight = FontWeight.Medium, right = 49) }
        Txt(plan?.name ?: "", 10.5f, C.Ter, capTop = 100, left = 51)
    }
}

@Composable
private fun UnitHero(tab: UnitTab, d: LineData) {
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().height(816.px).cardShadow(shape).background(C.White, shape)) {
        val t = 480
        Txt(tab.name, 16f, C.Sec, capTop = 543 - t, weight = FontWeight.Medium, left = 63)
        d.plan?.let { plan ->
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = -(62).px, y = (519 - t).px).height(78.px).width(288.px)
                    .clip(RoundedCornerShape(50)).background(C.BlueSoft),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.text.BasicText(plan.name, style = androidx.compose.ui.text.TextStyle(fontSize = 12.sp3, color = C.Blue, fontWeight = FontWeight.Medium))
            }
        }
        Canvas(Modifier.fillMaxSize()) { ring(468f, 930f - t, 493f, 58f, tab.fractionUsed, C.Blue, C.Track) }
        Txt(fmtNum(tab.remain), 46f, C.Ink, capTop = 830 - t, weight = FontWeight.Bold, centerX = 468)
        Txt("left", 14.2f, C.Sec, capTop = 960 - t, weight = FontWeight.Medium, centerX = 468)
        val foot = buildString {
            append("of ${fmtNum(tab.total)}")
            tab.expireMillis?.let { append("  \u00B7  expires ${fmtDay(it)}") }
        }
        Txt(foot, 12.2f, C.Ter, capTop = 1203 - t, centerX = 468)
    }
}

@Composable
private fun EmptyCard(text: String) {
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().height(222.px).cardShadow(shape).background(C.White, shape)) {
        Txt(text, 13f, C.Sec, capTop = 90, left = 57)
    }
}

@Composable
private fun BalanceCard(d: LineData) {
    val shape = RoundedCornerShape(24.dp)
    val t = 1632
    Box(Modifier.fillMaxWidth().height(222.px).cardShadow(shape).background(C.White, shape)) {
        Txt("Balance", 13f, C.Sec, capTop = 1670 - t, weight = FontWeight.Medium, left = 57)
        Txt(d.balanceEgp?.let { "EGP ${fmtMoney(it)}" } ?: "\u2014", 23f, C.Ink, capTop = 1719 - t, weight = FontWeight.Bold, left = 58)
        val last = d.recharges.firstOrNull()
        Txt(last?.let { "Last recharge ${fmtDay(it.atMillis)}  \u00B7  EGP ${fmtMoney(it.amountEgp)}" } ?: "No recharges yet", 11.3f, C.Ter, capTop = 1801 - t, left = 57)
    }
}

@Composable
private fun AddOnCard(a: AddOn, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val t = 1890
    Clickable(onClick, Modifier.fillMaxWidth().height(222.px).cardShadow(shape).background(C.White, shape)) {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(C.OrangeSoft, u(42f), Offset(u(162f - 72f), u(2000f - t)))
                iconBolt(161f - 72f, 2000f - t, C.Orange)
                iconChevron(948f - 72f, 2000f - t, C.Ter)
            }
            Txt(a.name, 14f, C.Ink, capTop = 1953 - t, weight = FontWeight.SemiBold, left = 165, maxWidthPx = 690)
            val sub = buildString {
                a.expiryMillis?.let { append("Expires ${fmtDay(it)}") }
                a.priceEgp?.let { if (isNotEmpty()) append("  \u00B7  "); append("EGP ${fmtMoney(it)}") }
            }
            if (sub.isNotEmpty()) Txt(sub, 12.1f, C.Sec, capTop = 2016 - t, left = 164)
        }
    }
}
