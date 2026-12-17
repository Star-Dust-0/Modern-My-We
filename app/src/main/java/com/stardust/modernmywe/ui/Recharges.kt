package com.stardust.modernmywe.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData

/** The whole recharge history the portal sent, with its total, and an empty state when there is none. */
@Composable
fun RechargesScreen(d: LineData) {
    val c = appColors()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 18.dp)) {
            Body(stringResource(R.string.tab_recharges), 27f, c.ink, FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        if (d.recharges.isEmpty()) {
            InfoCard(null) {
                Body(stringResource(R.string.no_recharges), 13f, c.sec)
            }
        } else {
            val total = d.recharges.sumOf { it.amountEgp }
            InfoCard(null) {
                Body(stringResource(R.string.total_recharged, fmtMoney(total), d.recharges.size), 15f, c.ink, FontWeight.SemiBold)
            }
            Spacer(Modifier.height(CardGap))
            RechargesCard(d, limit = Int.MAX_VALUE)
        }
        Spacer(Modifier.height(104.dp))
    }
}
