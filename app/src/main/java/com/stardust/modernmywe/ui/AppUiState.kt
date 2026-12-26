package com.stardust.modernmywe.ui

import androidx.compose.runtime.Immutable
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.portal.WorkStage
import com.stardust.modernmywe.security.SavedAccountMeta
import com.stardust.modernmywe.update.UpdateState

/** Debug-only start options so screens can be captured without a live account. */
data class Launch(val demo: Boolean = false, val screen: String = "", val number: String = "")

enum class AppPhase { Locked, Login, Working, Ready }

/** The one sheet that can be open over a screen, so a screen never keeps a second copy of it. */
enum class AppSheet { Line, Theme, SignOut, SavedAccounts, Update, About }

/** What went wrong. The words come from the string resources, in the phone's language. */
enum class AppErrorKind {
    NoPage,
    Offline,
    NoAnswer,
    Slow,
    CodeNotAccepted,
    MissingCredentials,
    InvalidNumber,
    ChooseServiceType,
    PortalChanged,
    WrongCredentials,
    Refused,
    Rejected,
    FingerprintsChanged,
    VaultUnreadable,
    UnlockCancelled,
    NoBiometric,
}

/** [detail] is the portal's own error line when it sent one. */
@Immutable
data class AppError(val kind: AppErrorKind, val detail: String? = null)

/** A short message for the user after an action, not an error. */
enum class AppNote { SaveUnavailable, SaveFailed, NotSaved, SignedOut, SwitchLine, PortalChanged, InstallPermission }

/**
 * The verification picture, compared by content instead of by array identity so a new copy of the
 * same picture does not re-draw the screen.
 */
@Immutable
class CaptchaData(val bytes: ByteArray) {
    override fun equals(other: Any?): Boolean = other is CaptchaData && bytes.contentEquals(other.bytes)
    override fun hashCode(): Int = bytes.contentHashCode()
}

/**
 * The one immutable description of what the app is showing. Every screen reads this and nothing
 * else, so a screen can never disagree with the state machine behind it.
 */
@Immutable
data class AppUiState(
    val phase: AppPhase = AppPhase.Locked,
    val tab: Int = 0,
    val lineData: LineData? = null,
    val lastUpdatedMillis: Long? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val captcha: CaptchaData? = null,
    val showSite: Boolean = false,
    val hasSavedCreds: Boolean = false,
    /** The lines saved behind the fingerprint, newest used first. No passwords are in here. */
    val savedAccounts: List<SavedAccountMeta> = emptyList(),
    /** The saved account this session belongs to, when it was opened from the saved list. */
    val activeAccountId: String? = null,
    /** The sheet that is open right now, if any. */
    val sheet: AppSheet? = null,
    /** What the in-app updater is doing: idle, checking, up to date, available, downloading... */
    val updateState: UpdateState = UpdateState.Idle,
    val selectedLineIndex: Int = 0,
    val number: String = "",
    val password: String = "",
    val code: String = "",
    /** The service types the portal's own page offered for this number, in its own words. */
    val serviceTypes: List<String> = emptyList(),
    /** The one the user picked; null until they do, and never guessed by the app. */
    val serviceType: String? = null,
    /** True while the app is still reading the page's list for the number he typed. */
    val readingServiceTypes: Boolean = false,
    /** What the sign-in is doing right now. */
    val stage: WorkStage = WorkStage.Idle,
    val busy: Boolean = false,
    val demo: Boolean = false,
    val note: AppNote? = null,
    val fromCache: Boolean = false,
    /** The appearance the user chose: the phone's setting, always light, or always dark. */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Whether "remember me" is on, so a successful sign-in may be saved behind the fingerprint. */
    val rememberMe: Boolean = true,
    /** True while the embedded site is open because the user asked to switch lines. */
    val switchingLine: Boolean = false,
    /** True while the embedded page is still loading, so the bar over it can show progress. */
    val siteLoading: Boolean = false,
)
