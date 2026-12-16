#!/usr/bin/env bash
# Runs inside the emulator job. Captures real screenshots at 1080x2400, density 480 (3.0).
set -x
mkdir -p shots
adb wait-for-device
adb shell wm size 1080x2400
adb shell wm density 480
adb shell settings put system font_scale 1.0
adb shell settings put system time_12_24 24
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural || true
adb install -r apk/*.apk
# Fixed clock and icons, like the render
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2114
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile show -e datatype none -e level 4
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell am start -n com.stardust.modernmywe/.MainActivity --ez demo true; sleep 8
shot() {
  name=$1; shift
  adb shell am force-stop com.stardust.modernmywe
  adb shell am start -n com.stardust.modernmywe/.MainActivity "$@"
  sleep 7
  adb exec-out screencap -p > "shots/$name.png"
}
shot home --ez demo true --es screen home
shot usage --ez demo true --es screen usage
shot login --ez demo true --es screen login
shot login_error --ez demo true --es screen login_error

adb shell wm size > shots/wm.txt
adb shell wm density >> shots/wm.txt
adb shell dumpsys window | grep -i "statusBars" | head -5 >> shots/wm.txt || true
for pair in home:01_home usage:02_usage; do
  n=${pair%%:*}; s=${pair##*:}
  python3 tools/compare.py spec/$s.png shots/$n.png shots/$n > shots/$n.txt 2>&1 || true
done
