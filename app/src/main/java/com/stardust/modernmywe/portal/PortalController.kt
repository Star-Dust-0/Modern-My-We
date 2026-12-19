package com.stardust.modernmywe.portal

import android.webkit.CookieManager
import android.util.Log
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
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

    /** The portal turned the sign-in down with a code it uses for a wrong number or password. */
    WrongCredentials,

    /** The portal turned the sign-in down for a reason the app cannot name. */
    Refused,

    /** The portal turned the sign-in down and showed its own sentence on the page. */
    Rejected,
}

sealed class PortalResult {
    /** The line data is on its way through [PortalBridge.responses]. */
    object Ready : PortalResult()

    /** The portal asked for the picture's code; [image] is the picture it is showing. */
    data class NeedsCaptcha(val image: ByteArray?) : PortalResult()

    /**
     * The page is asking which service the number belongs to before it will sign in - it does this
     * for a landline, where the same number can be a WE OneHome, a landline or home internet.
     * [options] are the page's own choices, in its own words and order.
     */
    data class NeedsServiceType(val options: List<String>) : PortalResult()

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

    private val _stage = MutableStateFlow(WorkStage.Idle)

    /** What the sign-in is doing right now, so the app can say it instead of looking stuck. */
    val stage: StateFlow<WorkStage> = _stage

    private fun stage(s: WorkStage) { _stage.value = s }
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

    /** What the portal said when it turned a sign-in down. */
    private data class Refusal(val kind: PortalError, val text: String? = null)

    /**
     * The portal's own answer to a sign-in attempt, read from the request the page sent itself.
     * Its codes are machine numbers; the screen only ever shows a sentence, so the code is kept in
     * the log and what travels on is the kind of refusal.
     */
    private fun loginError(items: List<Captured>): Refusal? {
        val last = items.lastOrNull { it.requestBody.contains("acctId") } ?: return null
        return try {
            val root = JSONObject(last.body)
            val header = root.optJSONObject("header")
            val no = header?.optString("errorNo").orEmpty()
            val ret = header?.optString("retCode").orEmpty()
            val msg = header?.optString("errorMsg").orEmpty()
            // The portal often sends an empty errorMsg and shows its own sentence on the page, so a
            // failure is only reported here when it is a real failure; the page's words are read by
            // the probe and win over this line.
            val failed = (no.isNotEmpty() && no != "0") || (ret.isNotEmpty() && ret != "0" && ret != "9999")
            if (!failed) return null
            android.util.Log.i("MMW", "portal refused the sign-in: errorNo=$no retCode=$ret")
            // The code travels with the sentence: it is the only thing that names the portal's own
            // reason, and the sentence alone ("Login timeout, please login again.") says nothing
            // about which check turned the sign-in down.
            val withCode = if (msg.isBlank()) msg else msg + " (" + no + ")"
            when {
                // The portal's own sentence is the best thing to show when it sent one.
                msg.isNotBlank() -> Refusal(PortalError.Rejected, withCode)
                // Codes in the portal's sign-in family mean the number or the password is wrong.
                // Only one of them has been seen in full (60301023110815001), so the family is
                // matched by its leading digits and everything else falls to the general sentence.
                no.startsWith("6030102311") -> Refusal(PortalError.WrongCredentials, "(" + no + ")")
                else -> Refusal(PortalError.Refused, "(" + no + ")")
            }
        } catch (e: Exception) {
            null
        }
    }

    /** True once the page itself sent a sign-in request; the app never builds one. */
    private fun submitted(items: List<Captured>): Boolean =
        items.any { it.url.contains("userAuthenticate") || it.url.contains("/auth/login") }

    /** The verification picture, waiting a moment for the page to put it up. */
    private suspend fun awaitCaptcha(state: JSONObject?): ByteArray? {
        var bytes = captchaBytes(state)
        if (bytes != null) return bytes
        waitFor(CAPTCHA_WAIT_MS) {
            bytes = captchaBytes(probe())
            bytes != null
        }
        if (bytes == null) android.util.Log.i("MMW", "captcha: nothing to draw after ${CAPTCHA_WAIT_MS} ms")
        return bytes
    }

    /** The verification picture: the page's own image, taken either from its data URL or its bytes. */
    private suspend fun captchaBytes(state: JSONObject?): ByteArray? {
        val dataUrl = state?.optString("img").orEmpty()
        android.util.Log.i("MMW", "captcha: img=${dataUrl.take(24)} url=${state?.optString("imgUrl").orEmpty().take(90)} bridge=${bridge.captcha.value?.size ?: 0}")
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
        bridge.captcha.value?.let { return it }
        // Last resort: fetch the page's own picture URL with the page's own cookies. The fetch is a
        // network call, so it runs off the main thread; on it, the request threw and the picture was
        // silently dropped.
        val url = state?.optString("imgUrl").orEmpty()
        if (url.startsWith("https://")) return withContext(Dispatchers.IO) { PortalHooks.fetchImage(url) }
        return null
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
    suspend fun signIn(
        number: String,
        password: String,
        serviceType: String? = null,
        lookForServiceTypes: Boolean = true,
    ): PortalResult {
        val w = awaitPage(PAGE_MS) ?: return PortalResult.Failed(PortalError.NoPage)
        bridge.clear()
        bridge.clearCaptcha()
        bridge.setFailed(false)

        // 1. The portal's own form. "Still loading" is not "the portal changed": the page is a large
        //    app on a phone connection, so this waits on the page's own signals with a real budget,
        //    and it only calls the portal changed once the form is there without the field we fill.
        if (!formReady()) {
            stage(WorkStage.LoadingPage)
            w.loadUrl(PortalHooks.HOME)
            awaitForm(FORM_WAIT_MS)
        }
        if (hasData()) {
            stage(WorkStage.Idle)
            return PortalResult.Ready
        }
        if (!formReady()) {
            stage(WorkStage.Idle)
            return PortalResult.Failed(if (bridge.failed.value) PortalError.Offline else PortalError.Slow)
        }
        if (number.isBlank() || password.isBlank()) {
            stage(WorkStage.Idle)
            return PortalResult.Failed(PortalError.MissingCredentials)
        }

        val out = withTimeoutOrNull(ATTEMPT_MS) {
            // 2. The number, on its own. The page decides from it whether it also needs the service
            //    type, so the number has to be in the field before that question is asked.
            stage(WorkStage.SigningIn)
            val typed = try { JSONObject(eval(LoginJs.setNumber(number))) } catch (e: Exception) { null }
            if (typed == null) return@withTimeoutOrNull PortalResult.Failed(PortalError.Slow)
            if (!typed.optBoolean("form")) {
                // A page that is gone is not a changed portal: only a form this app cannot fill is.
                val shape = try { JSONObject(eval(LoginJs.FORM)) } catch (e: Exception) { null }
                val otherForm = shape?.let { it.optBoolean("password") || it.optBoolean("button") } == true
                return@withTimeoutOrNull PortalResult.Failed(
                    when {
                        bridge.failed.value -> PortalError.Offline
                        otherForm -> PortalError.PortalChanged
                        else -> PortalError.Slow
                    },
                )
            }

            // 3. The service type, when the page offers one. Its own list is read, never guessed;
            //    without a choice the user is asked, and the same call comes back with it.
            // A mobile line's form has no service-type list, so the page is not asked for one: the
            // selector on a page left over from a landline would hand back that line's numbers.
            val offered = if (lookForServiceTypes) readServiceTypes() else emptyList()
            if (offered.isNotEmpty()) {
                if (serviceType == null) {
                    stage(WorkStage.Idle)
                    return@withTimeoutOrNull PortalResult.NeedsServiceType(offered)
                }
                val picked = try { JSONObject(eval(LoginJs.serviceChoose(serviceType))) } catch (e: Exception) { null }
                if (picked?.optBoolean("picked") != true) {
                    // The list can close between opening it and choosing: open it once more and choose
                    // again, instead of typing the password with no service type picked.
                    Log.i(TAG, "service type: the list closed before the choice landed; opening it again")
                    eval(LoginJs.SERVICE_OPEN)
                    delay(SETTLE_MS)
                    eval(LoginJs.serviceChoose(serviceType))
                }
                delay(SETTLE_MS)
            }

            // 4. The password, then the page's own button once the page has taken both values.
            stage(WorkStage.SigningIn)
            eval(LoginJs.setPassword(password))
            when (press(FORM_WAIT_MS)) {
                Press.NoButton -> {
                    // Same rule: no button at all on a page that still has the form is a changed
                    // portal; no button because the page died is a slow or dropped connection.
                    val shape = try { JSONObject(eval(LoginJs.FORM)) } catch (e: Exception) { null }
                    val otherForm = shape?.let { it.optBoolean("form") || it.optBoolean("password") } == true
                    return@withTimeoutOrNull PortalResult.Failed(
                        when {
                            bridge.failed.value -> PortalError.Offline
                            otherForm -> PortalError.PortalChanged
                            else -> PortalError.Slow
                        },
                    )
                }
                Press.NotEnabled -> return@withTimeoutOrNull PortalResult.Failed(PortalError.Slow)
                Press.Pressed -> Unit
            }
            stage(WorkStage.WaitingForPortal)
            val sent = waitFor(SUBMIT_WAIT_MS) {
                hasData() || bridge.failed.value || submitted(bridge.responses.value)
            }
            // A press the page swallowed leaves nothing on the wire; one more press is cheap and
            // is what a person would do, instead of sitting out the whole window.
            if (!sent && !hasData() && !bridge.failed.value) press(BUTTON_MS)
            awaitSignInResult()
        }
        stage(WorkStage.Idle)
        return out ?: PortalResult.Failed(PortalError.Slow)
    }

    private enum class Press { Pressed, NoButton, NotEnabled }

    /**
     * Presses the page's own Login button. The button stays disabled until the page has re-rendered
     * with the typed values, and a click on a disabled button is swallowed without a trace, so this
     * waits for it to become pressable and says what it found: a button that never comes up on a
     * slow page is a slow page, not a changed portal.
     */
    private suspend fun press(ms: Long): Press {
        var seen = false
        val ready = waitFor(ms) {
            val state = try { JSONObject(eval(LoginJs.BUTTON)) } catch (e: Exception) { null }
            if (state?.optBoolean("btn") == true) seen = true
            state?.optBoolean("enabled") == true
        }
        if (!ready) return if (seen) Press.NotEnabled else Press.NoButton
        val pressed = try { JSONObject(eval(LoginJs.PRESS)) } catch (e: Exception) { null }
        return if (pressed?.optBoolean("pressed") == true) Press.Pressed else Press.NotEnabled
    }

    /** Waits for the page's own form, on the page's own load signals. */
    private suspend fun awaitForm(ms: Long): Boolean = waitFor(ms) { formReady() || hasData() }

    /** Whether the portal's own form is on the page right now. */
    private suspend fun formReady(): Boolean =
        try { JSONObject(eval(LoginJs.FORM)).optBoolean("form") } catch (e: Exception) { false }

    /**
     * Types the number into the portal's own page and reports the service types it offers, as soon
     * as it offers them. The page is a large app on a phone connection, so this keeps listening
     * instead of deciding after one look, and it loads the page itself when it is not up yet.
     */
    suspend fun watchServiceTypes(number: String, onTypes: (List<String>) -> Unit): List<String> {
        val w = awaitPage(PAGE_MS) ?: return emptyList()
        if (!formReady()) {
            w.loadUrl(PortalHooks.HOME)
            if (!waitFor(STEP_MS) { formReady() }) {
                Log.i(TAG, "watch: the form never appeared")
                return emptyList()
            }
        }
        val typed = try { JSONObject(eval(LoginJs.setNumber(number))) } catch (e: Exception) { null }
        if (typed?.optBoolean("form") != true) {
            Log.i(TAG, "watch: no service-number input on the page")
            return emptyList()
        }
        val started = System.currentTimeMillis()
        var formSince = 0L
        while (System.currentTimeMillis() - started < SERVICE_WATCH_MS) {
            val options = readServiceTypes(WATCH_FIND_MS)
            if (options.isNotEmpty()) {
                Log.i(TAG, "watch: ${options.size} service types after ${System.currentTimeMillis() - started} ms")
                onTypes(options)
                return options
            }
            if (formSince == 0L && formReady()) formSince = System.currentTimeMillis()
            // A mobile line never gets a selector. Once the form has been up for a while without
            // one, this is answered - not still reading - so the card clears and he can sign in.
            if (formSince > 0 && System.currentTimeMillis() - formSince > SERVICE_NO_TYPE_MS) {
                Log.i(TAG, "watch: this line has no service type")
                onTypes(emptyList())
                return emptyList()
            }
            delay(WATCH_STEP_MS)
        }
        Log.i(TAG, "watch: the page offered no service types in $SERVICE_WATCH_MS ms")
        return emptyList()
    }

    /**
     * Opens the page's own service-type selector and reads the choices it offers, in its own words
     * and order. An empty list means the page did not ask - which is the normal case for a mobile
     * line, where the page shows no selector at all.
     */
    private suspend fun readServiceTypes(findMs: Long = SERVICE_FIND_MS): List<String> {
        // The page builds its form from the number, so its selector can arrive a moment after the
        // typing. One look straight after the number is what used to come back empty on a landline.
        val present = waitFor(findMs) {
            try { JSONObject(eval(LoginJs.SERVICE_FIND)).optBoolean("found") } catch (e: Exception) { false }
        }
        if (!present) return emptyList()
        var options = openAndReadServiceTypes()
        if (options.isEmpty()) {
            // A list that closed between the press and the read is opened once more.
            options = openAndReadServiceTypes()
        }
        return options
    }

    /** Opens the page's selector and reads the choices in its own words and order. */
    private suspend fun openAndReadServiceTypes(): List<String> {
        val opened = try { JSONObject(eval(LoginJs.SERVICE_OPEN)) } catch (e: Exception) { null }
        if (opened?.optBoolean("found") != true) return emptyList()
        var options: List<String> = emptyList()
        waitFor(SERVICE_MS) {
            options = try {
                val arr = JSONObject(eval(LoginJs.SERVICE_READ)).optJSONArray("options")
                (0 until (arr?.length() ?: 0)).map { arr!!.optString(it) }
            } catch (e: Exception) {
                emptyList()
            }
            options.isNotEmpty()
        }
        return options
    }

    /** Watches the page after the form was sent: data, an error line, or the picture's dialog. */
    private suspend fun awaitSignInResult(): PortalResult {
        var image: ByteArray? = null
        var failure: PortalError? = null
        var failureText: String? = null
        val settled = waitFor(SUBMIT_MS) {
            if (hasData()) return@waitFor true
            if (bridge.failed.value) return@waitFor true
            loginError(bridge.responses.value)?.let {
                failure = it.kind; failureText = it.text; return@waitFor true
            }
            val state = probe() ?: return@waitFor false
            if (state.optBoolean("modal")) {
                val bytes = awaitCaptcha(state)
                if (bytes != null) { image = bytes; return@waitFor true }
            }
            val shown = state.optString("err")
            if (shown.isNotBlank()) {
                failure = PortalError.Rejected; failureText = shown; return@waitFor true
            }
            false
        }
        if (hasData()) return PortalResult.Ready
        if (bridge.failed.value) return PortalResult.Failed(PortalError.Offline)
        image?.let { return PortalResult.NeedsCaptcha(it) }
        failure?.let { return PortalResult.Failed(it, failureText) }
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
            image = awaitCaptcha(probe())
            image != null
        }
        return image
    }

    /** Reloads the portal and waits for the data again. Used by pull-to-refresh. */
    suspend fun refresh(): Boolean {
        val w = web ?: return false
        bridge.clear()
        bridge.setFailed(false)
        // The sign-in form on screen means the session is gone: waiting for data that cannot come
        // would sit out the whole window before failing. Say so at once and let the caller sign in
        // again in the background.
        if (formReady()) return false
        // Otherwise the page is on the account already; reloading it asks the portal for its data again.
        w.reload()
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

    /** Opens one of the portal's own pages (forgot password, register, manage plan, recharge). */
    fun openRoute(url: String) { web?.loadUrl(url) }

    /** Reloads whatever the page is showing, for the embedded site's own reload control. */
    fun reload() { web?.reload() }

    /** Drops the portal's cookies. Used by "clear saved data" and by signing out. */
    fun clearCookies() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }

    companion object {
        private const val PAGE_MS = 8_000L
        /** The whole attempt. The portal's page is a large app and can take a while on a phone. */
        private const val ATTEMPT_MS = 90_000L
        private const val STEP_MS = 30_000L
        /** After the press: how long to wait for the page's own sign-in request to go out. */
        private const val SUBMIT_WAIT_MS = 10_000L
        /** After the press: how long to wait for the page to answer it. */
        private const val SUBMIT_MS = 40_000L
        private const val BUTTON_MS = 6_000L
        private const val SERVICE_MS = 3_000L

        /** How long the page may take to render its service-type selector after the number. */
        private const val SERVICE_FIND_MS = 8_000L

        /** How long the app keeps listening for that selector on a slow phone connection. */
        private const val SERVICE_WATCH_MS = 45_000L

        /** Inside the watch the selector is polled, so one look does not need the long budget. */
        private const val WATCH_FIND_MS = 3_000L
        private const val WATCH_STEP_MS = 2_000L

        /** How long a settled form may show no service-type selector before the line is a mobile. */
        private const val SERVICE_NO_TYPE_MS = 5_000L

        /** How long the app waits for the page's own verification picture. */
        private const val CAPTCHA_WAIT_MS = 12_000L

        /** How long the page may take to put its own form up on a slow phone connection. */
        private const val FORM_WAIT_MS = 90_000L

        private const val TAG = "MMW"
        private const val SETTLE_MS = 900L
        private const val CAPTCHA_MS = 6_000L
        private const val TICK_FLOOR_MS = 2_000L
    }
}

/** What the sign-in is doing, in the user's terms. */
enum class WorkStage { Idle, LoadingPage, ReadingTypes, SigningIn, WaitingForPortal }
