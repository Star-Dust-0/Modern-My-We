package com.stardust.modernmywe.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stardust.modernmywe.R
import com.stardust.modernmywe.data.LineData

/** The plan tab: one card per consumption tab, the active add-ons, and the portal's own plan page. */
@Composable
fun UsageScreen(
    d: LineData,
    onBack: () -> Unit,
    onManagePlan: () -> Unit = {},
    onBrowseAddOns: () -> Unit = {},
) {
    val c = appColors()
    val backLabel = stringResource(R.string.back)
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Clickable(
                onClick = onBack,
                modifier = Modifier.size(44.dp).semantics { contentDescription = backLabel },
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
            Spacer(Modifier.size(8.dp))
            Body(stringResource(R.string.usage_title), 26f, c.ink, FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(10.dp))
        d.units.forEachIndexed { i, tab ->
            if (i > 0) Spacer(Modifier.height(CardGap))
            UnitsCard(tab, detailed = true)
        }
        if (d.units.isEmpty()) {
            InfoCard(stringResource(R.string.tab_usage)) { Body(stringResource(R.string.no_usage), 13f, c.sec) }
        }
        if (d.addOns.isNotEmpty()) {
            Spacer(Modifier.height(CardGap))
            AddOnsCard(d.addOns)
        }
        Spacer(Modifier.height(18.dp))
        PillButton(
            text = stringResource(R.string.manage_plan_on_site),
            onClick = onManagePlan,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        PillButton(
            text = stringResource(R.string.browse_add_ons_on_site),
            onClick = onBrowseAddOns,
            modifier = Modifier.fillMaxWidth(),
            primary = false,
        )
        Spacer(Modifier.height(112.dp))
    }
}

/** A quiet row that explains where a payment happens, used above the site buttons. */
@Composable
fun SiteNote(text: String) {
    val c = appColors()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(c.ter, RoundedCornerShape(50)))
        Spacer(Modifier.size(8.dp))
        Body(text, 12f, c.ter)
    }
}
