package com.stardust.modernmywe.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData

/** Plan & usage tab: clean pinned header with plan subtitle, 3-metric quota cards, add-ons, and site actions. */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun UsageScreen(
    d: LineData,
    refreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onManagePlan: () -> Unit = {},
    onBrowseAddOns: () -> Unit = {},
    onPay: () -> Unit = {},
) {
    val c = appColors()
    val pull = rememberPullRefreshState(refreshing = refreshing, onRefresh = onRefresh)
    val refreshLabel = stringResource(R.string.refresh)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Body(stringResource(R.string.usage_title), 26f, c.ink, FontWeight.Bold)
                d.plan?.let { plan ->
                    Spacer(Modifier.height(2.dp))
                    val sub = buildString {
                        append(planName(d))
                        plan.renewalMillis?.let {
                            append("  \u00B7  ")
                            append(stringResource(R.string.renews_label, fmtDay(it)))
                        }
                    }
                    Body(sub, 12.5f, c.sec, maxLines = 1)
                }
            }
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
                d.units.forEachIndexed { i, tab ->
                    if (i > 0) Spacer(Modifier.height(CardGap))
                    UnitsCard(
                        tab = tab,
                        detailed = true,
                        daysToRenewal = d.plan?.daysToRenewal,
                    )
                }
                if (d.units.isEmpty()) {
                    InfoCard(stringResource(R.string.tab_usage)) { Body(stringResource(R.string.no_usage), 13.5f, c.sec) }
                }
                if (d.addOns.isNotEmpty()) {
                    Spacer(Modifier.height(CardGap))
                    AddOnsCard(d.addOns)
                }
                d.bill?.let { bill ->
                    Spacer(Modifier.height(CardGap))
                    BillCard(bill, onPay = onPay)
                }
                Spacer(Modifier.height(18.dp))
                PillButton(
                    text = stringResource(R.string.manage_plan_on_site),
                    onClick = onManagePlan,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                PillButton(
                    text = stringResource(R.string.browse_add_ons_on_site),
                    onClick = onBrowseAddOns,
                    modifier = Modifier.fillMaxWidth(),
                    primary = false,
                )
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

/** Quiet footnote below site-redirect buttons. */
@Composable
fun SiteNote(text: String) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(5.dp).background(c.ter, RoundedCornerShape(50)))
        Spacer(Modifier.size(8.dp))
        Body(text, 12f, c.ter)
    }
}
