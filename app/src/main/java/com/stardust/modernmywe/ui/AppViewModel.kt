package com.stardust.modernmywe.ui

import android.app.Application
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.webkit.WebView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stardust.modernmywe.demo.Demos
import com.stardust.modernmywe.portal.PortalBridge
import com.stardust.modernmywe.portal.PortalController
import com.stardust.modernmywe.portal.PortalParser
import com.stardust.modernmywe.portal.PortalResult
import com.stardust.modernmywe.security.Unlock
import com.stardust.modernmywe.security.Vault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import javax.crypto.Cipher

/** The line number and password, held in memory only after the phone unlocked them. */
internal class Creds(val number: String, val password: String) {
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
 * Owns the sign-in state machine and the portal session. The screens only observe [state] and send
 * intents; the WebView itself is created by the composition and handed over with [attach].
 *
 * The password never stays in [AppUiState] after a sign-in completes. A silent refresh does need it,
 * so it is kept in a private holder for the life of the process and dropped on sign-out.
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    val bridge = PortalBridge()
    private val controller = PortalController(bridge)

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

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
                _state.update {
                    it.copy(lineData = parsed, lastUpdatedMillis = System.currentTimeMillis())
                }
                if (!rechargeRequested) {
                    rechargeRequested = true
                    viewModelScope.launch { controller.loadRechargeLog() }
                }
            }
        }
        viewModelScope.launch {
            bridge.captcha.collect { bytes -> if (bytes != null) _state.update { it.copy(captchaBytes = bytes) } }
        }
        // A failed main frame must not leave the app waiting for data that will never arrive.
        viewModelScope.launch {
            bridge.failed.collect { failed ->
                if (!failed) return@collect
                _state.update {
                    if (it.demo) it else it.copy(
                        busy = false,
                        isRefreshing = false,
                        error = PortalController.OFFLINE,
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
                tab = if (launch.screen == "usage") 1 else 0,
                hasSavedCreds = !launch.demo && Vault.hasSaved(app),
            )
        }
        if (launch.demo) {
            _state.update {
                it.copy(
                    phase = when (launch.screen) {
                        "login", "login_error" -> AppPhase.Login
                        "unlock" -> AppPhase.Locked
                        else -> AppPhase.Ready
                    },
                    lineData = Demos.line(),
                    captchaBytes = if (launch.screen == "login" || launch.screen == "login_error") Demos.captcha() else null,
                    error = if (launch.screen == "login_error") "The verification code is not correct. Enter the new one." else null,
                )
            }
            return
        }
        if (!Vault.hasSaved(app)) {
            _state.update { it.copy(phase = AppPhase.Login) }
            return
        }
        if (!Unlock.available(app)) {
            _state.update { it.copy(phase = AppPhase.Login, error = "Fingerprint unlock is off on this phone. Sign in again.") }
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
                it.copy(phase = AppPhase.Login, busy = false, hasSavedCreds = false, error = "Your fingerprints changed, so the saved sign-in was cleared. Sign in again.")
            }
            return
        } catch (e: Exception) {
            Vault.wipe(app)
            _state.update {
                it.copy(phase = AppPhase.Login, busy = false, hasSavedCreds = false, error = "The saved sign-in could not be unlocked. Sign in again.")
            }
            return
        }
        Unlock.prompt(
            act, cipher, "Unlock My We", "Fingerprint to open your line",
            onOk = { ok ->
                val creds = try { Creds.from(Vault.read(app, ok)) } catch (e: Exception) { null }
                if (creds == null) {
                    Vault.wipe(app)
                    _state.update {
                        it.copy(phase = AppPhase.Login, busy = false, hasSavedCreds = false, error = "The saved sign-in could not be read. Sign in again.")
                    }
                } else {
                    session = creds
                    _state.update { it.copy(number = creds.number, busy = false, phase = AppPhase.Working) }
                    signIn(creds)
                }
            },
            onFail = {
                _state.update { it.copy(busy = false, phase = AppPhase.Locked, error = "Unlock was cancelled.") }
            },
        )
    }

    fun usePassword() {
        session = null
        _state.update { it.copy(phase = AppPhase.Login, password = "", error = null, captchaBytes = null) }
    }

    // ---- signing in ----------------------------------------------------------------------

    /** The Sign in button. Re-sends a typed code when the portal is asking for one. */
    fun submit() {
        val s = _state.value
        if (s.busy) return
        if (s.captchaBytes != null && s.code.isNotBlank()) {
            submitCode()
            return
        }
        if (s.number.isBlank() || s.password.isBlank()) {
            _state.update { it.copy(error = "Enter your service number and password.") }
            return
        }
        val creds = Creds(s.number, s.password)
        pendingSave = creds
        signIn(creds)
    }

    private fun signIn(creds: Creds) {
        session = creds
        _state.update { it.copy(busy = true, error = null, captchaBytes = null, code = "") }
        viewModelScope.launch { applyResult(controller.signIn(creds.number, creds.password)) }
    }

    private fun submitCode() {
        val code = _state.value.code
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch { applyResult(controller.submitCaptcha(code)) }
    }

    fun refreshCaptcha() {
        if (_state.value.busy) return
        _state.update { it.copy(captchaBytes = null) }
        viewModelScope.launch {
            controller.refreshCaptcha()?.let { bytes -> _state.update { it.copy(captchaBytes = bytes) } }
        }
    }

    private fun applyResult(result: PortalResult) {
        when (result) {
            is PortalResult.Ready -> {
                _state.update {
                    it.copy(phase = AppPhase.Ready, busy = false, error = null, captchaBytes = null, code = "", password = "")
                }
                pendingSave?.let { creds ->
                    pendingSave = null
                    saveCreds(creds)
                }
            }
            is PortalResult.NeedsCaptcha -> _state.update {
                it.copy(phase = AppPhase.Login, busy = false, captchaBytes = result.image, code = "")
            }
            is PortalResult.Failed -> _state.update {
                it.copy(phase = AppPhase.Login, busy = false, error = result.message)
            }
        }
    }

    private fun saveCreds(creds: Creds) {
        val app = getApplication<Application>()
        val act = host
        if (act == null || !Unlock.available(app)) {
            _state.update { it.copy(note = "Fingerprint unlock is off on this phone, so the sign-in was not saved.") }
            return
        }
        val cipher = try {
            Vault.encryptCipher()
        } catch (e: Exception) {
            _state.update { it.copy(note = "The sign-in could not be saved.") }
            return
        }
        Unlock.prompt(
            act, cipher, "Save this line", "Unlock to save your sign-in on this phone",
            onOk = { ok ->
                runCatching { Vault.store(app, ok, creds.toJson()) }
                    .onSuccess { _state.update { it.copy(hasSavedCreds = true) } }
                    .onFailure { _state.update { it.copy(note = "The sign-in could not be saved.") } }
            },
            onFail = { _state.update { it.copy(note = "Not saved. You can sign in again next time.") } },
        )
    }

    // ---- refresh and session -------------------------------------------------------------

    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true, error = null) }
        viewModelScope.launch {
            val ok = controller.refresh()
            if (!ok) {
                val creds = session
                if (creds != null) {
                    applyResult(controller.signIn(creds.number, creds.password))
                } else {
                    _state.update { it.copy(error = PortalController.NO_ANSWER, phase = AppPhase.Login) }
                }
            }
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    fun clearSaved() {
        val app = getApplication<Application>()
        Vault.wipe(app)
        controller.clearCookies()
        session = null
        pendingSave = null
        rechargeRequested = false
        _state.update {
            AppUiState(demo = it.demo, hasSavedCreds = false, phase = AppPhase.Login, note = "Saved sign-in and session cleared.")
        }
    }

    // ---- small intents -------------------------------------------------------------------

    fun onNumber(v: String) { _state.update { it.copy(number = v) } }

    fun onPassword(v: String) { _state.update { it.copy(password = v) } }

    fun onCode(v: String) { _state.update { it.copy(code = v) } }

    fun selectTab(i: Int) { _state.update { it.copy(tab = i) } }

    fun selectLine(i: Int) { _state.update { it.copy(selectedLineIndex = i) } }

    fun openSite() {
        controller.openSite()
        _state.update { it.copy(showSite = true) }
    }

    fun closeSite() { _state.update { it.copy(showSite = false) } }

    fun clearNote() { _state.update { it.copy(note = null) } }
}
