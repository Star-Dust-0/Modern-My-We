package com.stardust.modernmywe.ui

import android.app.Application
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.webkit.WebView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineCache
import com.stardust.modernmywe.demo.Demos
import com.stardust.modernmywe.portal.PortalBridge
import com.stardust.modernmywe.portal.PortalController
import com.stardust.modernmywe.portal.PortalError
import com.stardust.modernmywe.portal.PortalHooks
import com.stardust.modernmywe.portal.PortalParser
import com.stardust.modernmywe.portal.PortalResult
import com.stardust.modernmywe.security.Unlock
import com.stardust.modernmywe.security.Vault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import javax.crypto.Cipher

/** The line number, password and service type, held in memory only after the phone unlocked them. */
internal class Creds(val number: String, val password: String, val serviceType: String? = null) {
    fun toJson(): String = JSONObject().put("n", number).put("p", password)
        .apply { serviceType?.let { put("st", it) } }
        .toString()

    companion object {
        fun from(json: String): Creds? = try {
            val o = JSONObject(json)
            val n = o.optString("n")
            val p = o.optString("p")
            if (n.isBlank() || p.isBlank()) null
            else Creds(n, p, o.optString("st").takeIf { it.isNotBlank() })
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Owns the sign-in state machine and the portal session. The screens only observe [state] and send
 * intents; the WebView itself is created by the composition and handed over with [attach].
 *
 * The password never stays in [AppUiState] after a sign-in completes. A silent refresh does need it,
 * so it is kept in a private holder for the life of the process and dropped on sign-out.
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    val bridge = PortalBridge()
    private val controller = PortalController(bridge)

    /** The background read of the page's service-type list for the number being typed. */
    private var typeWatch: Job? = null

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        // Collected after the state exists: viewModelScope dispatches immediately on the main
        // thread, so an init block above the state would touch it before it is there.
        viewModelScope.launch {
            controller.stage.collect { st -> _state.update { it.copy(stage = st) } }
        }
    }

    private var started = false
    private var host: FragmentActivity? = null
    private var session: Creds? = null
    private var pendingSave: Creds? = null
    private var rechargeRequested = false

    init {
        // Every response the portal's own page receives is parsed here; the screens only read the result.
        viewModelScope.launch {
            bridge.responses.collect { items ->
                val parsed = PortalParser.parse(items) ?: return@collect
                val at = System.currentTimeMillis()
                LineCache.save(getApplication(), parsed, at)
                _state.update {
                    it.copy(lineData = parsed, lastUpdatedMillis = at, fromCache = false, error = null)
                }
                if (!rechargeRequested) {
                    rechargeRequested = true
                    // The recharge log is a page of its own, and loading it moves the WebView. Waiting
                    // for the offerings and the associated lines first keeps those two requests from
                    // being cut off, which is what used to make the plan and the lines disappear.
                    viewModelScope.launch {
                        val deadline = System.currentTimeMillis() + SETTLE_FOR_DASHBOARD_MS
                        while (System.currentTimeMillis() < deadline) {
                            val seen = bridge.responses.value
                            val done = seen.any { it.url.contains("getSubscribedOfferings") } &&
                                seen.any { it.url.contains("getAssociatedLines") }
                            if (done) break
                            delay(250)
                        }
                        controller.loadRechargeLog()
                    }
                }
            }
        }
        viewModelScope.launch {
            bridge.captcha.collect { bytes -> if (bytes != null) _state.update { it.copy(captcha = CaptchaData(bytes)) } }
        }
        // A failed main frame must not leave the app waiting for data that will never arrive.
        viewModelScope.launch {
            bridge.failed.collect { failed ->
                if (!failed) return@collect
                _state.update {
                    if (it.demo) it else it.copy(
                        busy = false,
                        isRefreshing = false,
                        error = AppError(AppErrorKind.Offline),
                        phase = if (it.phase == AppPhase.Ready) AppPhase.Ready else AppPhase.Login,
                    )
                }
            }
        }
    }

    // ---- wiring --------------------------------------------------------------------------

    fun setHost(activity: FragmentActivity?) { host = activity }

    fun attach(view: WebView) = controller.attach(view)

    fun detach(view: WebView) = controller.detach(view)

    fun start(launch: Launch) {
        if (started) return
        started = true
        val app = getApplication<Application>()
        _state.update {
            it.copy(
                demo = launch.demo,
                tab = when (launch.screen) {
                    "usage" -> 1
                    "recharges" -> 2
                    "account" -> 3
                    else -> 0
                },
                hasSavedCreds = !launch.demo && Vault.hasSaved(app),
            )
        }
        if (launch.number.isNotBlank()) {
            // A real read of the live portal for a number handed in on the command line.
            _state.update { it.copy(phase = AppPhase.Login, number = launch.number) }
            watchTypes(launch.number)
            return
        }
        if (launch.demo) {
            _state.update {
                it.copy(
                    phase = when (launch.screen) {
                        "login", "login_error", "login_landline", "login_busy" -> AppPhase.Login
                        "unlock" -> AppPhase.Locked
                        else -> AppPhase.Ready
                    },
                    lineData = Demos.line(),
                    captcha = if (launch.screen == "login_error") Demos.captcha()?.let { CaptchaData(it) } else null,
                    // A mobile's form has no service-type list at all; the landline screen is the one
                    // that shows it, with the page's own words.
                    number = when {
                        launch.screen == "login_landline" -> "0230000000"
                        launch.screen.startsWith("login") -> "01500000000"
                        else -> it.number
                    },
                    serviceTypes = if (launch.screen == "login_landline") Demos.serviceTypes() else emptyList(),
                    serviceType = if (launch.screen == "login_landline") Demos.serviceTypes().firstOrNull() else null,
                    busy = launch.screen == "login_busy",
                    error = if (launch.screen == "login_error") AppError(AppErrorKind.CodeNotAccepted) else null,
                )
            }
            return
        }
        if (!Vault.hasSaved(app)) {
            _state.update { it.copy(phase = AppPhase.Login) }
            return
        }
        if (!Unlock.available(app)) {
            _state.update { it.copy(phase = AppPhase.Login, error = AppError(AppErrorKind.NoBiometric)) }
            return
        }
        unlock()
    }

    // ---- unlocking -----------------------------------------------------------------------

    fun unlock() {
        val act = host ?: return
        val app = getApplication<Application>()
        _state.update { it.copy(phase = AppPhase.Locked, busy = true, error = null) }
        val cipher: Cipher = try {
            Vault.decryptCipher(app)
        } catch (e: KeyPermanentlyInvalidatedException) {
            Vault.wipe(app)
            _state.update {
                it.copy(phase = AppPhase.Login, busy = false, hasSavedCreds = false, error = AppError(AppErrorKind.FingerprintsChanged))
            }
            return
        } catch (e: Exception) {
            Vault.wipe(app)
            _state.update {
                it.copy(phase = AppPhase.Login, busy = false, hasSavedCreds = false, error = AppError(AppErrorKind.VaultUnreadable))
            }
            return
        }
        Unlock.prompt(
            act, cipher,
            getApplication<Application>().getString(R.string.biometric_unlock_title),
            getApplication<Application>().getString(R.string.biometric_unlock_subtitle),
            getApplication<Application>().getString(R.string.cancel),
            onOk = { ok ->
                val creds = try { Creds.from(Vault.read(app, ok)) } catch (e: Exception) { null }
                if (creds == null) {
                    Vault.wipe(app)
                    _state.update {
                        it.copy(phase = AppPhase.Login, busy = false, hasSavedCreds = false, error = AppError(AppErrorKind.VaultUnreadable))
                    }
                } else {
                    session = creds
                    // The last line the portal sent is shown at once, then refreshed from the portal.
                    val cached = LineCache.load(app)
                    _state.update {
                        it.copy(
                            number = creds.number,
                            busy = false,
                            phase = AppPhase.Working,
                            lineData = cached?.data ?: it.lineData,
                            lastUpdatedMillis = cached?.atMillis ?: it.lastUpdatedMillis,
                            fromCache = cached != null,
                        )
                    }
                    signIn(creds)
                }
            },
            onFail = {
                _state.update { it.copy(busy = false, phase = AppPhase.Locked, error = AppError(AppErrorKind.UnlockCancelled)) }
            },
        )
    }

    fun usePassword() {
        session = null
        _state.update { it.copy(phase = AppPhase.Login, password = "", error = null, captcha = null) }
    }

    // ---- signing in ----------------------------------------------------------------------

    /** The Sign in button. Re-sends a typed code when the portal is asking for one. */
    fun submit() {
        val s = _state.value
        if (s.busy) return
        if (s.captcha != null && s.code.isNotBlank()) {
            submitCode()
            return
        }
        if (s.number.isBlank() || s.password.isBlank()) {
            _state.update { it.copy(error = AppError(AppErrorKind.MissingCredentials)) }
            return
        }
        // Mobiles are 11 digits, landlines 8 or 9; anything in that range is the portal's to judge.
        val digits = s.number.filter { it.isDigit() }
        if (digits.length !in 8..11) {
            _state.update { it.copy(error = AppError(AppErrorKind.InvalidNumber)) }
            return
        }
        val creds = Creds(s.number, s.password, s.serviceType)
        // "Remember me" is the only thing that may put the sign-in behind the fingerprint; with it
        // off, nothing is saved and the next launch asks for the password again.
        pendingSave = if (s.rememberMe) creds else null
        signIn(creds, s.serviceType)
    }

    private fun signIn(creds: Creds, serviceType: String? = creds.serviceType) {
        // The background read stops here: the sign-in drives the same page, and two hands on one
        // form would fight over it.
        typeWatch?.cancel()
        typeWatch = null
        session = creds
        _state.update { it.copy(busy = true, error = null, captcha = null, code = "") }
        viewModelScope.launch {
            applyResult(
                controller.signIn(
                    creds.number, creds.password, serviceType,
                    lookForServiceTypes = !isMobileLine(creds.number),
                ),
            )
        }
    }

    private fun submitCode() {
        val code = _state.value.code
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch { applyResult(controller.submitCaptcha(code)) }
    }

    fun refreshCaptcha() {
        if (_state.value.busy) return
        _state.update { it.copy(captcha = null) }
        viewModelScope.launch {
            controller.refreshCaptcha()?.let { bytes -> _state.update { it.copy(captcha = CaptchaData(bytes)) } }
        }
    }

    private fun applyResult(result: PortalResult) {
        when (result) {
            is PortalResult.Ready -> {
                _state.update {
                    it.copy(phase = AppPhase.Ready, busy = false, error = null, captcha = null, code = "", password = "")
                }
                pendingSave?.let { creds ->
                    pendingSave = null
                    saveCreds(creds)
                }
            }
            is PortalResult.NeedsCaptcha -> _state.update {
                it.copy(phase = AppPhase.Login, busy = false, captcha = result.image?.let { b -> CaptchaData(b) }, code = "")
            }
            is PortalResult.NeedsServiceType -> _state.update {
                // The page asked which service this number is; its own list is what the user sees.
                val keep = it.serviceType?.takeIf { v -> result.options.any { o -> o == v } }
                it.copy(
                    phase = AppPhase.Login, busy = false, serviceTypes = result.options,
                    serviceType = keep, error = if (keep == null) AppError(AppErrorKind.ChooseServiceType) else null,
                )
            }
            is PortalResult.Failed -> {
                val error = AppError(errorKind(result.error), result.detail)
                if (result.error == PortalError.PortalChanged) {
                    // The page no longer offers the form this app knows how to fill: show it instead.
                    controller.openSite()
                    _state.update { it.copy(phase = AppPhase.Login, busy = false, showSite = true, error = error, note = AppNote.PortalChanged) }
                } else {
                    _state.update {
                        val keepCache = it.fromCache && it.lineData != null
                        it.copy(phase = if (keepCache) AppPhase.Ready else AppPhase.Login, busy = false, error = error)
                    }
                }
            }
        }
    }

    private fun errorKind(e: PortalError): AppErrorKind = when (e) {
        PortalError.NoPage -> AppErrorKind.NoPage
        PortalError.Offline -> AppErrorKind.Offline
        PortalError.NoAnswer -> AppErrorKind.NoAnswer
        PortalError.Slow -> AppErrorKind.Slow
        PortalError.CodeNotAccepted -> AppErrorKind.CodeNotAccepted
        PortalError.MissingCredentials -> AppErrorKind.MissingCredentials
        PortalError.PortalChanged -> AppErrorKind.PortalChanged
        PortalError.WrongCredentials -> AppErrorKind.WrongCredentials
        PortalError.Refused -> AppErrorKind.Refused
        PortalError.Rejected -> AppErrorKind.Rejected
    }

    private fun saveCreds(creds: Creds) {
        val app = getApplication<Application>()
        val act = host
        if (act == null || !Unlock.available(app)) {
            _state.update { it.copy(note = AppNote.SaveUnavailable) }
            return
        }
        val cipher = try {
            Vault.encryptCipher()
        } catch (e: Exception) {
            _state.update { it.copy(note = AppNote.SaveFailed) }
            return
        }
        Unlock.prompt(
            act, cipher,
            getApplication<Application>().getString(R.string.biometric_save_title),
            getApplication<Application>().getString(R.string.biometric_save_subtitle),
            getApplication<Application>().getString(R.string.cancel),
            onOk = { ok ->
                runCatching { Vault.store(app, ok, creds.toJson()) }
                    .onSuccess { _state.update { it.copy(hasSavedCreds = true) } }
                    .onFailure { _state.update { it.copy(note = AppNote.SaveFailed) } }
            },
            onFail = { _state.update { it.copy(note = AppNote.NotSaved) } },
        )
    }

    // ---- refresh and session -------------------------------------------------------------

    fun refresh() {
        if (_state.value.isRefreshing) return
        rechargeRequested = false
        _state.update { it.copy(isRefreshing = true, error = null) }
        viewModelScope.launch {
            val ok = controller.refresh()
            if (!ok) {
                val creds = session
                if (creds != null) {
                    applyResult(controller.signIn(creds.number, creds.password, creds.serviceType))
                } else {
                    _state.update { it.copy(error = AppError(AppErrorKind.NoAnswer), phase = AppPhase.Login) }
                }
            }
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    fun signOut() {
        val app = getApplication<Application>()
        Vault.wipe(app)
        LineCache.clear(app)
        controller.clearCookies()
        session = null
        pendingSave = null
        rechargeRequested = false
        _state.update {
            AppUiState(demo = it.demo, hasSavedCreds = false, phase = AppPhase.Login, note = AppNote.SignedOut)
        }
    }

    /** The sign-in screen's own clear action. */
    fun clearSaved() = signOut()

    // ---- small intents -------------------------------------------------------------------

    fun onNumber(v: String) {
        _state.update { it.copy(number = v, serviceType = null) }
        watchTypes(v)
    }

    /**
     * A mobile line has no service-type list: the portal's own form shows only the number and the
     * password for it. Reading one anyway left "reading the service types" on screen for a line that
     * would never answer, so the lookup does not start for a mobile at all.
     */
    private fun isMobileLine(n: String): Boolean = n.length == 11 && n.startsWith("01")

    /**
     * Reads the portal's own service-type list while he types, so the card is already there when he
     * looks for it. The page is a large app on a phone connection, so this keeps listening for a
     * while instead of deciding after one look; a late list still lands in the state.
     */
    private fun watchTypes(v: String) {
        typeWatch?.cancel()
        val n = v.trim()
        if (n.length < 8 || isMobileLine(n)) {
            _state.update { it.copy(serviceTypes = emptyList(), readingServiceTypes = false) }
            return
        }
        // Nothing to read on a demo screen, and the sign-in already drives the same form.
        if (_state.value.demo || _state.value.busy) return
        typeWatch = viewModelScope.launch {
            delay(500)
            _state.update { it.copy(readingServiceTypes = true) }
            val found = controller.watchServiceTypes(n) { types ->
                _state.update { s -> s.copy(serviceTypes = types, readingServiceTypes = false) }
            }
            _state.update { it.copy(serviceTypes = found, readingServiceTypes = false) }
        }
    }

    fun onPassword(v: String) { _state.update { it.copy(password = v) } }

    fun onCode(v: String) { _state.update { it.copy(code = v) } }

    /** The service type the user picked out of the list the portal's own page offered. */
    fun onServiceType(v: String) { _state.update { it.copy(serviceType = v) } }

    fun selectTab(i: Int) { _state.update { it.copy(tab = i) } }

    /**
     * Picks a line from the account list. The portal's own page owns the switch, so choosing a
     * different line opens it there instead of guessing at its controls.
     */
    fun selectLine(i: Int) {
        val s = _state.value
        val same = s.lineData?.lines?.getOrNull(i)?.number == s.lineData?.number
        _state.update { it.copy(selectedLineIndex = i) }
        if (!same) {
            controller.openSite()
            _state.update { it.copy(showSite = true, switchingLine = true, note = AppNote.SwitchLine) }
        }
    }

    /**
     * The user switched the line on the portal's own page: the answers the bridge kept belong to the
     * old line, so they are dropped and the page is asked for the new line's data.
     */
    fun finishSwitch() {
        bridge.clear()
        rechargeRequested = false
        _state.update { it.copy(showSite = false, switchingLine = false, lineData = null, isRefreshing = true) }
        controller.openSite()
        viewModelScope.launch {
            val creds = session
            if (creds != null) {
                applyResult(controller.signIn(creds.number, creds.password, creds.serviceType))
            }
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    fun openSite() {
        controller.openSite()
        _state.update { it.copy(showSite = true) }
    }

    fun closeSite() { _state.update { it.copy(showSite = false) } }

    fun clearNote() { _state.update { it.copy(note = null) } }

    private companion object {
        /** How long a fresh dashboard may still be fetching its own extra requests before the log. */
        const val SETTLE_FOR_DASHBOARD_MS = 2_500L
    }

    // ---- appearance, remember me, and the portal routes -------------------------------

    fun setTheme(mode: ThemeMode) {
        ThemePref.save(getApplication(), mode)
        _state.update { it.copy(themeMode = mode) }
    }

    /** The home menu's one-tap switch: light, dark, then back to the phone's own setting. */
    fun cycleTheme() {
        val next = when (_state.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setTheme(next)
    }

    fun onRememberMe(on: Boolean) { _state.update { it.copy(rememberMe = on) } }

    fun reloadSite() { controller.reload() }

    fun openForgot() = openRoute(PortalHooks.FORGOT_PASSWORD)

    fun openRegister() = openRoute(PortalHooks.REGISTER)

    fun openManagePlan() = openRoute(PortalHooks.MANAGE_PLAN)

    fun openRechargePage() = openRoute(PortalHooks.RECHARGE)

    private fun openRoute(url: String) {
        controller.openRoute(url)
        _state.update { it.copy(showSite = true) }
    }

    fun openBranchLocator() {
        val app = getApplication<Application>()
        val geo = android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("geo:0,0?q=WE+Telecom+Egypt+branch"),
        )
        val web = android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://te.eg/wps/portal/te/Personal/Store-Locator"),
        )
        val intent = if (geo.resolveActivity(app.packageManager) != null) geo else web
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(intent) }
            .onFailure { _state.update { it.copy(note = AppNote.SaveUnavailable) } }
    }

    /** Leaving the verification screen: the picture is dropped and the code cleared. */
    fun cancelCaptcha() {
        _state.update { it.copy(captcha = null, code = "", error = null) }
    }

    /**
     * The account screen's fingerprint row: it turns the saved sign-in off when one exists, and
     * otherwise sends the user to the sign-in screen where "remember me" can turn it on.
     */
    fun toggleBiometric() {
        val app = getApplication<Application>()
        if (_state.value.hasSavedCreds) {
            Vault.wipe(app)
            _state.update { it.copy(hasSavedCreds = false, note = AppNote.SignedOut) }
        } else {
            usePassword()
        }
    }
}
