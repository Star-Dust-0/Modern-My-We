package com.stardust.modernmywe.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The saved accounts' index: the JSON codec, the ordering, renaming, removing, and the entry an
 * older single-blob build turns into. No device and no keystore: this is the part that can be wrong
 * without anyone noticing, so it is the part that is tested here.
 */
class VaultMetaTest {

    private fun meta(number: String, service: String? = null, label: String? = null, at: Long = 0L) =
        SavedAccountMeta(SavedAccountMeta.idFor(number, service), number, service, label, at)

    @Test
    fun aListSurvivesTheRoundTrip() {
        val list = listOf(
            meta("01500000000", null, "My mobile", 30L),
            meta("0223456789", "WE OneHome", "Home DSL", 10L),
            meta("0223456789", null, null, 20L),
        )
        assertEquals(list, SavedAccounts.decode(SavedAccounts.encode(list)))
    }

    @Test
    fun anEmptyOrBrokenIndexIsAnEmptyList() {
        assertTrue(SavedAccounts.decode(null).isEmpty())
        assertTrue(SavedAccounts.decode("").isEmpty())
        assertTrue(SavedAccounts.decode("not json").isEmpty())
        // A row without an id or a number is skipped, and the rows that are whole still come back.
        val mixed = "[{\"id\":\"a|1\",\"number\":\"01500000000\"},{\"id\":\"\"},{\"number\":\"0222\"}]"
        assertEquals(1, SavedAccounts.decode(mixed).size)
    }

    @Test
    fun theMostRecentlyUsedComesFirst() {
        val list = listOf(meta("011", null, null, 5L), meta("022", null, null, 90L), meta("033", null, null, 40L))
        assertEquals(listOf("022", "033", "011"), SavedAccounts.sorted(list).map { it.number })
    }

    @Test
    fun theSameNumberOnTwoServicesIsTwoAccounts() {
        val mobile = meta("0223456789", null)
        val landline = meta("0223456789", "WE OneHome")
        assertTrue(mobile.id != landline.id)
        val list = SavedAccounts.upsert(SavedAccounts.upsert(emptyList(), mobile), landline)
        assertEquals(2, list.size)
    }

    @Test
    fun savingAnAccountAgainKeepsItsNickname() {
        val first = SavedAccounts.upsert(emptyList(), meta("01500000000", null, "My mobile", 10L))
        val again = SavedAccounts.upsert(first, meta("01500000000", null, null, 20L))
        assertEquals(1, again.size)
        assertEquals("My mobile", again.first().label)
        assertEquals(20L, again.first().lastUsedMillis)
    }

    @Test
    fun renamingAndClearingANickname() {
        val list = SavedAccounts.upsert(emptyList(), meta("01500000000", null, null, 10L))
        val id = list.first().id
        assertEquals("Work phone", SavedAccounts.rename(list, id, "Work phone").first().label)
        assertNull(SavedAccounts.rename(list, id, "   ").first().label)
        assertNull(SavedAccounts.rename(list, id, null).first().label)
    }

    @Test
    fun removingOneAccountLeavesTheOthersAlone() {
        val a = meta("011", null, null, 10L)
        val b = meta("022", "WE OneHome", "Home DSL", 20L)
        val list = SavedAccounts.upsert(SavedAccounts.upsert(emptyList(), a), b)
        val left = SavedAccounts.remove(list, a.id)
        assertEquals(1, left.size)
        assertEquals(b, left.first())
    }

    @Test
    fun touchingAnAccountMovesItToTheFront() {
        val a = meta("011", null, null, 10L)
        val b = meta("022", null, null, 20L)
        val list = SavedAccounts.upsert(SavedAccounts.upsert(emptyList(), a), b)
        assertEquals("011", SavedAccounts.touch(list, a.id, 99L).first().number)
    }

    @Test
    fun anOlderSingleBlobBecomesTheFirstSavedAccount() {
        // What the launch that adopts an older build does: one entry, keyed like any other.
        val adopted = SavedAccounts.upsert(emptyList(), meta("01500000000", null, null, 7L))
        assertEquals(1, adopted.size)
        assertEquals("01500000000", adopted.first().number)
        assertEquals(SavedAccountMeta.idFor("01500000000", null), adopted.first().id)
    }
}
