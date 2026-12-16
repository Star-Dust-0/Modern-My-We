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
import androidx.compose.runtime.collectAsState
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
    val data = if (launch.demo) DemoData.line else parsed
    var web by remember { mutableStateOf<android.webkit.WebView?>(null) }
    val ready = data != null

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        // The portal page stays alive (hidden) so the session and refreshes keep working.
        if (!launch.demo) {
            AndroidView(
                modifier = if (ready) Modifier.size(1.dp).alpha(0f) else Modifier.fillMaxSize().statusBarsPadding(),
                factory = { ctx -> PortalHooks.create(ctx, bridge).also { it.loadUrl(PortalHooks.HOME); web = it } },
            )
        }
        if (!ready) {
            BackHandler(enabled = web?.canGoBack() == true) { web?.goBack() }
            BasicText(
                "Sign in on my.te.eg. Your password goes only to my.te.eg.",
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(C.Bg).padding(12.dp),
                style = TextStyle(fontSize = 11.sp3, color = C.Sec),
            )
        } else if (data != null) {
            BackHandler(enabled = tab != 0) { tab = 0 }
            val refresh = { bridge.clear(); web?.loadUrl(PortalHooks.HOME); Unit }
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
                        0 -> HomeScreen(data, refresh)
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
