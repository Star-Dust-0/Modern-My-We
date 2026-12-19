package com.stardust.modernmywe.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Numbers and dates follow the phone's language instead of a hardcoded English locale.
fun fmtNum(v: Double): String =
    if (v == Math.floor(v) && Math.abs(v) < 1e12) String.format(Locale.getDefault(), "%,d", v.toLong())
    else String.format(Locale.getDefault(), "%,.1f", v)

fun fmtMoney(v: Double): String = String.format(Locale.getDefault(), "%,.2f", v)

fun fmtDay(ms: Long): String = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(ms))

fun fmtDayYear(ms: Long): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(ms))

fun fmtTime(ms: Long): String = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ms))

/**
 * The stack of cards. Pulling down refreshes the line from the portal; while a refresh runs the
 * header says so and the pull indicator spins at the top.
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun HomeScreen(
    d: LineData,
    refreshing: Boolean,
    lastUpdated: Long?,
    notice: String?,
    onRefresh: () -> Unit,
    onOpenSite: () -> Unit = {},
    onTheme: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onManagePlan: () -> Unit = {},
    onOtherSystems: () -> Unit = {},
    onExtraPackages: () -> Unit = {},
    onRechargeLog: () -> Unit = {},
    onBranch: () -> Unit = {},
    onSwitchLine: () -> Unit = {},
) {
    val c = appColors()
    val pull = rememberPullRefreshState(refreshing = refreshing, onRefresh = onRefresh)
    Box(Modifier.fillMaxSize().statusBarsPadding().pullRefresh(pull)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Body(stringResource(R.string.app_name), 27f, c.ink, FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    val sub = when {
                        refreshing -> stringResource(R.string.refreshing)
                        lastUpdated != null -> stringResource(R.string.last_updated, fmtTime(lastUpdated))
                        else -> ""
                    }
                    if (sub.isNotEmpty()) Body(sub, 11f, c.ter)
                }
            }
            if (notice != null) {
                Spacer(Modifier.height(10.dp))
                InfoCard(null) {
                    Body(notice, 12f, c.red, FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(12.dp))
            LineCard(d)
            for (tab in d.units) {
                Spacer(Modifier.height(CardGap))
                UnitsCard(tab)
            }
            Spacer(Modifier.height(CardGap))
            BalanceCard(d)
            if (d.addOns.isNotEmpty()) {
                Spacer(Modifier.height(CardGap))
                AddOnsCard(d.addOns)
            }
            // Room for the floating bar so the last card can always scroll clear of it.
            Spacer(Modifier.height(104.dp))
        }
        PullRefreshIndicator(
            refreshing = refreshing,
            state = pull,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = c.card,
            contentColor = c.blue,
        )
    }
}
