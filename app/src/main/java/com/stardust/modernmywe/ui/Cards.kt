package com.stardust.modernmywe.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.AddOn
import com.stardust.modernmywe.data.BillInfo
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.UnitTab

/** Every card: same width, 24 dp radius, 20 dp padding, title inside. Cards are 12 dp apart. */
val CardGap = 12.dp

@Composable
fun InfoCard(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().surfaceCard(shape).padding(20.dp)) {
        if (title != null) {
            Body(title, 13f, c.sec, FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

/**
 * A small pill: the plan name, a chip, a quiet label. It is one line and it has a ceiling, so a long
 * plan name ends in an ellipsis instead of pushing the title and the chevron beside it off the row.
 */
@Composable
fun Pill(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    ink: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 160.dp,
) {
    Box(
        modifier.widthIn(max = maxWidth).clip(RoundedCornerShape(50)).background(bg)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Body(text, 12f, ink, FontWeight.SemiBold, maxLines = 1)
    }
}

/** The name of the plan, in the portal's own Arabic name when it sent one. */
@Composable
fun planName(d: LineData): String {
    val plan = d.plan ?: return stringResource(R.string.no_plan)
    val ar = plan.nameAr
    val arabic = androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0).language == "ar"
    return if (arabic && !ar.isNullOrBlank()) ar else plan.name
}

/** The name of an add-on, in the portal's own Arabic name when it sent one. */
@Composable
fun addOnName(a: AddOn): String {
    val ar = a.nameAr
    val arabic = androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0).language == "ar"
    return if (arabic && !ar.isNullOrBlank()) ar else a.name
}

/** The account row: the holder, the line, and the plan pill. The whole row opens the line picker. */
@Composable
fun AccountSummaryCard(d: LineData, onOpen: () -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(24.dp)
    Clickable(onClick = onOpen, modifier = Modifier.fillMaxWidth().surfaceCard(shape).clip(shape)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(50)).background(c.fieldBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(Oui.contact),
                    contentDescription = null,
                    tint = c.sec,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Body(d.subscriberName ?: stringResource(R.string.account_default), 16f, c.ink, FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Body(d.number ?: "\u2014", 13f, c.sec)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (d.plan != null) {
                    Pill(planName(d), c.primarySoft, c.primarySoftInk)
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    painterResource(Oui.back),
                    contentDescription = null,
                    tint = c.primarySoftInk,
                    modifier = Modifier.size(14.dp).forwardChevron(),
                )
            }
        }
    }
}

/** The unit a tab's numbers are in, in the phone's language. */
@Composable
fun unitWord(tab: UnitTab): String {
    val u = tab.measureUnit?.lowercase().orEmpty()
    val name = tab.name.lowercase()
    return when {
        u.contains("gb") || u.contains("giga") || name.contains("internet") || name.contains("data") ->
            stringResource(R.string.unit_gb)
        u.contains("mb") || u.contains("mega") -> stringResource(R.string.unit_mb)
        u.contains("min") || name.contains("minute") || name.contains("voice") -> stringResource(R.string.unit_min)
        u.contains("sms") || name.contains("sms") || name.contains("message") -> stringResource(R.string.unit_sms)
        else -> stringResource(R.string.unit_generic)
    }
}

/**
 * The current plan: a chip per consumption tab, the hero number, a pill progress bar, the renewal
 * row and the two buttons the design puts under it.
 */
@Composable
fun MainPackageCard(
    d: LineData,
    tabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onManagePlan: () -> Unit,
    onOtherSystems: () -> Unit,
    refreshing: Boolean = false,
) {
    val c = appColors()
    val tab = d.units.getOrNull(tabIndex) ?: d.units.firstOrNull()
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().surfaceCard(shape).padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Body(
                stringResource(R.string.current_plan), 13f, c.sec, FontWeight.Medium,
                Modifier.weight(1f, fill = false),
            )
            if (d.plan != null) {
                Spacer(Modifier.width(8.dp))
                Pill(planName(d), c.primarySoft, c.primarySoftInk)
            }
        }
        // A refresh with nothing to show yet is a shape where the numbers will be, not the words
        // "no usage": the line has usage, the app is still reading it.
        if (refreshing && d.units.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.width(180.dp).height(34.dp).shimmer(RoundedCornerShape(10.dp)))
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).shimmer(RoundedCornerShape(50)))
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1.2f).height(48.dp).shimmer(RoundedCornerShape(50)))
                Box(Modifier.weight(1f).height(48.dp).shimmer(RoundedCornerShape(50)))
            }
            return@Column
        }
        if (d.units.size > 1) {
            Spacer(Modifier.height(12.dp))
            // OneLine and convergent plans carry four to six tabs; a plain row pushed the last ones
            // off the card, so the row scrolls.
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(d.units) { i, u ->
                    val active = i == tabIndex || (tabIndex !in d.units.indices && i == 0)
                    Clickable(onClick = { onSelectTab(i) }) {
                        Pill(
                            u.name,
                            if (active) c.primarySoft else c.fieldBg,
                            if (active) c.primarySoftInk else c.sec,
                        )
                    }
                }
            }
        }
        if (tab != null) {
            Spacer(Modifier.height(14.dp))
            val remaining = if (tab.total <= 0.0) 0f else (tab.remain / tab.total).toFloat().coerceIn(0f, 1f)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Body(fmtNum(tab.remain), 38f, c.ink, FontWeight.ExtraBold)
                        Spacer(Modifier.width(8.dp))
                        Body(
                            stringResource(R.string.remaining_of, fmtNum(tab.total)),
                            14f, c.sec, FontWeight.Normal,
                            Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Body(unitWord(tab), 14f, c.sec)
                }
                // The same share the bar shows, as a ring: readable at a glance without reading a number.
                RingProgress(remaining)
            }
            Spacer(Modifier.height(12.dp))
            ProgressBar(remaining)
            val days = d.plan?.daysToRenewal
            if (days != null && days > 0 && tab.remain > 0.0) {
                Spacer(Modifier.height(10.dp))
                val perDay = tab.remain / days
                // The same health colours the bar uses: plenty left is quiet, running low warns,
                // nearly gone is the error colour. It used to be amber whatever was left.
                val (bg, ink) = when {
                    remaining > 0.30f -> c.primarySoft to c.primarySoftInk
                    remaining > 0.10f -> c.amberSoft to c.amber
                    else -> c.errorBg to c.errorInk
                }
                Pill(stringResource(R.string.daily_allowance, fmtNum(perDay), unitWord(tab)), bg, ink)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                d.plan?.daysToRenewal?.let {
                    Body(stringResource(R.string.days_to_renewal_short, it), 12f, c.sec)
                } ?: Spacer(Modifier.width(1.dp))
                d.plan?.renewalMillis?.let {
                    Body(fmtDayYear(it), 13f, c.ink, FontWeight.SemiBold)
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Body(stringResource(R.string.no_usage), 13f, c.sec)
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                text = stringResource(R.string.manage_plan),
                onClick = onManagePlan,
                modifier = Modifier.weight(1.2f),
                primary = true,
            )
            PillButton(
                text = stringResource(R.string.other_systems),
                onClick = onOtherSystems,
                modifier = Modifier.weight(1f),
                primary = false,
            )
        }
    }
}

/** The share of a quota that is left, in the colour its own size calls for. */
@Composable
fun quotaColor(fraction: Float): androidx.compose.ui.graphics.Color {
    val c = appColors()
    return when {
        fraction > 0.30f -> c.primary
        fraction > 0.10f -> c.amber
        else -> c.red
    }
}

/** The pill progress bar: a full track and the share that is left, in its own colour. */
@Composable
fun ProgressBar(fraction: Float, height: androidx.compose.ui.unit.Dp = 10.dp) {
    val c = appColors()
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    val ink = quotaColor(f)
    val shape = RoundedCornerShape(50)
    Box(Modifier.fillMaxWidth().height(height).clip(shape).background(c.track)) {
        Box(Modifier.fillMaxWidth(f).fillMaxSize().clip(shape).background(ink))
    }
}

/** The remaining share as a ring beside the hero figure, drawn rather than shipped as an image. */
@Composable
fun RingProgress(fraction: Float, diameter: Dp = 64.dp, stroke: Dp = 8.dp) {
    val c = appColors()
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "ring")
    val ink = quotaColor(fraction)
    Canvas(Modifier.size(diameter)) {
        val w = stroke.toPx()
        val inner = Size(size.width - w, size.height - w)
        drawArc(
            color = c.track,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(w / 2f, w / 2f),
            size = inner,
            style = Stroke(width = w, cap = StrokeCap.Round),
        )
        if (f > 0f) {
            drawArc(
                color = ink,
                startAngle = -90f,
                sweepAngle = 360f * f,
                useCenter = false,
                topLeft = Offset(w / 2f, w / 2f),
                size = inner,
                style = Stroke(width = w, cap = StrokeCap.Round),
            )
        }
    }
}

/** One capsule button: the primary action in purple, the secondary one on primarySoft. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    height: androidx.compose.ui.unit.Dp = 48.dp,
) {
    val c = appColors()
    val shape = RoundedCornerShape(50)
    Clickable(
        onClick = onClick,
        modifier = modifier.clip(shape).background(if (primary) c.primary else c.primarySoft),
    ) {
        Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
            Body(text, 14f, if (primary) c.onPrimary else c.primarySoftInk, FontWeight.Bold)
        }
    }
}

@Composable
fun BalanceCard(d: LineData, onRecharge: () -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().surfaceCard(shape).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Body(stringResource(R.string.my_balance), 13f, c.sec)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Body(d.balanceEgp?.let { fmtMoney(it) } ?: "\u2014", 26f, c.ink, FontWeight.ExtraBold)
                Spacer(Modifier.width(6.dp))
                Body(stringResource(R.string.currency_egp), 14f, c.sec, FontWeight.Normal, Modifier.padding(bottom = 3.dp))
            }
        }
        Clickable(onClick = onRecharge) {
            Box(
                Modifier.height(42.dp).clip(RoundedCornerShape(50)).background(c.primarySoft)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Body(stringResource(R.string.recharge), 14f, c.primarySoftInk, FontWeight.SemiBold)
            }
        }
    }
}

/**
 * The bill a postpaid, landline or OneLine account owes. The portal reports it and the app used to
 * parse it and show it nowhere; the amount, the due date and the portal's own payment page are what
 * the owner needs from it.
 */
@Composable
fun BillCard(bill: BillInfo, onPay: () -> Unit) {
    val c = appColors()
    InfoCard(stringResource(R.string.bill_title)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                Body(fmtMoney(bill.amountDueEgp), 30f, c.ink, FontWeight.ExtraBold)
                Spacer(Modifier.width(6.dp))
                Body(
                    stringResource(R.string.currency_egp), 14f, c.sec, FontWeight.Normal,
                    Modifier.padding(bottom = 4.dp),
                )
            }
            bill.status?.let { Pill(it, c.amberSoft, c.amber) }
        }
        bill.dueDateMillis?.let {
            Spacer(Modifier.height(6.dp))
            Body(stringResource(R.string.bill_due, fmtDayYear(it)), 12f, c.sec)
        }
        Spacer(Modifier.height(14.dp))
        PillButton(
            text = stringResource(R.string.pay_on_site),
            onClick = onPay,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Three equal cards: extra packages, the recharge log, and the branch locator. */
@Composable
fun QuickServices(onExtra: () -> Unit, onLog: () -> Unit, onBranch: () -> Unit) {
    val c = appColors()
    Column(Modifier.fillMaxWidth()) {
        Body(stringResource(R.string.quick_services), 19f, c.ink, FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServiceTile(stringResource(R.string.extra_packages), Oui.wifi, Modifier.weight(1f), onExtra)
            ServiceTile(stringResource(R.string.recharge_log), Oui.document, Modifier.weight(1f), onLog)
            ServiceTile(stringResource(R.string.branch_locator), Oui.location, Modifier.weight(1f), onBranch)
        }
    }
}

@Composable
private fun ServiceTile(text: String, glyph: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(22.dp)
    Clickable(onClick = onClick, modifier = modifier.surfaceCard(shape).clip(shape)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(c.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(glyph),
                    contentDescription = null,
                    tint = c.primarySoftInk,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Body(text, 12.5f, c.ink, FontWeight.Medium, align = TextAlign.Center)
        }
    }
}

/** One consumption tab as a card: the number, the unit, the bar, and what is used and left. */
@Composable
fun UnitsCard(tab: UnitTab, detailed: Boolean = false) {
    val c = appColors()
    val remainingFraction = if (tab.total <= 0.0) 0f else (tab.remain / tab.total).toFloat().coerceIn(0f, 1f)
    InfoCard(tab.name) {
        Row(verticalAlignment = Alignment.Bottom) {
            Body(fmtNum(tab.remain), 30f, c.ink, FontWeight.ExtraBold)
            Spacer(Modifier.width(8.dp))
            Body(unitWord(tab), 14f, c.sec, FontWeight.Normal, Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        ProgressBar(remainingFraction)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Body(stringResource(R.string.of_label, fmtNum(tab.total)), 13f, c.sec)
            if (detailed) Body(stringResource(R.string.used_label, fmtNum(tab.used)), 13f, c.sec)
            else Body(stringResource(R.string.percent_left, (remainingFraction * 100).toInt()), 13f, c.primary, FontWeight.SemiBold)
        }
        tab.expireMillis?.let {
            Spacer(Modifier.height(6.dp))
            Body(stringResource(R.string.expires, fmtDay(it)), 12f, c.ter)
        }
    }
}

@Composable
fun AddOnsCard(addOns: List<AddOn>) {
    val c = appColors()
    InfoCard(stringResource(R.string.active_add_ons)) {
        addOns.forEachIndexed { i, a ->
            if (i > 0) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                Spacer(Modifier.height(10.dp))
            }
            Body(addOnName(a), 15f, c.ink, FontWeight.SemiBold)
            val expires = a.expiryMillis?.let { stringResource(R.string.expires, fmtDay(it)) }.orEmpty()
            val price = a.priceEgp?.let { "${fmtMoney(it)} ${stringResource(R.string.currency_egp)}" }.orEmpty()
            val sub = listOf(expires, price).filter { it.isNotEmpty() }.joinToString("  \u00B7  ")
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Body(sub, 12f, c.sec)
            }
        }
    }
}

@Composable
fun RechargesCard(d: LineData, limit: Int = 10, title: String? = null) {
    val c = appColors()
    InfoCard(title ?: stringResource(R.string.recharge_history)) {
        if (d.recharges.isEmpty()) {
            Body(stringResource(R.string.no_recharges), 13f, c.sec)
        }
        d.recharges.take(limit).forEachIndexed { i, r ->
            if (i > 0) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                Spacer(Modifier.height(10.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Body(fmtDayYear(r.atMillis), 14f, c.ink, FontWeight.SemiBold)
                    r.balanceAfterEgp?.let {
                        Body(stringResource(R.string.balance_after, fmtMoney(it)), 11f, c.ter)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Body(stringResource(R.string.amount_added, fmtMoney(r.amountEgp)), 14f, c.green, FontWeight.SemiBold)
            }
        }
    }
}

/** A grouped menu: one card, 1 dp dividers, 60 dp rows with an icon tile and a chevron. */
@Composable
fun GroupedMenuCard(title: String, rows: List<MenuRow>) {
    val c = appColors()
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth()) {
        Body(title, 13f, c.sec, FontWeight.Medium, Modifier.padding(start = 6.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().surfaceCard(shape)) {
            rows.forEachIndexed { i, row ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.divider))
                Clickable(onClick = row.onClick, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.fieldBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(row.glyph),
                                contentDescription = null,
                                tint = if (row.danger) c.red else c.sec,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Body(row.title, 15f, if (row.danger) c.red else c.ink, FontWeight.SemiBold)
                            row.subtitle?.let {
                                Spacer(Modifier.height(2.dp))
                                Body(it, 12f, c.sec)
                            }
                        }
                        if (row.trailing != null) {
                            Body(row.trailing, 13f, c.sec)
                        } else {
                            Icon(
                                painterResource(Oui.back),
                                contentDescription = null,
                                tint = c.ter,
                                modifier = Modifier.size(16.dp).forwardChevron(),
                            )
                        }
                    }
                }
            }
        }
    }
}

data class MenuRow(
    val title: String,
    val glyph: Int,
    val onClick: () -> Unit,
    val subtitle: String? = null,
    val trailing: String? = null,
    val danger: Boolean = false,
)
