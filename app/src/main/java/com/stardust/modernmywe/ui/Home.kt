package com.stardust.modernmywe.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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

private val dateFormatCache = ThreadLocal<MutableMap<String, SimpleDateFormat>>()

private fun cachedDateFormat(pattern: String): SimpleDateFormat {
    val locale = Locale.getDefault()
    val key = "$pattern|${locale.toLanguageTag()}"
    val map = dateFormatCache.get() ?: HashMap<String, SimpleDateFormat>(4).also { dateFormatCache.set(it) }
    return map.getOrPut(key) { SimpleDateFormat(pattern, locale) }
}

fun fmtNum(v: Double): String =
    if (v == Math.floor(v) && Math.abs(v) < 1e12) String.format(Locale.getDefault(), "%,d", v.toLong())
    else String.format(Locale.getDefault(), "%,.1f", v)

fun fmtMoney(v: Double): String = String.format(Locale.getDefault(), "%,.2f", v)

fun fmtDay(ms: Long): String = cachedDateFormat("d MMM").format(Date(ms))

fun fmtDayYear(ms: Long): String = cachedDateFormat("d MMM yyyy").format(Date(ms))

fun fmtTime(ms: Long): String = cachedDateFormat("d MMM yyyy, HH:mm").format(Date(ms))

/**
 * Calm, scannable Home dashboard: pinned header, quiet account row, one undisputed hero plan card,
 * unified all-quotas summary strip, balance (and bill if postpaid), and unified quick services.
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
    var unitTab by remember(d.number) { mutableStateOf(0) }
    val safeTab = if (unitTab in d.units.indices) unitTab else 0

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
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            ) {
                if (notice != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.errorBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painterResource(Oui.info),
                            contentDescription = null,
                            tint = c.errorInk,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Body(notice, 12.5f, c.errorInk, FontWeight.Medium, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                } else {
                    Spacer(Modifier.height(6.dp))
                }

                AccountSummaryCard(d) { onSwitchLine() }

                Spacer(Modifier.height(CardGap))
                MainPackageCard(
                    d = d,
                    tabIndex = safeTab,
                    onSelectTab = { unitTab = it },
                    onManagePlan = onManagePlan,
                    onOtherSystems = onOtherSystems,
                    refreshing = refreshing,
                )

                if (d.units.size > 1) {
                    Spacer(Modifier.height(CardGap))
                    QuotaSummaryStrip(
                        units = d.units,
                        selectedIndex = safeTab,
                        onSelect = { unitTab = it },
                    )
                }

                d.bill?.let { bill ->
                    Spacer(Modifier.height(CardGap))
                    BillCard(bill, onPay = onRechargeSite)
                }

                Spacer(Modifier.height(CardGap))
                BalanceCard(d, onRecharge = onRechargeSite)

                Spacer(Modifier.height(20.dp))
                QuickServices(onExtra = onExtraPackages, onLog = onRechargeLog, onBranch = onBranch)

                // Clear the floating bottom navigation pill.
                Spacer(Modifier.height(108.dp))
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
    val refreshLabel = stringResource(R.string.refresh)

    val spin = if (refreshing) {
        val transition = rememberInfiniteTransition(label = "refreshSpin")
        val deg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "refreshDeg",
        )
        deg
    } else 0f

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Body(stringResource(R.string.home_title), 28f, c.ink, FontWeight.Bold)
            val sub = when {
                refreshing -> stringResource(R.string.updating)
                lastUpdated != null -> stringResource(R.string.last_updated, fmtTime(lastUpdated))
                else -> ""
            }
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Body(sub, 12f, c.ter, maxLines = 1)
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
                    modifier = Modifier.size(19.dp).rotate(spin),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box {
            Clickable(
                onClick = { menu = true },
                modifier = Modifier
                    .size(44.dp)
                    .headerIconSurface(CircleShape)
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
                offsetY = 48.dp,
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
