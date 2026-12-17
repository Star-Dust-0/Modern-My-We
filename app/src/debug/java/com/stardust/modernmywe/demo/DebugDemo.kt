package com.stardust.modernmywe.demo

import com.stardust.modernmywe.data.DemoData
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.ui.demoCaptchaImage

/** Debug only: the sample line and the stand-in verification image used by the screenshot runs. */
object DebugDemo : DemoSource {
    override fun line(): LineData = DemoData.line
    override fun captcha(): ByteArray = demoCaptchaImage()
}
