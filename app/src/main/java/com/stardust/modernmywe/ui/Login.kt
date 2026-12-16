package com.stardust.modernmywe.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The app's own sign-in, in the same card language as the rest of the app.
 *
 * The verification card appears only when the portal itself asked for a code; its image is the
 * portal's own picture, drawn inside the card.
 */
@Composable
fun LoginScreen(
    number: String,
    password: String,
    code: String,
    captcha: ByteArray?,
    error: String?,
    busy: Boolean,
    canClear: Boolean,
    onNumber: (String) -> Unit,
    onPassword: (String) -> Unit,
    onCode: (String) -> Unit,
    onRefresh: () -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onOpenSite: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(250.px)) {
            Txt("My We", 27f, C.Ink, capTop = 114, weight = FontWeight.Bold, left = 5)
            Txt("Sign in to your line", 13f, C.Sec, capTop = 186, left = 5)
        }

        InfoCard("Line") {
            Field(number, "Service number", KeyboardType.Number, false, onNumber)
        }
        Spacer(Modifier.height(CardGap))
        InfoCard("Password") {
            Field(password, "Password", KeyboardType.Password, true, onPassword)
        }
        if (captcha != null) {
            Spacer(Modifier.height(CardGap))
            InfoCard("Verification") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CaptchaImage(captcha, Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    Clickable(onRefresh) {
                        Body("New code", 13f, C.Blue, FontWeight.SemiBold, Modifier.padding(vertical = 6.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Field(code, "Type the letters", KeyboardType.Text, false, onCode)
            }
        }
        if (error != null) {
            Spacer(Modifier.height(14.dp))
            Body(error, 13f, C.Red, FontWeight.Medium, Modifier.padding(horizontal = 4.dp))
        }
        Spacer(Modifier.height(22.dp))
        PrimaryButton(if (busy) "Signing in\u2026" else "Sign in", !busy, onSubmit)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Clickable(onOpenSite) { Body("Open my.te.eg", 13f, C.Sec, FontWeight.Medium) }
            if (canClear) Clickable(onClear) { Body("Clear saved data", 13f, C.Sec, FontWeight.Medium) }
        }
        Spacer(Modifier.height(24.dp))
        Body(
            "Your password is kept encrypted on this phone, unlocked by your fingerprint, and never logged or exported.",
            11f, C.Ter, FontWeight.Normal, Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
fun UnlockScreen(busy: Boolean, error: String?, onUnlock: () -> Unit, onUsePassword: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().height(250.px)) {
            Txt("My We", 27f, C.Ink, capTop = 114, weight = FontWeight.Bold, left = 5)
            Txt("Unlock to see your line", 13f, C.Sec, capTop = 186, left = 5)
        }
        InfoCard("Fingerprint") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(C.BlueSoft),
                    contentAlignment = Alignment.Center,
                ) { FingerprintMark() }
                Spacer(Modifier.width(16.dp))
                Column {
                    Body(if (busy) "Waiting for your fingerprint" else "Your sign-in is saved", 15f, C.Ink, FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Body("Tap Unlock to open your line", 12f, C.Sec)
                }
            }
        }
        if (error != null) {
            Spacer(Modifier.height(14.dp))
            Body(error, 13f, C.Red, FontWeight.Medium, Modifier.padding(horizontal = 4.dp))
        }
        Spacer(Modifier.height(22.dp))
        PrimaryButton(if (busy) "Unlocking\u2026" else "Unlock", !busy, onUnlock)
        Spacer(Modifier.height(16.dp))
        Clickable(onUsePassword) { Body("Sign in with my password instead", 13f, C.Sec, FontWeight.Medium) }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun FingerprintMark() {
    androidx.compose.foundation.Canvas(Modifier.size(26.dp)) {
        val w = 2.2f * density / 3f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        for (i in 0..2) {
            val r = size.minDimension * (0.20f + 0.14f * i)
            drawArc(
                color = C.Blue,
                startAngle = 200f + i * 6f,
                sweepAngle = 140f + (2 - i) * 20f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(cx - r, cy - r),
                size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                style = stroke,
            )
        }
    }
}

@Composable
private fun CaptchaImage(bytes: ByteArray, modifier: Modifier = Modifier) {
    val bmp = remember(bytes) {
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
    }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.height(64.dp).clip(shape).background(C.White).border(1.dp, C.FieldBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Verification image",
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Body("Image not loaded", 12f, C.Ter)
        }
    }
}

@Composable
private fun Field(
    value: String,
    placeholder: String,
    keyboard: KeyboardType,
    secret: Boolean,
    onChange: (String) -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(
            fontSize = 17.sp,
            color = C.Ink,
            fontWeight = FontWeight.Medium,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        cursorBrush = SolidColor(C.Blue),
        modifier = Modifier.fillMaxWidth().background(C.FieldBg, shape).border(1.dp, C.FieldBorder, shape)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) BasicText(placeholder, style = TextStyle(fontSize = 15.sp, color = C.Ter))
                inner()
            }
        },
    )
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape).background(if (enabled) C.Blue else C.Track)
            .clickable(enabled = enabled, onClick = onClick).padding(vertical = 17.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            style = TextStyle(fontSize = 16.sp, color = if (enabled) Color.White else C.Ter, fontWeight = FontWeight.SemiBold),
        )
    }
}
