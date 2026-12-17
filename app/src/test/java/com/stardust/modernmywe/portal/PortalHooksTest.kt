package com.stardust.modernmywe.portal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalHooksTest {

    @Test
    fun portalHomeIsAllowed() {
        assertTrue(PortalHooks.isAllowed("https://my.te.eg/"))
        assertTrue(PortalHooks.isAllowed("https://my.te.eg/echannel/?dl=1#/balance-detail"))
        assertTrue(PortalHooks.isAllowed("https://captcha.te.eg/img/1.png"))
        assertTrue(PortalHooks.isAllowed("https://my.te.eg:443/x"))
        assertTrue(PortalHooks.isAllowed("HTTPS://my.te.eg/"))
    }

    @Test
    fun plainHttpIsRefused() {
        assertFalse(PortalHooks.isAllowed("http://my.te.eg/"))
        assertFalse(PortalHooks.isAllowed("http://captcha.te.eg/img/1.png"))
    }

    @Test
    fun otherHostsAreRefused() {
        assertFalse(PortalHooks.isAllowed("https://example.com/"))
        assertFalse(PortalHooks.isAllowed("https://evil.com/captcha.png"))
    }

    @Test
    fun lookAlikeHostsAreRefused() {
        assertFalse(PortalHooks.isAllowed("https://my.te.eg.example.com/"))
        assertFalse(PortalHooks.isAllowed("https://my.te.eg.evil.com/captcha"))
        assertFalse(PortalHooks.isAllowed("https://my.te.eg@evil.com/"))
        assertFalse(PortalHooks.isAllowed("https://sub.my.te.eg/"))
    }

    @Test
    fun nonDefaultPortIsRefused() {
        assertFalse(PortalHooks.isAllowed("https://my.te.eg:8443/"))
    }

    @Test
    fun malformedAndEmptyUrlsAreRefused() {
        assertFalse(PortalHooks.isAllowed(null))
        assertFalse(PortalHooks.isAllowed(""))
        assertFalse(PortalHooks.isAllowed("   "))
        assertFalse(PortalHooks.isAllowed("not a url"))
        assertFalse(PortalHooks.isAllowed("my.te.eg"))
        assertFalse(PortalHooks.isAllowed("https://"))
    }
}
