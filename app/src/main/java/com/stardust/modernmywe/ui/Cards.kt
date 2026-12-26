package com.stardust.modernmywe.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.graphics.Brush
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

/** Consistent vertical rhythm between dashboard cards. */
val CardGap = 14.dp

@Composable
fun InfoCard(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = appColors()
    Column(modifier.fillMaxWidth().surfaceCard(CardShape).padding(20.dp)) {
        if (title != null) {
            Body(title, 13f, c.sec, FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

/**
 * A compact pill badge (plan name, status tag, daily pace). Single-line with a max width so long
 * names truncate gracefully without displacing neighboring badges or chevrons.
 */
@Composable
fun Pill(
    text: String,
    bg: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 168.dp,
    borderColor: Color = Color.Transparent,
) {
    Box(
        modifier
            .widthIn(max = maxWidth)
            .clip(PillShape)
            .background(bg)
            .then(if (borderColor != Color.Transparent) Modifier.border(0.8.dp, borderColor, PillShape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Body(text, 12f, ink, FontWeight.SemiBold, maxLines = 1)
    }
}

/** The name of the plan, using the portal's Arabic name when the phone is in Arabic. */
@Composable
fun planName(d: LineData): String {
    val plan = d.plan ?: return stringResource(R.string.no_plan)
    val ar = plan.nameAr
    val arabic = LocalConfiguration.current.locales.get(0).language == "ar"
    return if (arabic && !ar.isNullOrBlank()) ar else plan.name
}

/** The name of an add-on, using the portal's Arabic name when the phone is in Arabic. */
@Composable
fun addOnName(a: AddOn): String {
    val ar = a.nameAr
    val arabic = LocalConfiguration.current.locales.get(0).language == "ar"
    return if (arabic && !ar.isNullOrBlank()) ar else a.name
}

/**
 * The account identity bar: frosted glass card with subscriber name, service number, line count or
 * plan badge, and a forward chevron opening the line switcher.
 */
@Composable
fun AccountSummaryCard(d: LineData, onOpen: () -> Unit) {
    val c = appColors()
    val isMobile = rememberLineMobile(d.number)
    val avatarBrush = Brush.linearGradient(listOf(c.primary.copy(alpha = 0.22f), c.primaryGlow.copy(alpha = 0.14f)))

    Clickable(
        onClick = onOpen,
        scaleOnPress = true,
        modifier = Modifier.fillMaxWidth().surfaceCard(CardShape).clip(CardShape),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(avatarBrush)
                    .border(1.dp, c.glassBorderTop, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (isMobile) Oui.contact else Oui.device),
                    contentDescription = null,
                    tint = c.primarySoftInk,
                    modifier = Modifier.size(23.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Body(
                    d.subscriberName ?: stringResource(R.string.account_default),
                    16f, c.ink, FontWeight.Bold, maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Body(d.number ?: "\u2014", 13f, c.sec, maxLines = 1)
                    if (d.lines.size > 1) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .clip(PillShape)
                                .background(c.fieldBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Body(stringResource(R.string.lines_count, d.lines.size), 10.5f, c.sec, FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (d.plan != null) {
                    Pill(
                        planName(d),
                        c.primarySoft,
                        c.primarySoftInk,
                        maxWidth = 132.dp,
                        borderColor = c.primaryGlow.copy(alpha = 0.20f),
                    )
                    Spacer(Modifier.width(6.dp))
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

private fun rememberLineMobile(number: String?): Boolean =
    number.isNullOrBlank() || ServiceNumbers.kind(number) == LineKind.Mobile

/**
 * The unit a tab's numbers are in, localized. Always delegates to [unitKind] so the portal's own
 * measureUnit (e.g. MB on a tab named "Internet") takes precedence over the tab name.
 */
@Composable
fun unitWord(tab: UnitTab): String = when (unitKind(tab)) {
    UnitKind.GB -> stringResource(R.string.unit_gb)
    UnitKind.MB -> stringResource(R.string.unit_mb)
    UnitKind.MIN -> stringResource(R.string.unit_min)
    UnitKind.SMS -> stringResource(R.string.unit_sms)
    UnitKind.GENERIC -> stringResource(R.string.unit_generic)
}

/**
 * Executive hero plan card: frosted prism glass, renewal countdown badge, scrollable quota segment
 * pills, animated hero readout beside a luminous gradient arc gauge, gradient bar, daily budget
 * insight, and primary/secondary actions.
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

    Column(Modifier.fillMaxWidth().glassHeroCard(CardShape).padding(20.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                Body(stringResource(R.string.current_plan), 13f, c.sec, FontWeight.SemiBold, maxLines = 1)
                d.plan?.daysToRenewal?.let { days ->
                    Spacer(Modifier.width(8.dp))
                    val (dBg, dInk) = when {
                        days <= 3 -> c.errorBg to c.errorInk
                        days <= 7 -> c.amberSoft to c.amber
                        else -> c.primarySoft to c.primarySoftInk
                    }
                    Pill(stringResource(R.string.days_short, days), dBg, dInk, maxWidth = 96.dp)
                }
            }
            if (d.plan != null) {
                Spacer(Modifier.width(8.dp))
                Pill(
                    planName(d),
                    c.primarySoft,
                    c.primarySoftInk,
                    maxWidth = 148.dp,
                    borderColor = c.primaryGlow.copy(alpha = 0.25f),
                )
            }
        }

        if (refreshing && d.units.isEmpty()) {
            Spacer(Modifier.height(18.dp))
            Box(Modifier.width(180.dp).height(38.dp).shimmer(RoundedCornerShape(12.dp)))
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).shimmer(PillShape))
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1.2f).height(48.dp).shimmer(PillShape))
                Box(Modifier.weight(1f).height(48.dp).shimmer(PillShape))
            }
            return@Column
        }

        if (d.units.size > 1) {
            Spacer(Modifier.height(14.dp))
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(d.units) { i, u ->
                    val active = i == safeIndex
                    val chipBg by animateColorAsState(
                        targetValue = if (active) c.primary else c.fieldBg,
                        animationSpec = tween(200),
                        label = "chipBg",
                    )
                    val chipInk by animateColorAsState(
                        targetValue = if (active) c.onPrimary else c.sec,
                        animationSpec = tween(200),
                        label = "chipInk",
                    )
                    Clickable(onClick = { onSelectTab(i) }, scaleOnPress = true) {
                        Row(
                            Modifier
                                .clip(PillShape)
                                .background(chipBg)
                                .border(
                                    0.8.dp,
                                    if (active) c.glassBorderTop else c.divider,
                                    PillShape,
                                )
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val dotColor = if (active) c.onPrimary else quotaColor(u.fractionRemaining)
                            Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                            Spacer(Modifier.width(6.dp))
                            Body(u.name, 12.5f, chipInk, FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (tab != null) {
            Spacer(Modifier.height(16.dp))
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 6 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 6 })
                },
                label = "quotaTab",
            ) { current ->
                val remaining = current.fractionRemaining
                val unit = unitWord(current)
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Body(fmtNum(current.remain), 42f, c.ink, FontWeight.ExtraBold, maxLines = 1)
                                Spacer(Modifier.width(7.dp))
                                Body(
                                    unit,
                                    16f,
                                    c.primarySoftInk,
                                    FontWeight.Bold,
                                    Modifier.padding(bottom = 7.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Body(
                                stringResource(R.string.remaining_of, fmtNum(current.total)) +
                                    "  \u00B7  " + stringResource(R.string.used_label, fmtNum(current.used)),
                                12.5f,
                                c.sec,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        RingProgress(
                            fraction = remaining,
                            diameter = 84.dp,
                            stroke = 8.5.dp,
                            showPercent = true,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    ProgressBar(remaining, height = 10.dp)
                    Spacer(Modifier.height(12.dp))

                    val days = d.plan?.daysToRenewal
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (days != null && days > 0 && current.remain > 0.0) {
                            val perDay = current.remain / days
                            val (pBg, pInk) = quotaPillPalette(remaining)
                            Pill(
                                stringResource(R.string.daily_allowance, fmtNum(perDay), unit),
                                pBg,
                                pInk,
                                maxWidth = 190.dp,
                            )
                        } else {
                            val (pBg, pInk) = quotaPillPalette(remaining)
                            Pill(quotaHealthLabel(remaining), pBg, pInk, maxWidth = 140.dp)
                        }
                        d.plan?.renewalMillis?.let {
                            Column(horizontalAlignment = Alignment.End) {
                                Body(fmtDayYear(it), 13f, c.ink, FontWeight.SemiBold)
                                days?.let { dLeft ->
                                    Body(stringResource(R.string.days_to_renewal_short, dLeft), 11f, c.ter)
                                }
                            }
                        } ?: days?.let { dLeft ->
                            Body(stringResource(R.string.days_to_renewal_short, dLeft), 12f, c.sec)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Body(stringResource(R.string.no_usage), 13f, c.sec)
        }

        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                text = stringResource(R.string.manage_plan),
                onClick = onManagePlan,
                modifier = Modifier.weight(1.18f),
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
 * Interactive all-quotas glanceable strip on Home: shows every consumption tab side-by-side with
 * remaining amount, percentage, and mini progress bar. Tapping any card selects it in the hero card.
 */
@Composable
fun QuotaGlanceStrip(
    units: List<UnitTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    if (units.size <= 1) return
    val c = appColors()
    Column(Modifier.fillMaxWidth()) {
        Body(stringResource(R.string.all_quotas), 13.5f, c.sec, FontWeight.SemiBold, Modifier.padding(start = 4.dp, bottom = 8.dp))
        if (units.size <= 3) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                units.forEachIndexed { i, tab ->
                    QuotaMiniTile(
                        tab = tab,
                        selected = i == selectedIndex,
                        onClick = { onSelect(i) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(units) { i, tab ->
                    QuotaMiniTile(
                        tab = tab,
                        selected = i == selectedIndex,
                        onClick = { onSelect(i) },
                        modifier = Modifier.width(126.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuotaMiniTile(
    tab: UnitTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = appColors()
    val frac = tab.fractionRemaining
    val accent = quotaColor(frac)
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.primaryGlow.copy(alpha = 0.65f) else Color.Transparent,
        animationSpec = tween(200),
        label = "miniTileBorder",
    )
    Clickable(
        onClick = onClick,
        scaleOnPress = true,
        modifier = modifier
            .surfaceCard(TileShape)
            .then(if (selected) Modifier.border(1.4.dp, borderColor, TileShape) else Modifier)
            .clip(TileShape),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Body(tab.name, 11.5f, c.sec, FontWeight.SemiBold, Modifier.weight(1f), maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Body("${(frac * 100).toInt()}%", 11f, accent, FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Body(fmtNum(tab.remain), 17f, c.ink, FontWeight.ExtraBold, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Body(unitWord(tab), 11f, c.ter, FontWeight.Medium, Modifier.padding(bottom = 1.dp), maxLines = 1)
            }
            Spacer(Modifier.height(8.dp))
            ProgressBar(frac, height = 5.dp)
        }
    }
}

/** The share of a quota that is left, in the colour its own level calls for. */
@Composable
fun quotaColor(fraction: Float): Color {
    val c = appColors()
    return when {
        fraction > 0.30f -> c.primary
        fraction > 0.10f -> c.amber
        else -> c.red
    }
}

@Composable
private fun quotaGradientColors(fraction: Float): List<Color> {
    val c = appColors()
    return when {
        fraction > 0.30f -> listOf(c.primary, c.primaryGlow)
        fraction > 0.10f -> listOf(c.amber, c.amber.copy(alpha = 0.78f))
        else -> listOf(c.red, c.red.copy(alpha = 0.80f))
    }
}

@Composable
private fun quotaPillPalette(fraction: Float): Pair<Color, Color> {
    val c = appColors()
    return when {
        fraction > 0.30f -> c.primarySoft to c.primarySoftInk
        fraction > 0.10f -> c.amberSoft to c.amber
        else -> c.errorBg to c.errorInk
    }
}

@Composable
private fun quotaHealthLabel(fraction: Float): String = when {
    fraction > 0.30f -> stringResource(R.string.quota_healthy)
    fraction > 0.10f -> stringResource(R.string.quota_low)
    else -> stringResource(R.string.quota_critical)
}

/** Gradient capsule progress bar with spring-animated fill. */
@Composable
fun ProgressBar(fraction: Float, height: Dp = 10.dp) {
    val c = appColors()
    val f by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow),
        label = "progress",
    )
    val grad = quotaGradientColors(fraction)
    Box(Modifier.fillMaxWidth().height(height).clip(PillShape).background(c.track)) {
        if (f > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(f.coerceAtLeast(0.03f))
                    .fillMaxSize()
                    .clip(PillShape)
                    .background(Brush.horizontalGradient(grad)),
            )
        }
    }
}

/**
 * Luminous radial gauge with soft halo glow, smooth animated sweep, and optional centered
 * percentage readout.
 */
@Composable
fun RingProgress(
    fraction: Float,
    diameter: Dp = 74.dp,
    stroke: Dp = 8.dp,
    showPercent: Boolean = false,
) {
    val c = appColors()
    val f by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessLow),
        label = "ring",
    )
    val colors = quotaGradientColors(fraction)
    val glowColor = colors.first()

    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val inset = w * 0.65f
            val inner = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            // Track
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
                // Soft outer ambient halo
                drawArc(
                    color = glowColor.copy(alpha = 0.20f),
                    startAngle = -90f,
                    sweepAngle = 360f * f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = inner,
                    style = Stroke(width = w * 1.65f, cap = StrokeCap.Round),
                )
                // Crisp gradient foreground arc
                drawArc(
                    brush = Brush.linearGradient(colors),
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
                if (diameter >= 80.dp) 17f else 13f,
                c.ink,
                FontWeight.ExtraBold,
                align = TextAlign.Center,
            )
        }
    }
}

/** Capsule button: vibrant WE purple gradient for primary, frosted tinted glass for secondary. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    height: Dp = 48.dp,
) {
    val c = appColors()
    val dark = LocalDarkTheme.current
    val bgModifier = if (primary) {
        Modifier
            .clip(PillShape)
            .background(Brush.horizontalGradient(listOf(c.primary, c.primaryGlow)), PillShape)
            .border(0.9.dp, Color.White.copy(alpha = if (dark) 0.22f else 0.35f), PillShape)
    } else {
        Modifier
            .clip(PillShape)
            .background(c.primarySoft, PillShape)
            .border(0.9.dp, c.primaryGlow.copy(alpha = if (dark) 0.28f else 0.18f), PillShape)
    }
    Clickable(
        onClick = onClick,
        scaleOnPress = true,
        modifier = modifier.then(bgModifier),
    ) {
        Box(Modifier.fillMaxWidth().height(height).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Body(
                text,
                14f,
                if (primary) c.onPrimary else c.primarySoftInk,
                FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/**
 * Frosted glass balance card showing current EGP balance, last recharge glance when available,
 * and a quick Recharge capsule button.
 */
@Composable
fun BalanceCard(d: LineData, onRecharge: () -> Unit) {
    val c = appColors()
    val lastRecharge = d.recharges.firstOrNull()
    Row(
        Modifier.fillMaxWidth().surfaceCard(CardShape).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(c.primarySoft, c.primary.copy(alpha = 0.16f))))
                    .border(0.8.dp, c.glassBorderTop, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(Oui.card),
                    contentDescription = null,
                    tint = c.primarySoftInk,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Body(stringResource(R.string.my_balance), 12.5f, c.sec, FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Body(d.balanceEgp?.let { fmtMoney(it) } ?: "\u2014", 26f, c.ink, FontWeight.ExtraBold, maxLines = 1)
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
                    Spacer(Modifier.height(3.dp))
                    Body(
                        stringResource(R.string.last_recharge, fmtDay(lastRecharge.atMillis), fmtMoney(lastRecharge.amountEgp)),
                        11f,
                        c.ter,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Clickable(onClick = onRecharge, scaleOnPress = true) {
            Box(
                Modifier
                    .height(42.dp)
                    .clip(PillShape)
                    .background(c.primarySoft)
                    .border(0.9.dp, c.primaryGlow.copy(alpha = 0.25f), PillShape)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Body(stringResource(R.string.recharge), 13.5f, c.primarySoftInk, FontWeight.Bold)
            }
        }
    }
}

/**
 * Postpaid / landline bill card styled with warm amber accent glass border so pending bills
 * stand out cleanly from regular prepaid balance cards.
 */
@Composable
fun BillCard(bill: BillInfo, onPay: () -> Unit) {
    val c = appColors()
    val dark = LocalDarkTheme.current
    val warmWash = Brush.linearGradient(
        listOf(
            c.amber.copy(alpha = if (dark) 0.16f else 0.10f),
            Color.Transparent,
        ),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .surfaceCard(CardShape)
            .background(warmWash, CardShape)
            .border(1.dp, c.amber.copy(alpha = if (dark) 0.35f else 0.28f), CardShape)
            .padding(20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Body(stringResource(R.string.bill_title), 13f, c.sec, FontWeight.SemiBold)
            bill.status?.let { Pill(it, c.amberSoft, c.amber) }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Body(fmtMoney(bill.amountDueEgp), 30f, c.ink, FontWeight.ExtraBold)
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

/** Three equal frosted glass service tiles in a bento grid row. */
@Composable
fun QuickServices(onExtra: () -> Unit, onLog: () -> Unit, onBranch: () -> Unit) {
    val c = appColors()
    Column(Modifier.fillMaxWidth()) {
        Body(stringResource(R.string.quick_services), 18f, c.ink, FontWeight.Bold, Modifier.padding(start = 4.dp))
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
    val iconShape = RoundedCornerShape(16.dp)
    Clickable(
        onClick = onClick,
        scaleOnPress = true,
        modifier = modifier.surfaceCard(TileShape).clip(TileShape),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(iconShape)
                    .background(Brush.linearGradient(listOf(c.primarySoft, c.primary.copy(alpha = 0.16f))))
                    .border(0.8.dp, c.glassBorderTop, iconShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(glyph),
                    contentDescription = null,
                    tint = c.primarySoftInk,
                    modifier = Modifier.size(23.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Body(text, 12.5f, c.ink, FontWeight.SemiBold, align = TextAlign.Center, maxLines = 2)
        }
    }
}

/**
 * Detailed consumption analytics card: frosted glass surface with quota title, expiry & status
 * pills, large remaining value paired with a mini radial gauge, gradient bar, and a 3-metric
 * breakdown strip (Used, Total, Daily pace).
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
    val (pillBg, pillInk) = quotaPillPalette(remainingFraction)

    Column(Modifier.fillMaxWidth().surfaceCard(CardShape).padding(20.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Body(tab.name, 16f, c.ink, FontWeight.Bold, maxLines = 1)
                tab.expireMillis?.let {
                    Spacer(Modifier.height(2.dp))
                    Body(stringResource(R.string.expires, fmtDay(it)), 12f, c.ter)
                }
            }
            Spacer(Modifier.width(8.dp))
            Pill(quotaHealthLabel(remainingFraction), pillBg, pillInk, maxWidth = 120.dp)
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Body(stringResource(R.string.stat_remaining), 11.5f, c.sec)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Body(fmtNum(tab.remain), 34f, c.ink, FontWeight.ExtraBold, maxLines = 1)
                    Spacer(Modifier.width(7.dp))
                    Body(unit, 15f, c.primarySoftInk, FontWeight.Bold, Modifier.padding(bottom = 5.dp))
                }
            }
            RingProgress(
                fraction = remainingFraction,
                diameter = 60.dp,
                stroke = 6.5.dp,
                showPercent = true,
            )
        }

        Spacer(Modifier.height(14.dp))
        ProgressBar(remainingFraction, height = 9.dp)

        Spacer(Modifier.height(14.dp))
        val statBg = RoundedCornerShape(16.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(statBg)
                .background(c.fieldBg.copy(alpha = 0.72f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StatCell(
                label = stringResource(R.string.stat_used),
                value = "${fmtNum(tab.used)} $unit",
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(26.dp).background(c.divider).align(Alignment.CenterVertically))
            StatCell(
                label = stringResource(R.string.stat_total),
                value = "${fmtNum(tab.total)} $unit",
                modifier = Modifier.weight(1f),
                align = Alignment.CenterHorizontally,
            )
            if (detailed && daysToRenewal != null && daysToRenewal > 0 && tab.remain > 0.0) {
                Box(Modifier.width(1.dp).height(26.dp).background(c.divider).align(Alignment.CenterVertically))
                StatCell(
                    label = stringResource(R.string.stat_daily_budget),
                    value = "~${fmtNum(tab.remain / daysToRenewal)} $unit",
                    modifier = Modifier.weight(1f),
                    align = Alignment.End,
                    valueColor = c.primarySoftInk,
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
    Column(modifier.padding(horizontal = 6.dp), horizontalAlignment = align) {
        Body(label, 11f, c.ter, FontWeight.Medium, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Body(value, 13f, valueColor, FontWeight.Bold, maxLines = 1)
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
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.primarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Oui.wifi),
                        contentDescription = null,
                        tint = c.primarySoftInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Body(addOnName(a), 15f, c.ink, FontWeight.SemiBold, maxLines = 1)
                    a.expiryMillis?.let {
                        Spacer(Modifier.height(2.dp))
                        Body(stringResource(R.string.expires, fmtDay(it)), 12f, c.sec)
                    }
                }
                a.priceEgp?.let { price ->
                    Spacer(Modifier.width(8.dp))
                    Pill(
                        "${fmtMoney(price)} ${stringResource(R.string.currency_egp)}",
                        c.fieldBg,
                        c.ink,
                        maxWidth = 110.dp,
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
            Body(stringResource(R.string.no_recharges), 13f, c.sec)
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.greenSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(Oui.card),
                            contentDescription = null,
                            tint = c.green,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Body(fmtDayYear(r.atMillis), 14.5f, c.ink, FontWeight.SemiBold, maxLines = 1)
                        r.balanceAfterEgp?.let {
                            Spacer(Modifier.height(2.dp))
                            Body(stringResource(R.string.balance_after, fmtMoney(it)), 11.5f, c.ter, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Pill(
                    stringResource(R.string.amount_added, fmtMoney(r.amountEgp)),
                    c.greenSoft,
                    c.green,
                    maxWidth = 132.dp,
                )
            }
        }
    }
}

/** A grouped frosted glass menu card with clipped ripples, 1 dp hairlines, and 60 dp rows. */
@Composable
fun GroupedMenuCard(title: String, rows: List<MenuRow>) {
    val c = appColors()
    Column(Modifier.fillMaxWidth()) {
        Body(title, 13f, c.sec, FontWeight.SemiBold, Modifier.padding(start = 6.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().surfaceCard(CardShape).clip(CardShape)) {
            rows.forEachIndexed { i, row ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.divider))
                Clickable(onClick = row.onClick, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (row.danger) c.errorBg else c.fieldBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(row.glyph),
                                contentDescription = null,
                                tint = if (row.danger) c.red else c.primarySoftInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Body(row.title, 15f, if (row.danger) c.red else c.ink, FontWeight.SemiBold, maxLines = 1)
                            row.subtitle?.let {
                                Spacer(Modifier.height(2.dp))
                                Body(it, 12f, c.sec, maxLines = 1)
                            }
                        }
                        if (row.trailing != null) {
                            Spacer(Modifier.width(8.dp))
                            Pill(row.trailing, c.fieldBg, c.sec, maxWidth = 110.dp)
                        } else {
                            Spacer(Modifier.width(8.dp))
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

@Immutable
data class MenuRow(
    val title: String,
    val glyph: Int,
    val onClick: () -> Unit,
    val subtitle: String? = null,
    val trailing: String? = null,
    val danger: Boolean = false,
)
