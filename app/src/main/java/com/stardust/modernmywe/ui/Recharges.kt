package com.stardust.modernmywe.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.Recharge

/**
 * Reports & recharges tab: hero glass summary with total, average, count, visual bar chart of
 * recent activity, full transaction timeline, and recharge action.
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun RechargesScreen(
    d: LineData,
    refreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onRecharge: () -> Unit = {},
) {
    val c = appColors()
    val pull = rememberPullRefreshState(refreshing = refreshing, onRefresh = onRefresh)
    val refreshLabel = stringResource(R.string.refresh)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.reports_title), 28f, c.ink, FontWeight.ExtraBold, Modifier.weight(1f))
            Clickable(
                onClick = onRefresh,
                scaleOnPress = true,
                modifier = Modifier
                    .size(44.dp)
                    .glassIconSurface(CircleShape)
                    .semantics { contentDescription = refreshLabel },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Oui.refresh),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().pullRefresh(pull)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(6.dp))
                if (d.recharges.isEmpty() && refreshing) {
                    InfoCard(null) {
                        Box(Modifier.width(160.dp).height(34.dp).shimmer(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(10.dp).shimmer(PillShape))
                    }
                    Spacer(Modifier.height(CardGap))
                    InfoCard(null) {
                        repeat(3) { i ->
                            if (i > 0) Spacer(Modifier.height(14.dp))
                            Box(Modifier.fillMaxWidth().height(16.dp).shimmer(RoundedCornerShape(8.dp)))
                        }
                    }
                } else if (d.recharges.isEmpty()) {
                    InfoCard(null) { Body(stringResource(R.string.no_recharges), 13.5f, c.sec) }
                } else {
                    val total = d.recharges.sumOf { it.amountEgp }
                    val avg = total / d.recharges.size
                    StaggeredEnter(0) {
                        Column(Modifier.fillMaxWidth().glassHeroCard(CardShape).padding(20.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Body(stringResource(R.string.recharge_summary_title), 13f, c.sec, FontWeight.SemiBold)
                                Pill(stringResource(R.string.recharge_count, d.recharges.size), c.primarySoft, c.primarySoftInk)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Body(fmtMoney(total), 34f, c.ink, FontWeight.ExtraBold)
                                Spacer(Modifier.width(6.dp))
                                Body(
                                    stringResource(R.string.currency_egp),
                                    14.5f,
                                    c.primarySoftInk,
                                    FontWeight.Bold,
                                    Modifier.padding(bottom = 5.dp),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Pill(
                                    stringResource(R.string.recharge_avg, fmtMoney(avg)),
                                    c.fieldBg,
                                    c.sec,
                                    maxWidth = 180.dp,
                                )
                                d.recharges.firstOrNull()?.let {
                                    Body(fmtDayYear(it.atMillis), 12f, c.ter, FontWeight.Medium)
                                }
                            }

                            if (d.recharges.size >= 2) {
                                Spacer(Modifier.height(18.dp))
                                RechargeBarChart(d.recharges.take(7).reversed())
                            }
                        }
                    }
                    Spacer(Modifier.height(CardGap))
                    StaggeredEnter(1) {
                        RechargesCard(d, limit = Int.MAX_VALUE, title = stringResource(R.string.recent_transactions))
                    }
                }
                Spacer(Modifier.height(20.dp))
                PillButton(
                    text = stringResource(R.string.recharge_via_site),
                    onClick = onRecharge,
                    modifier = Modifier.fillMaxWidth(),
                )
                SiteNote(stringResource(R.string.recharge_site_note))
                Spacer(Modifier.height(124.dp))
            }
            PullRefreshIndicator(
                refreshing = refreshing,
                state = pull,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = c.surfaceElevated,
                contentColor = c.primary,
            )
        }
    }
}

/**
 * Compact animated vertical bar chart visualizing the most recent recharges in chronological order
 * so spending patterns are readable at a single glance.
 */
@Composable
private fun RechargeBarChart(items: List<Recharge>) {
    val c = appColors()
    val maxAmount = items.maxOfOrNull { it.amountEgp }?.coerceAtLeast(1.0) ?: 1.0
    var grown by remember(items) { mutableStateOf(false) }
    LaunchedEffect(items) { grown = true }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.fieldBg.copy(alpha = 0.65f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Body(stringResource(R.string.recharge_chart_title), 11.5f, c.sec, FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().height(92.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            items.forEachIndexed { idx, r ->
                val target = (r.amountEgp / maxAmount).toFloat().coerceIn(0.16f, 1f)
                val barFrac by animateFloatAsState(
                    targetValue = if (grown) target else 0f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
                    label = "rechargeBar$idx",
                )
                val latest = idx == items.lastIndex
                val brush = if (latest) {
                    Brush.verticalGradient(listOf(c.primaryGlow, c.primary))
                } else {
                    Brush.verticalGradient(listOf(c.primary.copy(alpha = 0.55f), c.primary.copy(alpha = 0.28f)))
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Body(fmtNum(r.amountEgp), 10.5f, if (latest) c.primarySoftInk else c.sec, FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.62f)
                                .fillMaxHeight(barFrac)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(brush),
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Body(fmtDay(r.atMillis), 10f, c.ter, align = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}
