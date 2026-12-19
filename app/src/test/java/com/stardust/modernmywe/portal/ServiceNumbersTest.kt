package com.stardust.modernmywe.portal

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The rule the portal itself follows, checked against its own sign-in page on 2026-12-20: it shows
 * the service-type control for every number that does not start with 01 once it is eight digits
 * long, and shows nothing at all for one that does.
 */
class ServiceNumbersTest {

    @Test
    fun aMobileIsNeverAskedForAServiceType() {
        assertEquals(LineKind.Mobile, ServiceNumbers.kind("01000000000"))
        // Ten digits starting 01 is still a mobile: the portal showed no service-type control for it.
        assertEquals(LineKind.Mobile, ServiceNumbers.kind("0101234567"))
    }

    @Test
    fun aLandlineIsAskedForItsServiceType() {
        assertEquals(LineKind.Landline, ServiceNumbers.kind("034594547"))
        assertEquals(LineKind.Landline, ServiceNumbers.kind("0223456789"))
        // The portal treats any eight-digit number that does not start with 01 as a landline,
        // even one typed without its leading zero.
        assertEquals(LineKind.Landline, ServiceNumbers.kind("23456789"))
    }

    @Test
    fun aShortNumberIsNotSentAnywhere() {
        assertEquals(LineKind.Incomplete, ServiceNumbers.kind(""))
        assertEquals(LineKind.Incomplete, ServiceNumbers.kind("0"))
        assertEquals(LineKind.Incomplete, ServiceNumbers.kind("0345"))
    }

    @Test
    fun separatorsAreDroppedAndTheNumberIsCappedAtAMobile() {
        assertEquals("034594547", ServiceNumbers.digits("034 594-547"))
        assertEquals("01000000000", ServiceNumbers.digits("+20 100 000 0000"))
        assertEquals("01000000000", ServiceNumbers.digits("010000000009999"))
        // Pasted in international form, put back to the local one the portal asks for.
        assertEquals("01000000000", ServiceNumbers.digits("+20 100 000 0000"))
    }

    @Test
    fun thePagesOwnOptionsAreKeptInItsOwnOrder() {
        assertEquals(
            listOf("WE OneHome", "LandLine", "Internet"),
            ServiceNumbers.options(listOf("WE OneHome", "LandLine", "Internet")),
        )
    }

    @Test
    fun aLineNumberIsNeverShownAsAServiceType() {
        // The two entries that were once offered for a landline were line numbers, in both forms.
        assertEquals(emptyList<String>(), ServiceNumbers.options(listOf("1000000000", "01000000000")))
        assertEquals(
            listOf("WE OneHome"),
            ServiceNumbers.options(listOf("WE OneHome", "1000000000", "", "  ", "WE OneHome")),
        )
    }
}
