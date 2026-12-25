package com.stardust.modernmywe.ui

import com.stardust.modernmywe.data.UnitTab
import org.junit.Assert.assertEquals
import org.junit.Test

/** The unit a tab is shown in: the portal's own unit first, its name only when it named none. */
class UnitsTest {

    private fun tab(name: String, unit: String?) =
        UnitTab(name, null, 100.0, 10.0, 90.0, null, unit)

    @Test
    fun aMegabyteTabCalledInternetIsStillMegabytes() {
        assertEquals(UnitKind.MB, unitKind(tab("Internet", "MB")))
        assertEquals(UnitKind.MB, unitKind(tab("Internet", "mega")))
        assertEquals(UnitKind.MB, unitKind(tab("Data", "MB")))
    }

    @Test
    fun aGigabyteTabStaysGigabytes() {
        assertEquals(UnitKind.GB, unitKind(tab("Internet", "GB")))
        assertEquals(UnitKind.GB, unitKind(tab("Data", "giga")))
    }

    @Test
    fun minutesAndMessagesFollowThePortalToo() {
        assertEquals(UnitKind.MIN, unitKind(tab("Voice", "Min")))
        assertEquals(UnitKind.SMS, unitKind(tab("Messages", "SMS")))
        assertEquals(UnitKind.SMS, unitKind(tab("Internet", "sms")))
    }

    @Test
    fun withoutANamedUnitTheTabNameDecides() {
        assertEquals(UnitKind.GB, unitKind(tab("Internet", null)))
        assertEquals(UnitKind.GB, unitKind(tab("Data", "")))
        assertEquals(UnitKind.MIN, unitKind(tab("Minutes", null)))
        assertEquals(UnitKind.SMS, unitKind(tab("SMS", null)))
        assertEquals(UnitKind.GENERIC, unitKind(tab("Units", null)))
        assertEquals(UnitKind.GENERIC, unitKind(tab("International", null)))
    }
}
