package com.stardust.modernmywe.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The app's own colour set. Every screen reads it from [LocalColors], so light and dark are one
 * switch and no screen keeps its own hardcoded colour.
 */
@Immutable
data class AppColors(
    val bg: Color,
    val card: Color,
    val ink: Color,
    val sec: Color,
    val ter: Color,
    val blue: Color,
    val onBlue: Color,
    val blueSoft: Color,
    val green: Color,
    val orange: Color,
    val orangeSoft: Color,
    val track: Color,
    val barTrack: Color,
    val dot: Color,
    val navIcon: Color,
    val divider: Color,
    val fieldBg: Color,
    val fieldBorder: Color,
    val red: Color,
)

val LightColors = AppColors(
    bg = Color(0xFFF4F5F8),
    card = Color(0xFFFFFFFF),
    ink = Color(0xFF101114),
    sec = Color(0xFF6C6F78),
    ter = Color(0xFF9A9DA5),
    blue = Color(0xFF3E7BFA),
    onBlue = Color(0xFFFFFFFF),
    blueSoft = Color(0xFFE9F0FF),
    green = Color(0xFF17B26A),
    orange = Color(0xFFE89816),
    orangeSoft = Color(0xFFFFF1DC),
    track = Color(0xFFE9EAEF),
    barTrack = Color(0xFFF6F7FB),
    dot = Color(0xFFDCDEE4),
    navIcon = Color(0xFF989BA4),
    divider = Color(0xFFEDEEF2),
    fieldBg = Color(0xFFF6F7FA),
    fieldBorder = Color(0xFFE8E9EE),
    red = Color(0xFFD92D20),
)

val DarkColors = AppColors(
    bg = Color(0xFF0E0F12),
    card = Color(0xFF1A1C21),
    ink = Color(0xFFF3F4F6),
    sec = Color(0xFFA7AAB3),
    ter = Color(0xFF7C8089),
    blue = Color(0xFF7AA2FF),
    onBlue = Color(0xFF0B1220),
    blueSoft = Color(0xFF212A3D),
    green = Color(0xFF3DD68C),
    orange = Color(0xFFF0A93A),
    orangeSoft = Color(0xFF3A2E17),
    track = Color(0xFF2A2D35),
    barTrack = Color(0xFF23262D),
    dot = Color(0xFF3A3D45),
    navIcon = Color(0xFF8B8F98),
    divider = Color(0xFF262930),
    fieldBg = Color(0xFF20232A),
    fieldBorder = Color(0xFF2E323B),
    red = Color(0xFFFF6B60),
)

val LocalColors = staticCompositionLocalOf { LightColors }

/** The current colours, following the phone's light/dark setting. */
@Composable
fun appColors(): AppColors = LocalColors.current

@Composable
fun WeTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalColors provides if (dark) DarkColors else LightColors) { content() }
}
