package com.stardust.modernmywe.portal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalParserTest {

    private fun captured(path: String, body: String, status: Int = 200): Captured =
        Captured("POST", "https://my.te.eg/echannel/service/$path", status, body, 1_700_000_000_000)

    private val balanceBody = """
        {"header":{"retCode":"0"},"body":{"balanceInfo":[{"totalAmount":342218}]}}
    """.trimIndent()

    private val unitsBody = """
        {"header":{"retCode":"0"},"body":[
          {"tabName":"Units","offerName":"Free Units offer","total":500,"used":69,"remain":431,"expireTime":1798754400000}
        ]}
    """.trimIndent()

    private val offeringsBody = """
        {"header":{"retCode":"0"},"body":{"offeringList":[
          {"main":true,"offerEnName":"12 PT","renewalDate":1798754400000,"remainingDaysForRenewal":16},
          {"addOn":true,"offerEnName":"Extra data","expiryDate":1797522082000,"price":100000}
        ]}}
    """.trimIndent()

    private val rechargeBody = """
        {"header":{"retCode":"0"},"body":{"rechargeList":[
          {"rechargeAmount":450000,"tradeTime":1797262880000,"newBalanceAmount":342218,"transId":"t1"}
        ]}}
    """.trimIndent()

    private val linesBody = """
        {"header":{"retCode":"0"},"body":{"AssociatedNumbers":[{"servNumber":"1500000000"}]}}
    """.trimIndent()

    @Test
    fun fullPayloadIsParsed() {
        val data = PortalParser.parse(
            listOf(
                captured("queryBalance", balanceBody),
                captured("queryFreeUnit", unitsBody),
                captured("getSubscribedOfferings", offeringsBody),
                captured("queryRechargeLogCz", rechargeBody),
                captured("getAssociatedLines", linesBody),
            ),
        )
        assertNotNull(data)
        data!!
        assertEquals("01500000000", data.number)
        assertEquals(34.2218, data.balanceEgp!!, 0.00001)
        assertEquals(1, data.units.size)
        assertEquals("Units", data.units[0].name)
        assertEquals(431.0, data.units[0].remain, 0.0001)
        assertEquals("12 PT", data.plan?.name)
        assertEquals(16, data.plan?.daysToRenewal)
        assertEquals(1, data.addOns.size)
        assertEquals(10.0, data.addOns[0].priceEgp!!, 0.0001)
        assertEquals(1, data.recharges.size)
        assertEquals(45.0, data.recharges[0].amountEgp, 0.0001)
        assertEquals(34.2218, data.recharges[0].balanceAfterEgp!!, 0.0001)
    }

    @Test
    fun optionalFieldsMayBeMissing() {
        val data = PortalParser.parse(
            listOf(captured("queryBalance", balanceBody), captured("queryFreeUnit", unitsBody)),
        )
        assertNotNull(data)
        data!!
        assertNull(data.plan)
        assertTrue(data.addOns.isEmpty())
        assertTrue(data.recharges.isEmpty())
        assertNull(data.number)
        assertEquals(1, data.lineCount)
    }

    @Test
    fun theConsumptionTabsAloneAreEnough() {
        // A landline or a postpaid line can answer queryFreeUnit without ever sending a balance.
        val data = PortalParser.parse(listOf(captured("queryFreeUnit", unitsBody)))
        assertNotNull(data)
        assertNull(data!!.balanceEgp)
        assertEquals(1, data.units.size)
    }

    @Test
    fun nothingAcceptedReturnsNull() {
        val bad = """{"header":{"retCode":"1"},"body":{"balanceInfo":[{"totalAmount":1}]}}"""
        val badUnits = """{"header":{"retCode":"1"},"body":[]}"""
        assertNull(
            PortalParser.parse(
                listOf(captured("queryBalance", bad), captured("queryFreeUnit", badUnits)),
            ),
        )
    }

    @Test
    fun aMalformedAnswerIsSkippedInsteadOfTakingTheAccountWithIt() {
        val data = PortalParser.parse(
            listOf(captured("queryBalance", "{not json"), captured("queryFreeUnit", unitsBody)),
        )
        assertNotNull(data)
        assertNull(data!!.balanceEgp)
    }

    @Test
    fun moneyIsDividedByTenThousand() {
        val data = PortalParser.parse(
            listOf(captured("queryBalance", balanceBody), captured("queryFreeUnit", unitsBody)),
        )
        assertEquals(34.2218, data!!.balanceEgp!!, 0.00001)
    }

    @Test
    fun rechargesAreDeduplicatedAndSortedNewestFirst() {
        val first = """{"header":{"retCode":"0"},"body":{"rechargeList":[
            {"rechargeAmount":100000,"tradeTime":1000,"transId":"a"},
            {"rechargeAmount":200000,"tradeTime":3000,"transId":"b"}
        ]}}"""
        val second = """{"header":{"retCode":"0"},"body":{"rechargeList":[
            {"rechargeAmount":100000,"tradeTime":1000,"transId":"a"},
            {"rechargeAmount":300000,"tradeTime":2000,"transId":"c"}
        ]}}"""
        val data = PortalParser.parse(
            listOf(
                captured("queryBalance", balanceBody),
                captured("queryFreeUnit", unitsBody),
                captured("queryRechargeLogCz", first),
                captured("queryRechargeLogCz", second),
            ),
        )
        assertEquals(3, data!!.recharges.size)
        assertEquals(listOf(3000L, 2000L, 1000L), data.recharges.map { it.atMillis })
    }

    @Test
    fun everyAssociatedLineIsExposed() {
        val two = """{"header":{"retCode":"0"},"body":{"AssociatedNumbers":[
            {"servNumber":"1500000000"},{"servNumber":"1511111111"}
        ]}}"""
        val data = PortalParser.parse(
            listOf(
                captured("queryBalance", balanceBody),
                captured("queryFreeUnit", unitsBody),
                captured("getAssociatedLines", two),
            ),
        )
        assertEquals(2, data!!.lines.size)
        assertEquals("01500000000", data.lines[0].number)
        assertEquals("01511111111", data.lines[1].number)
        assertEquals(2, data.lineCount)
        assertEquals("01500000000", data.number)
    }

    @Test
    fun aRefusedBalanceDoesNotHideTheTabs() {
        val data = PortalParser.parse(
            listOf(
                captured("queryBalance", balanceBody, status = 500),
                captured("queryFreeUnit", unitsBody),
            ),
        )
        assertNotNull(data)
        assertNull(data!!.balanceEgp)
    }

    @Test
    fun hasDataMatchesParseForAcceptedAndRefusedPayloads() {
        val refused = listOf(
            captured("queryBalance", """{"header":{"retCode":"1"},"body":{}}"""),
            captured("queryFreeUnit", """{"header":{"retCode":"0"}}"""),
        )
        assertEquals(false, PortalParser.hasData(refused))
        assertNull(PortalParser.parse(refused))

        val billOnly = listOf(
            captured("queryUnpaidBill", """{"header":{"retCode":"0"},"body":{"amountDue":2500000,"dueDate":1800000000000}}"""),
        )
        assertEquals(true, PortalParser.hasData(billOnly))
        assertNotNull(PortalParser.parse(billOnly))

        val acceptedUnits = listOf(captured("queryFreeUnit", unitsBody))
        assertEquals(true, PortalParser.hasData(acceptedUnits))
        assertNotNull(PortalParser.parse(acceptedUnits))
    }

    @Test
    fun portalBridgeHandlesConcurrentResponsesWithoutLosingTicks() {
        val bridge = PortalBridge()
        val threads = (1..4).map { t ->
            Thread {
                repeat(25) { i ->
                    bridge.onResponse("POST", "https://my.te.eg/echannel/service/t$t/$i", 200, "{}", "")
                }
            }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join() }
        assertEquals(100, bridge.responses.value.size)
        assertEquals(100L, bridge.tick.value)
    }
}
