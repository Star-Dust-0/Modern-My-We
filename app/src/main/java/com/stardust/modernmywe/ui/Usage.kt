package com.stardust.modernmywe.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData

@Composable
fun UsageScreen(d: LineData, onBack: () -> Unit) {
    val c = appColors()
    val backLabel = stringResource(R.string.back)
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Clickable(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = backLabel },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Oui.back),
                        contentDescription = null,
                        tint = c.ink,
                        modifier = Modifier.size(24.dp).mirrorInRtl(),
                    )
                }
            }
            Spacer(Modifier.size(4.dp))
            Body(stringResource(R.string.usage_details), 22f, c.ink, FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        d.units.forEachIndexed { i, tab ->
            if (i > 0) Spacer(Modifier.height(CardGap))
            UnitsCard(tab, detailed = true)
        }
        if (d.units.isEmpty()) {
            InfoCard(stringResource(R.string.tab_usage)) { Body(stringResource(R.string.no_usage), 13f, c.sec) }
        }
        if (d.recharges.isNotEmpty()) {
            Spacer(Modifier.height(CardGap))
            RechargesCard(d)
        }
        Spacer(Modifier.height(104.dp))
    }
}
