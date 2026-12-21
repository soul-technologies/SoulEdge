#!/usr/bin/env bash
# Launches the app straight into each screen and captures it.
set -e
PKG=com.soultechnologies.souledge
APK=app/build/outputs/apk/debug/app-debug.apk
mkdir -p shots
adb install -r "$APK"
adb shell settings put system font_scale 1.0

shot() {
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity --es shot "$1" > /dev/null
  sleep 4
  adb exec-out screencap -p > "shots/$2.png"
  echo "captured $2"
}

motion() {
  adb shell am force-stop $PKG
  adb shell am start -n $PKG/.MainActivity --es shot takeoff > /dev/null
  for i in 1 2 3 4 5 6; do
    adb exec-out screencap -p > "shots/motion-$i.png"
  done
  echo captured motion frames
}

motion
shot home home
shot takeoff room
adb shell input swipe 360 1200 360 420 400
sleep 2
adb exec-out screencap -p > shots/takeoff.png
echo captured takeoff
adb shell input swipe 360 1200 360 500 400
sleep 2
adb exec-out screencap -p > shots/decisions.png
echo captured decisions
shot formula formula
shot draw draw
shot project project
adb shell am force-stop $PKG
ls -l shots
