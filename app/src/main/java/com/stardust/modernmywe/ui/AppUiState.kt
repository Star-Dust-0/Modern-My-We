package com.stardust.modernmywe.ui

import com.stardust.modernmywe.data.LineData

/** Debug-only start options so screens can be captured without a live account. */
data class Launch(val demo: Boolean = false, val screen: String = "")

enum class AppPhase { Locked, Login, Working, Ready }

/**
 * The one immutable description of what the app is showing. Every screen reads this and nothing
 * else, so a screen can never disagree with the state machine behind it.
 */
data class AppUiState(
    val phase: AppPhase = AppPhase.Locked,
    val tab: Int = 0,
    val lineData: LineData? = null,
    val lastUpdatedMillis: Long? = null,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val captchaBytes: ByteArray? = null,
    val showSite: Boolean = false,
    val hasSavedCreds: Boolean = false,
    val selectedLineIndex: Int = 0,
    val lines: List<String> = emptyList(),
    val number: String = "",
    val password: String = "",
    val code: String = "",
    val busy: Boolean = false,
    val demo: Boolean = false,
    val note: String? = null,
)
