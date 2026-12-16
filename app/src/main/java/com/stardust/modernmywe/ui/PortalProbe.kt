package com.stardust.modernmywe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.stardust.modernmywe.portal.PortalBridge
import com.stardust.modernmywe.portal.PortalHooks

/**
 * Debug only. Shows my.te.eg in a WebView so the page can sign itself in and sign its own requests,
 * and lists the paths of the responses the hook captured (no bodies on screen).
 */
@Composable
fun PortalProbe() {
    val bridge = remember { PortalBridge() }
    val items by bridge.responses.collectAsState()
    Column(Modifier.fillMaxSize().background(C.White).statusBarsPadding()) {
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx -> PortalHooks.create(ctx, bridge).also { it.loadUrl(PortalHooks.HOME) } },
        )
        val last = items.takeLast(4).joinToString("\n") { "${it.status} ${it.method} ${android.net.Uri.parse(it.url).path}" }
        BasicText(
            "Captured ${items.size} portal responses\n$last",
            Modifier.fillMaxWidth().background(C.Bg).padding(12.dp),
            style = TextStyle(fontSize = 11.sp3, color = C.Sec),
        )
    }
}
