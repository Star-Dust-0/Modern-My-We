package com.stardust.modernmywe.portal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The routes the app's buttons open, and the refusal that keeps the cookie on the portal's hosts. */
class PortalRoutesTest {

    @Test
    fun everyButtonRouteIsOnAnAllowedHost() {
        assertTrue(PortalHooks.isAllowed(PortalHooks.FORGOT_PASSWORD))
        assertTrue(PortalHooks.isAllowed(PortalHooks.REGISTER))
        assertTrue(PortalHooks.isAllowed(PortalHooks.MANAGE_PLAN))
        assertTrue(PortalHooks.isAllowed(PortalHooks.RECHARGE))
    }

    @Test
    fun theRoutesAreThePortalPagesThePlanNames() {
        assertTrue(PortalHooks.FORGOT_PASSWORD.endsWith("#/forget-password"))
        assertTrue(PortalHooks.REGISTER.endsWith("#/register"))
        assertTrue(PortalHooks.MANAGE_PLAN.endsWith("#/manage-plan"))
        assertTrue(PortalHooks.RECHARGE.endsWith("#/recharge"))
    }

    @Test
    fun fetchImageRefusesAHostThatIsNotThePortal() {
        // The allowlist runs before any connection is opened, so this answers without a network.
        assertNull(PortalHooks.fetchImage("https://evil.com/captcha.png"))
        assertNull(PortalHooks.fetchImage("http://my.te.eg/captcha.png"))
        assertNull(PortalHooks.fetchImage("https://my.te.eg.evil.com/captcha"))
        assertNull(PortalHooks.fetchImage(""))
    }

    @Test
    fun theCaptchaHostStaysAllowed() {
        assertTrue(PortalHooks.isAllowed("https://captcha.te.eg/img/1.png"))
        assertFalse(PortalHooks.isAllowed("https://captcha.te.eg:8443/img/1.png"))
    }
}
