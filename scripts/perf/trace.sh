#!/usr/bin/env bash
# Temporary: what a menu's opening and closing frames spend their time on.
set -uo pipefail
music="$1"; out="$2"; shift 2; mkdir -p "$out"
pkg=com.wander.android.debug; here="$(cd "$(dirname "$0")" && pwd)"
ui() { python3 "$here/ui.py" "$@"; }
sleep 40; adb root; sleep 5
adb shell wm size 540x1200; adb shell wm density 210
adb shell locksettings set-disabled true; adb shell svc power stayon true; adb shell settings put global hide_error_dialogs 1
adb push "$music" /sdcard/Music/bench > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null; sleep 5
while [ $# -ge 2 ]; do
  label="$1"; adb uninstall $pkg > /dev/null 2>&1; adb install -r -g "$2" > /dev/null; shift 2
  act="$(adb shell cmd package resolve-activity --brief $pkg | tail -1 | tr -d '\r')"
  adb shell am start -W -n "$act" > /dev/null; sleep 8
  ui tap "Skip setup" "Skip"; sleep 5; ui tap "Skip setup"; sleep 20; ui tap "Later"
  adb shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE $pkg/androidx.profileinstaller.ProfileInstallReceiver; sleep 2
  adb shell am force-stop $pkg; adb shell cmd package compile -m speed-profile -f $pkg
  adb shell am start -W -n "$act" > /dev/null; sleep 6
  ui tap "Library"; sleep 2; ui tap "Tracks"; sleep 2
  read -r x y < <(ui where "Bench Song 1-1" "Bench Song")
  for i in 1 2 3 4; do
    if [ $i -le 2 ]; then
      adb shell "atrace -t 5 -b 60000 -a $pkg gfx view wm am dalvik sched > /data/local/tmp/t.txt" & sleep 1.2
    else
      adb shell am profile start --sampling 500 $pkg /data/local/tmp/$label-$i.trace; sleep 0.5
    fi
    adb shell input swipe $x $y $x $y 700; sleep 1.2; adb shell input keyevent KEYCODE_BACK; sleep 1.5
    if [ $i -le 2 ]; then wait; adb pull /data/local/tmp/t.txt "$out/$label-$i.atrace" ; gzip -f "$out/$label-$i.atrace"
    else adb shell am profile stop $pkg; sleep 3; adb pull /data/local/tmp/$label-$i.trace "$out/"; fi
  done
done
ls -la "$out"
