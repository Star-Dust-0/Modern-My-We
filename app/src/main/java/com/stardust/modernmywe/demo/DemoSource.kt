package com.stardust.modernmywe.demo

import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.security.SavedAccountMeta

/** Sample data for the debug screenshots. A release build carries no implementation of this. */
interface DemoSource {
    fun line(): LineData
    fun captcha(): ByteArray
    fun serviceTypes(): List<String>
    fun savedAccounts(): List<SavedAccountMeta>
}

/**
 * The debug-only sample provider, loaded by name so nothing in `src/main` links against demo data
 * or against the demo captcha generator. In a release build the class is absent, [available] is
 * false, and every demo entry point stays closed.
 */
object Demos {
    private val impl: DemoSource? = try {
        Class.forName("com.stardust.modernmywe.demo.DebugDemo")
            .getDeclaredConstructor()
            .newInstance() as? DemoSource
    } catch (t: Throwable) {
        null
    }

    val available: Boolean get() = impl != null

    fun line(): LineData? = impl?.line()

    fun captcha(): ByteArray? = impl?.captcha()

    fun serviceTypes(): List<String> = impl?.serviceTypes() ?: emptyList()

    /** The sample saved lines, so the accounts list can be captured without a real vault. */
    fun savedAccounts(): List<SavedAccountMeta> = impl?.savedAccounts() ?: emptyList()
}
