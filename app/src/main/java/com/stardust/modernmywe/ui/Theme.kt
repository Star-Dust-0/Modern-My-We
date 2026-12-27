package com.stardust.modernmywe.ui

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Shapes
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Calm, neutral-first Android palette anchored by WE's signature purple (#702082).
 *
 * Surfaces stay strictly neutral so data and typography lead; WE purple is reserved for primary
 * actions, active progress, and active navigation states. Dark mode follows Material 3 tonal
 * surface steps instead of shadows or tinted glows.
 */
@Immutable
data class AppColors(
    val bg: Color,
    val card: Color,
    val fieldBg: Color,
    val fieldBorder: Color,
    val ink: Color,
    val sec: Color,
    val ter: Color,
    /** Filled button background — always high-contrast with [onPrimary] white text. */
    val primary: Color,
    /** Readable brand accent for rings, progress bars, links, and active icons. */
    val accent: Color,
    val primaryPressed: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val primarySoftInk: Color,
    val track: Color,
    val divider: Color,
    val errorBg: Color,
    val errorInk: Color,
    val red: Color,
    val green: Color,
    val amber: Color,
    val amberSoft: Color,
    val navBg: Color,
    val navBorder: Color,
    val surfaceElevated: Color,
)

val LightColors = AppColors(
    bg = Color(0xFFF5F5F7),
    card = Color(0xFFFFFFFF),
    fieldBg = Color(0xFFEFEFF3),
    fieldBorder = Color(0xFFE2E2E8),
    ink = Color(0xFF121216),
    sec = Color(0xFF63636E),
    ter = Color(0xFF91919D),
    primary = Color(0xFF702082),
    accent = Color(0xFF702082),
    primaryPressed = Color(0xFF5A1869),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFF2E8F6),
    primarySoftInk = Color(0xFF641B75),
    track = Color(0xFFE6E6EC),
    divider = Color(0xFFEBEBF0),
    errorBg = Color(0xFFFDECEC),
    errorInk = Color(0xFFB42318),
    red = Color(0xFFD92D20),
    green = Color(0xFF15803D),
    amber = Color(0xFFB45309),
    amberSoft = Color(0xFFFEF3C7),
    navBg = Color(0xF5FFFFFF),
    navBorder = Color(0xFFE6E6EC),
    surfaceElevated = Color(0xFFFFFFFF),
)

val DarkColors = AppColors(
    bg = Color(0xFF0E0E11),
    card = Color(0xFF18181D),
    fieldBg = Color(0xFF222229),
    fieldBorder = Color(0xFF2E2E37),
    ink = Color(0xFFF4F4F7),
    sec = Color(0xFFA0A0AB),
    ter = Color(0xFF70707B),
    primary = Color(0xFF8A34A0),
    accent = Color(0xFFC890EA),
    primaryPressed = Color(0xFF752A88),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFF2B1C33),
    primarySoftInk = Color(0xFFE2B8F8),
    track = Color(0xFF2A2A33),
    divider = Color(0xFF25252E),
    errorBg = Color(0xFF2E171A),
    errorInk = Color(0xFFF8A5A8),
    red = Color(0xFFFF6B60),
    green = Color(0xFF4ADE80),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xFF33260C),
    navBg = Color(0xF21B1B21),
    navBorder = Color(0xFF2C2C36),
    surfaceElevated = Color(0xFF222229),
)

val LocalColors = staticCompositionLocalOf { LightColors }

/** Whether the active theme is dark. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** Current colour tokens, following the app's appearance setting. */
@Composable
fun appColors(): AppColors = LocalColors.current

/** Material 3 corner scale shared across cards, sheets, and dialogs. */
private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun WeTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val material = if (dark) {
        darkColors(
            primary = c.primary,
            primaryVariant = c.primaryPressed,
            secondary = c.accent,
            secondaryVariant = c.primaryPressed,
            background = c.bg,
            surface = c.surfaceElevated,
            error = c.red,
            onPrimary = c.onPrimary,
            onSecondary = c.onPrimary,
            onBackground = c.ink,
            onSurface = c.ink,
            onError = c.onPrimary,
        )
    } else {
        lightColors(
            primary = c.primary,
            primaryVariant = c.primaryPressed,
            secondary = c.accent,
            secondaryVariant = c.primaryPressed,
            background = c.bg,
            surface = c.surfaceElevated,
            error = c.red,
            onPrimary = c.onPrimary,
            onSecondary = c.onPrimary,
            onBackground = c.ink,
            onSurface = c.ink,
            onError = c.onPrimary,
        )
    }
    CompositionLocalProvider(LocalColors provides c, LocalDarkTheme provides dark) {
        MaterialTheme(colors = material, shapes = AppShapes) { content() }
    }
}

/** The three appearance modes offered in Settings. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Persists the appearance choice across launches. */
object ThemePref {
    private const val PREFS = "mmw_settings"
    private const val KEY = "theme_mode"

    fun load(context: Context): ThemeMode {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    fun save(context: Context, mode: ThemeMode) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, mode.name).apply()
    }
}
