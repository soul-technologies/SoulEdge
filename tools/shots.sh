#!/usr/bin/env bash
# Launches the app straight into each screen and captures it.
set -e
PKG=com.soultechnologies.souledge
APK=app/build/outputs/apk/debug/app-debug.apk
mkdir -p shots
adb install -r "$APK"
adb shell settings put system font_scale 1.0
for s in home takeoff formula project prices; do
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity --es shot "$s"
  sleep 4
  adb exec-out screencap -p > "shots/$s.png"
  echo "captured $s"
done
adb shell am force-stop $PKG
ls -l shots
