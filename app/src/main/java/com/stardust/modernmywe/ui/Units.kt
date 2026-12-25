package com.stardust.modernmywe.ui

import com.stardust.modernmywe.data.UnitTab

/** The unit a consumption tab's numbers are in, in the phone's language when it is shown. */
enum class UnitKind { GB, MB, MIN, SMS, GENERIC }

/**
 * The unit a tab's numbers are in, decided from the portal's own evidence.
 *
 * The unit the portal named wins over everything: a tab the portal called megabytes is megabytes
 * even when its name says "Internet", which is the order this used to get wrong and showed MB as GB.
 * Only when the portal named no unit at all does the tab's own name have a say.
 */
fun unitKind(measureUnit: String?, tabName: String): UnitKind {
    val u = measureUnit?.lowercase().orEmpty()
    when {
        u.contains("gb") || u.contains("giga") -> return UnitKind.GB
        u.contains("mb") || u.contains("mega") -> return UnitKind.MB
        u.contains("min") -> return UnitKind.MIN
        u.contains("sms") || u.contains("message") -> return UnitKind.SMS
    }
    val name = tabName.lowercase()
    return when {
        name.contains("internet") || name.contains("data") || name.contains("gb") -> UnitKind.GB
        name.contains("minute") || name.contains("voice") -> UnitKind.MIN
        name.contains("sms") || name.contains("message") -> UnitKind.SMS
        else -> UnitKind.GENERIC
    }
}

/** The same answer for a tab the portal sent. */
fun unitKind(tab: UnitTab): UnitKind = unitKind(tab.measureUnit, tab.name)
