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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
 * The home screen. The header is fixed at the top so the title can never slide under the status bar
 * while the cards below scroll; the cards themselves are the account, the current plan, the balance
 * and the three quick services.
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
    onRechargeSite: () -> Unit = {},
    onBranch: () -> Unit = {},
    onSwitchLine: () -> Unit = {},
) {
    val c = appColors()
    val pull = rememberPullRefreshState(refreshing = refreshing, onRefresh = onRefresh)
    var unitTab by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        HomeHeader(
            refreshing = refreshing,
            lastUpdated = lastUpdated,
            onRefresh = onRefresh,
            onTheme = onTheme,
            onOpenSite = onOpenSite,
            onSignOut = onSignOut,
        )
        Box(Modifier.fillMaxSize().pullRefresh(pull)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                if (notice != null) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.errorBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Body(notice, 12f, c.errorInk, FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                AccountSummaryCard(d) { onSwitchLine() }
                Spacer(Modifier.height(CardGap))
                MainPackageCard(
                    d = d,
                    tabIndex = unitTab,
                    onSelectTab = { unitTab = it },
                    onManagePlan = onManagePlan,
                    onOtherSystems = onOtherSystems,
                    refreshing = refreshing,
                )
                // A postpaid, landline or OneLine account owes a bill; a prepaid one never sends one,
                // so the card is simply not there for it.
                d.bill?.let { bill ->
                    Spacer(Modifier.height(CardGap))
                    BillCard(bill, onPay = onRechargeSite)
                }
                Spacer(Modifier.height(CardGap))
                BalanceCard(d, onRecharge = onRechargeSite)
                Spacer(Modifier.height(22.dp))
                QuickServices(onExtra = onExtraPackages, onLog = onRechargeLog, onBranch = onBranch)
                // Room for the floating bar so the last card can always scroll clear of it.
                Spacer(Modifier.height(112.dp))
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

@Composable
private fun HomeHeader(
    refreshing: Boolean,
    lastUpdated: Long?,
    onRefresh: () -> Unit,
    onTheme: () -> Unit,
    onOpenSite: () -> Unit,
    onSignOut: () -> Unit,
) {
    val c = appColors()
    var menu by remember { mutableStateOf(false) }
    val moreLabel = stringResource(R.string.more_options)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Body(stringResource(R.string.home_title), 30f, c.ink, FontWeight.ExtraBold)
            val sub = when {
                refreshing -> stringResource(R.string.updating)
                lastUpdated != null -> stringResource(R.string.last_updated, fmtTime(lastUpdated))
                else -> ""
            }
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Body(sub, 11f, c.ter)
            }
        }
        Box {
            Clickable(
                onClick = { menu = true },
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(c.card)
                    .semantics { contentDescription = moreLabel },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Oui.more),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            OneUiPopupMenu(
                expanded = menu,
                onDismiss = { menu = false },
                offsetY = 44.dp,
                items = listOf(
                    PopupMenuItem(stringResource(R.string.refresh_now), Oui.refresh) { onRefresh() },
                    PopupMenuItem(stringResource(R.string.theme_toggle), Oui.settings) { onTheme() },
                    PopupMenuItem(stringResource(R.string.open_site), Oui.device) { onOpenSite() },
                    PopupMenuItem(
                        label = stringResource(R.string.sign_out),
                        glyph = Oui.close,
                        danger = true,
                        dividerBefore = true,
                    ) { onSignOut() },
                ),
            )
        }
    }
}
