package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.data.AddOn
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.UnitTab

/** Every card: same width, 24 dp radius, 20 dp padding, title inside. Cards are 12 dp apart. */
val CardGap = 12.dp

@Composable
fun InfoCard(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().cardShadow(shape).background(C.White, shape).padding(20.dp)) {
        if (title != null) {
            Body(title, 13f, C.Sec, FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

@Composable
fun Body(text: String, size: Float, color: Color, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier,
        style = TextStyle(fontSize = size.sp, color = color, fontWeight = weight, platformStyle = PlatformTextStyle(includeFontPadding = false)),
    )
}

@Composable
fun LineCard(d: LineData) {
    InfoCard("Line") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Body(d.number ?: "\u2014", 24f, C.Ink, FontWeight.Bold)
            Body(
                "WE",
                12f, C.Blue, FontWeight.SemiBold,
                Modifier.clip(RoundedCornerShape(50)).background(C.BlueSoft).padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
        d.plan?.let { plan ->
            Spacer(Modifier.height(10.dp))
            Body(plan.name, 15f, C.Ink, FontWeight.Medium)
            val renew = buildString {
                plan.renewalMillis?.let { append("Renews ${fmtDayYear(it)}") }
                plan.daysToRenewal?.let { if (isNotEmpty()) append("  \u00B7  "); append("in $it days") }
            }
            if (renew.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Body(renew, 12f, C.Sec)
            }
        }
    }
}

/** Remaining share of a tab, drawn from 12 o'clock clockwise. */
@Composable
fun UnitsCard(tab: UnitTab, detailed: Boolean = false) {
    val remainingFraction = if (tab.total <= 0.0) 0f else (tab.remain / tab.total).toFloat().coerceIn(0f, 1f)
    InfoCard(tab.name) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(120.dp)) { ring(180f, 180f, 360f, 42f, remainingFraction, C.Blue, C.Track) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Body("${(remainingFraction * 100).toInt()}%", 20f, C.Ink, FontWeight.Bold)
                    Body("left", 11f, C.Ter)
                }
            }
            Spacer(Modifier.width(20.dp))
            Column {
                Body("${fmtNum(tab.remain)} left", 26f, C.Ink, FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Body("of ${fmtNum(tab.total)}", 13f, C.Sec)
                if (detailed) {
                    Spacer(Modifier.height(2.dp))
                    Body("${fmtNum(tab.used)} used", 13f, C.Sec)
                }
                tab.expireMillis?.let {
                    Spacer(Modifier.height(6.dp))
                    Body("Expires ${fmtDay(it)}", 12f, C.Ter)
                }
            }
        }
    }
}

@Composable
fun BalanceCard(d: LineData) {
    InfoCard("Balance") {
        Body(d.balanceEgp?.let { "EGP ${fmtMoney(it)}" } ?: "\u2014", 26f, C.Ink, FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        val last = d.recharges.firstOrNull()
        Body(
            last?.let { "Last recharge ${fmtDayYear(it.atMillis)}  \u00B7  EGP ${fmtMoney(it.amountEgp)}" } ?: "Last recharge isn't available yet",
            12f, C.Ter,
        )
    }
}

@Composable
fun AddOnsCard(addOns: List<AddOn>) {
    InfoCard("Add-ons") {
        addOns.forEachIndexed { i, a ->
            if (i > 0) Spacer(Modifier.height(14.dp))
            Body(a.name, 15f, C.Ink, FontWeight.SemiBold)
            val sub = buildString {
                a.expiryMillis?.let { append("Expires ${fmtDay(it)}") }
                a.priceEgp?.let { if (isNotEmpty()) append("  \u00B7  "); append("EGP ${fmtMoney(it)}") }
            }
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Body(sub, 12f, C.Sec)
            }
        }
    }
}

@Composable
fun RechargesCard(d: LineData) {
    InfoCard("Recharge history") {
        d.recharges.take(10).forEachIndexed { i, r ->
            if (i > 0) Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column {
                    Body(fmtDayYear(r.atMillis), 14f, C.Ink, FontWeight.SemiBold)
                    r.balanceAfterEgp?.let { Body("Balance after EGP ${fmtMoney(it)}", 11f, C.Ter) }
                }
                Body("+ EGP ${fmtMoney(r.amountEgp)}", 14f, C.Green, FontWeight.SemiBold)
            }
        }
    }
}
