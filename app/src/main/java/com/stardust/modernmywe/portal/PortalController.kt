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

    /** The list [hasData] last looked at, so a burst of page events reads the answers once. */
    private var checked: List<Captured>? = null
    private var checkedResult = false

    /**
     * Whether the portal has answered with the account's own data.
     *
     * A landline or a postpaid account may never send queryFreeUnit, so any of the account's own
     * answers counts: waiting for a pair that will not come is the old stall. But an answer only
     * counts when the portal accepted it. A pre-login response with a non-200 status, or a body
     * whose header carries a retCode other than "0", is a refusal - reading it as data is what
     * made the first tap of a sign-in bounce straight back to the form.
     *
     * The parser decides, so this can never call something data that the app cannot then show.
     */
    private fun hasData(items: List<Captured>): Boolean {
        if (items === checked) return checkedResult
        val result = PortalParser.hasData(items)
        checked = items
        checkedResult = result
        return result
    }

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
        //
        //    A load already in flight is waited for, not replaced. Loading the dashboard a second
        //    time aborted the page's own first load, and that is what swallowed the first tap: the
        //    session the page had just made was thrown away with the page.
        if (!formReady()) {
            stage(WorkStage.LoadingPage)
            val here = w.url.orEmpty()
            val loadingOnPortal = bridge.loading.value && !bridge.failed.value && here.startsWith(PORTAL_ORIGIN)
            if (loadingOnPortal) {
                if (!awaitForm(FORM_WAIT_MS)) {
                    // Still no form after the page's own load settled: start it over once.
                    w.loadUrl(PortalHooks.HOME)
                    awaitForm(FORM_WAIT_MS)
                }
            } else {
                w.loadUrl(PortalHooks.HOME)
                awaitForm(FORM_WAIT_MS)
            }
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
            var typed = try { JSONObject(eval(LoginJs.setNumber(number))) } catch (e: Exception) { null }
            // A value the page did not take (a field React had not wired up yet) is typed once more
            // instead of being pressed into a form that is still empty.
            if (typed?.optBoolean("ok") != true && typed?.optBoolean("form") == true) {
                delay(TYPE_RETRY_MS)
                typed = try { JSONObject(eval(LoginJs.setNumber(number))) } catch (e: Exception) { null }
            }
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
            var typedPassword = try { JSONObject(eval(LoginJs.setPassword(password))) } catch (e: Exception) { null }
            if (typedPassword?.optBoolean("ok") != true && typedPassword?.optBoolean("form") == true) {
                delay(TYPE_RETRY_MS)
                typedPassword = try { JSONObject(eval(LoginJs.setPassword(password))) } catch (e: Exception) { null }
            }
            // A short breath after typing, so Ant Design has re-rendered its form state before the
            // click: a click on the state before it lands is swallowed and ends in a timeout.
            delay(TYPE_SETTLE_MS)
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
     * The service types the portal's own page offers for this number, in its own words and order.
     *
     * Only ever asked for a landline: a mobile's form has no such list at all, and asking anyway is
     * what once put a line picker's numbers in the sheet. An empty list means the page offered none,
     * and the sign-in then carries on with the number alone. Nothing is guessed and nothing is
     * hardcoded: the page owns its own list.
     */
    suspend fun serviceTypesFor(number: String): List<String> {
        val w = awaitPage(PAGE_MS) ?: return emptyList()
        if (!formReady()) {
            w.loadUrl(PortalHooks.HOME)
            if (!waitFor(FORM_WAIT_MS) { formReady() }) {
                Log.i(TAG, "service types: the sign-in form never appeared")
                return emptyList()
            }
        }
        val typed = try { JSONObject(eval(LoginJs.setNumber(number))) } catch (e: Exception) { null }
        if (typed?.optBoolean("form") != true) {
            Log.i(TAG, "service types: the page has no service-number field")
            return emptyList()
        }
        val options = readServiceTypes()
        Log.i(TAG, "service types: ${options.size} offered for the number")
        return options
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
        if (hasData()) {
            // The balance can land a fraction of a second before the usage tabs. Handing the screen
            // over that early is what flashed "the portal returned no usage for this line" on a
            // mobile line; this gives the usage answer its moment before the app calls it missing.
            awaitFreeUnit(FREE_UNIT_GRACE_MS)
            return PortalResult.Ready
        }
        if (bridge.failed.value) return PortalResult.Failed(PortalError.Offline)
        image?.let { return PortalResult.NeedsCaptcha(it) }
        failure?.let { return PortalResult.Failed(it, failureText) }
        return PortalResult.Failed(if (settled) PortalError.CodeNotAccepted else PortalError.Slow)
    }

    /**
     * Waits for the usage tabs' own answer, unless it is already in, for at most [ms]. A postpaid or
     * a landline never sends one, so this can only ever cost that short wait, never a stall.
     */
    private suspend fun awaitFreeUnit(ms: Long) {
        if (bridge.responses.value.any { it.url.contains(FREE_UNIT_PATH) }) return
        withTimeoutOrNull(ms) { bridge.responses.first { list -> list.any { it.url.contains(FREE_UNIT_PATH) } } }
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
        // The page may be sitting on one of its own sub-routes (the recharge log, a plan page, the
        // recharge page). Reloading that route never asks for the dashboard's data, so the app
        // pulled a page that could not answer and fell back to a full sign-in. Load the dashboard.
        val here = w.url.orEmpty()
        val onSubRoute = SUB_ROUTES.any { here.contains(it) }
        if (onSubRoute) w.loadUrl(PortalHooks.HOME) else w.reload()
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
        /** The portal's own sub-routes, whose page never carries the dashboard's answers. */
        private val SUB_ROUTES = listOf("balance-detail", "manage-plan", "recharge", "offers", "invoice")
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
        private const val SERVICE_FIND_MS = 10_000L

        /** How long the app waits for the page's own verification picture. */
        private const val CAPTCHA_WAIT_MS = 12_000L

        /** How long the page may take to put its own form up on a slow phone connection. */
        private const val FORM_WAIT_MS = 90_000L

        /** The portal's own origin, as the allowlist in [PortalHooks] spells it. */
        private const val PORTAL_ORIGIN = "https://my.te.eg"

        /** The path whose answer carries the usage tabs. */
        private const val FREE_UNIT_PATH = "queryFreeUnit"

        /** How long the usage tabs get after the rest of the account data has arrived. */
        private const val FREE_UNIT_GRACE_MS = 1_500L

        /** A field the page did not take on the first try is typed again after this. */
        private const val TYPE_RETRY_MS = 200L

        /** A breath after the password, so the page re-renders before its button is pressed. */
        private const val TYPE_SETTLE_MS = 150L

        private const val TAG = "MMW"
        private const val SETTLE_MS = 900L
        private const val CAPTCHA_MS = 6_000L
        private const val TICK_FLOOR_MS = 2_000L
    }
}

/** What the sign-in is doing, in the user's terms. */
enum class WorkStage { Idle, LoadingPage, ReadingTypes, SigningIn, WaitingForPortal }
