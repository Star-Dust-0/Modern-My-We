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
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stardust.modernmywe.BuildConfig
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.portal.LineKind
import com.stardust.modernmywe.portal.ServiceNumbers
import com.stardust.modernmywe.security.SavedAccountMeta

/**
 * The More tab: pinned glass header with pull-to-refresh, account summary card, three frosted
 * grouped menus, and animated glass bottom sheets.
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun AccountScreen(
    d: LineData,
    hasSavedCreds: Boolean,
    refreshing: Boolean = false,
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
    sheet: AppSheet? = null,
    onSheet: (AppSheet?) -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    updateAvailable: String? = null,
) {
    val c = appColors()
    val refreshLabel = stringResource(R.string.refresh)
    val pull = rememberPullRefreshState(refreshing = refreshing, onRefresh = onRefresh)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.tab_account), 30f, c.ink, FontWeight.ExtraBold, Modifier.weight(1f))
            Clickable(
                onClick = onRefresh,
                scaleOnPress = true,
                modifier = Modifier
                    .size(44.dp)
                    .glassIconSurface(CircleShape)
                    .semantics { contentDescription = refreshLabel },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Oui.refresh),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().pullRefresh(pull)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(6.dp))
                StaggeredEnter(0) {
                    AccountSummaryCard(d) { if (d.lines.size > 1) onSheet(AppSheet.Line) else onOpenSite() }
                }
                Spacer(Modifier.height(18.dp))
                StaggeredEnter(1) {
                    GroupedMenuCard(
                        stringResource(R.string.group_lines),
                        listOf(
                            MenuRow(
                                title = stringResource(R.string.switch_line),
                                glyph = Oui.phone,
                                subtitle = if (d.lines.size > 1) stringResource(R.string.account_lines) else d.number,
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
                }
                Spacer(Modifier.height(16.dp))
                StaggeredEnter(2) {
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
                }
                Spacer(Modifier.height(16.dp))
                StaggeredEnter(3) {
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
                }
                Spacer(Modifier.height(116.dp))
            }
            PullRefreshIndicator(
                refreshing = refreshing,
                state = pull,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = c.surfaceElevated,
                contentColor = c.primary,
            )
        }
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
        else -> Unit
    }
}

/** The account's own lines in a frosted glass bottom sheet. */
@Composable
private fun LineSheet(
    lines: List<com.stardust.modernmywe.data.LineRef>,
    active: String?,
    onPick: (Int) -> Unit,
    onAnother: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    GlassBottomSheet(
        title = stringResource(R.string.line_picker_title),
        onDismiss = onDismiss,
        horizontalPadding = 0.dp,
    ) {
        lines.forEachIndexed { i, l ->
            val current = l.number == active
            Clickable(onClick = { onPick(i) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val mobile = ServiceNumbers.kind(l.number) == LineKind.Mobile
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (current) c.primarySoft else c.fieldBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(if (mobile) Oui.phone else Oui.device),
                            contentDescription = null,
                            tint = if (current) c.primarySoftInk else c.sec,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Body(l.number, 15.5f, if (current) c.primarySoftInk else c.ink, FontWeight.SemiBold, Modifier.weight(1f))
                    if (current) {
                        Icon(
                            painterResource(Oui.checked),
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(19.dp),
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
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.fieldBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(Oui.more), contentDescription = null, tint = c.sec, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(14.dp))
                Body(stringResource(R.string.sign_in_another), 15f, c.ink, FontWeight.SemiBold)
            }
        }
    }
}

/** The three appearance choices in a frosted glass bottom sheet. */
@Composable
private fun ThemeSheet(current: ThemeMode, onPick: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    GlassBottomSheet(
        title = stringResource(R.string.appearance),
        onDismiss = onDismiss,
        horizontalPadding = 0.dp,
    ) {
        listOf(
            ThemeMode.SYSTEM to R.string.theme_system,
            ThemeMode.LIGHT to R.string.theme_light,
            ThemeMode.DARK to R.string.theme_dark,
        ).forEach { (mode, res) ->
            val selected = mode == current
            Clickable(onClick = { onPick(mode) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Body(
                        stringResource(res),
                        15.5f,
                        if (selected) c.primarySoftInk else c.ink,
                        if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    if (selected) {
                        Icon(
                            painterResource(Oui.checked),
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Signing out, clearly explaining whether saved accounts survive. */
@Composable
private fun SignOutSheet(onSignOut: () -> Unit, onSignOutAndClear: () -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    GlassBottomSheet(
        title = stringResource(R.string.confirm_sign_out_title),
        onDismiss = onDismiss,
    ) {
        Body(stringResource(R.string.confirm_sign_out_body), 13.5f, c.sec)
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
                scaleOnPress = true,
                modifier = Modifier.weight(1f).clip(PillShape).background(c.red),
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

/**
 * Every saved line in a frosted glass bottom sheet: switch, rename, delete, add, or clear all.
 */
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

    GlassBottomSheet(
        title = stringResource(R.string.saved_accounts_title),
        onDismiss = onDismiss,
        horizontalPadding = 0.dp,
    ) {
        if (accounts.isEmpty()) {
            Body(
                stringResource(R.string.saved_accounts_none),
                13.5f,
                c.sec,
                FontWeight.Normal,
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
                            title,
                            15f,
                            c.ink,
                            FontWeight.SemiBold,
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

/** The nickname editor in an animated full-scrim glass dialog. */
@Composable
private fun RenameSheet(meta: SavedAccountMeta, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    val c = appColors()
    var text by remember { mutableStateOf(meta.label.orEmpty()) }
    GlassDialog(onDismiss = onDismiss) {
        Body(stringResource(R.string.rename_title), 18f, c.ink, FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Body(meta.number, 12.5f, c.sec)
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
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(c.fieldBg, FieldShape)
                .border(1.dp, c.fieldBorder, FieldShape)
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

/** Confirmation dialog in an animated full-scrim glass dialog. */
@Composable
private fun ConfirmSheet(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = appColors()
    GlassDialog(onDismiss = onDismiss) {
        Body(title, 18f, c.ink, FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Body(body, 13.5f, c.sec)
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
                scaleOnPress = true,
                modifier = Modifier.weight(1f).clip(PillShape).background(c.red),
            ) {
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                    Body(confirm, 14f, c.onPrimary, FontWeight.Bold)
                }
            }
        }
    }
}

/** The glyph for a saved line: a phone for a mobile, a device or Wi-Fi for anything else. */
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
