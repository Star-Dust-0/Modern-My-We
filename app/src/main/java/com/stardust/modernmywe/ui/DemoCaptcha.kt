package com.stardust.modernmywe.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import kotlin.random.Random

/** Debug only: a stand-in picture so the sign-in layout can be captured without a live portal. */
fun demoCaptchaImage(): ByteArray {
    val w = 440
    val h = 150
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(Color.WHITE)
    val rnd = Random(7)
    val line = Paint().apply { color = Color.rgb(214, 219, 230); strokeWidth = 3f }
    for (i in 0 until 7) {
        c.drawLine(rnd.nextInt(w).toFloat(), rnd.nextInt(h).toFloat(), rnd.nextInt(w).toFloat(), rnd.nextInt(h).toFloat(), line)
    }
    val p = Paint().apply {
        isAntiAlias = true
        color = Color.rgb(16, 17, 20)
        textSize = 84f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val text = "7K9C"
    var x = 40f
    for (ch in text) {
        val save = c.save()
        c.rotate(rnd.nextInt(-12, 12).toFloat(), x + 40f, h / 2f)
        c.drawText(ch.toString(), x, h / 2f + 30f, p)
        c.restoreToCount(save)
        x += 100f
    }
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    return out.toByteArray()
}
