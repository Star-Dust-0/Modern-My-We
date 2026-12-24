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
    @DrawableRes val phone = OuiR.drawable.ic_oui_phone
    @DrawableRes val lock = OuiR.drawable.ic_oui_lock
    @DrawableRes val passwordShow = OuiR.drawable.ic_oui_password_show
    @DrawableRes val passwordHide = OuiR.drawable.ic_oui_password_hide
    @DrawableRes val refresh = OuiR.drawable.ic_oui_refresh
    @DrawableRes val error = OuiR.drawable.ic_oui_error
    @DrawableRes val samsungAccount = OuiR.drawable.ic_oui_samsung_account
    @DrawableRes val privacy = OuiR.drawable.ic_oui_privacy
    @DrawableRes val security = OuiR.drawable.ic_oui_security
    @DrawableRes val info = OuiR.drawable.ic_oui_info
    @DrawableRes val help = OuiR.drawable.ic_oui_help
    @DrawableRes val settings = OuiR.drawable.ic_oui_settings
    @DrawableRes val more = OuiR.drawable.ic_oui_more
    @DrawableRes val close = OuiR.drawable.ic_oui_close
    @DrawableRes val share = OuiR.drawable.ic_oui_share
    /** A place on a map, for the branch locator. */
    @DrawableRes val location = OuiR.drawable.ic_oui_location
    /** A payment card, for the recharge actions. */
    @DrawableRes val card = OuiR.drawable.ic_oui_credit_card
}
