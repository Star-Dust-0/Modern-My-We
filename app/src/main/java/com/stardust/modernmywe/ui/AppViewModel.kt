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
import com.stardust.modernmywe.portal.LineKind
import com.stardust.modernmywe.portal.PortalBridge
import com.stardust.modernmywe.portal.PortalController
import com.stardust.modernmywe.portal.PortalError
import com.stardust.modernmywe.portal.PortalHooks
import com.stardust.modernmywe.portal.PortalParser
import com.stardust.modernmywe.portal.PortalResult
import com.stardust.modernmywe.portal.ServiceNumbers
import com.stardust.modernmywe.portal.WorkStage
import com.stardust.modernmywe.security.Unlock
import com.stardust.modernmywe.security.Vault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
@OptIn(FlowPreview::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    val bridge = PortalBridge()
    private val controller = PortalController(bridge)

    /** The background read of the page's service-type list for the number being typed. */
    private var typeWatch: Job? = null

    // The appearance the user chose is read before the first frame, so the app never opens in the
    // wrong theme and then flips.
    private val _state = MutableStateFlow(AppUiState(themeMode = ThemePref.load(app)))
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

    /** The attempt in flight, so the user can stop waiting for the portal. */
    private var attempt: Job? = null

    init {
        // Every response the portal's own page receives is parsed here; the screens only read the result.
        viewModelScope.launch {
            // The page fires its answers in bursts, and each burst can carry megabytes of JSON.
            // Parsing happens off the main thread, and the cache write with it, so the screens keep
            // drawing while a refresh is being read.
            bridge.responses
                .debounce(RESPONSE_DEBOUNCE_MS)
                .map { items -> withContext(Dispatchers.Default) { PortalParser.parse(items) } }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { parsed ->
                    val at = System.currentTimeMillis()
                    withContext(Dispatchers.IO) { LineCache.save(getApplication(), parsed, at) }
                    _state.update {
                        it.copy(lineData = parsed, lastUpdatedMillis = at, fromCache = false, error = null)
                    }
                }
        }
        viewModelScope.launch {
            bridge.captcha.collect { bytes -> if (bytes != null) _state.update { it.copy(captcha = CaptchaData(bytes)) } }
        }
        viewModelScope.launch {
            bridge.loading.collect { v -> _state.update { it.copy(siteLoading = v) } }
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
                        "login", "login_error", "login_landline" -> AppPhase.Login
                        "login_busy" -> AppPhase.Working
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
        val number = ServiceNumbers.digits(s.number)
        if (number.isBlank() || s.password.isBlank()) {
            _state.update { it.copy(error = AppError(AppErrorKind.MissingCredentials)) }
            return
        }
        // A landline is eight to ten digits, a mobile eleven starting 01; the portal judges the
        // rest, but a number that cannot be either is named here instead of being sent.
        if (!ServiceNumbers.complete(number)) {
            _state.update { it.copy(error = AppError(AppErrorKind.InvalidNumber)) }
            return
        }
        // The page offered a list for this landline, so one of its own choices has to be picked
        // before the password is sent: a wrong type would sign in to the wrong service.
        if (s.serviceTypes.isNotEmpty() && s.serviceType == null) {
            _state.update { it.copy(error = AppError(AppErrorKind.ChooseServiceType)) }
            return
        }
        val creds = Creds(number, s.password, s.serviceType)
        // "Remember me" is the only thing that may put the sign-in behind the fingerprint; with it
        // off, nothing is saved and the next launch asks for the password again.
        pendingSave = if (s.rememberMe) creds else null
        signIn(creds)
    }

    /**
     * Runs one attempt. The form leaves the screen before this starts and only comes back with
     * something the user can read: the account, the verification picture, or a named failure. A
     * page that throws mid-attempt is reported too, so nothing can end in a silent idle.
     */
    private fun signIn(creds: Creds, serviceType: String? = creds.serviceType) {
        // The background read stops here: the sign-in drives the same page, and two hands on one
        // form would fight over it.
        typeWatch?.cancel()
        typeWatch = null
        session = creds
        _state.update {
            it.copy(
                phase = AppPhase.Working,
                busy = true,
                error = null,
                captcha = null,
                code = "",
                stage = WorkStage.SigningIn,
                serviceType = serviceType,
            )
        }
        attempt = viewModelScope.launch {
            val result = try {
                controller.signIn(
                    creds.number, creds.password, serviceType,
                    lookForServiceTypes = ServiceNumbers.kind(creds.number) == LineKind.Landline,
                )
            } catch (e: Exception) {
                android.util.Log.i("MMW", "the attempt ended in an exception", e)
                PortalResult.Failed(PortalError.NoAnswer)
            }
            applyResult(result)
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

    /** Stops waiting for the portal and puts the form back exactly as it was typed. */
    fun cancelSignIn() {
        attempt?.cancel()
        attempt = null
        if (_state.value.phase != AppPhase.Working) return
        _state.update {
            it.copy(phase = AppPhase.Login, busy = false, stage = WorkStage.Idle, error = null)
        }
    }

    private suspend fun applyResult(result: PortalResult) {
        when (result) {
            is PortalResult.Ready -> {
                // The portal accepted. Its answers are parsed off the responses it already sent, and
                // the screen stays on "opening your account" until the line is really there. Without
                // that wait a parse that came back empty put the sign-in form back with no word said.
                val data = _state.value.lineData
                    ?: withTimeoutOrNull(DATA_WAIT_MS) { state.first { it.lineData != null }.lineData }
                if (data == null) {
                    // A stall says what it saw, in one line: how many of the portal's answers came
                    // back and which one was last, so the card names the point it stopped at.
                    val seen = bridge.responses.value
                    val last = seen.lastOrNull()?.url?.substringAfterLast('/') ?: "none"
                    val why = "signed in, no account data: " + seen.size + " answers, last " + last
                    _state.update {
                        it.copy(
                            phase = AppPhase.Login, busy = false, stage = WorkStage.Idle,
                            error = AppError(AppErrorKind.Rejected, why),
                        )
                    }
                    return
                }
                _state.update {
                    it.copy(
                        phase = AppPhase.Ready, busy = false, stage = WorkStage.Idle,
                        error = null, captcha = null, code = "", password = "",
                    )
                }
                pendingSave?.let { creds ->
                    pendingSave = null
                    saveCreds(creds)
                }
            }
            is PortalResult.NeedsCaptcha -> _state.update {
                it.copy(phase = AppPhase.Login, busy = false, stage = WorkStage.Idle, captcha = result.image?.let { b -> CaptchaData(b) }, code = "")
            }
            is PortalResult.NeedsServiceType -> _state.update {
                // The page asked which service this number is; its own list is what the user sees.
                val keep = it.serviceType?.takeIf { v -> result.options.any { o -> o == v } }
                it.copy(
                    phase = AppPhase.Login, busy = false, stage = WorkStage.Idle,
                    serviceTypes = result.options,
                    serviceType = keep, error = if (keep == null) AppError(AppErrorKind.ChooseServiceType) else null,
                )
            }
            is PortalResult.Failed -> {
                val error = AppError(errorKind(result.error), result.detail)
                if (result.error == PortalError.PortalChanged) {
                    // The page no longer offers the form this app knows how to fill: show it instead.
                    controller.openSite()
                    _state.update { it.copy(phase = AppPhase.Login, busy = false, stage = WorkStage.Idle, showSite = true, error = error, note = AppNote.PortalChanged) }
                } else {
                    _state.update {
                        val keepCache = it.fromCache && it.lineData != null
                        it.copy(phase = if (keepCache) AppPhase.Ready else AppPhase.Login, busy = false, stage = WorkStage.Idle, error = error)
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
        val number = ServiceNumbers.digits(v)
        _state.update {
            it.copy(
                number = number,
                serviceType = null,
                // The list belongs to the number it was read for: a mobile has none at all, and a
                // landline that changed starts again from its own list.
                serviceTypes = if (ServiceNumbers.kind(number) == LineKind.Landline) it.serviceTypes else emptyList(),
                readingServiceTypes = false,
            )
        }
        watchTypes(number)
    }

    /**
     * Reads the page's own service-type list for the number being typed, so the control is there
     * before the user looks for it. Only a landline is asked: a mobile never gets that control, and
     * the lookup does not start for one at all. A newer number cancels the older read.
     */
    private fun watchTypes(v: String) {
        typeWatch?.cancel()
        typeWatch = null
        if (_state.value.demo || _state.value.busy) return
        if (ServiceNumbers.kind(v) != LineKind.Landline) {
            _state.update { it.copy(serviceTypes = emptyList(), readingServiceTypes = false) }
            return
        }
        typeWatch = viewModelScope.launch {
            delay(TYPE_DEBOUNCE_MS)
            if (_state.value.number != v || _state.value.busy) return@launch
            _state.update { it.copy(readingServiceTypes = true) }
            val found = ServiceNumbers.options(controller.serviceTypesFor(v))
            if (_state.value.number != v) return@launch
            _state.update { s ->
                s.copy(
                    serviceTypes = found,
                    readingServiceTypes = false,
                    serviceType = s.serviceType?.takeIf { found.contains(it) },
                )
            }
        }
    }

    fun onPassword(v: String) { _state.update { it.copy(password = v) } }

    fun onCode(v: String) { _state.update { it.copy(code = v) } }

    /** The service type the user picked out of the list the portal's own page offered. */
    fun onServiceType(v: String) { _state.update { it.copy(serviceType = v) } }

    fun selectTab(i: Int) {
        _state.update { it.copy(tab = i) }
        // The recharge log lives on a page of its own in the portal, so it is fetched when it is
        // looked at instead of right after sign-in: navigating there early is what made a later
        // pull-to-refresh reload the log page instead of the dashboard.
        if (i == 2) loadRechargeLogIfNeeded()
    }

    /** Fetches the portal's recharge log once per session, and only when it is needed. */
    fun loadRechargeLogIfNeeded() {
        val s = _state.value
        if (rechargeRequested) return
        if (s.lineData?.recharges?.isNotEmpty() == true) return
        if (s.demo) return
        rechargeRequested = true
        viewModelScope.launch { controller.loadRechargeLog() }
    }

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
        _state.update { it.copy(showSite = false, switchingLine = false, isRefreshing = true) }
        viewModelScope.launch {
            // The page already holds the session the user switched in, so the dashboard is loaded
            // and its own answers are read. Signing in again with the old line's credentials is what
            // used to put the old line back.
            val refreshed = controller.refresh()
            if (!refreshed) {
                val creds = session
                if (creds != null) {
                    applyResult(controller.signIn(creds.number, creds.password, creds.serviceType))
                }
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
        /** How long the page's burst of answers is left to finish before it is parsed once. */
        const val RESPONSE_DEBOUNCE_MS = 150L

        /** How long the number is left alone before the page is asked for its service types. */
        const val TYPE_DEBOUNCE_MS = 700L

        /** How long the accepted sign-in may take to hand over a parsed line before it is named. */
        const val DATA_WAIT_MS = 20_000L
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
