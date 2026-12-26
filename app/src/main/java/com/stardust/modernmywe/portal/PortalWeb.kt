package com.stardust.modernmywe.portal

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.ByteArrayInputStream
import java.net.URI

/** One response the portal's own page received. The body is kept in memory only. */
data class Captured(val method: String, val url: String, val status: Int, val body: String, val atMillis: Long, val requestBody: String = "")

/**
 * Receives the responses that the my.te.eg page itself gets. The page computes its own request
 * signature, so nothing here builds a request or knows a field name.
 */
class PortalBridge {
    private val _responses = MutableStateFlow<List<Captured>>(emptyList())
    val responses: StateFlow<List<Captured>> = _responses

    /**
     * Bumped on every page event and every captured response. The sign-in flow waits on this
     * instead of sleeping in a fixed loop: a change wakes it, and a quiet page just stays quiet.
     */
    private val _tick = MutableStateFlow(0L)
    val tick: StateFlow<Long> = _tick
    private fun bump() { _tick.update { it + 1L } }

    @JavascriptInterface
    fun onResponse(method: String, url: String, status: Int, body: String, requestBody: String) {
        val item = Captured(method, url, status, body.take(MAX_BODY), System.currentTimeMillis(), requestBody.take(20_000))
        _responses.update { (it + item).takeLast(MAX_KEPT) }
        bump()
    }

    fun clear() { _responses.value = emptyList() }

    fun onPageStarted() { setLoading(true); bump() }
    fun onPageFinished() { setLoading(false); bump() }

    private val _loading = MutableStateFlow(false)
    /** True while the embedded page is still loading, so the bar over it can say so. */
    val loading: StateFlow<Boolean> = _loading
    fun setLoading(v: Boolean) { if (_loading.value != v) _loading.value = v }

    private val _failed = MutableStateFlow(false)
    /** True when the last main-frame page load failed, so the app can offer a retry instead of waiting. */
    val failed: StateFlow<Boolean> = _failed
    fun setFailed(v: Boolean) { _failed.value = v; bump() }

    // The verification image the page asked for, captured on its way in so the app can draw it
    // in its own card. It is one picture, never a page, and it is dropped when a login finishes.
    private val _captcha = MutableStateFlow<ByteArray?>(null)
    val captcha: StateFlow<ByteArray?> = _captcha
    fun setCaptcha(bytes: ByteArray) { _captcha.value = bytes; bump() }
    fun clearCaptcha() { _captcha.value = null }

    companion object {
        const val NAME = "WePortalBridge"
        private const val MAX_BODY = 2_000_000
        private const val MAX_KEPT = 200
    }
}

object PortalHooks {
    const val HOME = "https://my.te.eg/"
    /** Read-only page that requests the recharge log itself. Never the recharge or payment pages. */
    const val BALANCE_DETAIL = "https://my.te.eg/echannel/?dl=1#/balance-detail"
    /** The portal's own pages the app's buttons open. Read-only or the portal's own forms. */
    const val FORGOT_PASSWORD = "https://my.te.eg/echannel/#/forget-password"
    const val REGISTER = "https://my.te.eg/echannel/#/register"
    const val MANAGE_PLAN = "https://my.te.eg/echannel/#/manage-plan"
    const val RECHARGE = "https://my.te.eg/echannel/#/recharge"
    /** Android WebView user agent the portal is known to accept (confirmed by the portal recon). */
    const val USER_AGENT = "Mozilla/5.0 (Linux; Android 13; SM-A536B Build/TP1A.220624.014; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/120.0.0.0 Mobile Safari/537.36"
    val ALLOWED_HOSTS = setOf("my.te.eg", "captcha.te.eg")
    private const val ORIGIN = "https://my.te.eg"

    /** Reports every XHR / fetch response whose URL is on the portal's service API. Read only. */
    val SCRIPT = """
(function () {
  if (window.__weHooked) return; window.__weHooked = true;
  var B = window.${PortalBridge.NAME};
  function interesting(u) { return typeof u === 'string' && u.indexOf('/echannel/service/') !== -1; }
  var open = XMLHttpRequest.prototype.open, send = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.open = function (m, u) { this.__we = { m: m, u: String(u) }; return open.apply(this, arguments); };
  XMLHttpRequest.prototype.send = function (rb) {
    var x = this;
    x.addEventListener('loadend', function () {
      try {
        if (x.__we && interesting(x.__we.u) && (x.responseType === '' || x.responseType === 'text')) {
          B.onResponse(x.__we.m, new URL(x.__we.u, location.href).href, x.status, x.responseText || '', typeof rb === 'string' ? rb : '');
        }
      } catch (e) {}
    });
    return send.apply(this, arguments);
  };
  var f = window.fetch;
  if (f) window.fetch = function (input, init) {
    var url = typeof input === 'string' ? input : (input && input.url) || '';
    var method = (init && init.method) || (input && input.method) || 'GET';
    return f.apply(this, arguments).then(function (r) {
      try { if (interesting(url)) r.clone().text().then(function (t) { B.onResponse(method, new URL(url, location.href).href, r.status, t, (init && typeof init.body === 'string') ? init.body : ''); }); } catch (e) {}
      return r;
    });
  };
})();
""".trimIndent()

    /**
     * Only HTTPS URLs on the portal's own hosts are allowed. Anything else - plain HTTP, a
     * malformed URL, a look-alike host such as `my.te.eg.example.com`, a host reached through
     * embedded credentials or a non-default port - is refused, so no cookie can ever be attached
     * to a request the portal did not make itself.
     */
    fun isAllowed(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri: URI = try { URI(url) } catch (e: Exception) { return false }
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (uri.userInfo != null) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host ?: return false
        return host.lowercase() in ALLOWED_HOSTS
    }

    /** The verification picture is the one thing the app takes off the page and draws itself. */
    private fun isCaptchaImage(url: String): Boolean {
        val u = url.lowercase()
        if (u.startsWith("data:") || u.startsWith("blob:")) return false
        if (u.endsWith(".js") || u.endsWith(".css")) return false
        // The portal's own picture endpoint is a service path, not a .png: the word in the URL is
        // what identifies it, and the response's own content type decides whether it is a picture.
        return u.contains("captcha") || u.contains("verifycode") || u.contains("imgcode") || u.contains("kaptcha")
    }

    /**
     * Fetches the page's own picture with the page's own cookies, for the case where the WebView
     * gets it in a way the app cannot see (a blob, or a request that never reaches the interceptor).
     */
    fun fetchImage(url: String): ByteArray? = try {
        // The allowlist is checked here too: this opens its own connection, so without the check a
        // URL from the page could send the session cookie to a host the app never agreed to.
        if (!isAllowed(url)) null else fetchAllowed(url)
    } catch (e: Exception) {
        null
    }

    private fun fetchAllowed(url: String): ByteArray? {
        var conn: java.net.HttpURLConnection? = null
        return try {
            conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            // A redirect would carry the cookie to wherever it points, so this connection never follows one.
            conn.instanceFollowRedirects = false
            CookieManager.getInstance().getCookie(url)?.let { conn.setRequestProperty("Cookie", it) }
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Referer", HOME)
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val code = conn.responseCode
            val type = conn.contentType?.lowercase().orEmpty()
            if (code != 200 || !type.startsWith("image")) return null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isNotEmpty()) bytes else null
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface", "RequiresFeature")
    fun create(context: Context, bridge: PortalBridge): WebView {
        val wv = WebView(context)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.settings.userAgentString = USER_AGENT
        wv.settings.allowFileAccess = false
        wv.settings.allowContentAccess = false
        wv.settings.allowFileAccessFromFileURLs = false
        wv.settings.allowUniversalAccessFromFileURLs = false
        wv.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        CookieManager.getInstance().setAcceptCookie(true)
        // The portal signs in on its own origin only; a third-party cookie would follow the page
        // onto a host this app does not control, so it stays off.
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, false)
        wv.addJavascriptInterface(bridge, PortalBridge.NAME)
        val docStart = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
        if (docStart) WebViewCompat.addDocumentStartJavaScript(wv, SCRIPT, setOf(ORIGIN))
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                !isAllowed(request.url.toString())

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val url = request.url.toString()
                // The allowlist is checked first: only a URL on the portal's own HTTPS hosts may be
                // fetched here, so the session cookie is never sent anywhere else.
                if (!isAllowed(url)) return null
                if (!isCaptchaImage(url)) return null
                // Only a plain picture request is taken here. The page also talks to its picture
                // service with its own script requests, and those must reach the network
                // untouched: answering one of those from here drops the headers the browser's
                // own cross-origin checks need, and the page then draws nothing at all.
                if (request.method != "GET") return null
                var conn: java.net.HttpURLConnection? = null
                return try {
                    conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                    conn.instanceFollowRedirects = false
                    CookieManager.getInstance().getCookie(url)?.let { conn.setRequestProperty("Cookie", it) }
                    conn.setRequestProperty("User-Agent", USER_AGENT)
                    conn.setRequestProperty("Referer", HOME)
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    conn.connect()
                    if (conn.responseCode != 200) return null
                    val mime = conn.contentType?.substringBefore(';')?.trim().orEmpty().ifEmpty { "image/png" }
                    val bytes = conn.inputStream.use { it.readBytes() }
                    if (bytes.isEmpty() || bytes.size > 512_000) return null
                    bridge.setCaptcha(bytes)
                    // The answer carries the cross-origin headers the page's own script needs, so
                    // taking the picture here cannot break the page that asked for it.
                    WebResourceResponse(
                        mime, null, 200, "OK",
                        mapOf(
                            "Access-Control-Allow-Origin" to ORIGIN,
                            "Access-Control-Allow-Credentials" to "true",
                        ),
                        ByteArrayInputStream(bytes),
                    )
                } catch (e: Exception) {
                    null
                } finally {
                    conn?.disconnect()
                }
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                if (request.isForMainFrame) bridge.setFailed(true)
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                // A main-frame 4xx/5xx arrives as a finished page, not as a network error, so the
                // app has to be told here or it would wait for data that is never coming.
                if (request.isForMainFrame) bridge.setFailed(true)
            }

            override fun onPageFinished(view: WebView, url: String?) {
                bridge.onPageFinished()
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                bridge.setFailed(false)
                bridge.onPageStarted()
                // Injected on every page as well as at document start: the hook guards itself with
                // __weHooked, and a document-start script that does not apply to a frame leaves the
                // app blind to every response the page receives - which reads as a sign-in that
                // never answers.
                if (isAllowed(url)) view.evaluateJavascript(SCRIPT, null)
            }
        }
        return wv
    }

    /** Releases the page, the bridge and the native view. Called when the app leaves composition. */
    fun dispose(web: WebView?) {
        if (web == null) return
        try { web.stopLoading() } catch (t: Throwable) { }
        try { web.loadUrl("about:blank") } catch (t: Throwable) { }
        try { web.removeJavascriptInterface(PortalBridge.NAME) } catch (t: Throwable) { }
        try { (web.parent as? ViewGroup)?.removeView(web) } catch (t: Throwable) { }
        try { web.removeAllViews() } catch (t: Throwable) { }
        try { web.destroy() } catch (t: Throwable) { }
    }
}

/** Reads back the plain result of a script the page ran. */
object Js {
    /** evaluateJavascript wraps a returned string in a JSON string literal. Unwrap it once. */
    fun decode(raw: String?): String {
        if (raw == null || raw == "null" || raw.isEmpty()) return ""
        return try {
            val v = org.json.JSONTokener(raw).nextValue()
            if (v is String) v else v.toString()
        } catch (e: Exception) {
            raw
        }
    }
}
