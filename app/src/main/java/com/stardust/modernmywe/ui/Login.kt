package com.stardust.modernmywe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(
    initialNumber: String,
    initialPassword: String,
    busy: Boolean,
    error: String?,
    showDemo: Boolean = false,
    onDemo: () -> Unit = {},
    onPortalProbe: () -> Unit = {},
    onSignIn: (String, String) -> Unit,
) {
    var number by rememberSaveable { mutableStateOf(initialNumber) }
    var password by rememberSaveable { mutableStateOf(initialPassword) }
    var showPassword by remember { mutableStateOf(false) }
    val soon = comingSoon()
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg, C.BgBottom)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Box(Modifier.fillMaxWidth().height(2400.px)) {
                // Logo tile
                val logoShape = RoundedCornerShape(80.px)
                Box(
                    Modifier.align(Alignment.TopCenter).offset(y = 528.px).size(264.px).cardShadow(logoShape).background(C.Blue, logoShape),
                ) { Canvas(Modifier.fillMaxSize()) { iconPhoneLogo(132f, 132f, Color.White) } }
                Txt("My Line", 28f, C.Ink, capTop = 905, weight = FontWeight.Bold, centerX = 468)
                Txt("Sign in with your my.te.eg account", 12.8f, C.Sec, capTop = 1021, centerX = 468)

                Field("Mobile number", number, { number = it.filter { c -> c.isDigit() || c == ' ' }.take(13) }, top = 1158, labelTop = 1194, valueTop = 1246,
                    keyboard = KeyboardType.Phone, visual = VisualTransformation.None) {
                    Canvas(Modifier.fillMaxSize()) { iconSim(38f, 102f, C.Ter) }
                }
                Field("Password", password, { password = it }, top = 1386, labelTop = 1422, valueTop = 1480,
                    keyboard = KeyboardType.Password, visual = VisualTransformation.None, hidden = !showPassword) {
                    Clickable({ showPassword = !showPassword }, Modifier.fillMaxSize()) {
                        Canvas(Modifier.fillMaxSize()) { iconEye(38f, 102f, C.Ter) }
                    }
                }

                // Sign in
                val btn = RoundedCornerShape(50)
                Clickable(
                    { if (!busy && number.isNotBlank() && password.isNotEmpty()) onSignIn(number.filter { it.isDigit() }, password) },
                    Modifier.align(Alignment.TopStart).offset(y = 1650.px).fillMaxWidth().height(168.px).clip(btn).background(C.Blue),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        BasicText(if (busy) "Signing in..." else "Sign in", style = TextStyle(fontSize = 17.sp3, color = Color.White, fontWeight = FontWeight.Medium))
                    }
                }
                if (error != null) {
                    Txt(error, 12f, Color(0xFFD93025), capTop = 1840, centerX = 468)
                }
                // Forgot password (the SMS reset flow comes after v0.1)
                Clickable({ soon("Password reset") }, Modifier.align(Alignment.TopCenter).offset(y = (1974 - 12).px).height(60.px).width(520.px)) {}
                Txt("Forgot your password?", 12f, C.Sec, capTop = 1974, centerX = 468)

                if (showDemo) {
                    Clickable(onDemo, Modifier.align(Alignment.TopCenter).offset(y = (2078).px).height(66.px).width(520.px)) {}
                    Txt("Demo data (debug build only)", 12f, C.Blue, capTop = 2090, weight = FontWeight.Medium, centerX = 468)
                    Clickable(onPortalProbe, Modifier.align(Alignment.TopCenter).offset(y = (2118).px).height(66.px).width(520.px)) {}
                    Txt("my.te.eg in WebView (debug build only)", 12f, C.Blue, capTop = 2130, weight = FontWeight.Medium, centerX = 468)
                }
                Txt("Usage, bills and bundles come from my.te.eg.", 10.6f, C.Ter, capTop = 2184, centerX = 468)
                Txt("Your password goes only to my.te.eg.", 10.6f, C.Ter, capTop = 2233, centerX = 468)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    top: Int,
    labelTop: Int,
    valueTop: Int,
    keyboard: KeyboardType,
    visual: VisualTransformation,
    hidden: Boolean = false,
    trailing: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(64.px)
    Box(
        Modifier.align(Alignment.TopStart).offset(y = top.px).fillMaxWidth().height(192.px)
            .background(C.FieldBg, shape).border(1.dp, C.FieldBorder, shape),
    ) {
        Txt(label, 10.2f, Color(0xFFA0A3AB), capTop = labelTop - top, left = 56)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            visualTransformation = visual,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
            cursorBrush = SolidColor(C.Blue),
            textStyle = TextStyle(fontSize = 14.75f.sp, color = if (hidden) Color.Transparent else C.Ink, fontWeight = FontWeight.SemiBold, platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.align(Alignment.TopStart)
                .offset(x = (56 / 3f).dp, y = ((valueTop - top) / 3f - 0.217f * 15f).dp).width(250.dp),
        )
        if (hidden) {
            Canvas(Modifier.fillMaxSize()) {
                for (i in value.indices) {
                    drawOval(C.Ink, androidx.compose.ui.geometry.Offset(u(54f + i * 27f), u(96f)), androidx.compose.ui.geometry.Size(u(12f), u(31f)))
                }
            }
        }
        Box(Modifier.align(Alignment.TopEnd).fillMaxHeight().width(110.px)) { trailing() }
    }
}
