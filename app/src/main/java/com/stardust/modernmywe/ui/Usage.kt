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

/**
 * The plan & consumption analytics tab: pinned header, plan overview glass banner, detailed
 * 3-metric consumption cards per quota, active add-ons, bill (when present), and site actions.
 */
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
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Body(stringResource(R.string.usage_title), 28f, c.ink, FontWeight.ExtraBold)
                d.plan?.let {
                    Spacer(Modifier.height(2.dp))
                    Body(planName(d), 12.5f, c.sec, maxLines = 1)
                }
            }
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
                d.plan?.let { plan ->
                    Spacer(Modifier.height(6.dp))
                    StaggeredEnter(0) {
                        Column(Modifier.fillMaxWidth().glassHeroCard(CardShape).padding(18.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Body(stringResource(R.string.plan_overview), 12.5f, c.sec, FontWeight.SemiBold)
                                plan.daysToRenewal?.let { days ->
                                    val (bg, ink) = when {
                                        days <= 3 -> c.errorBg to c.errorInk
                                        days <= 7 -> c.amberSoft to c.amber
                                        else -> c.primarySoft to c.primarySoftInk
                                    }
                                    Pill(stringResource(R.string.days_short, days), bg, ink, maxWidth = 104.dp)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Body(planName(d), 20f, c.ink, FontWeight.ExtraBold)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                plan.renewalMillis?.let {
                                    Body(stringResource(R.string.renews_label, fmtDayYear(it)), 12.5f, c.sec)
                                } ?: Spacer(Modifier.width(1.dp))
                                if (d.addOns.isNotEmpty()) {
                                    Body(
                                        stringResource(R.string.addons_count, d.addOns.size),
                                        12f,
                                        c.primarySoftInk,
                                        FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(CardGap))
                } ?: Spacer(Modifier.height(8.dp))

                d.units.forEachIndexed { i, tab ->
                    if (i > 0) Spacer(Modifier.height(CardGap))
                    StaggeredEnter(i + 1) {
                        UnitsCard(
                            tab = tab,
                            detailed = true,
                            daysToRenewal = d.plan?.daysToRenewal,
                        )
                    }
                }
                if (d.units.isEmpty()) {
                    InfoCard(stringResource(R.string.tab_usage)) { Body(stringResource(R.string.no_usage), 13f, c.sec) }
                }
                if (d.addOns.isNotEmpty()) {
                    Spacer(Modifier.height(CardGap))
                    StaggeredEnter(d.units.size + 1) {
                        AddOnsCard(d.addOns)
                    }
                }
                d.bill?.let { bill ->
                    Spacer(Modifier.height(CardGap))
                    BillCard(bill, onPay = onPay)
                }
                Spacer(Modifier.height(20.dp))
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

/** A quiet row that explains where a payment happens, used under site buttons. */
@Composable
fun SiteNote(text: String) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(c.ter, RoundedCornerShape(50)))
        Spacer(Modifier.size(8.dp))
        Body(text, 12f, c.ter)
    }
}
