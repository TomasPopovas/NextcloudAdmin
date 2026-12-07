#!/usr/bin/env bash
# Usage: tools/screenshots.sh <apk> <out-dir> <prefix>
# Launches Orbit in demo mode on screen after screen and saves PNGs as <prefix>-<name>.png.
set -u
APK="$1"; OUT="$2"; PREFIX="$3"
PKG=ru.tomas.ncadmin
mkdir -p "$OUT"

adb wait-for-device
# Let the system settle after boot (avoids "launcher isn't responding" dialogs)
sleep 45
adb shell settings put global hide_error_dialogs 1 || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
# Gesture navigation: on tablets the taskbar then stays hidden
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural || true
EXTRA=()
if [ "$PREFIX" = "tablet" ]; then
  EXTRA=(--ez orbit.immersive true)   # hide the taskbar
  adb shell settings put secure immersive_mode_confirmations confirmed
  # Same 1280x800 dp layout, fewer pixels to render
  adb shell wm size 1920x1200
  adb shell wm density 240
fi
adb install -r "$APK"
adb shell cmd locale set-app-locales "$PKG" --locales en-US || true

# Clean status bar
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
demo enter
demo clock -e hhmm 0941
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4 -e mobile hide
demo notifications -e visible false

shot() {
  local name="$1"; shift
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/.MainActivity" --ez orbit.demo true "${EXTRA[@]}" "$@" >/dev/null
  sleep 7
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
  sleep 1
  adb exec-out screencap -p > "$OUT/$PREFIX-$name.png"
  echo "saved $PREFIX-$name.png"
}

shot overview  --es orbit.screen home    --es orbit.theme DARK
shot overview-light --es orbit.screen home --es orbit.theme LIGHT
shot users     --es orbit.screen users   --es orbit.theme DARK
shot user      --es orbit.screen user:ava.thompson --es orbit.theme DARK
shot groups    --es orbit.screen groups  --es orbit.theme LIGHT
shot group     --es orbit.screen group:engineering --es orbit.theme DARK
shot settings  --es orbit.screen settings --es orbit.theme DARK
shot system    --es orbit.screen system  --es orbit.theme LIGHT
shot apps      --es orbit.screen apps    --es orbit.theme DARK
shot servers   --es orbit.screen servers --es orbit.theme DARK
shot login     --es orbit.screen login   --es orbit.theme DARK

demo exit
