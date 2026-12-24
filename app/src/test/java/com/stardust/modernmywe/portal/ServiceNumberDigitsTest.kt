package com.stardust.modernmywe.portal

import org.junit.Assert.assertEquals
import org.junit.Test

/** The number the portal is sent, whatever keyboard it was typed on and however it was pasted. */
class ServiceNumberDigitsTest {

    @Test
    fun arabicIndicMobileDigitsAreTheSameNumber() {
        assertEquals("01012345678", ServiceNumbers.digits("\u0660\u0661\u0660\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668"))
        assertEquals(LineKind.Mobile, ServiceNumbers.kind("\u0660\u0661\u0660\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668"))
    }

    @Test
    fun persianDigitsAreTheSameNumber() {
        assertEquals("0223456789", ServiceNumbers.digits("\u06F0\u06F2\u06F2\u06F3\u06F4\u06F5\u06F6\u06F7\u06F8\u06F9"))
    }

    @Test
    fun arabicIndicLandlineIsLandlineNotMobile() {
        assertEquals(LineKind.Landline, ServiceNumbers.kind("\u0660\u0662\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669"))
    }

    @Test
    fun internationalMobileIsPutBackToLocal() {
        assertEquals("01012345678", ServiceNumbers.digits("+20 10 1234 5678"))
        assertEquals("01012345678", ServiceNumbers.digits("0020 10 1234 5678"))
        assertEquals("01012345678", ServiceNumbers.digits("201012345678"))
    }

    @Test
    fun internationalCairoLandlineIsPutBackToLocal() {
        assertEquals("0223456789", ServiceNumbers.digits("+20 2 23456789"))
        assertEquals("0223456789", ServiceNumbers.digits("0020 2 23456789"))
        assertEquals(LineKind.Landline, ServiceNumbers.kind("+20 2 23456789"))
    }

    @Test
    fun internationalAlexandriaLandlineIsPutBackToLocal() {
        assertEquals("035432100", ServiceNumbers.digits("+20 3 5432100"))
        assertEquals("035432100", ServiceNumbers.digits("0020 3 5432100"))
    }

    @Test
    fun localNumbersAreLeftAlone() {
        assertEquals("01012345678", ServiceNumbers.digits("010 1234 5678"))
        assertEquals("0223456789", ServiceNumbers.digits("02 2345 6789"))
        assertEquals("0234567890", ServiceNumbers.digits("0234567890"))
    }

    @Test
    fun separatorsAreDroppedAndTheLengthIsCapped() {
        assertEquals("01012345678", ServiceNumbers.digits("0101-234-5678-999"))
        assertEquals("", ServiceNumbers.digits("no digits here"))
    }
}
