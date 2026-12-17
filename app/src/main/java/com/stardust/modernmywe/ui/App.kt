package com.stardust.modernmywe.ui

import android.widget.Toast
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.demo.Demos
import com.stardust.modernmywe.portal.Captured
import com.stardust.modernmywe.portal.Js
import com.stardust.modernmywe.portal.LoginJs
import com.stardust.modernmywe.portal.PortalBridge
import com.stardust.modernmywe.portal.PortalHooks
import com.stardust.modernmywe.portal.PortalParser
import com.stardust.modernmywe.security.Unlock
import com.stardust.modernmywe.security.Vault
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume

/** Debug-only start options so screens can be captured without a live account. */
data class Launch(val demo: Boolean = false, val screen: String = "")

private enum class Phase { Locked, Login, Working, Ready }

/** The line number and password, held in memory only after the phone unlocked them. */
private class Creds(val number: String, val password: String) {
    fun toJson(): String = JSONObject().put("n", number).put("p", password).toString()

    companion object {
        fun from(json: String): Creds? = try {
            val o = JSONObject(json)
            val n = o.optString("n")
            val p = o.optString("p")
            if (n.isBlank() || p.isBlank()) null else Creds(n, p)
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * The portal signs in and signs its own requests inside a WebView. The app types into the portal's
 * own sign-in page, reads the responses the page receives, and draws everything natively.
 *
 * The saved sign-in is sealed with a keystore key that needs the owner's fingerprint, so the app
 * can only sign in again after the phone recognised them.
 */
@Composable
fun App(launch: Launch) {
    val ctx = LocalContext.current
    val activity = ctx as? FragmentActivity
    val bridge = remember { PortalBridge() }
    val items by bridge.responses.collectAsState()
    val interceptedCaptcha by bridge.captcha.collectAsState()
    val parsed = remember(items) { PortalParser.parse(items) }
    var lastData by remember { mutableStateOf<LineData?>(null) }
    LaunchedEffect(parsed) { if (parsed != null) lastData = parsed }

    val demoLogin = launch.demo && (launch.screen == "login" || launch.screen == "login_error")
    val demoUnlock = launch.demo && launch.screen == "unlock"

    var phase by remember {
        mutableStateOf(
            when {
                demoLogin -> Phase.Login
                demoUnlock -> Phase.Locked
                launch.demo -> Phase.Ready
                else -> Phase.Locked
            },
        )
    }
    var number by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var error by remember {
        mutableStateOf<String?>(if (launch.screen == "login_error") "The verification code is not correct. Enter the new one." else null)
    }
    var busy by remember { mutableStateOf(false) }
    var captcha by remember { mutableStateOf<ByteArray?>(if (demoLogin) Demos.captcha() else null) }
    var attempt by remember { mutableStateOf(0) }
    var codeAttempt by remember { mutableStateOf(0) }
    var needSave by remember { mutableStateOf(false) }
    var web by remember { mutableStateOf<android.webkit.WebView?>(null) }
    var tab by rememberSaveable { mutableStateOf(if (launch.screen == "usage") 1 else 0) }
    var showSite by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var detailCycle by remember { mutableStateOf(-1) }
    var cycle by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    val data = if (launch.demo) Demos.line() else (parsed ?: lastData)

    // ---- helpers -------------------------------------------------------------------------

    suspend fun eval(w: android.webkit.WebView, script: String): String =
        suspendCancellableCoroutine { cont ->
            w.evaluateJavascript(script) { raw -> if (cont.isActive) cont.resume(Js.decode(raw)) }
        }

    suspend fun probe(w: android.webkit.WebView): JSONObject? =
        try { JSONObject(eval(w, LoginJs.PROBE)) } catch (e: Exception) { null }

    fun hasData(): Boolean {
        val list = bridge.responses.value
        return list.any { it.url.contains("queryFreeUnit") } && list.any { it.url.contains("queryBalance") }
    }

    /** The portal's own answer to a sign-in attempt, read from the request the page sent itself. */
    fun loginError(list: List<Captured>): String? {
        val last = list.lastOrNull { it.requestBody.contains("acctId") } ?: return null
        return try {
            val o = JSONObject(last.body)
            val h = o.optJSONObject("header")
            val no = h?.optString("errorNo").orEmpty()
            val msg = h?.optString("errorMsg").orEmpty()
            if (no.isNotEmpty() && no != "0") msg.ifBlank { "Sign in failed ($no)" } else null
        } catch (e: Exception) {
            null
        }
    }

    /** The verification picture: the page's own image, taken either from its data URL or its bytes. */
    fun captchaFrom(o: JSONObject?): ByteArray? {
        val dataUrl = o?.optString("img").orEmpty()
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
        return interceptedCaptcha
    }

    fun saveCreds(c: Creds) {
        val act = activity
        if (act == null || !Unlock.available(ctx)) {
            note = "Fingerprint unlock is off on this phone, so the sign-in was not saved."
            return
        }
        val cipher = try {
            Vault.encryptCipher()
        } catch (e: Exception) {
            note = "The sign-in could not be saved."
            return
        }
        Unlock.prompt(
            act, cipher, "Save this line", "Unlock to save your sign-in on this phone",
            onOk = { ok ->
                runCatching { Vault.store(ctx, ok, c.toJson()) }
                    .onFailure { note = "The sign-in could not be saved." }
            },
            onFail = { note = "Not saved. You can sign in again next time." },
        )
    }

    fun startUnlock() {
        val act = activity ?: return
        phase = Phase.Locked
        busy = true
        error = null
        val cipher = try {
            Vault.decryptCipher(ctx)
        } catch (e: android.security.keystore.KeyPermanentlyInvalidatedException) {
            Vault.wipe(ctx)
            busy = false
            phase = Phase.Login
            error = "Your fingerprints changed, so the saved sign-in was cleared. Sign in again."
            return
        } catch (e: Exception) {
            Vault.wipe(ctx)
            busy = false
            phase = Phase.Login
            error = "The saved sign-in could not be unlocked. Sign in again."
            return
        }
        Unlock.prompt(
            act, cipher, "Unlock My We", "Fingerprint to open your line",
            onOk = { ok ->
                val c = try { Creds.from(Vault.read(ctx, ok)) } catch (e: Exception) { null }
                if (c == null) {
                    Vault.wipe(ctx)
                    busy = false
                    phase = Phase.Login
                    error = "The saved sign-in could not be read. Sign in again."
                } else {
                    number = c.number
                    password = c.password
                    needSave = false
                    busy = false
                    phase = Phase.Working
                    attempt += 1
                }
            },
            onFail = {
                busy = false
                phase = Phase.Locked
                error = "Unlock was cancelled."
            },
        )
    }

    // ---- opening the app -----------------------------------------------------------------

    LaunchedEffect(Unit) {
        if (launch.demo) return@LaunchedEffect
        if (!Vault.hasSaved(ctx)) {
            phase = Phase.Login
            return@LaunchedEffect
        }
        if (!Unlock.available(ctx)) {
            phase = Phase.Login
            error = "Fingerprint unlock is off on this phone. Sign in again."
            return@LaunchedEffect
        }
        startUnlock()
    }

    LaunchedEffect(note) {
        val n = note ?: return@LaunchedEffect
        Toast.makeText(ctx, n, Toast.LENGTH_LONG).show()
        note = null
    }

    // ---- signing in ----------------------------------------------------------------------

    LaunchedEffect(attempt) {
        if (attempt == 0) return@LaunchedEffect
        var waited = 0
        while (web == null && waited < 8000) {
            delay(100)
            waited += 100
        }
        val w = web ?: run {
            busy = false
            error = "The portal page could not start."
            phase = Phase.Login
            return@LaunchedEffect
        }
        val creds = Creds(number, password)
        busy = true
        error = null
        captcha = null
        code = ""
        bridge.clearCaptcha()
        bridge.clear()
        if (phase != Phase.Ready) phase = Phase.Working
        w.loadUrl(PortalHooks.HOME)

        // A live session answers straight away; only an expired one shows the sign-in form.
        var ok = false
        var st: JSONObject? = null
        waited = 0
        while (waited < 25_000) {
            delay(600)
            waited += 600
            if (hasData()) { ok = true; break }
            st = probe(w)
            if (st?.optBoolean("inputs") == true) break
        }

        if (!ok && st?.optBoolean("inputs") == true) {
            if (creds.number.isBlank() || creds.password.isBlank()) {
                busy = false
                phase = Phase.Login
                error = "Sign in to continue."
                return@LaunchedEffect
            }
            eval(w, LoginJs.fill(creds.number, creds.password))
            var fail: String? = null
            waited = 0
            while (waited < 25_000) {
                delay(600)
                waited += 600
                if (hasData()) { ok = true; break }
                loginError(bridge.responses.value)?.let { fail = it }
                if (fail != null) break
                val s2 = probe(w)
                if (s2 != null) {
                    val img = captchaFrom(s2)
                    if (img != null && s2.optBoolean("modal")) {
                        captcha = img
                        busy = false
                        phase = Phase.Login
                        return@LaunchedEffect
                    }
                    val shown = s2.optString("err")
                    if (shown.isNotBlank()) { fail = shown; break }
                }
            }
            if (!ok) {
                error = fail ?: "Sign in did not finish. Try again."
                busy = false
                phase = Phase.Login
                return@LaunchedEffect
            }
        }

        if (!ok) {
            error = "The portal did not answer. Check your connection and try again."
            busy = false
            phase = Phase.Login
            return@LaunchedEffect
        }

        phase = Phase.Ready
        busy = false
        captcha = null
        bridge.clearCaptcha()
        if (needSave) {
            needSave = false
            saveCreds(creds)
        }
        // The password is only needed while the sign-in is in flight or for an immediate retry
        // on this screen, so it does not stay in UI state once the line is open.
        password = ""
        code = ""
    }

    LaunchedEffect(codeAttempt) {
        if (codeAttempt == 0) return@LaunchedEffect
        val w = web ?: return@LaunchedEffect
        busy = true
        error = null
        eval(w, LoginJs.submitCaptcha(code))
        var waited = 0
        var fail: String? = null
        var ok = false
        while (waited < 25_000) {
            delay(600)
            waited += 600
            if (hasData()) { ok = true; break }
            loginError(bridge.responses.value)?.let { fail = it }
            if (fail != null) break
            val shown = probe(w)?.optString("err").orEmpty()
            if (shown.isNotBlank()) { fail = shown; break }
        }
        if (ok) {
            phase = Phase.Ready
            busy = false
            captcha = null
            bridge.clearCaptcha()
            if (needSave) {
                needSave = false
                saveCreds(Creds(number, password))
            }
            password = ""
            code = ""
        } else {
            error = fail ?: "That code was not accepted."
            code = ""
            busy = false
            bridge.clearCaptcha()
            eval(w, LoginJs.REFRESH)
            delay(1400)
            captchaFrom(probe(w))?.let { captcha = it }
        }
    }

    // ---- the recharge log page, opened out of sight after the account data arrives --------

    LaunchedEffect(data != null, cycle, phase) {
        if (launch.demo || data == null || phase != Phase.Ready || detailCycle == cycle) return@LaunchedEffect
        detailCycle = cycle
        delay(900)
        web?.loadUrl(PortalHooks.BALANCE_DETAIL)
    }

    // ---- screens -------------------------------------------------------------------------

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        if (!launch.demo) {
            AndroidView(
                modifier = if (showSite) Modifier.fillMaxSize().statusBarsPadding() else Modifier.size(1.dp).alpha(0f),
                factory = { c ->
                    PortalHooks.create(c, bridge).also {
                        it.loadUrl(PortalHooks.HOME)
                        web = it
                    }
                },
                onRelease = { view ->
                    PortalHooks.dispose(view)
                    if (web === view) web = null
                },
            )
        }

        if (showSite) {
            BackHandler { showSite = false }
            BasicText(
                "Sign in on my.te.eg, then go back.",
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(C.Bg).padding(12.dp),
                style = TextStyle(fontSize = 11.sp3, color = C.Sec),
            )
        } else {
            when {
                phase == Phase.Ready && data != null -> {
                    BackHandler(enabled = tab != 0) { tab = 0 }
                    Box(Modifier.fillMaxSize().background(C.Bg)) {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                (slideInHorizontally { it * dir / 4 } + fadeIn()) togetherWith
                                    (slideOutHorizontally { -it * dir / 4 } + fadeOut()) using SizeTransform(clip = false)
                            },
                            label = "tabs",
                        ) { page ->
                            when (page) {
                                0 -> HomeScreen(data, busy) {
                                    if (!busy) {
                                        needSave = false
                                        cycle += 1
                                        attempt += 1
                                    }
                                }
                                1 -> UsageScreen(data) { tab = 0 }
                                else -> Placeholder(if (page == 2) "Recharges" else "Account")
                            }
                        }
                        BottomPill(tab, { tab = it }, Modifier.align(Alignment.BottomCenter).offset(y = (-79).px))
                    }
                }

                phase == Phase.Locked -> UnlockScreen(
                    busy = busy,
                    error = error,
                    onUnlock = { startUnlock() },
                    onUsePassword = {
                        password = ""
                        error = null
                        phase = Phase.Login
                    },
                )

                else -> LoginScreen(
                    number = number,
                    password = password,
                    code = code,
                    captcha = captcha,
                    error = error,
                    busy = busy,
                    canClear = !launch.demo && Vault.hasSaved(ctx),
                    onNumber = { number = it },
                    onPassword = { password = it },
                    onCode = { code = it },
                    onRefresh = {
                        val w = web
                        if (captcha != null && w != null && !busy) {
                            bridge.clearCaptcha()
                            scope.launch {
                                eval(w, LoginJs.REFRESH)
                                delay(1400)
                                captchaFrom(probe(w))?.let { captcha = it }
                            }
                        }
                    },
                    onSubmit = {
                        if (!busy) {
                            error = null
                            if (captcha != null && code.isNotBlank()) {
                                codeAttempt += 1
                            } else if (number.isBlank() || password.isBlank()) {
                                error = "Enter your service number and password."
                            } else {
                                needSave = true
                                attempt += 1
                            }
                        }
                    },
                    onClear = {
                        Vault.wipe(ctx)
                        android.webkit.CookieManager.getInstance().removeAllCookies(null)
                        android.webkit.CookieManager.getInstance().flush()
                        number = ""
                        password = ""
                        code = ""
                        captcha = null
                        error = null
                        phase = Phase.Login
                        note = "Saved sign-in and session cleared."
                    },
                    onOpenSite = { showSite = true },
                )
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
