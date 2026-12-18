package com.stardust.modernmywe.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.R

/**
 * The app's own sign-in, laid out to the approved design: one card per question, the portal's own
 * service-type list in a sheet, the portal's own error line, and one full-width button.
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
    readingTypes: Boolean = false,
    stage: com.stardust.modernmywe.portal.WorkStage = com.stardust.modernmywe.portal.WorkStage.Idle,
    onNumber: (String) -> Unit,
    onServiceType: (String) -> Unit,
    onPassword: (String) -> Unit,
    onCode: (String) -> Unit,
    onRefresh: () -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onOpenSite: () -> Unit,
    onForgot: () -> Unit = onOpenSite,
) {
    val c = appColors()
    val errorMessage = errorText(error)
    val passwordFocus = remember { FocusRequester() }
    val codeFocus = remember { FocusRequester() }
    var passwordVisible by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 19.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 18.dp)) {
            Body(stringResource(R.string.app_name), 27f, c.ink, FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Body(stringResource(R.string.sign_in_subtitle), 13f, c.sec)
        }

        LoginCard(stringResource(R.string.section_line)) {
            LoginField(
                value = number,
                placeholder = stringResource(R.string.service_number),
                keyboard = KeyboardType.Phone,
                imeAction = ImeAction.Next,
                onChange = onNumber,
                onNext = { passwordFocus.requestFocus() },
                onDone = onSubmit,
            )
        }

        if (serviceTypes.isNotEmpty() || readingTypes) {
            Spacer(Modifier.height(LoginCardGap))
            LoginCard(stringResource(R.string.section_service_type)) {
                ServiceTypeSelector(
                    selected = serviceType,
                    reading = readingTypes && serviceTypes.isEmpty(),
                    onOpen = { sheetOpen = true },
                )
            }
        }

        Spacer(Modifier.height(LoginCardGap))
        LoginCard(stringResource(R.string.section_password)) {
            LoginField(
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
                        modifier = Modifier.size(40.dp).semantics { contentDescription = label },
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                painterResource(if (passwordVisible) Oui.passwordHide else Oui.passwordShow),
                                contentDescription = null,
                                tint = c.ter,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                },
            )
        }

        if (captcha != null) {
            Spacer(Modifier.height(LoginCardGap))
            LoginCard(stringResource(R.string.section_verification)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CaptchaImage(captcha, Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Clickable(onClick = onRefresh) {
                        Row(
                            Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painterResource(Oui.refresh),
                                contentDescription = null,
                                tint = c.blue,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Body(stringResource(R.string.new_code), 13f, c.blue, FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LoginField(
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

        Spacer(Modifier.height(20.dp))
        Clickable(onClick = onForgot, modifier = Modifier.fillMaxWidth(), role = Role.Button) {
            Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.CenterEnd) {
                Body(stringResource(R.string.forgot_password), 14f, c.blue, FontWeight.SemiBold)
            }
        }

        if (busy) {
            Spacer(Modifier.height(14.dp))
            Body(stageText(stage), 13f, c.sec, FontWeight.Medium, Modifier.padding(horizontal = 4.dp))
        }

        Spacer(Modifier.height(27.dp))
        PrimaryButton(
            text = stringResource(if (busy) R.string.signing_in else R.string.sign_in),
            enabled = !busy,
            onClick = onSubmit,
        )

        Spacer(Modifier.height(20.dp))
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

        Spacer(Modifier.height(29.dp))
        Body(
            stringResource(R.string.privacy_note),
            12f,
            c.ter,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            align = TextAlign.Center,
        )
        Spacer(Modifier.height(40.dp))
    }

    if (sheetOpen) {
        ServiceSheet(
            options = serviceTypes,
            selected = serviceType,
            onSelect = {
                onServiceType(it)
                sheetOpen = false
            },
            onDismiss = { sheetOpen = false },
        )
    }
}

/** The gap between the sign-in cards, as the approved render measures it. */
private val LoginCardGap = 13.dp

/** One question per card: the label sits in the card, the field is a rounded box inside it. */
@Composable
private fun LoginCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().cardShadow(shape).background(c.card, shape).padding(16.dp)) {
        Body(title, 13f, c.sec, FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** A field in a card: the value at the start, an optional control at the end. */
@Composable
private fun LoginField(
    value: String,
    placeholder: String,
    keyboard: KeyboardType,
    imeAction: ImeAction,
    onChange: (String) -> Unit,
    onNext: () -> Unit = {},
    onDone: () -> Unit = {},
    secret: Boolean = false,
    focusRequester: FocusRequester? = null,
    textWeight: FontWeight = FontWeight.Medium,
    background: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = appColors()
    val shape = RoundedCornerShape(15.dp)
    val base = Modifier
        .fillMaxWidth()
        .height(49.dp)
        .background(background ?: c.fieldBg, shape)
        .then(if (background == null) Modifier.border(1.dp, c.fieldBorder, shape) else Modifier)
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
            fontWeight = textWeight,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        cursorBrush = SolidColor(c.blue),
        modifier = (if (focusRequester != null) base.focusRequester(focusRequester) else base),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Body(placeholder, 16f, c.ter)
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

/** The service-type field: the page's own answer once chosen, its chevron while it waits. */
@Composable
private fun ServiceTypeSelector(selected: String?, reading: Boolean, onOpen: () -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(15.dp)
    Clickable(
        onClick = onOpen,
        enabled = !reading,
        modifier = Modifier.fillMaxWidth().clip(shape).background(c.blueSoft),
    ) {
        Row(
            Modifier.fillMaxWidth().height(49.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(
                when {
                    reading -> stringResource(R.string.reading_service_types)
                    selected != null -> selected
                    else -> stringResource(R.string.service_type_hint)
                },
                17f,
                if (selected == null) c.sec else c.ink,
                FontWeight.SemiBold,
                Modifier.weight(1f),
            )
            if (!reading) {
                Spacer(Modifier.width(12.dp))
                Icon(
                    painterResource(Oui.arrowDown),
                    contentDescription = null,
                    tint = c.sec,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * The portal's own service-type list, in the app's sheet. Nothing is chosen for the user: a wrong
 * type would sign in to the wrong service.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ServiceSheet(
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize(), role = Role.Button) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(c.barTrack, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 12.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 5.dp)
                        .background(c.ter.copy(alpha = 0.42f), RoundedCornerShape(3.dp)),
                )
                Body(
                    stringResource(R.string.section_service_type),
                    17f,
                    c.ink,
                    FontWeight.SemiBold,
                    Modifier.padding(start = 26.dp, end = 26.dp, top = 14.dp, bottom = 6.dp),
                )
                options.forEachIndexed { i, option ->
                    if (i > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 26.dp)
                                .height(1.dp)
                                .background(c.divider),
                        )
                    }
                    Clickable(
                        onClick = { onSelect(option) },
                        role = Role.RadioButton,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.blueSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(serviceIcon(option)),
                                    contentDescription = null,
                                    tint = c.blue,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Body(option, 15f, c.ink, FontWeight.Medium, Modifier.weight(1f))
                            if (option == selected) {
                                Icon(
                                    painterResource(Oui.checked),
                                    contentDescription = null,
                                    tint = c.blue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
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


@Composable
private fun PrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val c = appColors()
    val shape = RoundedCornerShape(25.dp)
    Clickable(
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        modifier = Modifier.fillMaxWidth().clip(shape).background(if (enabled) c.blue else c.track),
    ) {
        Box(
            Modifier.fillMaxWidth().height(49.dp).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Body(text, 16f, if (enabled) c.onBlue else c.ter, FontWeight.SemiBold)
        }
    }
}

/**
 * The glyph for one service-type option, taken from the One UI icon set and chosen from the
 * option's own words: the portal's names are the input, in whatever language it sent them.
 */
private fun serviceIcon(label: String): Int {
    val l = label.lowercase()
    return when {
        l.contains("internet") || l.contains("\u0625\u0646\u062a\u0631\u0646\u062a") || l.contains("\u0627\u0646\u062a\u0631\u0646\u062a") ->
            Oui.wifi
        l.contains("land") || l.contains("\u0623\u0631\u0636\u064a") || l.contains("\u0627\u0631\u0636\u0649") || l.contains("\u062e\u0637") ->
            Oui.call
        else -> Oui.device
    }
}
