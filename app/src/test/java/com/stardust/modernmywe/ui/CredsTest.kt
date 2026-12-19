package com.stardust.modernmywe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The saved sign-in carries the service type, so a landline comes back as a landline. */
class CredsTest {

    @Test
    fun aMobileSignInRoundTrips() {
        val creds = Creds("01503015721", "secret")
        val back = Creds.from(creds.toJson())
        assertNotNull(back)
        assertEquals("01503015721", back!!.number)
        assertEquals("secret", back.password)
        assertNull(back.serviceType)
    }

    @Test
    fun theServiceTypeIsKept() {
        val creds = Creds("034594574", "secret", "خط أرضي")
        val back = Creds.from(creds.toJson())
        assertEquals("خط أرضي", back!!.serviceType)
    }

    @Test
    fun aBlobWithoutTheServiceTypeStillReads() {
        // The blob an older version wrote has no "st" key; it must still open.
        val back = Creds.from("{\"n\":\"01503015721\",\"p\":\"secret\"}")
        assertNotNull(back)
        assertNull(back!!.serviceType)
    }

    @Test
    fun anEmptyNumberOrPasswordIsNotCreds() {
        assertNull(Creds.from("{\"n\":\"\",\"p\":\"secret\"}"))
        assertNull(Creds.from("{\"n\":\"01503015721\",\"p\":\"\"}"))
        assertNull(Creds.from("{not json"))
    }
}
