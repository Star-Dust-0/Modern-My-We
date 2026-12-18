package com.stardust.modernmywe.ui

import androidx.annotation.DrawableRes
import dev.oneuiproject.oneui.R as OuiR

/**
 * Every glyph in the app comes from the One UI icon set (the same author as the design library),
 * so none of them is drawn by hand. One place names them, so a screen never reaches into the
 * library's resources itself.
 */
object Oui {
    @DrawableRes val home = OuiR.drawable.ic_oui_home
    @DrawableRes val speed = OuiR.drawable.ic_oui_speed
    @DrawableRes val document = OuiR.drawable.ic_oui_document
    @DrawableRes val contact = OuiR.drawable.ic_oui_contact
    @DrawableRes val back = OuiR.drawable.ic_oui_back
    @DrawableRes val arrowDown = OuiR.drawable.ic_oui_keyboard_arrow_down
    @DrawableRes val eyes = OuiR.drawable.ic_oui_eyes
    @DrawableRes val checked = OuiR.drawable.ic_oui_checkbox_checked
    @DrawableRes val wifi = OuiR.drawable.ic_oui_wifi
    @DrawableRes val call = OuiR.drawable.ic_oui_call
    @DrawableRes val device = OuiR.drawable.ic_oui_device
}
