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
 * The app's own colour set, in WE's purple. Every screen reads it from [LocalColors], so light and
 * dark are one switch and no screen keeps its own hardcoded colour.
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
    val primary: Color,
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
    /** The middle warning state: a quota that is getting low, not gone yet. */
    val amber: Color,
    val amberSoft: Color,
    /** The floating bar's own surface: darker than a card in the dark theme, white in the light one. */
    val navBg: Color,
    val navBorder: Color,
    // Named by the design plan without a value of their own; each points at the token it means.
    val surfaceElevated: Color,
    val surfaceVariant: Color,
    val primaryContainerText: Color,
    val pillBorder: Color,
)


val LightColors = AppColors(
    bg = Color(0xFFF7F7F9),
    card = Color(0xFFFFFFFF),
    fieldBg = Color(0xFFEFEFF2),
    fieldBorder = Color(0xFFE2E2E8),
    ink = Color(0xFF111114),
    sec = Color(0xFF6B6E78),
    ter = Color(0xFF9A9CA6),
    primary = Color(0xFF702082),
    primaryPressed = Color(0xFF5B186B),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFF3E8F8),
    primarySoftInk = Color(0xFF702082),
    track = Color(0xFFE8E8EE),
    divider = Color(0xFFECECF1),
    errorBg = Color(0xFFFDECEC),
    errorInk = Color(0xFFC62828),
    red = Color(0xFFD92D20),
    green = Color(0xFF16A34A),
    amber = Color(0xFFD97706),
    amberSoft = Color(0xFFFEF3C7),
    navBg = Color(0xFFFFFFFF),
    navBorder = Color(0x00000000),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEFEFF2),
    primaryContainerText = Color(0xFF702082),
    pillBorder = Color(0xFFE2E2E8),
)

val DarkColors = AppColors(
    bg = Color(0xFF000000),
    card = Color(0xFF161618),
    fieldBg = Color(0xFF222226),
    fieldBorder = Color(0xFF2E2E34),
    ink = Color(0xFFF5F5F7),
    sec = Color(0xFF9E9EA7),
    ter = Color(0xFF6E6E77),
    primary = Color(0xFF8E35A8),
    primaryPressed = Color(0xFF7A2A92),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFF2B1833),
    primarySoftInk = Color(0xFFD799EC),
    track = Color(0xFF2A2A30),
    divider = Color(0xFF242429),
    errorBg = Color(0xFF2E1618),
    errorInk = Color(0xFFF4A5A8),
    red = Color(0xFFFF6B60),
    green = Color(0xFF3DD68C),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xFF3A2A0A),
    navBg = Color(0xFF141417),
    navBorder = Color(0xFF2A2A30),
    // A real step above the card, so a popup or a sheet reads as floating over the screen instead
    // of blending into the card it covers.
    surfaceElevated = Color(0xFF1F1F25),
    surfaceVariant = Color(0xFF222226),
    primaryContainerText = Color(0xFFD799EC),
    pillBorder = Color(0xFF2E2E34),
)

val LocalColors = staticCompositionLocalOf { LightColors }

/** Whether the palette in use is the dark one, for the few surfaces that differ by more than colour. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** The current colours, following the app's own theme setting. */
@Composable
fun appColors(): AppColors = LocalColors.current

/** The corner radii the app uses, so a Material surface and a hand-built card share them. */
private val AppShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
)

/**
 * The app's theme: its own colours, and Material's on top of them.
 *
 * Material has to be told as well. Without it every Material component - a dialog, a dropdown, a
 * ripple - drew its own default light surface, which is white text on white in the dark theme and
 * unreadable ink on white in the light one. The colours below are the same [AppColors] values the
 * app draws with, so the two never disagree.
 */
@Composable
fun WeTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val material = if (dark) {
        darkColors(
            primary = c.primary,
            primaryVariant = c.primaryPressed,
            secondary = c.primary,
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
            secondary = c.primary,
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

/** The three choices the app offers for its appearance. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Remembers the appearance choice between launches. */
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
