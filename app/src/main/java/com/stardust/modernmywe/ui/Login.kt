package com.stardust.modernmywe.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.R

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
    error: AppError?,
    busy: Boolean,
    canClear: Boolean,
    serviceTypes: List<String>,
    serviceType: String?,
    onNumber: (String) -> Unit,
    onServiceType: (String) -> Unit,
    onPassword: (String) -> Unit,
    onCode: (String) -> Unit,
    onRefresh: () -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onOpenSite: () -> Unit,
) {
    val c = appColors()
    val errorMessage = errorText(error)
    val passwordFocus = remember { FocusRequester() }
    val codeFocus = remember { FocusRequester() }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 20.dp)) {
            Body(stringResource(R.string.app_name), 27f, c.ink, FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Body(stringResource(R.string.sign_in_subtitle), 13f, c.sec)
        }

        InfoCard(stringResource(R.string.section_line)) {
            Field(
                value = number,
                placeholder = stringResource(R.string.service_number),
                keyboard = KeyboardType.Phone,
                imeAction = ImeAction.Next,
                onChange = onNumber,
                onNext = { passwordFocus.requestFocus() },
                onDone = onSubmit,
            )
        }
        if (serviceTypes.isNotEmpty()) {
            Spacer(Modifier.height(CardGap))
            InfoCard(stringResource(R.string.section_service_type)) {
                ServiceTypeField(
                    options = serviceTypes,
                    selected = serviceType,
                    onSelect = onServiceType,
                )
            }
        }
        Spacer(Modifier.height(CardGap))
        InfoCard(stringResource(R.string.section_password)) {
            Field(
                value = password,
                placeholder = stringResource(R.string.password_label),
                keyboard = KeyboardType.Password,
                secret = !passwordVisible,
                imeAction = if (captcha != null) ImeAction.Next else ImeAction.Done,
                onChange = onPassword,
                onNext = { if (captcha != null) codeFocus.requestFocus() },
                onDone = onSubmit,
                focusRequester = passwordFocus,
                trailing = {
                    val label = stringResource(if (passwordVisible) R.string.hide_password else R.string.show_password)
                    Clickable(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.size(48.dp).semantics { contentDescription = label },
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(24.dp)) { iconEye(36f, 36f, c.ter) }
                            if (passwordVisible) {
                                Canvas(Modifier.size(24.dp)) {
                                    drawLine(c.ter, Offset(u(8f), u(64f)), Offset(u(64f), u(8f)), strokeWidth = u(3f))
                                }
                            }
                        }
                    }
                },
            )
        }
        if (captcha != null) {
            Spacer(Modifier.height(CardGap))
            InfoCard(stringResource(R.string.section_verification)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CaptchaImage(captcha, Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Clickable(onClick = onRefresh) {
                        Box(Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                            Body(stringResource(R.string.new_code), 13f, c.blue, FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Field(
                    value = code,
                    placeholder = stringResource(R.string.code_hint),
                    keyboard = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                    onChange = onCode,
                    onNext = onSubmit,
                    onDone = onSubmit,
                    focusRequester = codeFocus,
                )
            }
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(14.dp))
            Body(errorMessage, 13f, c.red, FontWeight.Medium, Modifier.padding(horizontal = 4.dp))
        }
        Spacer(Modifier.height(22.dp))
        PrimaryButton(
            text = stringResource(if (busy) R.string.signing_in else R.string.sign_in),
            enabled = !busy,
            onClick = onSubmit,
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Clickable(onClick = onOpenSite) {
                Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.open_site), 13f, c.sec, FontWeight.Medium)
                }
            }
            if (canClear) {
                Clickable(onClick = onClear) {
                    Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        Body(stringResource(R.string.clear_saved_data), 13f, c.sec, FontWeight.Medium)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Body(stringResource(R.string.privacy_note), 11f, c.ter, modifier = Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
fun UnlockScreen(busy: Boolean, error: AppError?, onUnlock: () -> Unit, onUsePassword: () -> Unit) {
    val c = appColors()
    val errorMessage = errorText(error)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 20.dp)) {
            Body(stringResource(R.string.app_name), 27f, c.ink, FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Body(stringResource(R.string.unlock_subtitle), 13f, c.sec)
        }
        InfoCard(stringResource(R.string.account_lock)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(c.blueSoft),
                    contentAlignment = Alignment.Center,
                ) { FingerprintMark() }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Body(
                        stringResource(if (busy) R.string.waiting_fingerprint else R.string.saved_sign_in),
                        15f, c.ink, FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Body(stringResource(R.string.tap_unlock), 12f, c.sec)
                }
            }
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(14.dp))
            Body(errorMessage, 13f, c.red, FontWeight.Medium, Modifier.padding(horizontal = 4.dp))
        }
        Spacer(Modifier.height(22.dp))
        PrimaryButton(
            text = stringResource(if (busy) R.string.unlocking else R.string.unlock),
            enabled = !busy,
            onClick = onUnlock,
        )
        Spacer(Modifier.height(12.dp))
        Clickable(onClick = onUsePassword) {
            Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                Body(stringResource(R.string.sign_in_with_password), 13f, c.sec, FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun FingerprintMark() {
    val c = appColors()
    Canvas(Modifier.size(26.dp)) {
        val w = 2.2f * density / 3f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = w,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        for (i in 0..2) {
            val r = size.minDimension * (0.20f + 0.14f * i)
            drawArc(
                color = c.blue,
                startAngle = 200f + i * 6f,
                sweepAngle = 140f + (2 - i) * 20f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                style = stroke,
            )
        }
    }
}

@Composable
private fun CaptchaImage(bytes: ByteArray, modifier: Modifier = Modifier) {
    val c = appColors()
    val label = stringResource(R.string.verification_image)
    val bmp = remember(bytes) {
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
    }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.height(64.dp).clip(shape).background(c.card).border(1.dp, c.fieldBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Body(stringResource(R.string.image_not_loaded), 12f, c.ter)
        }
    }
}

@Composable
private fun Field(
    value: String,
    placeholder: String,
    keyboard: KeyboardType,
    imeAction: ImeAction,
    onChange: (String) -> Unit,
    onNext: () -> Unit = {},
    onDone: () -> Unit = {},
    secret: Boolean = false,
    focusRequester: FocusRequester? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = appColors()
    val shape = RoundedCornerShape(16.dp)
    val base = Modifier.fillMaxWidth().background(c.fieldBg, shape).border(1.dp, c.fieldBorder, shape)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = imeAction),
        keyboardActions = KeyboardActions(onNext = { onNext() }, onDone = { onDone() }),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(
            fontSize = 17.sp,
            color = c.ink,
            fontWeight = FontWeight.Medium,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        cursorBrush = SolidColor(c.blue),
        modifier = (if (focusRequester != null) base.focusRequester(focusRequester) else base)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        decorationBox = { inner ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Body(placeholder, 15f, c.ter)
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

/**
 * The service type the portal asked for, in the app's own card.
 *
 * The options are the portal's own list, read from its page, so the app never guesses a service
 * name. Nothing is chosen for the user: a wrong type would send the sign-in to the wrong service.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ServiceTypeField(options: List<String>, selected: String?, onSelect: (String) -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(16.dp)
    var open by remember { mutableStateOf(false) }
    Clickable(onClick = { open = true }, role = Role.Button) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (open) c.blueSoft else c.fieldBg, shape)
                .border(1.dp, if (open) c.blueSoft else c.fieldBorder, shape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(
                selected ?: stringResource(R.string.service_type_hint),
                15f,
                if (selected == null) c.ter else c.ink,
                FontWeight.Medium,
                Modifier.weight(1f),
            )
            Canvas(Modifier.size(18.dp)) { iconChevron(27f, 27f, c.ter) }
        }
    }
    if (!open) return
    // One UI's own way of asking: the page dims and a sheet rises from the bottom with the choices
    // the portal's page gave. The app draws it itself so the choice is a plain tap, not a web menu.
    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = { open = false },
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = { open = false }, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 12.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 5.dp)
                        .background(c.dot, RoundedCornerShape(3.dp)),
                )
                Body(
                    stringResource(R.string.section_service_type),
                    13f,
                    c.sec,
                    FontWeight.SemiBold,
                    Modifier.padding(start = 26.dp, end = 26.dp, top = 14.dp, bottom = 4.dp),
                )
                options.forEachIndexed { i, option ->
                    if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 26.dp).height(1.dp).background(c.divider))
                    Clickable(onClick = { onSelect(option); open = false }, role = Role.RadioButton) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Body(
                                option,
                                16f,
                                c.ink,
                                if (option == selected) FontWeight.Bold else FontWeight.Normal,
                                Modifier.weight(1f),
                            )
                            if (option == selected) {
                                Body("\u2713", 16f, c.blue, FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(20.dp)
    Clickable(
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        modifier = Modifier.fillMaxWidth().clip(shape).background(if (enabled) c.blue else c.track),
    ) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Body(text, 16f, if (enabled) c.onBlue else c.ter, FontWeight.SemiBold)
        }
    }
}
