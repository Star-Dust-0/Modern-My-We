package com.stardust.modernmywe.portal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The accounts that do not look like the mobile the parser was first written for. */
class PortalParserAccountsTest {

    private fun captured(path: String, body: String, status: Int = 200): Captured =
        Captured("POST", "https://my.te.eg/echannel/service/$path", status, body, 1_700_000_000_000)

    private fun units(vararg tabs: String): String =
        "{\"header\":{\"retCode\":\"0\"},\"body\":[" + tabs.joinToString(",") + "]}"

    @Test
    fun aLandlineWithoutFreeUnitsIsStillAnAccount() {
        val balance =
            "{\"header\":{\"retCode\":\"0\"},\"body\":{\"balanceInfo\":[{\"totalAmount\":500000}],\"servNumber\":\"0223456789\"}}"
        val data = PortalParser.parse(listOf(captured("queryBalance", balance)))
        assertNotNull(data)
        assertEquals("0223456789", data!!.number)
        assertEquals(50.0, data.balanceEgp!!, 0.0001)
        assertEquals(0, data.units.size)
    }

    @Test
    fun theOfferingsAloneAreEnough() {
        val offerings = "{\"header\":{\"retCode\":\"0\"},\"body\":{\"offeringList\":[" +
            "{\"main\":true,\"offerEnName\":\"WE Home\",\"remainingDaysForRenewal\":9}]}}"
        val data = PortalParser.parse(listOf(captured("getSubscribedOfferings", offerings)))
        assertNotNull(data)
        assertEquals("WE Home", data!!.plan?.name)
        assertEquals(9, data.plan?.daysToRenewal)
    }

    @Test
    fun aOneLineAccountKeepsAllFiveTabs() {
        val body = units(
            "{\"tabName\":\"Internet\",\"total\":140,\"used\":14,\"remain\":126,\"measureUnit\":\"GB\"}",
            "{\"tabName\":\"Minutes\",\"total\":3000,\"used\":33,\"remain\":2967}",
            "{\"tabName\":\"SMS\",\"total\":300,\"used\":3,\"remain\":297}",
            "{\"tabName\":\"Units\",\"total\":500,\"used\":69,\"remain\":431}",
            "{\"tabName\":\"International\",\"total\":50,\"used\":0,\"remain\":50}",
        )
        val balance = "{\"header\":{\"retCode\":\"0\"},\"body\":{\"balanceInfo\":[{\"totalAmount\":10000}]}}"
        val data = PortalParser.parse(listOf(captured("queryBalance", balance), captured("queryFreeUnit", body)))
        assertEquals(5, data!!.units.size)
        assertEquals(listOf("Internet", "Minutes", "SMS", "Units", "International"), data.units.map { it.name })
    }

    @Test
    fun aDataTabInMegabytesIsNotReadAsGigabytes() {
        val body = units("{\"tabName\":\"Internet\",\"total\":3000,\"used\":300,\"remain\":2700}")
        val data = PortalParser.parse(listOf(captured("queryFreeUnit", body)))
        assertEquals("MB", data!!.units.first().measureUnit)
    }

    @Test
    fun aNamedUnitAlwaysWins() {
        val body = units("{\"tabName\":\"Internet\",\"total\":3000,\"used\":300,\"remain\":2700,\"measureUnit\":\"GB\"}")
        val data = PortalParser.parse(listOf(captured("queryFreeUnit", body)))
        assertEquals("GB", data!!.units.first().measureUnit)
    }

    @Test
    fun anUnpaidBillIsRead() {
        val bill = "{\"header\":{\"retCode\":\"0\"},\"body\":{\"amountDue\":123456,\"dueDate\":1798754400000,\"billStatus\":\"UNPAID\"}}"
        val data = PortalParser.parse(listOf(captured("queryUnpaidBill", bill)))
        assertNotNull(data)
        assertEquals(12.3456, data!!.bill!!.amountDueEgp, 0.00001)
        assertEquals(1798754400000L, data.bill!!.dueDateMillis)
        assertEquals("UNPAID", data.bill!!.status)
        assertNull(data.balanceEgp)
    }

    @Test
    fun anEmptyAccountIsStillNothing() {
        assertNull(PortalParser.parse(emptyList()))
        assertNull(PortalParser.parse(listOf(captured("queryBalance", "{\"header\":{\"retCode\":\"0\"}}"))))
    }

    @Test
    fun aRefusedAnswerIsNeverData() {
        val balance =
            "{\"header\":{\"retCode\":\"0\"},\"body\":{\"balanceInfo\":[{\"totalAmount\":500000}],\"servNumber\":\"0223456789\"}}"
        val refused =
            "{\"header\":{\"retCode\":\"9999\"},\"body\":{\"balanceInfo\":[{\"totalAmount\":500000}]}}"
        // The answer the portal sends before a sign-in is taken: it is on the right path and looks
        // like the dashboard's, but the portal did not accept it.
        assertFalse(PortalParser.hasData(listOf(captured("queryBalance", balance, status = 401))))
        assertFalse(PortalParser.hasData(listOf(captured("queryBalance", balance, status = 500))))
        assertFalse(PortalParser.hasData(listOf(captured("queryBalance", refused))))
        // A header with no body is an acceptance with nothing in it, not data.
        assertFalse(PortalParser.hasData(listOf(captured("queryBalance", "{\"header\":{\"retCode\":\"0\"}}"))))
        assertFalse(PortalParser.hasData(emptyList()))
        // And the same answer the portal accepted is data.
        assertTrue(PortalParser.hasData(listOf(captured("queryBalance", balance))))
        assertTrue(PortalParser.hasData(listOf(captured("queryBalance", balance, status = 200))))
    }
}
