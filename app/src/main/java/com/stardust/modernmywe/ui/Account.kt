package com.stardust.modernmywe.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.stardust.modernmywe.BuildConfig
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.portal.LineKind
import com.stardust.modernmywe.portal.ServiceNumbers
import com.stardust.modernmywe.security.SavedAccountMeta

/** The more tab: the account row, three grouped menus, and the app's own actions. */
@Composable
fun AccountScreen(
    d: LineData,
    hasSavedCreds: Boolean,
    onOpenSite: () -> Unit,
    onSignOut: () -> Unit,
    onSignOutAndClear: () -> Unit = {},
    onSelectLine: (Int) -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onTheme: (ThemeMode) -> Unit = {},
    onRefresh: () -> Unit = {},
    onBranch: () -> Unit = {},
    onRechargeLog: () -> Unit = {},
    onRechargeOnSite: () -> Unit = {},
    onBiometric: () -> Unit = {},
    savedAccounts: List<SavedAccountMeta> = emptyList(),
    activeAccountId: String? = null,
    sheet: AppSheet? = null,
    onSheet: (AppSheet?) -> Unit = {},
    onSelectSavedAccount: (String) -> Unit = {},
    onRenameSavedAccount: (String, String?) -> Unit = { _, _ -> },
    onRemoveSavedAccount: (String) -> Unit = {},
    onAddAccount: () -> Unit = {},
    onClearAllSaved: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    updateAvailable: String? = null,
) {
    val c = appColors()
    val refreshLabel = stringResource(R.string.refresh)

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.tab_account), 30f, c.ink, FontWeight.ExtraBold, Modifier.weight(1f))
            // It was a "..." that opened my.te.eg with no menu behind it. A refresh says what it does.
            Clickable(
                onClick = onRefresh,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(c.card)
                    .semantics { contentDescription = refreshLabel },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Oui.refresh),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        AccountSummaryCard(d) { if (d.lines.size > 1) onSheet(AppSheet.Line) else onOpenSite() }
        Spacer(Modifier.height(18.dp))
        GroupedMenuCard(
            stringResource(R.string.group_lines),
            listOf(
                MenuRow(
                    title = stringResource(R.string.switch_line),
                    glyph = Oui.phone,
                    subtitle = if (d.lines.size > 1) stringResource(R.string.account_lines) else d.number,
                    // Never a hardcoded index: a single-line account has nothing to switch to, so the
                    // row opens the portal where another number can be signed in.
                    onClick = { if (d.lines.size > 1) onSheet(AppSheet.Line) else onOpenSite() },
                ),
                MenuRow(
                    title = stringResource(R.string.manage_on_site),
                    glyph = Oui.settings,
                    onClick = onOpenSite,
                ),
                MenuRow(
                    title = stringResource(R.string.branch_locator),
                    glyph = Oui.location,
                    onClick = onBranch,
                ),
            ),
        )
        Spacer(Modifier.height(16.dp))
        GroupedMenuCard(
            stringResource(R.string.group_payments),
            listOf(
                MenuRow(
                    title = stringResource(R.string.recharge_details),
                    glyph = Oui.document,
                    onClick = onRechargeLog,
                ),
                MenuRow(
                    title = stringResource(R.string.recharge_on_site),
                    glyph = Oui.card,
                    onClick = onRechargeOnSite,
                ),
            ),
        )
        Spacer(Modifier.height(16.dp))
        GroupedMenuCard(
            stringResource(R.string.group_app),
            listOf(
                MenuRow(
                    title = stringResource(R.string.saved_accounts_title),
                    glyph = Oui.contact,
                    subtitle = if (savedAccounts.isEmpty()) {
                        stringResource(R.string.saved_accounts_none)
                    } else {
                        stringResource(R.string.saved_accounts_count, savedAccounts.size)
                    },
                    onClick = { onSheet(AppSheet.SavedAccounts) },
                ),
                MenuRow(
                    title = stringResource(R.string.biometric_lock),
                    glyph = Oui.lock,
                    subtitle = stringResource(if (hasSavedCreds) R.string.account_lock_on else R.string.account_lock_off),
                    onClick = onBiometric,
                ),
                MenuRow(
                    title = stringResource(R.string.appearance),
                    glyph = Oui.settings,
                    trailing = stringResource(
                        when (themeMode) {
                            ThemeMode.SYSTEM -> R.string.theme_system
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        },
                    ),
                    onClick = { onSheet(AppSheet.Theme) },
                ),
                // Two different updates, named so they cannot be mistaken for each other.
                MenuRow(
                    title = stringResource(R.string.refresh_line_data),
                    glyph = Oui.refresh,
                    onClick = onRefresh,
                ),
                MenuRow(
                    title = stringResource(R.string.app_update),
                    glyph = Oui.arrowDown,
                    subtitle = updateAvailable ?: stringResource(R.string.app_update_subtitle),
                    onClick = onOpenUpdate,
                ),
                MenuRow(
                    title = stringResource(R.string.version),
                    glyph = Oui.info,
                    trailing = BuildConfig.VERSION_NAME,
                    onClick = onOpenAbout,
                ),
                MenuRow(
                    title = stringResource(R.string.sign_out),
                    glyph = Oui.close,
                    danger = true,
                    onClick = { onSheet(AppSheet.SignOut) },
                ),
            ),
        )
        Spacer(Modifier.height(112.dp))
    }

    when (sheet) {
        AppSheet.Line -> LineSheet(
            lines = d.lines,
            active = d.number,
            onPick = { index ->
                onSheet(null)
                onSelectLine(index)
            },
            onAnother = { onSheet(null); onOpenSite() },
            onDismiss = { onSheet(null) },
        )
        AppSheet.Theme -> ThemeSheet(
            current = themeMode,
            onPick = { mode -> onSheet(null); onTheme(mode) },
            onDismiss = { onSheet(null) },
        )
        AppSheet.SignOut -> SignOutSheet(
            onSignOut = { onSheet(null); onSignOut() },
            onSignOutAndClear = { onSheet(null); onSignOutAndClear() },
            onDismiss = { onSheet(null) },
        )
        // The saved-accounts sheet is drawn by the app itself: the sign-in screen opens it too.
        else -> Unit
    }
}

/** The account's own lines, as a bottom sheet: the active one carries the check. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun LineSheet(
    lines: List<com.stardust.modernmywe.data.LineRef>,
    active: String?,
    onPick: (Int) -> Unit,
    onAnother: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 16.dp),
            ) {
                SheetHandle()
                Spacer(Modifier.height(14.dp))
                Body(
                    stringResource(R.string.line_picker_title), 18f, c.ink, FontWeight.Bold,
                    Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(6.dp))
                lines.forEachIndexed { i, l ->
                    val current = l.number == active
                    Clickable(onClick = { onPick(i) }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val mobile = ServiceNumbers.kind(l.number) == LineKind.Mobile
                            Icon(
                                painterResource(if (mobile) Oui.phone else Oui.device),
                                contentDescription = null,
                                tint = if (current) c.primarySoftInk else c.sec,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.size(14.dp))
                            Body(l.number, 15f, if (current) c.primarySoftInk else c.ink, FontWeight.SemiBold, Modifier.weight(1f))
                            if (current) {
                                Icon(
                                    painterResource(Oui.checked),
                                    contentDescription = null,
                                    tint = c.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(c.divider))
                Clickable(onClick = onAnother, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(painterResource(Oui.more), contentDescription = null, tint = c.sec, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(14.dp))
                        Body(stringResource(R.string.sign_in_another), 15f, c.ink, FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** The three appearance choices, as the same bottom sheet the line picker uses. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun ThemeSheet(current: ThemeMode, onPick: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 16.dp),
            ) {
                SheetHandle()
                Spacer(Modifier.height(14.dp))
                Body(
                    stringResource(R.string.appearance), 18f, c.ink, FontWeight.Bold,
                    Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(6.dp))
                listOf(
                    ThemeMode.SYSTEM to R.string.theme_system,
                    ThemeMode.LIGHT to R.string.theme_light,
                    ThemeMode.DARK to R.string.theme_dark,
                ).forEach { pair ->
                    Clickable(onClick = { onPick(pair.first) }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Body(stringResource(pair.second), 15f, c.ink, FontWeight.Medium)
                            if (pair.first == current) {
                                Icon(
                                    painterResource(Oui.checked),
                                    contentDescription = null,
                                    tint = c.primary,
                                    modifier = Modifier.size(18.dp),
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
 * Signing out, as the app's own bottom sheet instead of a Material dialog. It says what each choice
 * does, because they differ in the one thing that matters: whether the saved accounts survive.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun SignOutSheet(onSignOut: () -> Unit, onSignOutAndClear: () -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 16.dp, start = 20.dp, end = 20.dp),
            ) {
                SheetHandle()
                Spacer(Modifier.height(16.dp))
                Body(stringResource(R.string.confirm_sign_out_title), 18f, c.ink, FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Body(stringResource(R.string.confirm_sign_out_body), 13f, c.sec)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(
                        text = stringResource(R.string.cancel),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        primary = false,
                    )
                    Clickable(
                        onClick = onSignOut,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(c.red),
                    ) {
                        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                            Body(stringResource(R.string.sign_out), 14f, c.onPrimary, FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Clickable(onClick = onSignOutAndClear, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Body(stringResource(R.string.sign_out_and_delete), 13f, c.red, FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Every saved line, with what can be done to it: switch to it, give it a nickname, delete it, add
 * another one, or clear the lot. The active line carries a badge so the list says where the app is.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun SavedAccountsSheet(
    accounts: List<SavedAccountMeta>,
    activeAccountId: String?,
    onSwitch: (String) -> Unit,
    onRename: (String, String?) -> Unit,
    onRemove: (String) -> Unit,
    onAdd: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    var renaming by remember { mutableStateOf<SavedAccountMeta?>(null) }
    var removing by remember { mutableStateOf<SavedAccountMeta?>(null) }

    Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 16.dp),
            ) {
                SheetHandle()
                Spacer(Modifier.height(14.dp))
                Body(
                    stringResource(R.string.saved_accounts_title), 18f, c.ink, FontWeight.Bold,
                    Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(4.dp))
                if (accounts.isEmpty()) {
                    Body(
                        stringResource(R.string.saved_accounts_none), 13f, c.sec, FontWeight.Normal,
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
                accounts.forEach { a ->
                    SavedAccountRow(
                        meta = a,
                        active = a.id == activeAccountId,
                        onSwitch = { onSwitch(a.id) },
                        onRename = { renaming = a },
                        onRemove = { removing = a },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.padding(horizontal = 20.dp)) {
                    PillButton(
                        text = stringResource(R.string.add_another_account),
                        onClick = onAdd,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (accounts.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Clickable(onClick = onClearAll, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Body(stringResource(R.string.clear_all_saved), 13f, c.red, FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    renaming?.let { a ->
        RenameSheet(
            meta = a,
            onSave = { label -> renaming = null; onRename(a.id, label) },
            onDismiss = { renaming = null },
        )
    }
    removing?.let { a ->
        ConfirmSheet(
            title = stringResource(R.string.delete_account_title),
            body = stringResource(R.string.delete_account_body),
            confirm = stringResource(R.string.delete),
            onConfirm = { removing = null; onRemove(a.id) },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun SavedAccountRow(
    meta: SavedAccountMeta,
    active: Boolean,
    onSwitch: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = appColors()
    val nickname = meta.label?.takeIf { it.isNotBlank() }
    val title = nickname ?: meta.number
    val subtitle = buildList {
        if (nickname != null) add(meta.number)
        add(meta.serviceType?.takeIf { it.isNotBlank() } ?: serviceLabel(meta.number))
    }.joinToString("  \u00B7  ")
    val renameLabel = stringResource(R.string.rename)
    val deleteLabel = stringResource(R.string.delete)

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Clickable(onClick = onSwitch, modifier = Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.primarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(serviceGlyph(meta)),
                        contentDescription = null,
                        tint = c.primarySoftInk,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Body(
                            title, 15f, c.ink, FontWeight.SemiBold,
                            Modifier.weight(1f, fill = false),
                            maxLines = 1,
                        )
                        if (active) {
                            Spacer(Modifier.width(8.dp))
                            Pill(stringResource(R.string.active_line), c.primarySoft, c.primarySoftInk, maxWidth = 90.dp)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Body(subtitle, 12f, c.sec, maxLines = 1)
                }
            }
        }
        Clickable(onClick = onRename, modifier = Modifier.size(40.dp).semantics { contentDescription = renameLabel }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(painterResource(Oui.settings), contentDescription = null, tint = c.ter, modifier = Modifier.size(18.dp))
            }
        }
        Clickable(onClick = onRemove, modifier = Modifier.size(40.dp).semantics { contentDescription = deleteLabel }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(painterResource(Oui.close), contentDescription = null, tint = c.red, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** The nickname editor: one field, and two buttons that say what they do. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun RenameSheet(meta: SavedAccountMeta, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    var text by remember { mutableStateOf(meta.label.orEmpty()) }
    val shape = RoundedCornerShape(24.dp)
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().padding(28.dp)) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth()
                    .background(c.surfaceElevated, shape).border(1.dp, c.fieldBorder, shape)
                    .padding(20.dp),
            ) {
                Body(stringResource(R.string.rename_title), 17f, c.ink, FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Body(meta.number, 12f, c.sec)
                Spacer(Modifier.height(14.dp))
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSave(text.trim().takeIf { it.isNotEmpty() }) }),
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        color = c.ink,
                        fontWeight = FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    cursorBrush = SolidColor(c.primary),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                        .background(c.fieldBg, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) Body(stringResource(R.string.rename_hint), 15f, c.ter)
                            inner()
                        }
                    },
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(
                        text = stringResource(R.string.cancel),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        primary = false,
                    )
                    PillButton(
                        text = stringResource(R.string.save),
                        onClick = { onSave(text.trim().takeIf { it.isNotEmpty() }) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** One question and two answers, for the actions that remove something. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun ConfirmSheet(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    val shape = RoundedCornerShape(24.dp)
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().padding(28.dp)) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth()
                    .background(c.surfaceElevated, shape).border(1.dp, c.fieldBorder, shape)
                    .padding(20.dp),
            ) {
                Body(title, 17f, c.ink, FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Body(body, 13f, c.sec)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(
                        text = stringResource(R.string.cancel),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        primary = false,
                    )
                    Clickable(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(c.red),
                    ) {
                        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                            Body(confirm, 14f, c.onPrimary, FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/** The 38 x 5 drag handle every sheet in the app draws at its top. */
@Composable
private fun SheetHandle() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(width = 38.dp, height = 5.dp)
                .background(appColors().divider, RoundedCornerShape(50)),
        )
    }
}

/** The glyph for a saved line: a phone for a mobile, a device for anything else. */
private fun serviceGlyph(meta: SavedAccountMeta): Int {
    val kind = ServiceNumbers.kind(meta.number)
    return when {
        meta.serviceType?.contains("internet", ignoreCase = true) == true -> Oui.wifi
        kind == LineKind.Mobile -> Oui.phone
        else -> Oui.device
    }
}

/** What the portal calls the line, in the app's own words when the portal named nothing. */
@Composable
private fun serviceLabel(number: String): String =
    stringResource(
        if (ServiceNumbers.kind(number) == LineKind.Mobile) R.string.service_mobile else R.string.service_landline,
    )
