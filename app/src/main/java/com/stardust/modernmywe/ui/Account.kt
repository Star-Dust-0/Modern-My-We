package com.stardust.modernmywe.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Icon
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.BuildConfig
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData

/** The more tab: the account row, three grouped menus, and the app's own actions. */
@Composable
fun AccountScreen(
    d: LineData,
    hasSavedCreds: Boolean,
    onOpenSite: () -> Unit,
    onSignOut: () -> Unit,
    onSelectLine: (Int) -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onTheme: (ThemeMode) -> Unit = {},
    onRefresh: () -> Unit = {},
    onBranch: () -> Unit = {},
    onRechargeLog: () -> Unit = {},
    onRechargeOnSite: () -> Unit = {},
    onBiometric: () -> Unit = {},
) {
    val c = appColors()
    var confirmSignOut by remember { mutableStateOf(false) }
    var pickTheme by remember { mutableStateOf(false) }
    var pickLine by remember { mutableStateOf(false) }
    val moreLabel = stringResource(R.string.more_options)

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Body(stringResource(R.string.tab_account), 30f, c.ink, FontWeight.ExtraBold, Modifier.weight(1f))
            Clickable(
                onClick = onOpenSite,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(c.card)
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
        }
        Spacer(Modifier.height(10.dp))
        AccountSummaryCard(d) { if (d.lines.size > 1) pickLine = true else onOpenSite() }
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
                    onClick = { if (d.lines.size > 1) pickLine = true else onOpenSite() },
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
                    onClick = { pickTheme = true },
                ),
                MenuRow(
                    title = stringResource(R.string.update_now),
                    glyph = Oui.refresh,
                    onClick = onRefresh,
                ),
                MenuRow(
                    title = stringResource(R.string.version),
                    glyph = Oui.info,
                    trailing = BuildConfig.VERSION_NAME,
                    onClick = {},
                ),
                MenuRow(
                    title = stringResource(R.string.sign_out),
                    glyph = Oui.close,
                    danger = true,
                    onClick = { confirmSignOut = true },
                ),
            ),
        )
        Spacer(Modifier.height(112.dp))
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Body(stringResource(R.string.confirm_sign_out_title), 17f, c.ink, FontWeight.Bold) },
            text = { Body(stringResource(R.string.confirm_sign_out_body), 14f, c.sec) },
            confirmButton = {
                TextButton(onClick = { confirmSignOut = false; onSignOut() }) {
                    Body(stringResource(R.string.sign_out), 14f, c.red, FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) {
                    Body(stringResource(R.string.cancel), 14f, c.sec, FontWeight.Medium)
                }
            },
            backgroundColor = c.card,
            contentColor = c.ink,
        )
    }

    if (pickLine) {
        LineSheet(
            lines = d.lines,
            active = d.number,
            onPick = { index ->
                pickLine = false
                onSelectLine(index)
            },
            onAnother = { pickLine = false; onOpenSite() },
            onDismiss = { pickLine = false },
        )
    }

    if (pickTheme) {
        ThemeSheet(
            current = themeMode,
            onPick = { mode -> pickTheme = false; onTheme(mode) },
            onDismiss = { pickTheme = false },
        )
    }

}

/** The account's own lines, as a bottom sheet: the active one carries the check, and each row
 *  shows the kind of service its number can only be (mobile, landline, home internet). */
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
    androidx.compose.ui.window.Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .padding(top = 10.dp, bottom = 16.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 5.dp)
                        .background(c.divider, RoundedCornerShape(50)),
                )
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
                            val mobile = com.stardust.modernmywe.portal.ServiceNumbers.kind(l.number) ==
                                com.stardust.modernmywe.portal.LineKind.Mobile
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
    androidx.compose.ui.window.Popup(
        alignment = Alignment.BottomCenter,
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Clickable(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(c.card, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .padding(top = 10.dp, bottom = 16.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 5.dp)
                        .background(c.divider, RoundedCornerShape(50)),
                )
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
