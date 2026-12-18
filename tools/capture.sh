#!/usr/bin/env bash
# Runs inside the emulator job. Captures real screenshots at 1080x2400, density 480 (3.0),
# once in the light theme and once in the dark theme.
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

# Light theme
shot home --ez demo true --es screen home
# If the app ever fails to come up, the crash trace is what says why
adb shell logcat -d -b crash > shots/crash.txt || true
adb shell dumpsys activity activities | grep -E 'mResumedActivity' | head -3 > shots/resumed.txt || true
shot usage --ez demo true --es screen usage
shot recharges --ez demo true --es screen recharges
shot account --ez demo true --es screen account
shot login --ez demo true --es screen login
shot login_error --ez demo true --es screen login_error

# Dark theme: the app follows the system setting
adb shell cmd uimode night yes
sleep 3
shot home_dark --ez demo true --es screen home
shot usage_dark --ez demo true --es screen usage
shot account_dark --ez demo true --es screen account
shot login_dark --ez demo true --es screen login
# The sign-in screen as the user sees it: Arabic, right to left, sheet open
adb shell cmd locale set-app-locales com.stardust.modernmywe --locales ar-EG --user 0 || true
sleep 2
shot login_ar --ez demo true --es screen login
adb shell input tap 540 975
sleep 3
adb exec-out screencap -p > shots/login_ar_sheet.png
# Live checks against the real portal over a slow mobile link, on the app's own screens
adb emu network speed hsdpa || true
adb emu network delay umts || true
# A fresh start, so the portal really has to load over the slow link
adb shell am force-stop com.stardust.modernmywe
sleep 3
adb shell am start -n com.stardust.modernmywe/.MainActivity
sleep 6
adb shell pidof com.stardust.modernmywe > shots/live_pid.txt || true
adb shell input tap 540 661
sleep 2
adb shell input text "034594574"
adb shell input keyevent 4
sleep 14
adb exec-out screencap -p > shots/live_1a_reading.png
sleep 30
adb exec-out screencap -p > shots/live_1b_types.png
sleep 30
adb exec-out screencap -p > shots/live_1_types.png
# Sign in with the password empty: the app's own error, still on the app's screen
adb shell input tap 540 1867
sleep 8
adb exec-out screencap -p > shots/live_2_nopass.png
# Choose the service type the page offered, so the sign-in can reach the portal at all
adb shell input tap 540 1036
sleep 3
adb exec-out screencap -p > shots/live_2b_sheet.png
adb shell input tap 540 1808
sleep 3
adb exec-out screencap -p > shots/live_2c_chosen.png
# A wrong password: the portal's own message, still on the app's screen
adb shell input tap 540 1382
sleep 2
adb shell input text "Wrong1234"
sleep 2
adb shell input keyevent 4
sleep 3
adb shell input tap 540 1911
sleep 8
adb exec-out screencap -p > shots/live_3a.png
sleep 70
adb exec-out screencap -p > shots/live_3_wrongpass.png
adb shell logcat -d -s MMW:I | tail -40 > shots/live_log.txt || true
adb shell logcat -d -b crash | tail -40 >> shots/live_log.txt || true
adb shell pidof com.stardust.modernmywe >> shots/live_log.txt || true
adb emu network speed full || true
adb emu network delay none || true

adb shell cmd locale set-app-locales com.stardust.modernmywe --locales "" --user 0 || true
adb shell cmd uimode night no

adb shell wm size > shots/wm.txt
adb shell wm density >> shots/wm.txt
adb shell dumpsys window | grep -i "statusBars" | head -5 >> shots/wm.txt || true
