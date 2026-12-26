package com.stardust.modernmywe.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.portal.LineKind
import com.stardust.modernmywe.portal.ServiceNumbers
import com.stardust.modernmywe.portal.WorkStage
import com.stardust.modernmywe.security.SavedAccountMeta
import kotlinx.coroutines.delay

/**
 * Modern glassmorphic sign-in screen: brand header over the ambient WE purple aura, optional
 * one-tap saved accounts glass card, frosted form container with glowing active field rims,
 * RTL-safe animated switch, gradient primary CTA, and security disclaimer.
 */
@Composable
fun LoginScreen(
    number: String,
    password: String,
    error: AppError?,
    busy: Boolean,
    canClear: Boolean,
    serviceTypes: List<String>,
    serviceType: String?,
    readingTypes: Boolean = false,
    stage: WorkStage = WorkStage.Idle,
    rememberMe: Boolean = true,
    onRememberMe: (Boolean) -> Unit = {},
    onNumber: (String) -> Unit,
    onServiceType: (String) -> Unit,
    onPassword: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onOpenSite: () -> Unit,
    onForgot: () -> Unit = onOpenSite,
    onRegister: () -> Unit = onOpenSite,
    savedAccounts: List<SavedAccountMeta> = emptyList(),
    onSelectSavedAccount: (String) -> Unit = {},
    onManageSaved: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
) {
    val c = appColors()
    val errorMessage = errorText(error)
    val passwordFocus = remember { FocusRequester() }
    var passwordVisible by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }
    var optionsOpen by remember { mutableStateOf(false) }
    val moreLabel = stringResource(R.string.more_options)
    val kind = remember(number) { ServiceNumbers.kind(number) }
    val showsServiceType = kind == LineKind.Landline && (serviceTypes.isNotEmpty() || readingTypes)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        BrandRow(
            trailing = {
                Box {
                    Clickable(
                        onClick = { optionsOpen = true },
                        scaleOnPress = true,
                        modifier = Modifier
                            .size(44.dp)
                            .glassIconSurface(CircleShape)
                            .semantics { contentDescription = moreLabel },
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                painterResource(Oui.more),
                                contentDescription = null,
                                tint = c.ink,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    OneUiPopupMenu(
                        expanded = optionsOpen,
                        onDismiss = { optionsOpen = false },
                        offsetY = 48.dp,
                        items = listOf(
                            PopupMenuItem(stringResource(R.string.about_title), Oui.info) { onOpenAbout() },
                            PopupMenuItem(stringResource(R.string.app_update), Oui.refresh) { onOpenUpdate() },
                        ),
                    )
                }
            },
        )

        Spacer(Modifier.height(24.dp))
        Body(stringResource(R.string.login_title), 32f, c.ink, FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        Body(stringResource(R.string.login_subtitle), 14f, c.sec)

        if (savedAccounts.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            StaggeredEnter(0) {
                SavedAccountsCard(
                    accounts = savedAccounts,
                    onSelect = onSelectSavedAccount,
                    onManage = onManageSaved,
                )
            }
            Spacer(Modifier.height(18.dp))
            OrDivider()
        }

        Spacer(Modifier.height(20.dp))
        StaggeredEnter(1) {
            Column(Modifier.fillMaxWidth().surfaceCard(CardShape).padding(18.dp)) {
                FieldLabel(stringResource(R.string.label_service_number))
                Spacer(Modifier.height(8.dp))
                LoginField(
                    value = number,
                    placeholder = stringResource(R.string.service_number_hint),
                    keyboard = KeyboardType.Phone,
                    imeAction = ImeAction.Next,
                    onChange = onNumber,
                    onNext = { if (showsServiceType) sheetOpen = true else passwordFocus.requestFocus() },
                    onDone = onSubmit,
                    ltr = true,
                )

                if (showsServiceType) {
                    Spacer(Modifier.height(14.dp))
                    FieldLabel(stringResource(R.string.section_service_type))
                    Spacer(Modifier.height(8.dp))
                    ServiceTypeSelector(
                        selected = serviceType,
                        reading = readingTypes && serviceTypes.isEmpty(),
                        onOpen = { sheetOpen = true },
                    )
                }

                Spacer(Modifier.height(16.dp))
                FieldLabel(stringResource(R.string.label_password))
                Spacer(Modifier.height(8.dp))
                LoginField(
                    value = password,
                    placeholder = stringResource(R.string.label_password),
                    keyboard = KeyboardType.Password,
                    secret = !passwordVisible,
                    imeAction = ImeAction.Done,
                    onChange = onPassword,
                    onNext = onSubmit,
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
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    },
                )

                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        PillSwitch(on = rememberMe, onToggle = { onRememberMe(!rememberMe) })
                        Spacer(Modifier.width(10.dp))
                        Body(stringResource(R.string.remember_me), 14.5f, c.ink, FontWeight.SemiBold, maxLines = 1)
                    }
                    Clickable(onClick = onForgot, role = Role.Button) {
                        Box(Modifier.padding(horizontal = 4.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Body(
                                stringResource(R.string.forgot_password),
                                13.5f,
                                c.primarySoftInk,
                                FontWeight.SemiBold,
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(14.dp))
                    ErrorBox(errorMessage)
                }

                Spacer(Modifier.height(18.dp))
                PrimaryCta(
                    text = stringResource(if (busy) R.string.sign_in_busy else R.string.sign_in),
                    enabled = !busy,
                    onClick = onSubmit,
                    spinner = busy,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        // Clean baseline-aligned registration prompt in both English LTR and Arabic RTL
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.no_account).trim(), 14f, c.sec)
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .clip(PillShape)
                    .clickable(
                        role = Role.Button,
                        indication = rememberRipple(),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onRegister,
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Body(stringResource(R.string.create_account), 14f, c.primarySoftInk, FontWeight.Bold)
            }
        }

        if (canClear) {
            Clickable(onClick = onClear, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.clear_saved_data), 13f, c.ter, FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        DisclaimerBox()
        Spacer(Modifier.height(28.dp))
    }

    LaunchedEffect(serviceTypes, readingTypes) {
        if (sheetOpen && serviceTypes.isEmpty() && !readingTypes) sheetOpen = false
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

/** One failure banner directly inside the active card. */
@Composable
private fun ErrorBox(message: String) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.errorBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painterResource(Oui.error),
            contentDescription = null,
            tint = c.errorInk,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Body(message, 13f, c.errorInk, FontWeight.Medium, Modifier.weight(1f))
    }
}

/**
 * Shown while signing in to the portal: animated pulsing WE purple halo rings around the logo,
 * live status stage, and an escape hatch to open my.te.eg directly if the portal is slow.
 */
@Composable
fun OpeningScreen(stage: WorkStage, number: String, onCancel: () -> Unit, onOpenSite: () -> Unit = {}) {
    val c = appColors()
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SLOW_OPENING_MS)
        slow = true
    }

    val pulseTransition = rememberInfiniteTransition(label = "openingPulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloScale",
    )
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloAlpha",
    )

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        BrandRow()
        Column(
            Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                            alpha = haloAlpha
                        }
                        .clip(CircleShape)
                        .background(c.primaryGlow),
                )
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(c.primarySoft)
                        .border(1.5.dp, c.primaryGlow.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(R.drawable.we_mark),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp).clip(CircleShape),
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Body(stringResource(R.string.opening_title), 22f, c.ink, FontWeight.ExtraBold, align = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Body(stageText(stage), 14f, c.sec, align = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(156.dp).height(5.dp).clip(PillShape),
                color = c.primary,
                backgroundColor = c.track,
            )
            if (number.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Pill(number, c.primarySoft, c.primarySoftInk, maxWidth = 200.dp)
            }
            if (slow) {
                Spacer(Modifier.height(18.dp))
                PillButton(
                    text = stringResource(R.string.open_site_directly),
                    onClick = onOpenSite,
                    modifier = Modifier.width(220.dp),
                    primary = false,
                    height = 44.dp,
                )
            }
        }
        Clickable(onClick = onCancel, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Body(stringResource(R.string.cancel_sign_in), 14f, c.sec, FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** The WE mark and title row, with an optional frosted glass action button at the end. */
@Composable
private fun BrandRow(trailing: (@Composable () -> Unit)? = null) {
    val c = appColors()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(1.2.dp, c.primaryGlow.copy(alpha = 0.40f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(R.drawable.we_mark),
                contentDescription = null,
                modifier = Modifier.size(52.dp).clip(CircleShape),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Body(stringResource(R.string.app_name), 19f, c.ink, FontWeight.ExtraBold)
            Spacer(Modifier.height(2.dp))
            Body(stringResource(R.string.brand_subtitle), 13f, c.sec)
        }
        trailing?.invoke()
    }
}

@Composable
private fun FieldLabel(text: String) {
    Body(text, 13.5f, appColors().ink, FontWeight.SemiBold)
}

/**
 * RTL-safe animated pill switch using [BiasAlignment.Horizontal] so the circular thumb stays
 * perfectly inset inside the pill track in both LTR (English) and RTL (Arabic) with zero clipping.
 */
@Composable
private fun PillSwitch(on: Boolean, onToggle: () -> Unit) {
    val c = appColors()
    val bias by animateFloatAsState(
        targetValue = if (on) 1f else -1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "pillSwitchBias",
    )
    val track by animateColorAsState(
        targetValue = if (on) c.primary else c.track,
        animationSpec = tween(200),
        label = "pillTrack",
    )
    val label = stringResource(R.string.remember_me)
    Box(
        Modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(PillShape)
            .background(track)
            .clickable(
                role = Role.Switch,
                indication = rememberRipple(),
                interactionSource = remember { MutableInteractionSource() },
                onClick = onToggle,
            )
            .semantics { contentDescription = label }
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .align(BiasAlignment(horizontalBias = bias, verticalBias = 0f))
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/** One input field with animated WE purple focus ring. */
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
    background: Color? = null,
    ltr: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = appColors()
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) c.primaryGlow else c.fieldBorder.copy(alpha = 0.65f),
        animationSpec = tween(180),
        label = "fieldBorder",
    )
    val base = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .clip(FieldShape)
        .background(background ?: c.fieldBg, FieldShape)
        .border(if (focused) 1.6.dp else 1.dp, borderColor, FieldShape)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = imeAction),
        keyboardActions = KeyboardActions(onNext = { onNext() }, onDone = { onDone() }),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(
            fontSize = 16.5.sp,
            color = c.ink,
            fontWeight = FontWeight.Medium,
            textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content,
            textAlign = TextAlign.Start,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        cursorBrush = SolidColor(c.primary),
        modifier = (if (focusRequester != null) base.focusRequester(focusRequester) else base)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Body(placeholder, 15.5f, c.ter)
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

/** The service-type dropdown trigger for landline numbers. */
@Composable
private fun ServiceTypeSelector(selected: String?, reading: Boolean, onOpen: () -> Unit) {
    val c = appColors()
    Clickable(
        onClick = onOpen,
        enabled = !reading,
        modifier = Modifier
            .fillMaxWidth()
            .clip(FieldShape)
            .background(c.fieldBg)
            .border(1.dp, c.fieldBorder.copy(alpha = 0.65f), FieldShape),
    ) {
        Row(
            Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(
                when {
                    reading -> stringResource(R.string.reading_service_types)
                    selected != null -> selected
                    else -> stringResource(R.string.service_type_hint)
                },
                15.5f,
                if (selected == null) c.sec else c.ink,
                FontWeight.SemiBold,
                Modifier.weight(1f),
                maxLines = 1,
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

/** The portal's service-type selector inside a unified frosted glass bottom sheet. */
@Composable
private fun ServiceSheet(
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    GlassBottomSheet(
        title = stringResource(R.string.section_service_type),
        onDismiss = onDismiss,
        horizontalPadding = 0.dp,
    ) {
        options.forEachIndexed { i, option ->
            if (i > 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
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
                    Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.primarySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(serviceIcon(option)),
                            contentDescription = null,
                            tint = c.primarySoftInk,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Body(option, 15.5f, c.ink, FontWeight.Medium, Modifier.weight(1f))
                    if (option == selected) {
                        Icon(
                            painterResource(Oui.checked),
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Keyboard-safe verification screen: compact header puts the captcha image and refresh control
 * immediately in view above the soft keyboard so the verification letters are never clipped.
 */
@Composable
fun VerificationScreen(
    captcha: ByteArray?,
    code: String,
    number: String,
    busy: Boolean,
    error: AppError?,
    stage: WorkStage = WorkStage.Idle,
    onCode: (String) -> Unit,
    onConfirm: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    val c = appColors()
    val errorMessage = errorText(error)
    val codeFocus = remember { FocusRequester() }
    val backLabel = stringResource(R.string.back)
    val scroll = rememberScrollState()
    LaunchedEffect(Unit) { codeFocus.requestFocus() }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Clickable(
                onClick = onBack,
                scaleOnPress = true,
                modifier = Modifier
                    .size(44.dp)
                    .glassIconSurface(CircleShape)
                    .semantics { contentDescription = backLabel },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Oui.back),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(22.dp).mirrorInRtl(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Body(stringResource(R.string.verify_title), 19f, c.ink, FontWeight.Bold)
                if (number.isNotBlank()) {
                    Body(number, 12.5f, c.sec)
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .clipToBounds()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            Column(Modifier.fillMaxWidth().surfaceCard(CardShape).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(c.primarySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(Oui.lock),
                            contentDescription = null,
                            tint = c.primarySoftInk,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Body(stringResource(R.string.verify_code_title), 18f, c.ink, FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Body(stringResource(R.string.verify_desc), 12.5f, c.sec, maxLines = 2)
                    }
                }
                Spacer(Modifier.height(14.dp))
                CaptchaImage(captcha, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Clickable(onClick = onRefresh, role = Role.Button) {
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(Oui.refresh),
                            contentDescription = null,
                            tint = c.primarySoftInk,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Body(stringResource(R.string.change_image), 13.5f, c.primarySoftInk, FontWeight.SemiBold)
                    }
                }
                if (errorMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    ErrorBox(errorMessage)
                }
            }
            Spacer(Modifier.height(12.dp))
            InfoBox(Oui.info, stringResource(R.string.verify_info))
            Spacer(Modifier.height(10.dp))
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            CodeField(
                value = code,
                placeholder = stringResource(R.string.code_hint),
                onChange = onCode,
                onDone = onConfirm,
                focusRequester = codeFocus,
            )
            Spacer(Modifier.height(10.dp))
            PrimaryCta(
                text = stringResource(if (busy) R.string.signing_in else R.string.confirm),
                enabled = !busy,
                onClick = onConfirm,
                spinner = busy,
            )
        }
    }
}

/** The code field: wide, centered, with animated glowing purple focus border. */
@Composable
private fun CodeField(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
    focusRequester: FocusRequester,
) {
    val c = appColors()
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) c.primaryGlow else c.fieldBorder,
        animationSpec = tween(180),
        label = "codeBorder",
    )
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        textStyle = TextStyle(
            fontSize = 20.sp,
            color = c.ink,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
            textAlign = TextAlign.Center,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        cursorBrush = SolidColor(c.primary),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(FieldShape)
            .background(c.fieldBg, FieldShape)
            .border(if (focused) 1.8.dp else 1.dp, borderColor, FieldShape)
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Body(placeholder, 15f, c.ter, align = TextAlign.Center)
                inner()
            }
        },
    )
}

@Composable
fun UnlockScreen(
    busy: Boolean,
    error: AppError?,
    onUnlock: () -> Unit,
    onUsePassword: () -> Unit,
    accountTitle: String? = null,
    accountNumber: String? = null,
    onChooseAnother: (() -> Unit)? = null,
) {
    val c = appColors()
    val errorMessage = errorText(error)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        BrandRow()
        Spacer(Modifier.height(28.dp))
        Body(stringResource(R.string.unlock_subtitle), 15f, c.sec, FontWeight.Medium)
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().glassHeroCard(CardShape).padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Brush.linearGradient(listOf(c.primarySoft, c.primary.copy(alpha = 0.22f))))
                        .border(0.9.dp, c.glassBorderTop, RoundedCornerShape(17.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Oui.lock),
                        contentDescription = null,
                        tint = c.primarySoftInk,
                        modifier = Modifier.size(25.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Body(
                        accountTitle ?: stringResource(if (busy) R.string.waiting_fingerprint else R.string.saved_sign_in),
                        16.5f,
                        c.ink,
                        FontWeight.Bold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Body(accountNumber ?: stringResource(R.string.tap_unlock), 12.5f, c.sec)
                }
            }
            if (errorMessage != null) {
                Spacer(Modifier.height(16.dp))
                ErrorBox(errorMessage)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryCta(
                text = stringResource(if (busy) R.string.unlocking else R.string.unlock),
                enabled = !busy,
                onClick = onUnlock,
                spinner = busy,
            )
        }
        Spacer(Modifier.height(12.dp))
        Clickable(onClick = onUsePassword, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Body(stringResource(R.string.sign_in_with_password), 13.5f, c.sec, FontWeight.SemiBold)
            }
        }
        onChooseAnother?.let { choose ->
            Clickable(onClick = choose, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.choose_another_account), 13.5f, c.primarySoftInk, FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

/** The portal's picture, always on crisp white so dark letters stay readable in both themes. */
@Composable
private fun CaptchaImage(bytes: ByteArray?, modifier: Modifier = Modifier) {
    val c = appColors()
    val label = stringResource(R.string.verification_image)
    val bmp = remember(bytes) {
        bytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull() }
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(74.dp)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, c.fieldBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Body(stringResource(R.string.image_not_loaded), 12f, Color(0xFF6B6E78))
        }
    }
}

/** Full-width luminous gradient pill button with spring press feedback. */
@Composable
private fun PrimaryCta(text: String, enabled: Boolean, onClick: () -> Unit, spinner: Boolean = false) {
    val c = appColors()
    val dark = LocalDarkTheme.current
    val bgModifier = if (enabled) {
        Modifier
            .clip(PillShape)
            .background(Brush.horizontalGradient(listOf(c.primary, c.primaryGlow)), PillShape)
            .border(0.9.dp, Color.White.copy(alpha = if (dark) 0.22f else 0.35f), PillShape)
    } else {
        Modifier.clip(PillShape).background(c.track, PillShape)
    }
    Clickable(
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        scaleOnPress = true,
        modifier = Modifier.fillMaxWidth().then(bgModifier),
    ) {
        Box(
            Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (spinner) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = c.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Body(text, 16f, if (enabled) c.onPrimary else c.ter, FontWeight.Bold)
            }
        }
    }
}

/** Frosted security disclaimer card at the bottom of the sign-in screen. */
@Composable
private fun DisclaimerBox() {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().surfaceCard(TileShape).padding(15.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painterResource(Oui.security),
            contentDescription = null,
            tint = c.primarySoftInk,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(10.dp))
        Body(stringResource(R.string.disclaimer), 12f, c.sec)
    }
}

/** Quiet frosted info note card. */
@Composable
private fun InfoBox(glyph: Int, text: String) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().surfaceCard(TileShape).padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(painterResource(glyph), contentDescription = null, tint = c.primarySoftInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Body(text, 12f, c.sec)
    }
}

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

private const val SLOW_OPENING_MS = 15_000L

/** Saved accounts glass card at the top of the sign-in screen for one-tap biometric unlock. */
@Composable
private fun SavedAccountsCard(
    accounts: List<SavedAccountMeta>,
    onSelect: (String) -> Unit,
    onManage: () -> Unit,
) {
    val c = appColors()
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.saved_accounts_title), 13f, c.sec, FontWeight.SemiBold, Modifier.weight(1f))
            Clickable(onClick = onManage, role = Role.Button) {
                Box(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.manage), 13f, c.primarySoftInk, FontWeight.Bold)
                }
            }
        }
        Column(Modifier.fillMaxWidth().surfaceCard(CardShape).clip(CardShape)) {
            accounts.forEachIndexed { i, a ->
                if (i > 0) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.divider))
                }
                Clickable(onClick = { onSelect(a.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.primarySoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(savedAccountGlyph(a)),
                                contentDescription = null,
                                tint = c.primarySoftInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Body(
                                a.label?.takeIf { it.isNotBlank() } ?: a.number,
                                15f,
                                c.ink,
                                FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Body(savedAccountSubtitle(a), 12f, c.sec, maxLines = 1)
                        }
                        Icon(
                            painterResource(Oui.lock),
                            contentDescription = null,
                            tint = c.primarySoftInk,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            painterResource(Oui.back),
                            contentDescription = null,
                            tint = c.ter,
                            modifier = Modifier.size(16.dp).forwardChevron(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrDivider() {
    val c = appColors()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(c.divider))
        Body(
            stringResource(R.string.or_sign_in_another),
            12f,
            c.ter,
            FontWeight.Medium,
            Modifier.padding(horizontal = 12.dp),
            maxLines = 1,
        )
        Box(Modifier.weight(1f).height(1.dp).background(c.divider))
    }
}

private fun savedAccountGlyph(a: SavedAccountMeta): Int = when {
    a.serviceType?.contains("internet", ignoreCase = true) == true -> Oui.wifi
    ServiceNumbers.kind(a.number) == LineKind.Mobile -> Oui.phone
    else -> Oui.device
}

@Composable
private fun savedAccountSubtitle(a: SavedAccountMeta): String {
    val kind = a.serviceType?.takeIf { it.isNotBlank() }
        ?: stringResource(
            if (ServiceNumbers.kind(a.number) == LineKind.Mobile) R.string.service_mobile else R.string.service_landline,
        )
    return if (a.label?.isNotBlank() == true) a.number + "  \u00B7  " + kind else kind
}
