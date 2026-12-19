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
        AccountSummaryCard(d) {
            if (d.lines.size > 1) onSelectLine((d.lines.indexOfFirst { it.number == d.number } + 1) % d.lines.size)
        }
        Spacer(Modifier.height(18.dp))
        GroupedMenuCard(
            stringResource(R.string.group_lines),
            listOf(
                MenuRow(
                    title = stringResource(R.string.switch_line),
                    glyph = Oui.phone,
                    subtitle = if (d.lines.size > 1) stringResource(R.string.account_lines) else d.number,
                    onClick = { onSelectLine(0) },
                ),
                MenuRow(
                    title = stringResource(R.string.manage_on_site),
                    glyph = Oui.settings,
                    onClick = onOpenSite,
                ),
                MenuRow(
                    title = stringResource(R.string.branch_locator),
                    glyph = Oui.share,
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
                    glyph = Oui.wifi,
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

    if (pickTheme) {
        AlertDialog(
            onDismissRequest = { pickTheme = false },
            title = { Body(stringResource(R.string.appearance), 17f, c.ink, FontWeight.Bold) },
            text = {
                Column {
                    listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark,
                    ).forEach { pair ->
                        val mode = pair.first
                        val label = pair.second
                        Clickable(
                            onClick = { pickTheme = false; onTheme(mode) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Body(stringResource(label), 15f, c.ink, FontWeight.Medium)
                                if (mode == themeMode) {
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
            },
            confirmButton = {
                TextButton(onClick = { pickTheme = false }) {
                    Body(stringResource(R.string.cancel), 14f, c.sec, FontWeight.Medium)
                }
            },
            backgroundColor = c.card,
            contentColor = c.ink,
        )
    }
}
