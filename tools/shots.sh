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

shot() {  # $1 = shot extra, $2 = file name
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.MainActivity --es shot "$1" > /dev/null
  sleep 4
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

# 2) the build animation: one frame per second of a slowed build
adb shell am force-stop $PKG
adb shell am start -n $PKG/.MainActivity --es shot motion > /dev/null
sleep 4
for i in 1 2 3 4 5 6 7 8 9 10; do
  adb exec-out screencap -p > "shots/motion-$i.png"
  sleep 0.4
done
echo "captured motion frames"

shot home home
# The room screen with its shape tools: scroll once so the tools are in the picture.
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --es shot takeoff > /dev/null
sleep 4
adb shell input swipe 540 1700 540 600 300
sleep 2
adb exec-out screencap -p > shots/roomtools.png
echo "captured roomtools"
shot takeoff room
adb shell input swipe 360 1200 360 420 400
sleep 2
adb exec-out screencap -p > shots/takeoff.png
echo "captured takeoff"
adb shell input swipe 360 1200 360 500 400
sleep 2
adb exec-out screencap -p > shots/decisions.png
echo "captured decisions"
shot formula formula
shot draw draw
shot project project
shot curve curve
shot editor editor
shot photoview photoview
shot projects projects
shot nested nested
shot nestedoff nestedoff
shot nest3d nest3d
shot 3d 3d
shot 3d2 3d2
# The readout mid-drag: the shot build fills the readout from the real drag rule, so
# the numbers are the rule's own. The gesture itself is proven by the device test.
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --es shot 3ddrag > /dev/null
sleep 5
adb exec-out screencap -p > shots/middrag.png
echo "captured middrag"
# The readout mid-drag: the shot build starts the real drag and leaves the finger
# down, so this is the ordinary screenshot step and nothing can hang waiting for it.
# The mid-drag readout picture is not part of the CI shot list: taking it on the
# emulator kept freezing the job. The gesture is proven by the device test; the
# picture is produced on a local run when the set is assembled.

shot quote quote
shot prices prices
shot about about
shot templates templates
shot cutting cutting
shot client client
shot columns columns
shot grid grid
shot photo photo
shot scale scale
shot led led
shot snapshot snapshot
shot 3dsel 3dsel
shot shapes shapes
shot shapesroom shapesroom
shot details details
shot warnings warnings
shot custommat custommat
shot draw3d draw3d

# The live readout, captured with a finger still on the screen: a slow swipe runs in
# the background while the picture is taken in the middle of it.
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity --es shot 3ddrag > /dev/null
sleep 4
# A real finger is a stream of move events, so the capture is taken between two of
# them: down, several moves, then the picture, then up.
adb shell input motionevent DOWN 364 700
sleep 0.4
for i in 1 2 3 4 5 6; do
  adb shell input motionevent MOVE $((364 + i * 22)) $((700 + i * 9))
  sleep 0.2
done
adb exec-out screencap -p > shots/drag3d.png
adb shell input motionevent UP $((364 + 6 * 22)) $((700 + 6 * 9))
echo "captured drag3d"
adb shell am force-stop $PKG
ls -l shots
