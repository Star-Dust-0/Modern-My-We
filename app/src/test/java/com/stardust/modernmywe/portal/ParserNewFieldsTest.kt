package com.stardust.modernmywe.portal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The fields phase 3.1 added: the Arabic name, the unit, the holder, and the active line. */
class ParserNewFieldsTest {

    private fun captured(path: String, body: String, status: Int = 200, request: String = ""): Captured =
        Captured("POST", "https://my.te.eg/echannel/service/$path", status, body, 1_700_000_000_000, request)

    private val balance =
        "{\"header\":{\"retCode\":\"0\"},\"body\":{\"balanceInfo\":[{\"totalAmount\":342218}],\"servNumber\":\"01503015721\"}}"

    private val units =
        "{\"header\":{\"retCode\":\"0\"},\"body\":[" +
            "{\"tabName\":\"Internet\",\"offerName\":\"Data\",\"total\":140,\"used\":14.6,\"remain\":125.4,\"measureUnit\":\"GB\"}," +
            "{\"tabName\":\"Minutes\",\"offerName\":\"Voice\",\"total\":3000,\"used\":33,\"remain\":2967}" +
            "]}"

    private val offerings =
        "{\"header\":{\"retCode\":\"0\"},\"body\":{\"offeringList\":[" +
            "{\"main\":true,\"offerEnName\":\"WE Gold 70\",\"offerArName\":\"WE Gold 70 AR\",\"renewalDate\":1798754400000,\"remainingDaysForRenewal\":28}," +
            "{\"addOn\":true,\"offerEnName\":\"Extra data\",\"offerArName\":\"Extra data AR\",\"expiryDate\":1797522082000,\"price\":100000}" +
            "]}}"

    private val lines =
        "{\"header\":{\"retCode\":\"0\"},\"body\":{\"AssociatedNumbers\":[" +
            "{\"servNumber\":\"1503015721\"},{\"servNumber\":\"1509999999\"}" +
            "]}}"

    @Test
    fun arabicNamesAreRead() {
        val data = PortalParser.parse(
            listOf(
                captured("queryBalance", balance),
                captured("queryFreeUnit", units),
                captured("getSubscribedOfferings", offerings),
            ),
        )
        assertNotNull(data)
        assertEquals("WE Gold 70 AR", data!!.plan?.nameAr)
        assertEquals("WE Gold 70", data.plan?.name)
        assertEquals("Extra data AR", data.addOns.first().nameAr)
    }

    @Test
    fun unitIsReadFromTheTabAndInferredWhenMissing() {
        val data = PortalParser.parse(listOf(captured("queryBalance", balance), captured("queryFreeUnit", units)))
        assertEquals("GB", data!!.units[0].measureUnit)
        assertEquals("Min", data.units[1].measureUnit)
    }

    @Test
    fun subscriberNameIsReadFromTheAnswers() {
        val withName = "{\"header\":{\"retCode\":\"0\"},\"body\":{\"subscriberName\":\"Mohamed Elnaggar\"}}"
        val data = PortalParser.parse(
            listOf(
                captured("queryBalance", balance),
                captured("queryFreeUnit", units),
                captured("userAuthenticate", withName),
            ),
        )
        assertEquals("Mohamed Elnaggar", data!!.subscriberName)
    }

    @Test
    fun subscriberNameIsNullWhenNoAnswerCarriesIt() {
        val data = PortalParser.parse(listOf(captured("queryBalance", balance), captured("queryFreeUnit", units)))
        assertNull(data!!.subscriberName)
    }

    @Test
    fun theActiveLineIsTheSecondOneWhenTheRequestNamedIt() {
        val request = "{\"msisdn\":\"01509999999\"}"
        val data = PortalParser.parse(
            listOf(
                captured("getAssociatedLines", lines),
                captured("queryBalance", balance, request = request),
                captured("queryFreeUnit", units),
            ),
        )
        assertEquals(2, data!!.lines.size)
        assertEquals("01509999999", data.number)
    }

    @Test
    fun theFirstLineIsTheFallbackWhenNothingNamesOne() {
        val plainBalance = "{\"header\":{\"retCode\":\"0\"},\"body\":{\"balanceInfo\":[{\"totalAmount\":342218}]}}"
        val data = PortalParser.parse(
            listOf(
                captured("getAssociatedLines", lines),
                captured("queryBalance", plainBalance),
                captured("queryFreeUnit", units),
            ),
        )
        assertEquals("01503015721", data!!.number)
    }
}
