package com.stardust.modernmywe.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cached line survives the round trip, including the fields phase 3.1 added. */
class LineCacheTest {

    private val data = LineData(
        number = "01503015721",
        plan = Plan("WE Gold 70", 1798754400000L, 28, "وي جولد ٧٠"),
        balanceEgp = 1.2,
        units = listOf(
            UnitTab("Internet", "Data", 140.0, 14.6, 125.4, 1798754400000L, "GB"),
            UnitTab("Minutes", "Voice", 3000.0, 33.0, 2967.0, null, "Min"),
        ),
        recharges = listOf(Recharge(50.0, 1797262880000L, 1.2)),
        addOns = listOf(AddOn("Extra data", 1797522082000L, 10.0, "داتا إضافية")),
        lineCount = 2,
        lines = listOf(LineRef("01503015721"), LineRef("01509999999")),
        subscriberName = "Mohamed Elnaggar",
    )

    @Test
    fun everyFieldSurvivesTheRoundTrip() {
        val raw = LineCache.encode(data, 1_700_000_000_000L)
        val back = LineCache.decode(raw)!!
        assertEquals(1_700_000_000_000L, back.atMillis)
        assertEquals("01503015721", back.data.number)
        assertEquals("Mohamed Elnaggar", back.data.subscriberName)
        assertEquals("وي جولد ٧٠", back.data.plan?.nameAr)
        assertEquals(28, back.data.plan?.daysToRenewal)
        assertEquals("GB", back.data.units[0].measureUnit)
        assertEquals("Min", back.data.units[1].measureUnit)
        assertEquals(125.4, back.data.units[0].remain, 0.0001)
        assertEquals("داتا إضافية", back.data.addOns.first().nameAr)
        assertEquals(2, back.data.lineCount)
        assertEquals(2, back.data.lines.size)
        assertEquals(1.2, back.data.balanceEgp!!, 0.0001)
        assertEquals(1, back.data.recharges.size)
    }

    @Test
    fun anEntryWithoutATimeIsNotCachedData() {
        assertNull(LineCache.decode("{\"at\":0}"))
    }

    @Test
    fun malformedJsonIsNotCachedData() {
        val threw = try {
            LineCache.decode("{not json")
            false
        } catch (e: Exception) {
            true
        }
        assertTrue(threw)
    }

    @Test
    fun optionalFieldsStayEmpty() {
        val bare = LineData(
            number = null,
            plan = null,
            balanceEgp = null,
            units = emptyList(),
            recharges = emptyList(),
        )
        val back = LineCache.decode(LineCache.encode(bare, 1L))!!
        assertNull(back.data.number)
        assertNull(back.data.plan)
        assertNull(back.data.balanceEgp)
        assertNull(back.data.subscriberName)
        assertTrue(back.data.units.isEmpty())
    }
}
