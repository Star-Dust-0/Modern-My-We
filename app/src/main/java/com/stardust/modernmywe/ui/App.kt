package com.stardust.modernmywe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.delay
import com.stardust.modernmywe.data.LineData
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.stardust.modernmywe.data.DemoData
import com.stardust.modernmywe.portal.PortalBridge
import com.stardust.modernmywe.portal.PortalHooks
import com.stardust.modernmywe.portal.PortalParser

/** Debug-only start options so screens can be captured without a live account. */
data class Launch(val demo: Boolean = false, val screen: String = "")

/**
 * The my.te.eg page signs in and signs its own requests inside a WebView. The app reads the responses
 * the page receives and draws them natively. The page is only shown until the data has arrived.
 */
@Composable
fun App(launch: Launch) {
    val bridge = remember { PortalBridge() }
    val items by bridge.responses.collectAsState()
    var tab by rememberSaveable { mutableStateOf(if (launch.screen == "usage") 1 else 0) }
    val parsed = remember(items) { PortalParser.parse(items) }
    var lastData by remember { mutableStateOf<LineData?>(null) }
    LaunchedEffect(parsed) { if (parsed != null) lastData = parsed }
    val data = if (launch.demo) DemoData.line else (parsed ?: lastData)
    var web by remember { mutableStateOf<android.webkit.WebView?>(null) }
    val failed by bridge.failed.collectAsState()

    // A refresh reloads the page out of sight. The site is shown only if the session ended,
    // the load failed, or nothing came back in 20 seconds.
    var refreshStart by remember { mutableStateOf<Long?>(null) }
    var timedOut by remember { mutableStateOf(false) }
    val newest = items.lastOrNull { it.status == 200 && android.net.Uri.parse(it.url).path.orEmpty().endsWith("queryFreeUnit") }?.atMillis
    LaunchedEffect(newest, refreshStart) {
        val start = refreshStart
        if (start != null && newest != null && newest >= start) { refreshStart = null; timedOut = false }
    }
    LaunchedEffect(refreshStart) {
        if (refreshStart != null) { delay(20_000); if (refreshStart != null) timedOut = true }
    }
    val refreshing = refreshStart != null
    var cycle by remember { mutableStateOf(0) }
    var detailCycle by remember { mutableStateOf(-1) }
    // Once the account page has delivered its data, the page that requests the recharge log is opened out of sight.
    LaunchedEffect(data != null, cycle, refreshing) {
        if (!launch.demo && data != null && !refreshing && detailCycle != cycle) {
            detailCycle = cycle
            delay(800)
            web?.loadUrl(PortalHooks.BALANCE_DETAIL)
        }
    }
    val showSite = !launch.demo && (data == null || timedOut || (refreshing && failed))

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        // The portal page stays alive (hidden) so the session and refreshes keep working.
        if (!launch.demo) {
            AndroidView(
                modifier = if (showSite) Modifier.fillMaxSize().statusBarsPadding() else Modifier.size(1.dp).alpha(0f),
                factory = { ctx -> PortalHooks.create(ctx, bridge).also { it.loadUrl(PortalHooks.HOME); web = it } },
            )
        }
        if (showSite) {
            BackHandler(enabled = web?.canGoBack() == true) { web?.goBack() }
            BasicText(
                if (data == null) "Sign in on my.te.eg. Your password goes only to my.te.eg." else "Sign in again on my.te.eg to refresh.",
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(C.Bg).padding(12.dp),
                style = TextStyle(fontSize = 11.sp3, color = C.Sec),
            )
        } else if (data != null) {
            BackHandler(enabled = tab != 0) { tab = 0 }
            val refresh = {
                if (refreshStart == null) {
                    timedOut = false
                    cycle += 1
                    refreshStart = System.currentTimeMillis()
                    web?.loadUrl(PortalHooks.HOME)
                }
                Unit
            }
            Box(Modifier.fillMaxSize().background(C.Bg)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally { it * dir / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir / 4 } + fadeOut()) using SizeTransform(clip = false)
                    },
                    label = "tabs",
                ) { page ->
                    when (page) {
                        0 -> HomeScreen(data, refreshing, refresh)
                        1 -> UsageScreen(data) { tab = 0 }
                        else -> Placeholder(if (page == 2) "Recharges" else "Account")
                    }
                }
                BottomPill(tab, { tab = it }, Modifier.align(Alignment.BottomCenter).offset(y = (-79).px))
            }
        }
    }
}

@Composable
private fun Placeholder(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        BasicText("$title is coming after v0.1", style = TextStyle(fontSize = 14.sp3, color = C.Sec))
    }
}
