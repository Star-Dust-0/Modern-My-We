package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.AddOn
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.UnitTab

/** Every card: same width, 24 dp radius, 20 dp padding, title inside. Cards are 12 dp apart. */
val CardGap = 12.dp

@Composable
fun InfoCard(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().cardShadow(shape).background(c.card, shape).padding(20.dp)) {
        if (title != null) {
            Body(title, 13f, c.sec, FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

@Composable
fun LineCard(d: LineData) {
    val c = appColors()
    InfoCard(stringResource(R.string.section_line)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Body(d.number ?: "\u2014", 24f, c.ink, FontWeight.Bold)
            Body(
                "WE",
                12f, c.blue, FontWeight.SemiBold,
                Modifier.clip(RoundedCornerShape(50)).background(c.blueSoft).padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
        d.plan?.let { plan ->
            Spacer(Modifier.height(10.dp))
            Body(plan.name, 15f, c.ink, FontWeight.Medium)
            val renews = plan.renewalMillis?.let { stringResource(R.string.renews, fmtDayYear(it)) }.orEmpty()
            val days = plan.daysToRenewal?.let { stringResource(R.string.in_days, it) }.orEmpty()
            val renew = listOf(renews, days).filter { it.isNotEmpty() }.joinToString("  \u00B7  ")
            if (renew.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Body(renew, 12f, c.sec)
            }
        }
    }
}

/** Remaining share of a tab, drawn from 12 o'clock clockwise. */
@Composable
fun UnitsCard(tab: UnitTab, detailed: Boolean = false) {
    val c = appColors()
    val remainingFraction = if (tab.total <= 0.0) 0f else (tab.remain / tab.total).toFloat().coerceIn(0f, 1f)
    InfoCard(tab.name) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(104.dp)) { ring(156f, 156f, 312f, 36f, remainingFraction, c.blue, c.track) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Body(stringResource(R.string.percent_left, (remainingFraction * 100).toInt()), 19f, c.ink, FontWeight.Bold)
                    Body(stringResource(R.string.left_label), 11f, c.ter)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Body("${fmtNum(tab.remain)} ${stringResource(R.string.left_label)}", 24f, c.ink, FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Body(stringResource(R.string.of_label, fmtNum(tab.total)), 13f, c.sec)
                if (detailed) {
                    Spacer(Modifier.height(2.dp))
                    Body(stringResource(R.string.used_label, fmtNum(tab.used)), 13f, c.sec)
                }
                tab.expireMillis?.let {
                    Spacer(Modifier.height(6.dp))
                    Body(stringResource(R.string.expires, fmtDay(it)), 12f, c.ter)
                }
            }
        }
    }
}

@Composable
fun BalanceCard(d: LineData) {
    val c = appColors()
    InfoCard(stringResource(R.string.balance)) {
        Body(d.balanceEgp?.let { "EGP ${fmtMoney(it)}" } ?: "\u2014", 26f, c.ink, FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        val last = d.recharges.firstOrNull()
        Body(
            last?.let { stringResource(R.string.last_recharge, fmtDayYear(it.atMillis), fmtMoney(it.amountEgp)) }
                ?: stringResource(R.string.no_recent_recharge),
            12f, c.ter,
        )
    }
}

@Composable
fun AddOnsCard(addOns: List<AddOn>) {
    val c = appColors()
    InfoCard(stringResource(R.string.add_ons)) {
        addOns.forEachIndexed { i, a ->
            if (i > 0) Spacer(Modifier.height(14.dp))
            Body(a.name, 15f, c.ink, FontWeight.SemiBold)
            val expires = a.expiryMillis?.let { stringResource(R.string.expires, fmtDay(it)) }.orEmpty()
            val price = a.priceEgp?.let { "EGP ${fmtMoney(it)}" }.orEmpty()
            val sub = listOf(expires, price).filter { it.isNotEmpty() }.joinToString("  \u00B7  ")
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Body(sub, 12f, c.sec)
            }
        }
    }
}

@Composable
fun RechargesCard(d: LineData, limit: Int = 10) {
    val c = appColors()
    InfoCard(stringResource(R.string.recharge_history)) {
        if (d.recharges.isEmpty()) {
            Body(stringResource(R.string.no_recharges), 13f, c.sec)
        }
        d.recharges.take(limit).forEachIndexed { i, r ->
            if (i > 0) Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Body(fmtDayYear(r.atMillis), 14f, c.ink, FontWeight.SemiBold)
                    r.balanceAfterEgp?.let { Body(stringResource(R.string.balance_after, fmtMoney(it)), 11f, c.ter) }
                }
                Spacer(Modifier.width(8.dp))
                Body(stringResource(R.string.amount_added, fmtMoney(r.amountEgp)), 14f, c.green, FontWeight.SemiBold)
            }
        }
    }
}
