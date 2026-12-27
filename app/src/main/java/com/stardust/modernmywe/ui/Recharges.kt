package com.stardust.modernmywe.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/** Reports & recharges tab: clean total + average summary, crisp minimal bar chart, and transaction list. */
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
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.reports_title), 26f, c.ink, FontWeight.Bold, Modifier.weight(1f))
            Clickable(
                onClick = onRefresh,
                modifier = Modifier
                    .size(44.dp)
                    .headerIconSurface(CircleShape)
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
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(6.dp))
                if (d.recharges.isEmpty() && refreshing) {
                    InfoCard(null) {
                        Box(Modifier.width(150.dp).height(32.dp).shimmer(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(8.dp).shimmer(PillShape))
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
                    Column(Modifier.fillMaxWidth().surfaceCard(CardShape).padding(18.dp)) {
                        Body(stringResource(R.string.recharge_summary_title), 13f, c.sec, FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Body(fmtMoney(total), 32f, c.ink, FontWeight.Bold, tabular = true)
                            Spacer(Modifier.width(6.dp))
                            Body(
                                stringResource(R.string.currency_egp),
                                14f,
                                c.sec,
                                FontWeight.Medium,
                                Modifier.padding(bottom = 5.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Body(
                            stringResource(R.string.recharge_count, d.recharges.size) +
                                "  \u00B7  " + stringResource(R.string.recharge_avg, fmtMoney(avg)),
                            12.5f,
                            c.sec,
                            tabular = true,
                        )

                        if (d.recharges.size >= 2) {
                            Spacer(Modifier.height(16.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                            Spacer(Modifier.height(14.dp))
                            RechargeBarChart(d.recharges.take(7).reversed())
                        }
                    }
                    Spacer(Modifier.height(CardGap))
                    RechargesCard(d, limit = Int.MAX_VALUE, title = stringResource(R.string.recent_transactions))
                }
                Spacer(Modifier.height(18.dp))
                PillButton(
                    text = stringResource(R.string.recharge_via_site),
                    onClick = onRecharge,
                    modifier = Modifier.fillMaxWidth(),
                )
                SiteNote(stringResource(R.string.recharge_site_note))
                Spacer(Modifier.height(112.dp))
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

/** Clean vertical bar chart directly on the card surface — solid WE purple for latest, muted track-purple for earlier. */
@Composable
private fun RechargeBarChart(items: List<Recharge>) {
    val c = appColors()
    val maxAmount = items.maxOfOrNull { it.amountEgp }?.coerceAtLeast(1.0) ?: 1.0
    Row(
        Modifier.fillMaxWidth().height(84.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        items.forEachIndexed { idx, r ->
            val frac = (r.amountEgp / maxAmount).toFloat().coerceIn(0.16f, 1f)
            val latest = idx == items.lastIndex
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Body(
                    fmtNum(r.amountEgp),
                    11f,
                    if (latest) c.accent else c.sec,
                    if (latest) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    tabular = true,
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.55f)
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(if (latest) c.accent else c.primarySoft),
                    )
                }
                Spacer(Modifier.height(5.dp))
                Body(fmtDay(r.atMillis), 10.5f, c.ter, align = TextAlign.Center, maxLines = 1)
            }
        }
    }
}
