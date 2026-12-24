package com.stardust.modernmywe.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Each line keeps its own cached data, and an update keeps the one line older builds stored. */
class LineCacheMultiLineTest {

    private fun line(number: String, plan: String) = LineData(
        number = number,
        plan = Plan(plan, null, 10),
        balanceEgp = 1.0,
        units = emptyList(),
        recharges = emptyList(),
    )

    @Test
    fun twoLinesAreStoredApart() {
        val mobile = LineCache.encode(line("01500000000", "Mobile plan"), 1_000L)
        val landline = LineCache.encode(line("0223456789", "Home plan"), 2_000L)
        val all = LineCache.decodeAll(
            mapOf(
                LineCache.keyFor("01500000000")!! to mobile,
                LineCache.keyFor("0223456789")!! to landline,
                "last_active" to "0223456789",
            ),
        )
        assertEquals(2, all.size)
        assertEquals("Mobile plan", all["01500000000"]?.data?.plan?.name)
        assertEquals("Home plan", all["0223456789"]?.data?.plan?.name)
    }

    @Test
    fun askingForALineGivesThatLineNotTheLastOneUsed() {
        val raw = mapOf(
            LineCache.keyFor("01500000000")!! to LineCache.encode(line("01500000000", "Mobile plan"), 1_000L),
            LineCache.keyFor("0223456789")!! to LineCache.encode(line("0223456789", "Home plan"), 2_000L),
            "last_active" to "0223456789",
        )
        assertEquals("Mobile plan", LineCache.pick(raw, "01500000000")?.data?.plan?.name)
    }

    @Test
    fun askingForNothingGivesTheLastLineUsed() {
        val raw = mapOf(
            LineCache.keyFor("01500000000")!! to LineCache.encode(line("01500000000", "Mobile plan"), 1_000L),
            LineCache.keyFor("0223456789")!! to LineCache.encode(line("0223456789", "Home plan"), 2_000L),
            "last_active" to "0223456789",
        )
        assertEquals("Home plan", LineCache.pick(raw)?.data?.plan?.name)
    }

    @Test
    fun theSingleLineOlderBuildsStoredIsStillRead() {
        val legacy = mapOf("line" to LineCache.encode(line("01500000000", "Mobile plan"), 1_000L))
        assertEquals("Mobile plan", LineCache.pick(legacy)?.data?.plan?.name)
        assertEquals(1, LineCache.decodeAll(legacy).size)
        assertEquals("Mobile plan", LineCache.decodeAll(legacy)["01500000000"]?.data?.plan?.name)
    }

    @Test
    fun aStoredLineWinsOverTheOlderSingleOne() {
        val raw = mapOf(
            "line" to LineCache.encode(line("01500000000", "Old plan"), 1_000L),
            LineCache.keyFor("01500000000")!! to LineCache.encode(line("01500000000", "New plan"), 3_000L),
            "last_active" to "01500000000",
        )
        assertEquals("New plan", LineCache.pick(raw)?.data?.plan?.name)
        assertEquals(1, LineCache.decodeAll(raw).size)
    }

    @Test
    fun theKeyIsTheDigitsOfTheNumber() {
        assertEquals("line_01500000000", LineCache.keyFor("0150 000 0000"))
        assertEquals("line_0223456789", LineCache.keyFor("+20 2 23456789")?.let { it })
        assertNull(LineCache.keyFor(""))
        assertNull(LineCache.keyFor(null))
    }
}
