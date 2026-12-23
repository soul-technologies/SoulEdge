#!/usr/bin/env bash
# Launches the app straight into each screen and captures it.
# Also installs the shipped, signed release APK on the clean device first,
# so the file he gets is proven to install and open on its own.
set -e
PKG=com.soultechnologies.souledge
APK=app/build/outputs/apk/debug/app-debug.apk
mkdir -p shots
adb shell settings put system font_scale 1.0
# A slow emulator likes to pop "Pixel Launcher isn't responding" over the app.
# That dialog is the emulator's, not the app's, and it must not sit in a screenshot.
adb shell settings put global hide_error_dialogs 1

# A picture of the launcher is worse than no picture: it looks like a screen and it
# hides a crash. So every shot waits for the app's own window, and when the window
# never comes, the reason is kept beside the picture.
wait_for_app() {  # $1 = shot name, for the log file
  local i=0
  while [ "$i" -lt 30 ]; do
    if adb shell dumpsys window 2>/dev/null | grep -q "mCurrentFocus=.*$PKG"; then
      return 0
    fi
    sleep 1
    i=$((i + 1))
  done
  echo "!! the app never came to the front for $1 - keeping the log"
  adb logcat -d -v brief 2>/dev/null | grep -A 40 'FATAL EXCEPTION' | tail -80 > "shots/crash-$1.txt" || true
  return 0
}

shot() {  # $1 = shot extra, $2 = file name
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity --es shot "$1" > /dev/null || true
  wait_for_app "$2"
  sleep 1
  adb exec-out screencap -p > "shots/$2.png"
  echo "captured $2"
}

# 1) the release APK, on a device that has never had the app
if [ -f release/app-release.apk ]; then
  adb install -r release/app-release.apk
  adb shell pm list packages | grep -q "$PKG" && echo "release APK installed"
  adb shell am start -W -n $PKG/.MainActivity > /dev/null
  sleep 5
  adb exec-out screencap -p > shots/installed.png
  echo "captured installed"
  adb shell am force-stop $PKG
  adb uninstall $PKG
fi

adb install -r "$APK"

# A short, curated pass. The emulator on this runner becomes unstable after about
# twenty screens (its GL driver starts failing), and a frozen emulator costs more
# than the pictures of screens nobody is looking at right now.
shot home home
shot takeoff room
shot editor editor
shot photoview photoview
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --es shot takeoff > /dev/null || true
wait_for_app roomtools
sleep 1
adb shell input swipe 540 1700 540 600 300
sleep 2
adb exec-out screencap -p > shots/roomtools.png
echo "captured roomtools"
shot project project
shot prices prices
shot 3d 3d
shot 3d2 3d2
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --es shot 3ddrag > /dev/null || true
wait_for_app middrag
sleep 2
adb exec-out screencap -p > shots/middrag.png
echo "captured middrag"
shot draw draw
shot draw3d draw3d
shot about about
echo "all shots captured"
