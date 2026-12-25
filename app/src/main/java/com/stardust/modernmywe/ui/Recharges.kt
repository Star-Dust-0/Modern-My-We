package com.stardust.modernmywe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData

/** The reports tab: the recharge summary, the whole history in one card, and the portal's page. */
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
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Body(stringResource(R.string.reports_title), 26f, c.ink, FontWeight.ExtraBold)
        }
        Box(Modifier.fillMaxSize().pullRefresh(pull)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                if (d.recharges.isEmpty() && refreshing) {
                    // The log is on its way: a shape where it will be, not "no recharge on this line".
                    InfoCard(null) {
                        Box(Modifier.width(160.dp).height(30.dp).shimmer(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(10.dp).shimmer(RoundedCornerShape(50)))
                    }
                    Spacer(Modifier.height(CardGap))
                    InfoCard(null) {
                        repeat(3) { i ->
                            if (i > 0) Spacer(Modifier.height(14.dp))
                            Box(Modifier.fillMaxWidth().height(14.dp).shimmer(RoundedCornerShape(8.dp)))
                        }
                    }
                } else if (d.recharges.isEmpty()) {
                    InfoCard(null) { Body(stringResource(R.string.no_recharges), 13f, c.sec) }
                } else {
                    val total = d.recharges.sumOf { it.amountEgp }
                    val shape = RoundedCornerShape(24.dp)
                    Column(Modifier.fillMaxWidth().cardShadow(shape).background(c.card, shape).padding(20.dp)) {
                        Body(stringResource(R.string.recharge_summary_title), 13f, c.sec, FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Body(fmtMoney(total), 30f, c.ink, FontWeight.ExtraBold)
                            Spacer(Modifier.size(6.dp))
                            Body(stringResource(R.string.currency_egp), 14f, c.sec, FontWeight.Normal, Modifier.padding(bottom = 4.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            // The hero figure above is already the total: repeating it as a sentence
                            // said nothing. How many recharges it is made of is the new fact.
                            Body(stringResource(R.string.recharge_count, d.recharges.size), 12f, c.ter)
                            d.recharges.firstOrNull()?.let {
                                Body(fmtDayYear(it.atMillis), 12f, c.ter)
                            }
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
                Spacer(Modifier.height(124.dp))
            }
            PullRefreshIndicator(
                refreshing = refreshing,
                state = pull,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = c.card,
                contentColor = c.primary,
            )
        }
    }
}
