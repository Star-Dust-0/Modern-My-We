package com.stardust.modernmywe.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.stardust.modernmywe.R
import com.stardust.modernmywe.portal.LineKind
import com.stardust.modernmywe.portal.ServiceNumbers
import com.stardust.modernmywe.portal.WorkStage
import com.stardust.modernmywe.security.SavedAccountMeta

/**
 * The app's own sign-in, laid out to the approved WE design: the brand row, one hero title, the
 * fields straight on the background, the remember switch, one pill button, and the disclaimer box.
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
    // What the number can tell before anything is sent: a mobile has no service type at all, a
    // landline is asked for one, and a number that is still too short is asked for nothing.
    val kind = remember(number) { ServiceNumbers.kind(number) }
    val showsServiceType = kind == LineKind.Landline && (serviceTypes.isNotEmpty() || readingTypes)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        BrandRow(
            trailing = {
                Box {
                    Clickable(
                        onClick = { optionsOpen = true },
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(c.card)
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
                    // The same panel the home screen uses, so the two menus are one object.
                    OneUiPopupMenu(
                        expanded = optionsOpen,
                        onDismiss = { optionsOpen = false },
                        offsetY = 44.dp,
                        items = listOf(
                            PopupMenuItem(stringResource(R.string.about_title), Oui.info) { onOpenAbout() },
                            PopupMenuItem(stringResource(R.string.app_update), Oui.refresh) { onOpenUpdate() },
                        ),
                    )
                }
            },
        )

        Spacer(Modifier.height(28.dp))
        Body(stringResource(R.string.login_title), 32f, c.ink, FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        Body(stringResource(R.string.login_subtitle), 14f, c.sec)

        // The lines saved behind the fingerprint come first: opening one is a single tap.
        if (savedAccounts.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            SavedAccountsCard(
                accounts = savedAccounts,
                onSelect = onSelectSavedAccount,
                onManage = onManageSaved,
            )
            Spacer(Modifier.height(20.dp))
            OrDivider()
        }

        // One column, one order: the number, then the service type the portal asks of a landline,
        // then the password. The gaps are the same on every path, so the form does not jump when
        // the service-type row arrives.
        Spacer(Modifier.height(26.dp))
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

        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Body(stringResource(R.string.remember_me), 15f, c.ink, FontWeight.SemiBold)
                Spacer(Modifier.width(10.dp))
                PillSwitch(on = rememberMe, onToggle = { onRememberMe(!rememberMe) })
            }
            Clickable(onClick = onForgot, role = Role.Button) {
                Box(Modifier.padding(horizontal = 4.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Body(
                        stringResource(R.string.forgot_password), 14f,
                        if (c.primarySoftInk == c.primary) c.primary else c.primarySoftInk, FontWeight.SemiBold,
                    )
                }
            }
        }

        if (errorMessage != null) {
            Spacer(Modifier.height(14.dp))
            ErrorBox(errorMessage)
        }

        Spacer(Modifier.height(20.dp))
        PrimaryCta(
            text = stringResource(if (busy) R.string.sign_in_busy else R.string.sign_in),
            enabled = !busy,
            onClick = onSubmit,
            spinner = busy,
        )

        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.no_account), 14f, c.sec)
            Clickable(onClick = onRegister, role = Role.Button) {
                Box(Modifier.height(48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.create_account), 14f, c.primary, FontWeight.Bold)
                }
            }
        }

        if (canClear) {
            Spacer(Modifier.height(4.dp))
            Clickable(onClick = onClear, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.clear_saved_data), 13f, c.ter, FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        DisclaimerBox()
        Spacer(Modifier.height(28.dp))
    }

    // A number change can empty the list while the sheet is up (a mobile has no types at all);
    // the sheet goes with it instead of sitting there with the previous line's numbers.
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

/** One failure line, directly under the fields it is about, with the same shape everywhere. */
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
 * What the screen shows from the moment Sign in is pressed until the portal answers.
 *
 * The form goes at once instead of sitting there with a spinner on its button: the line under the
 * title says what the app is doing right now, so the wait reads as work rather than as a hang.
 */
@Composable
fun OpeningScreen(stage: WorkStage, number: String, onCancel: () -> Unit, onOpenSite: () -> Unit = {}) {
    val c = appColors()
    // A portal that takes this long is not stuck, but the user should not have to wait for it:
    // after fifteen seconds the app offers to open the page itself.
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SLOW_OPENING_MS)
        slow = true
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        BrandRow()
        Column(
            Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painterResource(R.drawable.we_mark),
                contentDescription = null,
                modifier = Modifier.size(76.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(22.dp))
            Body(stringResource(R.string.opening_title), 20f, c.ink, FontWeight.Bold, align = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Body(stageText(stage), 14f, c.sec, align = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(140.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                color = c.primary,
                backgroundColor = c.track,
            )
            if (number.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Body(number, 15f, c.ink, FontWeight.SemiBold, align = TextAlign.Center)
            }
            if (slow) {
                Spacer(Modifier.height(18.dp))
                Clickable(onClick = onOpenSite) {
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(c.primarySoft)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Body(stringResource(R.string.open_site_directly), 13f, c.primarySoftInk, FontWeight.SemiBold)
                    }
                }
            }
        }
        Clickable(onClick = onCancel, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Body(stringResource(R.string.cancel_sign_in), 14f, c.sec, FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** The WE mark and the two lines beside it, with an optional action at the row's end. */
@Composable
private fun BrandRow(trailing: (@Composable () -> Unit)? = null) {
    val c = appColors()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // WE's own mark, taken as the file their site serves (their 168 px icon), not redrawn here.
        Image(
            painterResource(R.drawable.we_mark),
            contentDescription = null,
            modifier = Modifier.size(56.dp).clip(CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Body(stringResource(R.string.app_name), 18f, c.ink, FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Body(stringResource(R.string.brand_subtitle), 13f, c.sec)
        }
        trailing?.invoke()
    }
}

@Composable
private fun FieldLabel(text: String) {
    Body(text, 14f, appColors().ink, FontWeight.SemiBold)
}

/** The pill switch the design uses for "remember me". */
@Composable
private fun PillSwitch(on: Boolean, onToggle: () -> Unit) {
    val c = appColors()
    val travel by animateDpAsState(if (on) 22.dp else 0.dp, label = "pillSwitch")
    // The track colour moves with the thumb instead of snapping.
    val track by animateColorAsState(if (on) c.primary else c.track, label = "pillTrack")
    val label = stringResource(R.string.remember_me)
    Box(
        Modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = travel)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
        Clickable(
            onClick = onToggle,
            role = Role.Switch,
            modifier = Modifier.fillMaxSize().semantics { contentDescription = label },
        ) { Box(Modifier.fillMaxSize()) }
    }
}

/** One field: a 54 dp box with the label above it and a purple border while it has the focus. */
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
    val shape = RoundedCornerShape(16.dp)
    var focused by remember { mutableStateOf(false) }
    val border = if (focused) c.primary else Color.Transparent
    val base = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .background(background ?: c.fieldBg, shape)
        .border(1.5.dp, border, shape)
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
            textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content,
            textAlign = if (ltr) TextAlign.Start else TextAlign.Start,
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
    val shape = RoundedCornerShape(16.dp)
    Clickable(
        onClick = onOpen,
        enabled = !reading,
        modifier = Modifier.fillMaxWidth().clip(shape).background(c.fieldBg),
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
                16f,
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
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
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
                                Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.primarySoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(serviceIcon(option)),
                                    contentDescription = null,
                                    tint = c.primarySoftInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Body(option, 15f, c.ink, FontWeight.Medium, Modifier.weight(1f))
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
    }
}

/**
 * The verification screen the portal's picture gets: its own screen, so the picture and the code
 * field are never squeezed against the keyboard on the sign-in screen.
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
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(Unit) { codeFocus.requestFocus() }
    // With the keyboard up the room above the pinned field is short: scroll the picture and its
    // caption fully into view instead of leaving them cut off at the fold.
    LaunchedEffect(imeOpen) { if (imeOpen) scroll.animateScrollTo(scroll.maxValue) }

    // The code field and the Confirm button are pinned to the bottom of the safe area, above the
    // keyboard, so the autofocus the plan asks for never hides the button the user has to press.
    // Everything above them scrolls in the room that is left.
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Clickable(onClick = onBack, modifier = Modifier.size(44.dp).semantics { contentDescription = backLabel }) {
                Box(
                    Modifier.fillMaxSize().clip(CircleShape).background(c.card),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Oui.back),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(22.dp).mirrorInRtl(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Body(stringResource(R.string.verify_title), 18f, c.ink, FontWeight.Bold)
        }

        Column(
            Modifier
                .weight(1f)
                .clipToBounds()
                .verticalScroll(scroll)
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(c.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(Oui.lock),
                    contentDescription = null,
                    tint = c.primarySoftInk,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Body(stringResource(R.string.verify_code_title), 26f, c.ink, FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Body(stringResource(R.string.verify_desc), 14f, c.sec)
            if (number.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Body(number, 15f, c.ink, FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            CaptchaImage(captcha, Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Clickable(onClick = onRefresh, role = Role.Button) {
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(Oui.refresh),
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Body(stringResource(R.string.change_image), 14f, c.primary, FontWeight.SemiBold)
                }
            }
            if (errorMessage != null) {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.errorBg)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Body(errorMessage, 13f, c.errorInk, FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(14.dp))
            InfoBox(Oui.info, stringResource(R.string.verify_info))
            Spacer(Modifier.height(12.dp))
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            CodeField(
                value = code,
                placeholder = stringResource(R.string.code_hint),
                onChange = onCode,
                onDone = onConfirm,
                focusRequester = codeFocus,
            )
            Spacer(Modifier.height(12.dp))
            PrimaryCta(
                text = stringResource(if (busy) R.string.signing_in else R.string.confirm),
                enabled = !busy,
                onClick = onConfirm,
                spinner = busy,
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** The code field: wide, spaced, centred, with the purple focus border. */
@Composable
private fun CodeField(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
    focusRequester: FocusRequester,
) {
    val c = appColors()
    val shape = RoundedCornerShape(16.dp)
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        textStyle = TextStyle(
            fontSize = 20.sp,
            color = c.ink,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 4.sp,
            textAlign = TextAlign.Center,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        cursorBrush = SolidColor(c.primary),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(c.fieldBg, shape)
            .border(if (focused) 2.dp else 1.dp, if (focused) c.primary else Color.Transparent, shape)
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Body(placeholder, 16f, c.ter, align = TextAlign.Center)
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
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        BrandRow()
        Spacer(Modifier.height(28.dp))
        Body(stringResource(R.string.unlock_subtitle), 14f, c.sec)
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.card).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(c.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(Oui.lock),
                    contentDescription = null,
                    tint = c.primarySoftInk,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Body(
                    accountTitle ?: stringResource(if (busy) R.string.waiting_fingerprint else R.string.saved_sign_in),
                    15f, c.ink, FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Body(accountNumber ?: stringResource(R.string.tap_unlock), 12f, c.sec)
            }
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.errorBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Body(errorMessage, 13f, c.errorInk, FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(22.dp))
        PrimaryCta(
            text = stringResource(if (busy) R.string.unlocking else R.string.unlock),
            enabled = !busy,
            onClick = onUnlock,
            spinner = busy,
        )
        Spacer(Modifier.height(10.dp))
        Clickable(onClick = onUsePassword, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Body(stringResource(R.string.sign_in_with_password), 13f, c.sec, FontWeight.Medium)
            }
        }
        onChooseAnother?.let { choose ->
            Clickable(onClick = choose, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.choose_another_account), 13f, c.primary, FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

/** The portal's picture, always on white so its letters stay readable in the dark theme. */
@Composable
private fun CaptchaImage(bytes: ByteArray?, modifier: Modifier = Modifier) {
    val c = appColors()
    val label = stringResource(R.string.verification_image)
    val bmp = remember(bytes) {
        bytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull() }
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.height(72.dp).clip(shape).background(Color.White).border(1.dp, c.fieldBorder, shape),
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
            Body(stringResource(R.string.image_not_loaded), 12f, Color(0xFF6B6E78))
        }
    }
}

/** The one full-width pill button. */
@Composable
private fun PrimaryCta(text: String, enabled: Boolean, onClick: () -> Unit, spinner: Boolean = false) {
    val c = appColors()
    val shape = RoundedCornerShape(50)
    Clickable(
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        modifier = Modifier.fillMaxWidth().clip(shape).background(if (enabled) c.primary else c.track),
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

/** The security note at the bottom of the sign-in screen. */
@Composable
private fun DisclaimerBox() {
    val c = appColors()
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().border(1.dp, c.fieldBorder, shape).padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painterResource(Oui.security),
            contentDescription = null,
            tint = c.sec,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Body(stringResource(R.string.disclaimer), 12f, c.sec)
    }
}

/** A quiet rounded box with one glyph and one sentence. */
@Composable
private fun InfoBox(glyph: Int, text: String) {
    val c = appColors()
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().border(1.dp, c.fieldBorder, shape).padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(painterResource(glyph), contentDescription = null, tint = c.sec, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Body(text, 12f, c.sec)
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

/** How long an opening may take before the app offers to open the portal itself. */
private const val SLOW_OPENING_MS = 15_000L

/**
 * The saved lines, at the top of the sign-in screen: a nickname or the number, what kind of line it
 * is, and a fingerprint glyph that says what a tap will ask for. Nothing here is a secret, which is
 * why the list can be drawn before the phone has been unlocked.
 */
@Composable
private fun SavedAccountsCard(
    accounts: List<SavedAccountMeta>,
    onSelect: (String) -> Unit,
    onManage: () -> Unit,
) {
    val c = appColors()
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.saved_accounts_title), 13f, c.sec, FontWeight.Medium, Modifier.weight(1f))
            Clickable(onClick = onManage, role = Role.Button) {
                Box(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Body(stringResource(R.string.manage), 13f, c.primary, FontWeight.SemiBold)
                }
            }
        }
        Column(Modifier.fillMaxWidth().surfaceCard(shape).clip(shape)) {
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
                                15f, c.ink, FontWeight.SemiBold, maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Body(savedAccountSubtitle(a), 12f, c.sec, maxLines = 1)
                        }
                        Icon(
                            painterResource(Oui.lock),
                            contentDescription = null,
                            tint = c.primary,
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

/** The line between the saved lines and the form: "or sign in with another number". */
@Composable
private fun OrDivider() {
    val c = appColors()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(c.divider))
        Body(
            stringResource(R.string.or_sign_in_another), 12f, c.ter, FontWeight.Medium,
            Modifier.padding(horizontal = 12.dp), maxLines = 1,
        )
        Box(Modifier.weight(1f).height(1.dp).background(c.divider))
    }
}

/** The glyph for one saved line: a phone for a mobile, a device or Wi-Fi for anything else. */
private fun savedAccountGlyph(a: SavedAccountMeta): Int = when {
    a.serviceType?.contains("internet", ignoreCase = true) == true -> Oui.wifi
    ServiceNumbers.kind(a.number) == LineKind.Mobile -> Oui.phone
    else -> Oui.device
}

/** The number and the kind of service, without repeating the nickname the title already shows. */
@Composable
private fun savedAccountSubtitle(a: SavedAccountMeta): String {
    val kind = a.serviceType?.takeIf { it.isNotBlank() }
        ?: stringResource(
            if (ServiceNumbers.kind(a.number) == LineKind.Mobile) R.string.service_mobile else R.string.service_landline,
        )
    return if (a.label?.isNotBlank() == true) a.number + "  \u00B7  " + kind else kind
}
