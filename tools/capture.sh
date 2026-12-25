#!/usr/bin/env bash
# Runs inside the emulator job. Captures real screenshots at 1080x2400, density 480 (3.0),
# once in the light theme, once in the dark theme, and once in Arabic (right to left).
set -x
mkdir -p shots
adb wait-for-device
adb shell wm size 1080x2400
adb shell wm density 480
adb shell settings put system font_scale 1.0
adb shell settings put system time_12_24 24
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural || true
adb install -r apk/*.apk
# The emulator's launcher can stall while the app starts; keep its dialog off the screenshots
adb shell settings put global hide_error_dialogs 1
adb shell settings put secure anr_show_background 0
# Fixed clock and icons, like the render
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2114
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile show -e datatype none -e level 4
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false

shot() {
  name=$1; shift
  adb shell am force-stop com.stardust.modernmywe
  adb shell am start -n com.stardust.modernmywe/.MainActivity "$@"
  sleep 7
  adb exec-out screencap -p > "shots/$name.png"
}

# The verification screen focuses its code field, so the keyboard comes up by itself. If it did not,
# tap the field once and take the frame again: the frame has to show the screen with the keyboard up.
shot_verification() {
  name=$1
  adb shell am force-stop com.stardust.modernmywe
  adb shell am start -n com.stardust.modernmywe/.MainActivity --ez demo true --es screen login_error
  sleep 7
  if ! adb shell dumpsys input_method | grep -q 'mInputShown=true'; then
    adb shell input tap 540 1180
    sleep 3
  fi
  adb shell dumpsys input_method | grep -E 'mInputShown' > "shots/${name}_ime.txt" || true
  adb exec-out screencap -p > "shots/$name.png"
}

# Light theme
shot login --ez demo true --es screen login
# The saved lines on the sign-in screen, and the sheets the app opens over its own screens
shot login_saved --ez demo true --es screen login_saved
shot saved_sheet --ez demo true --es screen saved_sheet
shot update --ez demo true --es screen update
shot about --ez demo true --es screen about
shot signout_sheet --ez demo true --es screen signout_sheet
# A mobile's form, a landline's form with the page's own service types, and a sign-in in flight
shot login_landline --ez demo true --es screen login_landline
shot login_busy --ez demo true --es screen login_busy
shot_verification verification
shot home --ez demo true --es screen home
shot usage --ez demo true --es screen usage
shot recharges --ez demo true --es screen recharges
shot account --ez demo true --es screen account

# The app's own overflow panel, opened with one tap on the button that opens it. These run here,
# in the light left-to-right pass, because the tap is on a button whose side flips in Arabic.
adb shell am force-stop com.stardust.modernmywe
adb shell am start -n com.stardust.modernmywe/.MainActivity --ez demo true --es screen login
sleep 7
adb shell input tap 948 210
sleep 3
adb exec-out screencap -p > shots/login_menu.png
adb shell input keyevent 4
sleep 1

adb shell am force-stop com.stardust.modernmywe
adb shell am start -n com.stardust.modernmywe/.MainActivity --ez demo true --es screen home
sleep 7
adb shell input tap 948 210
sleep 3
adb exec-out screencap -p > shots/home_menu.png

# The rest of the More screen, where the update and about rows are
adb shell am force-stop com.stardust.modernmywe
adb shell am start -n com.stardust.modernmywe/.MainActivity --ez demo true --es screen account
sleep 7
adb shell input swipe 540 1800 540 700 300
sleep 2
adb exec-out screencap -p > shots/account_more.png

# If the app ever fails to come up, the crash trace is what says why
adb shell logcat -d -b crash > shots/crash.txt || true
adb shell dumpsys activity activities | grep -E 'mResumedActivity' | head -3 > shots/resumed.txt || true

# Dark theme: the app follows the system setting unless the user picked one
adb shell cmd uimode night yes
sleep 3
shot login_dark --ez demo true --es screen login
shot_verification verification_dark
shot home_dark --ez demo true --es screen home
shot usage_dark --ez demo true --es screen usage
shot recharges_dark --ez demo true --es screen recharges
shot account_dark --ez demo true --es screen account
shot login_saved_dark --ez demo true --es screen login_saved
shot saved_sheet_dark --ez demo true --es screen saved_sheet
shot update_dark --ez demo true --es screen update
shot about_dark --ez demo true --es screen about

# Arabic, right to left
adb shell cmd locale set-app-locales com.stardust.modernmywe --locales ar-EG --user 0 || true
sleep 2
shot login_ar --ez demo true --es screen login
shot_verification verification_ar
shot home_ar --ez demo true --es screen home
shot usage_ar --ez demo true --es screen usage
shot recharges_ar --ez demo true --es screen recharges
shot account_ar --ez demo true --es screen account
shot login_saved_ar --ez demo true --es screen login_saved
shot saved_sheet_ar --ez demo true --es screen saved_sheet
shot update_ar --ez demo true --es screen update
shot about_ar --ez demo true --es screen about

# The service-type sheet, opened from the sign-in screen
adb shell am force-stop com.stardust.modernmywe
adb shell am start -n com.stardust.modernmywe/.MainActivity --ez demo true --es screen login
sleep 7
adb shell input tap 540 1036
sleep 3
adb exec-out screencap -p > shots/login_ar_sheet.png

# Leave the device as it was found
adb shell cmd locale set-app-locales com.stardust.modernmywe --locales "" --user 0 || true
adb shell cmd uimode night no
adb shell wm size > shots/wm.txt
adb shell wm density >> shots/wm.txt
adb shell dumpsys window | grep -i "statusBars" | head -5 >> shots/wm.txt || true
