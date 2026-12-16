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
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.foundation.clickable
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
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(C.White).statusBarsPadding()) {
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx -> PortalHooks.create(ctx, bridge).also { it.loadUrl(PortalHooks.HOME) } },
        )
        val last = items.takeLast(4).joinToString("\n") { "${it.status} ${it.method} ${android.net.Uri.parse(it.url).path}" }
        BasicText(
            "Share captured data (you choose where it goes)",
            Modifier.fillMaxWidth().clickable {
                val wanted = listOf("queryBalance", "queryRechargeLogCz", "queryFreeUnit", "getSubscribedOfferings", "getAssociatedLines")
                val text = StringBuilder()
                for (c in items) {
                    val path = android.net.Uri.parse(c.url).path.orEmpty()
                    if (wanted.any { path.endsWith(it) }) {
                        text.append("### ").append(c.method).append(' ').append(path).append(' ').append(c.status).append('\n')
                        text.append(c.body.take(60_000)).append("\n\n")
                    }
                    if (text.length > 220_000) break
                }
                val out = if (text.isEmpty()) "Nothing captured yet for the wanted calls." else text.toString()
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, out) }, "Share captured data"))
            }.background(C.BlueSoft).padding(12.dp),
            style = TextStyle(fontSize = 12.sp3, color = C.Blue),
        )
        BasicText(
            "Captured ${items.size} portal responses\n$last",
            Modifier.fillMaxWidth().background(C.Bg).padding(12.dp),
            style = TextStyle(fontSize = 11.sp3, color = C.Sec),
        )
    }
}
