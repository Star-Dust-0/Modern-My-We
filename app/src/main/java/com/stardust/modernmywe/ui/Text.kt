package com.stardust.modernmywe.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.stardust.modernmywe.R

/** Turns a failure into words the user can act on, in the phone's language. */
/** The portal's own code, when it sent one, so a failure can be named instead of guessed at. */
private fun withCode(text: String, code: String?): String =
    if (code.isNullOrBlank()) text else text + " " + code

@Composable
fun errorText(e: AppError?): String? = when (e?.kind) {
    null -> null
    AppErrorKind.NoPage -> stringResource(R.string.err_no_page)
    AppErrorKind.Offline -> stringResource(R.string.err_offline)
    AppErrorKind.NoAnswer -> stringResource(R.string.err_no_answer)
    AppErrorKind.Slow -> stringResource(R.string.err_slow)
    AppErrorKind.CodeNotAccepted -> stringResource(R.string.err_code)
    AppErrorKind.MissingCredentials -> stringResource(R.string.err_missing)
    AppErrorKind.InvalidNumber -> stringResource(R.string.invalid_number)
    AppErrorKind.ChooseServiceType -> stringResource(R.string.err_choose_type)
    AppErrorKind.PortalChanged -> stringResource(R.string.err_portal_changed)
    AppErrorKind.WrongCredentials -> withCode(stringResource(R.string.err_wrong_credentials), e.detail)
    AppErrorKind.Refused -> withCode(stringResource(R.string.err_refused), e.detail)
    AppErrorKind.Rejected -> e.detail?.takeIf { it.isNotBlank() } ?: stringResource(R.string.err_rejected)
    AppErrorKind.FingerprintsChanged -> stringResource(R.string.err_fingerprints)
    AppErrorKind.VaultUnreadable -> stringResource(R.string.err_unreadable)
    AppErrorKind.UnlockCancelled -> stringResource(R.string.err_unlock_cancelled)
    AppErrorKind.NoBiometric -> stringResource(R.string.err_no_biometric)
}

@Composable
fun noteText(n: AppNote): String = when (n) {
    AppNote.SaveUnavailable -> stringResource(R.string.note_save_unavailable)
    AppNote.SaveFailed -> stringResource(R.string.note_save_failed)
    AppNote.NotSaved -> stringResource(R.string.note_not_saved)
    AppNote.SignedOut -> stringResource(R.string.signed_out)
    AppNote.SwitchLine -> stringResource(R.string.switch_line_note)
    AppNote.PortalChanged -> stringResource(R.string.err_portal_changed)
    AppNote.InstallPermission -> stringResource(R.string.note_install_permission)
}

/** What the sign-in is doing, in the phone's language. */
@Composable
fun stageText(stage: com.stardust.modernmywe.portal.WorkStage): String = when (stage) {
    com.stardust.modernmywe.portal.WorkStage.LoadingPage -> stringResource(R.string.stage_loading_page)
    com.stardust.modernmywe.portal.WorkStage.ReadingTypes -> stringResource(R.string.stage_reading_types)
    com.stardust.modernmywe.portal.WorkStage.SigningIn -> stringResource(R.string.stage_signing_in)
    com.stardust.modernmywe.portal.WorkStage.WaitingForPortal -> stringResource(R.string.stage_waiting)
    com.stardust.modernmywe.portal.WorkStage.Idle -> stringResource(R.string.signing_in)
}
