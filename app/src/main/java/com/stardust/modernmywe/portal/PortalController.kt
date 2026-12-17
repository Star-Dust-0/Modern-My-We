package com.stardust.modernmywe.portal

import android.webkit.CookieManager
import android.webkit.WebView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import kotlin.coroutines.resume

/** What one attempt at the portal ended in. */
/** Why an attempt at the portal did not end in data. */
enum class PortalError {
    NoPage,
    Offline,
    NoAnswer,
    Slow,
    CodeNotAccepted,
    MissingCredentials,
    PortalChanged,
    Rejected,
}

sealed class PortalResult {
    /** The line data is on its way through [PortalBridge.responses]. */
    object Ready : PortalResult()

    /** The portal asked for the picture's code; [image] is the picture it is showing. */
    data class NeedsCaptcha(val image: ByteArray?) : PortalResult()

    /** Something the user has to act on. The screen turns the reason into words in their language. */
    data class Failed(val error: PortalError, val detail: String? = null) : PortalResult()
}

/**
 * Everything the app does with the portal's WebView: loading the page, typing into it, pressing its
 * buttons, reading back what it shows, and asking for the recharge log.
 *
 * The page builds and signs its own requests. Nothing here knows a service path or a field name of
 * the service API, and nothing here builds a request of its own.
 *
 * The flow is event driven: it waits on [PortalBridge.tick], which the bridge bumps on every page
 * event and every captured response, and each wait carries one cancellable timeout.
 */
class PortalController(private val bridge: PortalBridge) {
    private var web: WebView? = null
    private val attached = MutableStateFlow(false)

    fun attach(view: WebView) { web = view; attached.value = true }

    fun detach(view: WebView) {
        if (web === view) { web = null; attached.value = false }
    }

    /** The page is built with the first frame, so a sign-in can start a moment before it exists. */
    private suspend fun awaitPage(ms: Long): WebView? {
        web?.let { return it }
        withTimeoutOrNull(ms) { attached.first { it } }
        return web
    }

    fun hasPage(): Boolean = web != null

    fun hasData(): Boolean = hasData(bridge.responses.value)

    private fun hasData(items: List<Captured>): Boolean =
        items.any { it.url.contains("queryFreeUnit") } && items.any { it.url.contains("queryBalance") }

    // ---- talking to the page -------------------------------------------------------------

    private suspend fun eval(script: String): String {
        val w = web ?: return ""
        return suspendCancellableCoroutine { cont ->
            w.evaluateJavascript(script) { raw -> if (cont.isActive) cont.resume(Js.decode(raw)) }
        }
    }

    private suspend fun probe(): JSONObject? = try { JSONObject(eval(LoginJs.PROBE)) } catch (e: Exception) { null }

    /** The portal's own answer to a sign-in attempt, read from the request the page sent itself. */
    private fun loginError(items: List<Captured>): String? {
        val last = items.lastOrNull { it.requestBody.contains("acctId") } ?: return null
        return try {
            val header = JSONObject(last.body).optJSONObject("header")
            val no = header?.optString("errorNo").orEmpty()
            val msg = header?.optString("errorMsg").orEmpty()
            if (no.isNotEmpty() && no != "0") msg.ifBlank { "Sign in failed ($no)" } else null
        } catch (e: Exception) {
            null
        }
    }

    /** The verification picture: the page's own image, taken either from its data URL or its bytes. */
    private fun captchaBytes(state: JSONObject?): ByteArray? {
        val dataUrl = state?.optString("img").orEmpty()
        if (dataUrl.startsWith("data:image")) {
            val comma = dataUrl.indexOf(',')
            if (comma > 0) {
                return try {
                    android.util.Base64.decode(dataUrl.substring(comma + 1), android.util.Base64.DEFAULT)
                } catch (e: Exception) {
                    null
                }
            }
        }
        return bridge.captcha.value
    }

    /**
     * Re-checks [predicate] on every page event or captured response until it holds or [ms] passes.
     * The two-second floor is only a safety net for a change the page makes without telling us.
     */
    private suspend fun waitFor(ms: Long, predicate: suspend () -> Boolean): Boolean =
        withTimeoutOrNull(ms) {
            while (!predicate()) {
                val at = bridge.tick.value
                withTimeoutOrNull(TICK_FLOOR_MS) { bridge.tick.first { it != at } }
            }
            true
        } ?: false

    // ---- signing in ----------------------------------------------------------------------

    /**
     * Opens the portal, signs in with the page's own form, and reports what happened. A live
     * session answers with data straight away; an expired one shows the form, which is filled here.
     */
    suspend fun signIn(number: String, password: String): PortalResult {
        val w = awaitPage(PAGE_MS) ?: return PortalResult.Failed(PortalError.NoPage)
        bridge.clear()
        bridge.clearCaptcha()
        bridge.setFailed(false)
        w.loadUrl(PortalHooks.HOME)
        val out = withTimeoutOrNull(ATTEMPT_MS) {
            val settled = waitFor(STEP_MS) {
                hasData() || bridge.failed.value || (probe()?.optBoolean("inputs") == true)
            }
            if (hasData()) return@withTimeoutOrNull PortalResult.Ready
            if (bridge.failed.value) return@withTimeoutOrNull PortalResult.Failed(PortalError.Offline)
            if (!settled) return@withTimeoutOrNull PortalResult.Failed(PortalError.NoAnswer)
            if (number.isBlank() || password.isBlank()) return@withTimeoutOrNull PortalResult.Failed(PortalError.MissingCredentials)
            val filled = try { JSONObject(eval(LoginJs.fill(number, password))) } catch (e: Exception) { null }
            if (filled != null && !filled.optBoolean("form")) return@withTimeoutOrNull PortalResult.Failed(PortalError.PortalChanged)
            awaitSignInResult()
        }
        return out ?: PortalResult.Failed(PortalError.Slow)
    }

    /** Watches the page after the form was sent: data, an error line, or the picture's dialog. */
    private suspend fun awaitSignInResult(): PortalResult {
        var image: ByteArray? = null
        var failure: String? = null
        val settled = waitFor(STEP_MS) {
            if (hasData()) return@waitFor true
            if (bridge.failed.value) return@waitFor true
            loginError(bridge.responses.value)?.let { failure = it; return@waitFor true }
            val state = probe() ?: return@waitFor false
            if (state.optBoolean("modal")) {
                val bytes = captchaBytes(state)
                if (bytes != null) { image = bytes; return@waitFor true }
            }
            val shown = state.optString("err")
            if (shown.isNotBlank()) { failure = shown; return@waitFor true }
            false
        }
        if (hasData()) return PortalResult.Ready
        if (bridge.failed.value) return PortalResult.Failed(PortalError.Offline)
        image?.let { return PortalResult.NeedsCaptcha(it) }
        failure?.let { return PortalResult.Failed(PortalError.Rejected, it) }
        return PortalResult.Failed(if (settled) PortalError.CodeNotAccepted else PortalError.Slow)
    }

    /** Types the code the user read into the page's own dialog and confirms it. */
    suspend fun submitCaptcha(code: String): PortalResult {
        if (web == null) return PortalResult.Failed(PortalError.NoPage)
        eval(LoginJs.submitCaptcha(code))
        val out = withTimeoutOrNull(STEP_MS) { awaitSignInResult() } ?: PortalResult.Failed(PortalError.Slow)
        if (out is PortalResult.Ready) return out
        // The portal keeps its dialog open on a wrong code, so ask it for a fresh picture.
        val fresh = refreshCaptcha()
        if (fresh != null) return PortalResult.NeedsCaptcha(fresh)
        return out
    }

    /** Asks the page for a new picture, using whatever refresh control it offers. */
    suspend fun refreshCaptcha(): ByteArray? {
        if (web == null) return null
        bridge.clearCaptcha()
        eval(LoginJs.REFRESH)
        var image: ByteArray? = null
        waitFor(CAPTCHA_MS) {
            image = captchaBytes(probe())
            image != null
        }
        return image
    }

    /** Reloads the portal and waits for the data again. Used by pull-to-refresh. */
    suspend fun refresh(): Boolean {
        val w = web ?: return false
        bridge.clear()
        bridge.setFailed(false)
        w.loadUrl(PortalHooks.HOME)
        return waitFor(STEP_MS) { hasData() || bridge.failed.value } && hasData()
    }

    /** Opens the read-only page that asks the portal for the recharge log itself. */
    suspend fun loadRechargeLog() {
        val w = web ?: return
        w.loadUrl(PortalHooks.BALANCE_DETAIL)
        waitFor(STEP_MS) { bridge.responses.value.any { it.url.contains("queryRechargeLogCz") } }
    }

    /** Shows the portal itself, for a sign-in the app's own form could not drive. */
    fun openSite() { web?.loadUrl(PortalHooks.HOME) }

    /** Drops the portal's cookies. Used by "clear saved data" and by signing out. */
    fun clearCookies() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }

    companion object {
        private const val PAGE_MS = 8_000L
        private const val ATTEMPT_MS = 45_000L
        private const val STEP_MS = 25_000L
        private const val CAPTCHA_MS = 6_000L
        private const val TICK_FLOOR_MS = 2_000L

    }
}
