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
 * The app's colour and glassmorphic surface palette, anchored in WE's signature purple.
 * Every screen reads from [LocalColors], so light and OLED dark themes stay completely cohesive.
 */
@Immutable
data class AppColors(
    val bg: Color,
    val card: Color,
    val cardBottom: Color,
    val fieldBg: Color,
    val fieldBorder: Color,
    val ink: Color,
    val sec: Color,
    val ter: Color,
    val primary: Color,
    val primaryGlow: Color,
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
    val greenSoft: Color,
    /** The middle warning state: a quota that is getting low, not gone yet. */
    val amber: Color,
    val amberSoft: Color,
    /** The floating frosted glass navigation bar surface and specular rim. */
    val navBg: Color,
    val navBorder: Color,
    val surfaceElevated: Color,
    val surfaceVariant: Color,
    val primaryContainerText: Color,
    val pillBorder: Color,
    /** Specular glass borders: bright top-start highlight fading to a subtle tinted rim. */
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val heroTintStart: Color,
    val heroTintEnd: Color,
    /** Ambient living background aura orbs visible softly behind frosted glass surfaces. */
    val auraPrimary: Color,
    val auraSecondary: Color,
    val auraAccent: Color,
)

val LightColors = AppColors(
    bg = Color(0xFFF3F0F9),
    card = Color(0xE0FFFFFF),
    cardBottom = Color(0xB8FAF8FF),
    fieldBg = Color(0xCCECE8F5),
    fieldBorder = Color(0xFFDCD6EA),
    ink = Color(0xFF14111D),
    sec = Color(0xFF605B70),
    ter = Color(0xFF8E89A0),
    primary = Color(0xFF702082),
    primaryGlow = Color(0xFFA23EC0),
    primaryPressed = Color(0xFF5B186B),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFEFE1F7),
    primarySoftInk = Color(0xFF6A1B7D),
    track = Color(0xFFE4DFEE),
    divider = Color(0x1F5E4878),
    errorBg = Color(0xFFFCE8E8),
    errorInk = Color(0xFFC62828),
    red = Color(0xFFD92D20),
    green = Color(0xFF15803D),
    greenSoft = Color(0xFFE3F7EB),
    amber = Color(0xFFC26A06),
    amberSoft = Color(0xFFFEF0D1),
    navBg = Color(0xE8FFFFFF),
    navBorder = Color(0xCCFFFFFF),
    surfaceElevated = Color(0xF5FFFFFF),
    surfaceVariant = Color(0xFFECE8F5),
    primaryContainerText = Color(0xFF6A1B7D),
    pillBorder = Color(0xFFD8D0E8),
    glassBorderTop = Color(0xF2FFFFFF),
    glassBorderBottom = Color(0x2B702082),
    heroTintStart = Color(0x208D30B5),
    heroTintEnd = Color(0x0A5B6DF0),
    auraPrimary = Color(0x2E9B30C4),
    auraSecondary = Color(0x1F5F6DF2),
    auraAccent = Color(0x1CD946A8),
)

val DarkColors = AppColors(
    bg = Color(0xFF06050A),
    card = Color(0xCC1B1726),
    cardBottom = Color(0xA812101B),
    fieldBg = Color(0xCC242032),
    fieldBorder = Color(0xFF352F47),
    ink = Color(0xFFF7F5FC),
    sec = Color(0xFFA9A2BC),
    ter = Color(0xFF77708B),
    primary = Color(0xFF9B3FD0),
    primaryGlow = Color(0xFFC56DF7),
    primaryPressed = Color(0xFF7E2BAE),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFF2E1A3D),
    primarySoftInk = Color(0xFFE2AEFA),
    track = Color(0xFF2B2638),
    divider = Color(0x29FFFFFF),
    errorBg = Color(0xFF33161B),
    errorInk = Color(0xFFFFA5AB),
    red = Color(0xFFFF6B60),
    green = Color(0xFF3DD68C),
    greenSoft = Color(0xFF102C20),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xFF38280A),
    navBg = Color(0xDE161321),
    navBorder = Color(0x38FFFFFF),
    surfaceElevated = Color(0xF21E1A2B),
    surfaceVariant = Color(0xFF242032),
    primaryContainerText = Color(0xFFE2AEFA),
    pillBorder = Color(0xFF38314A),
    glassBorderTop = Color(0x3DFFFFFF),
    glassBorderBottom = Color(0x22A855F7),
    heroTintStart = Color(0x309B3FD0),
    heroTintEnd = Color(0x144C2FA0),
    auraPrimary = Color(0x478E35A8),
    auraSecondary = Color(0x304B2FA0),
    auraAccent = Color(0x26C03EA6),
)

val LocalColors = staticCompositionLocalOf { LightColors }

/** Whether the palette in use is the dark one, for the few surfaces that differ by more than colour. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** The current colours, following the app's own theme setting. */
@Composable
fun appColors(): AppColors = LocalColors.current

/** The corner radii the app uses, so a Material surface and a hand-built glass card share them. */
private val AppShapes = Shapes(
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(26.dp),
    large = RoundedCornerShape(30.dp),
)

/**
 * The app's theme: its own glassmorphic colours, and Material's on top of them.
 *
 * Material has to be told as well so dialogs, dropdowns, and ripples match the active palette.
 */
@Composable
fun WeTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val material = if (dark) {
        darkColors(
            primary = c.primary,
            primaryVariant = c.primaryPressed,
            secondary = c.primaryGlow,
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
            secondary = c.primaryGlow,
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
