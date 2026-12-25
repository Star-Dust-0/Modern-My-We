package com.stardust.modernmywe.demo

import com.stardust.modernmywe.data.DemoData
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.security.SavedAccountMeta
import com.stardust.modernmywe.ui.demoCaptchaImage

/** Debug only: the sample line and the stand-in verification image used by the screenshot runs. */
object DebugDemo : DemoSource {
    override fun line(): LineData = DemoData.line
    override fun captcha(): ByteArray = demoCaptchaImage()

    /** The three choices the portal's Arabic page offers for a landline number. */
    override fun serviceTypes(): List<String> = listOf("WE OneHome", "خط أرضي", "إنترنت")

    /** Two invented lines: a mobile and a home internet one, with the nicknames a person would use. */
    override fun savedAccounts(): List<SavedAccountMeta> = listOf(
        SavedAccountMeta("01500000000|", "01500000000", null, "My mobile", 1805000000000L),
        SavedAccountMeta("0223456789|WE OneHome", "0223456789", "WE OneHome", "Home DSL", 1804000000000L),
    )
}
