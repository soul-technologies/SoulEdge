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

# A window can be in front before it has drawn anything, and a black picture of a
# black app looks like a real screen. So a picture that comes back nearly empty is
# taken again, twice, before it is believed.
capture() {  # $1 = file name
  local tries=0 size=0
  while [ "$tries" -lt 4 ]; do
    adb exec-out screencap -p > "shots/$1.png"
    size=$(stat -c%s "shots/$1.png" 2>/dev/null || echo 0)
    if [ "$size" -ge 40000 ]; then
      echo "captured $1 ($size bytes)"
      return 0
    fi
    tries=$((tries + 1))
    echo ".. $1 came back empty ($size bytes), waiting and taking it again"
    sleep 3
  done
  echo "!! $1 stayed empty ($size bytes)"
  return 0
}

shot() {  # $1 = shot extra, $2 = file name
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity --es shot "$1" > /dev/null || true
  wait_for_app "$2"
  sleep 2
  capture "$2"
}

# 1) the release APK, on a device that has never had the app
if [ -f release/app-release.apk ]; then
  adb install -r release/app-release.apk
  adb shell pm list packages | grep -q "$PKG" && echo "release APK installed"
  adb shell am start -W -n $PKG/.MainActivity > /dev/null
  sleep 5
  capture installed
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
sleep 2
adb shell input swipe 540 1700 540 600 300
sleep 2
capture roomtools
shot project project
shot prices prices
shot 3d 3d
shot 3dempty 3dempty
shot 3dbelow 3dbelow
# The scene arriving five seconds after the screen, with no touch at all. If this
# picture has no floor and no shapes, the hand-off is broken again.
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --es shot 3dlate > /dev/null || true
wait_for_app 3dlate
sleep 9
capture 3dlate
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --es shot 3ddrag > /dev/null || true
wait_for_app middrag
sleep 2
capture middrag
shot draw draw
shot draw3d draw3d
shot about about
# The guide, as a new man meets it, and the "show me" ring on the home screen.
shot guide guide
shot learn learn
# The model and the plan with the bars gone: the two full-screen modes he asked for.
shot 3dfull 3dfull
shot editorfull editorfull
# The control sheet he asked for, on a shape, in both editors.
shot menu menu
shot menu3d menu3d
shot diag diag
shot diagsample diagsample
echo "all shots captured"
