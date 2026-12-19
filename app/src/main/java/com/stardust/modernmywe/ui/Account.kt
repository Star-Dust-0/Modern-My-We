package com.stardust.modernmywe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.BuildConfig
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData

/** Line details, the other lines on the account, the lock state, and the app's own actions. */
@Composable
fun AccountScreen(
    d: LineData,
    hasSavedCreds: Boolean,
    onOpenSite: () -> Unit,
    onSignOut: () -> Unit,
    onSelectLine: (Int) -> Unit,
) {
    val c = appColors()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 18.dp)) {
            Body(stringResource(R.string.tab_account), 27f, c.ink, FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        AccountSummaryCard(d) { }
        Spacer(Modifier.height(CardGap))

        if (d.lines.size > 1) {
            InfoCard(stringResource(R.string.account_lines)) {
                d.lines.forEachIndexed { i, line ->
                    if (i > 0) Spacer(Modifier.height(10.dp))
                    val active = line.number == d.number
                    Clickable(onClick = { onSelectLine(i) }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Body(line.number, 15f, c.ink, if (active) FontWeight.SemiBold else FontWeight.Normal)
                            if (active) {
                                Body(stringResource(R.string.active_line), 12f, c.blue, FontWeight.Medium)
                            } else {
                                Body(stringResource(R.string.switch_line), 12f, c.sec)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(CardGap))
        }

        InfoCard(stringResource(R.string.account_lock)) {
            Body(
                stringResource(if (hasSavedCreds) R.string.account_lock_on else R.string.account_lock_off),
                13f, c.sec,
            )
        }
        Spacer(Modifier.height(CardGap))

        InfoCard(stringResource(R.string.settings)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Body(stringResource(R.string.app_version, BuildConfig.VERSION_NAME), 13f, c.sec)
            }
            Spacer(Modifier.height(10.dp))
            Clickable(onClick = onOpenSite, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Body(stringResource(R.string.open_site), 14f, c.ink, FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(2.dp))
            Clickable(onClick = onSignOut, role = Role.Button, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Body(stringResource(R.string.sign_out), 14f, c.red, FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(104.dp))
    }
}
