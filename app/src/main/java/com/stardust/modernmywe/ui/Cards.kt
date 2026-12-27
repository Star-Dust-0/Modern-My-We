package com.stardust.modernmywe.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.AddOn
import com.stardust.modernmywe.data.BillInfo
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.UnitTab
import com.stardust.modernmywe.portal.LineKind
import com.stardust.modernmywe.portal.ServiceNumbers

/** Consistent 12 dp spacing between cards on compact phones. */
val CardGap = 12.dp

@Composable
fun InfoCard(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = appColors()
    Column(modifier.fillMaxWidth().surfaceCard(CardShape).padding(18.dp)) {
        if (title != null) {
            Body(title, 13f, c.sec, FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

/** Single-line quiet badge used sparingly for plan identity or status warnings. */
@Composable
fun Pill(
    text: String,
    bg: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 160.dp,
) {
    Box(
        modifier
            .widthIn(max = maxWidth)
            .clip(PillShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Body(text, 12f, ink, FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun planName(d: LineData): String {
    val plan = d.plan ?: return stringResource(R.string.no_plan)
    val ar = plan.nameAr
    val arabic = LocalConfiguration.current.locales.get(0).language == "ar"
    return if (arabic && !ar.isNullOrBlank()) ar else plan.name
}

@Composable
fun addOnName(a: AddOn): String {
    val ar = a.nameAr
    val arabic = LocalConfiguration.current.locales.get(0).language == "ar"
    return if (arabic && !ar.isNullOrBlank()) ar else a.name
}

/** Quiet account identity row — compact so the hero plan card remains the focal point. */
@Composable
fun AccountSummaryCard(d: LineData, onOpen: () -> Unit) {
    val c = appColors()
    val isMobile = d.number.isNullOrBlank() || ServiceNumbers.kind(d.number) == LineKind.Mobile

    Clickable(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().surfaceCard(CardShape).clip(CardShape),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(c.fieldBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (isMobile) Oui.contact else Oui.device),
                    contentDescription = null,
                    tint = c.sec,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Body(
                    d.subscriberName ?: stringResource(R.string.account_default),
                    15.5f, c.ink, FontWeight.SemiBold, maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                val lineMeta = buildString {
                    append(d.number ?: "\u2014")
                    if (d.lines.size > 1) {
                        append("  \u00B7  ")
                        append(stringResource(R.string.lines_count, d.lines.size))
                    }
                }
                Body(lineMeta, 12.5f, c.sec, maxLines = 1, tabular = true)
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                painterResource(Oui.back),
                contentDescription = null,
                tint = c.ter,
                modifier = Modifier.size(15.dp).forwardChevron(),
            )
        }
    }
}

/** Localized unit label, always respecting the portal's measureUnit via [unitKind]. */
@Composable
fun unitWord(tab: UnitTab): String = when (unitKind(tab)) {
    UnitKind.GB -> stringResource(R.string.unit_gb)
    UnitKind.MB -> stringResource(R.string.unit_mb)
    UnitKind.MIN -> stringResource(R.string.unit_min)
    UnitKind.SMS -> stringResource(R.string.unit_sms)
    UnitKind.GENERIC -> stringResource(R.string.unit_generic)
}

/**
 * The single focal hero card on Home: plan name + renewal date, clean segmented quota selector,
 * large tabular remaining readout beside a minimal arc gauge, solid progress bar, daily pace line,
 * and one primary + one tonal action.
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
    val safeIndex = if (tabIndex in d.units.indices) tabIndex else 0
    val tab = d.units.getOrNull(safeIndex)

    Column(Modifier.fillMaxWidth().surfaceCard(CardShape).padding(20.dp)) {
        // Header: plan name + quiet renewal date
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Body(stringResource(R.string.current_plan), 12f, c.sec, FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Body(planName(d), 17f, c.ink, FontWeight.Bold, maxLines = 1)
            }
            d.plan?.daysToRenewal?.let { days ->
                Spacer(Modifier.width(8.dp))
                val (bg, ink) = when {
                    days <= 3 -> c.errorBg to c.errorInk
                    days <= 7 -> c.amberSoft to c.amber
                    else -> c.primarySoft to c.primarySoftInk
                }
                Pill(stringResource(R.string.days_short, days), bg, ink, maxWidth = 96.dp)
            }
        }

        if (refreshing && d.units.isEmpty()) {
            Spacer(Modifier.height(18.dp))
            Box(Modifier.width(160.dp).height(36.dp).shimmer(RoundedCornerShape(10.dp)))
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).shimmer(PillShape))
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1.15f).height(46.dp).shimmer(PillShape))
                Box(Modifier.weight(1f).height(46.dp).shimmer(PillShape))
            }
            return@Column
        }

        // Clean segmented control for switching between quotas
        if (d.units.size > 1) {
            Spacer(Modifier.height(14.dp))
            if (d.units.size <= 3) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .background(c.fieldBg)
                        .padding(3.dp),
                ) {
                    d.units.forEachIndexed { i, u ->
                        val active = i == safeIndex
                        val bg by animateColorAsState(if (active) c.card else Color.Transparent, tween(180), label = "segBg")
                        val ink by animateColorAsState(if (active) c.ink else c.sec, tween(180), label = "segInk")
                        Clickable(
                            onClick = { onSelectTab(i) },
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(PillShape)
                                .background(bg),
                        ) {
                            Box(Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                Body(
                                    u.name,
                                    12.5f,
                                    ink,
                                    if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            } else {
                LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(d.units) { i, u ->
                        val active = i == safeIndex
                        val bg by animateColorAsState(if (active) c.primarySoft else c.fieldBg, tween(180), label = "chipBg")
                        val ink by animateColorAsState(if (active) c.primarySoftInk else c.sec, tween(180), label = "chipInk")
                        Clickable(
                            onClick = { onSelectTab(i) },
                            modifier = Modifier.height(34.dp).clip(PillShape).background(bg),
                        ) {
                            Box(Modifier.fillMaxHeight().padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Body(u.name, 12.5f, ink, FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (tab != null) {
            Spacer(Modifier.height(18.dp))
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "quotaTab",
            ) { current ->
                val remaining = current.fractionRemaining
                val unit = unitWord(current)
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Body(fmtNum(current.remain), 40f, c.ink, FontWeight.Bold, maxLines = 1, tabular = true)
                                Spacer(Modifier.width(6.dp))
                                Body(
                                    unit,
                                    16f,
                                    c.sec,
                                    FontWeight.SemiBold,
                                    Modifier.padding(bottom = 6.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Body(
                                stringResource(R.string.remaining_of, fmtNum(current.total)) +
                                    "  \u00B7  " + stringResource(R.string.used_label, fmtNum(current.used)),
                                13f,
                                c.sec,
                                maxLines = 1,
                                tabular = true,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        RingProgress(
                            fraction = remaining,
                            diameter = 72.dp,
                            stroke = 7.dp,
                            showPercent = true,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    ProgressBar(remaining, height = 7.dp)

                    Spacer(Modifier.height(12.dp))
                    val days = d.plan?.daysToRenewal
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (days != null && days > 0 && current.remain > 0.0) {
                            val perDay = current.remain / days
                            val paceInk = if (remaining <= 0.10f) c.red else if (remaining <= 0.30f) c.amber else c.sec
                            Body(
                                stringResource(R.string.daily_allowance, fmtNum(perDay), unit),
                                12.5f,
                                paceInk,
                                FontWeight.Medium,
                                Modifier.weight(1f),
                                maxLines = 1,
                                tabular = true,
                            )
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        d.plan?.renewalMillis?.let {
                            Spacer(Modifier.width(8.dp))
                            Body(
                                stringResource(R.string.renews_label, fmtDay(it)),
                                12.5f,
                                c.sec,
                                FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Body(stringResource(R.string.no_usage), 13.5f, c.sec)
        }

        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                text = stringResource(R.string.manage_plan),
                onClick = onManagePlan,
                modifier = Modifier.weight(1.15f),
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

/**
 * Quiet unified overview of all quotas in one single surface card separated by 1 dp vertical
 * dividers (never 3 competing mini-cards). Tapping a column selects that quota in the hero card.
 */
@Composable
fun QuotaSummaryStrip(
    units: List<UnitTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    if (units.size <= 1) return
    val c = appColors()
    val shown = units.take(3)
    Row(
        Modifier
            .fillMaxWidth()
            .surfaceCard(CardShape)
            .clip(CardShape)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shown.forEachIndexed { i, tab ->
            if (i > 0) {
                Box(Modifier.width(1.dp).height(34.dp).background(c.divider))
            }
            val active = i == selectedIndex
            val frac = tab.fractionRemaining
            Clickable(
                onClick = { onSelect(i) },
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Body(
                        tab.name,
                        11.5f,
                        if (active) c.accent else c.sec,
                        if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Body(fmtNum(tab.remain), 15.5f, c.ink, FontWeight.Bold, maxLines = 1, tabular = true)
                        Spacer(Modifier.width(3.dp))
                        Body(unitWord(tab), 11f, c.ter, FontWeight.Medium, Modifier.padding(bottom = 1.dp), maxLines = 1)
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth(0.75f)) {
                        ProgressBar(frac, height = 4.dp)
                    }
                }
            }
        }
    }
}

/** Semantic quota color: calm WE purple accent when healthy, amber when low, red when critical. */
@Composable
fun quotaColor(fraction: Float): Color {
    val c = appColors()
    return when {
        fraction > 0.30f -> c.accent
        fraction > 0.10f -> c.amber
        else -> c.red
    }
}

/** Crisp solid progress bar with smooth animated fill — zero gradients. */
@Composable
fun ProgressBar(fraction: Float, height: Dp = 7.dp) {
    val c = appColors()
    val f by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessLow),
        label = "progress",
    )
    val fill = quotaColor(fraction)
    Box(Modifier.fillMaxWidth().height(height).clip(PillShape).background(c.track)) {
        if (f > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(f.coerceAtLeast(0.025f))
                    .fillMaxSize()
                    .clip(PillShape)
                    .background(fill),
            )
        }
    }
}

/** Precision radial arc gauge — clean track + solid foreground stroke, no neon halo. */
@Composable
fun RingProgress(
    fraction: Float,
    diameter: Dp = 72.dp,
    stroke: Dp = 7.dp,
    showPercent: Boolean = false,
) {
    val c = appColors()
    val f by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow),
        label = "ring",
    )
    val ink = quotaColor(fraction)

    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val half = w / 2f
            val inner = Size(size.width - w, size.height - w)
            val topLeft = Offset(half, half)
            drawArc(
                color = c.track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = inner,
                style = Stroke(width = w, cap = StrokeCap.Round),
            )
            if (f > 0f) {
                drawArc(
                    color = ink,
                    startAngle = -90f,
                    sweepAngle = 360f * f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = inner,
                    style = Stroke(width = w, cap = StrokeCap.Round),
                )
            }
        }
        if (showPercent) {
            val pct = (fraction.coerceIn(0f, 1f) * 100f).toInt()
            Body(
                stringResource(R.string.percent_left, pct),
                if (diameter >= 70.dp) 15f else 12.5f,
                c.ink,
                FontWeight.Bold,
                align = TextAlign.Center,
                tabular = true,
            )
        }
    }
}

/** Material 3 capsule button: solid WE purple when primary, quiet tonal lavender when secondary. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    height: Dp = 46.dp,
) {
    val c = appColors()
    Clickable(
        onClick = onClick,
        modifier = modifier
            .clip(PillShape)
            .background(if (primary) c.primary else c.primarySoft, PillShape),
    ) {
        Box(Modifier.fillMaxWidth().height(height).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Body(
                text,
                14f,
                if (primary) c.onPrimary else c.primarySoftInk,
                FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** Clean balance card with tabular EGP readout, last recharge date, and tonal Recharge action. */
@Composable
fun BalanceCard(d: LineData, onRecharge: () -> Unit) {
    val c = appColors()
    val lastRecharge = d.recharges.firstOrNull()
    Row(
        Modifier.fillMaxWidth().surfaceCard(CardShape).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Body(stringResource(R.string.my_balance), 12.5f, c.sec, FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Body(
                    d.balanceEgp?.let { fmtMoney(it) } ?: "\u2014",
                    26f, c.ink, FontWeight.Bold, maxLines = 1, tabular = true,
                )
                Spacer(Modifier.width(5.dp))
                Body(
                    stringResource(R.string.currency_egp),
                    13.5f,
                    c.sec,
                    FontWeight.Medium,
                    Modifier.padding(bottom = 3.dp),
                )
            }
            if (lastRecharge != null) {
                Spacer(Modifier.height(4.dp))
                Body(
                    stringResource(R.string.last_recharge, fmtDay(lastRecharge.atMillis), fmtMoney(lastRecharge.amountEgp)),
                    12f,
                    c.ter,
                    maxLines = 1,
                    tabular = true,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Clickable(
            onClick = onRecharge,
            modifier = Modifier.height(40.dp).clip(PillShape).background(c.primarySoft),
        ) {
            Box(Modifier.fillMaxHeight().padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                Body(stringResource(R.string.recharge), 13.5f, c.primarySoftInk, FontWeight.SemiBold)
            }
        }
    }
}

/** Understated postpaid/landline bill card with clear amount, due date, and payment button. */
@Composable
fun BillCard(bill: BillInfo, onPay: () -> Unit) {
    val c = appColors()
    Column(Modifier.fillMaxWidth().surfaceCard(CardShape).padding(18.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Body(stringResource(R.string.bill_title), 13f, c.sec, FontWeight.Medium)
            bill.status?.let { Pill(it, c.amberSoft, c.amber) }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Body(fmtMoney(bill.amountDueEgp), 28f, c.ink, FontWeight.Bold, tabular = true)
            Spacer(Modifier.width(6.dp))
            Body(
                stringResource(R.string.currency_egp),
                14f,
                c.sec,
                FontWeight.Medium,
                Modifier.padding(bottom = 4.dp),
            )
        }
        bill.dueDateMillis?.let {
            Spacer(Modifier.height(4.dp))
            Body(stringResource(R.string.bill_due, fmtDayYear(it)), 12.5f, c.sec)
        }
        Spacer(Modifier.height(14.dp))
        PillButton(
            text = stringResource(R.string.pay_on_site),
            onClick = onPay,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Three quick actions in one calm unified surface card separated by hairline dividers. */
@Composable
fun QuickServices(onExtra: () -> Unit, onLog: () -> Unit, onBranch: () -> Unit) {
    val c = appColors()
    Column(Modifier.fillMaxWidth()) {
        Body(stringResource(R.string.quick_services), 13.5f, c.sec, FontWeight.SemiBold, Modifier.padding(start = 4.dp, bottom = 8.dp))
        Row(
            Modifier.fillMaxWidth().surfaceCard(CardShape).clip(CardShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ServiceAction(stringResource(R.string.extra_packages), Oui.wifi, Modifier.weight(1f), onExtra)
            Box(Modifier.width(1.dp).height(44.dp).background(c.divider))
            ServiceAction(stringResource(R.string.recharge_log), Oui.document, Modifier.weight(1f), onLog)
            Box(Modifier.width(1.dp).height(44.dp).background(c.divider))
            ServiceAction(stringResource(R.string.branch_locator), Oui.location, Modifier.weight(1f), onBranch)
        }
    }
}

@Composable
private fun ServiceAction(text: String, glyph: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = appColors()
    Clickable(onClick = onClick, modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painterResource(glyph),
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(8.dp))
            Body(text, 12f, c.ink, FontWeight.Medium, align = TextAlign.Center, maxLines = 2)
        }
    }
}

/**
 * Clean consumption analytics card: tab name + expiry, large remaining figure + percentage ring,
 * crisp progress bar, and an inline hairline-separated 3-column stat row (Used | Total | Daily pace).
 */
@Composable
fun UnitsCard(
    tab: UnitTab,
    detailed: Boolean = false,
    daysToRenewal: Int? = null,
) {
    val c = appColors()
    val remainingFraction = tab.fractionRemaining
    val unit = unitWord(tab)

    Column(Modifier.fillMaxWidth().surfaceCard(CardShape).padding(18.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Body(tab.name, 15.5f, c.ink, FontWeight.SemiBold, Modifier.weight(1f), maxLines = 1)
            tab.expireMillis?.let {
                Spacer(Modifier.width(8.dp))
                Body(stringResource(R.string.expires, fmtDay(it)), 12f, c.ter)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Body(fmtNum(tab.remain), 32f, c.ink, FontWeight.Bold, maxLines = 1, tabular = true)
                    Spacer(Modifier.width(6.dp))
                    Body(unit, 14.5f, c.sec, FontWeight.Medium, Modifier.padding(bottom = 5.dp))
                }
                if (remainingFraction <= 0.30f) {
                    Spacer(Modifier.height(3.dp))
                    val warnText = if (remainingFraction <= 0.10f) R.string.quota_critical else R.string.quota_low
                    Body(
                        stringResource(warnText),
                        12f,
                        if (remainingFraction <= 0.10f) c.red else c.amber,
                        FontWeight.Medium,
                    )
                }
            }
            RingProgress(
                fraction = remainingFraction,
                diameter = 56.dp,
                stroke = 6.dp,
                showPercent = true,
            )
        }

        Spacer(Modifier.height(12.dp))
        ProgressBar(remainingFraction, height = 7.dp)

        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatCell(
                label = stringResource(R.string.stat_used),
                value = "${fmtNum(tab.used)} $unit",
                modifier = Modifier.weight(1f),
            )
            StatCell(
                label = stringResource(R.string.stat_total),
                value = "${fmtNum(tab.total)} $unit",
                modifier = Modifier.weight(1f),
                align = Alignment.CenterHorizontally,
            )
            if (detailed && daysToRenewal != null && daysToRenewal > 0 && tab.remain > 0.0) {
                StatCell(
                    label = stringResource(R.string.stat_daily_budget),
                    value = "~${fmtNum(tab.remain / daysToRenewal)} $unit",
                    modifier = Modifier.weight(1f),
                    align = Alignment.End,
                    valueColor = c.accent,
                )
            }
        }
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    align: Alignment.Horizontal = Alignment.Start,
    valueColor: Color = appColors().ink,
) {
    val c = appColors()
    Column(modifier, horizontalAlignment = align) {
        Body(label, 11.5f, c.ter, FontWeight.Medium, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Body(value, 13.5f, valueColor, FontWeight.SemiBold, maxLines = 1, tabular = true)
    }
}

@Composable
fun AddOnsCard(addOns: List<AddOn>) {
    val c = appColors()
    InfoCard(stringResource(R.string.active_add_ons)) {
        addOns.forEachIndexed { i, a ->
            if (i > 0) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Body(addOnName(a), 14.5f, c.ink, FontWeight.SemiBold, maxLines = 1)
                    a.expiryMillis?.let {
                        Spacer(Modifier.height(2.dp))
                        Body(stringResource(R.string.expires, fmtDay(it)), 12f, c.sec)
                    }
                }
                a.priceEgp?.let { price ->
                    Spacer(Modifier.width(10.dp))
                    Body(
                        "${fmtMoney(price)} ${stringResource(R.string.currency_egp)}",
                        13.5f,
                        c.sec,
                        FontWeight.SemiBold,
                        tabular = true,
                    )
                }
            }
        }
    }
}

@Composable
fun RechargesCard(d: LineData, limit: Int = 10, title: String? = null) {
    val c = appColors()
    InfoCard(title ?: stringResource(R.string.recharge_history)) {
        if (d.recharges.isEmpty()) {
            Body(stringResource(R.string.no_recharges), 13.5f, c.sec)
        }
        d.recharges.take(limit).forEachIndexed { i, r ->
            if (i > 0) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                Spacer(Modifier.height(12.dp))
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Body(fmtDayYear(r.atMillis), 14.5f, c.ink, FontWeight.SemiBold, maxLines = 1)
                    r.balanceAfterEgp?.let {
                        Spacer(Modifier.height(2.dp))
                        Body(stringResource(R.string.balance_after, fmtMoney(it)), 12f, c.ter, maxLines = 1, tabular = true)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Body(
                    stringResource(R.string.amount_added, fmtMoney(r.amountEgp)),
                    14.5f,
                    c.green,
                    FontWeight.SemiBold,
                    tabular = true,
                )
            }
        }
    }
}

/** Grouped settings list: clean surface card, 1 dp hairline dividers, 58 dp rows, quiet trailing text. */
@Composable
fun GroupedMenuCard(title: String, rows: List<MenuRow>) {
    val c = appColors()
    Column(Modifier.fillMaxWidth()) {
        Body(title, 13f, c.sec, FontWeight.SemiBold, Modifier.padding(start = 4.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().surfaceCard(CardShape).clip(CardShape)) {
            rows.forEachIndexed { i, row ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.divider))
                Clickable(onClick = row.onClick, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painterResource(row.glyph),
                            contentDescription = null,
                            tint = if (row.danger) c.red else c.sec,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Body(row.title, 15f, if (row.danger) c.red else c.ink, FontWeight.Medium, maxLines = 1)
                            row.subtitle?.let {
                                Spacer(Modifier.height(2.dp))
                                Body(it, 12f, c.sec, maxLines = 1)
                            }
                        }
                        if (row.trailing != null) {
                            Spacer(Modifier.width(8.dp))
                            Body(row.trailing, 13.5f, c.sec, FontWeight.Medium, maxLines = 1)
                        } else {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                painterResource(Oui.back),
                                contentDescription = null,
                                tint = c.ter,
                                modifier = Modifier.size(15.dp).forwardChevron(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Immutable
data class MenuRow(
    val title: String,
    val glyph: Int,
    val onClick: () -> Unit,
    val subtitle: String? = null,
    val trailing: String? = null,
    val danger: Boolean = false,
)
