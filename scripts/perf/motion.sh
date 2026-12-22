#!/usr/bin/env bash
# Times the app's movements on a running emulator: opening a page and coming back from it, by
# button and by swipe, changing tab, the player, scrolling, settings. Each is done four times on
# the build as it was just installed, when Android has compiled none of it yet, then again with all
# of it compiled: the gap between the two is what a baseline profile is there to close.
#
# Usage: motion.sh <apk> <music-folder> <out-folder> <label>
set -uo pipefail

apk="$1"; music="$2"; out="$3"; label="$4"
pkg=com.wander.android.debug
here="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$out"
results="$out/motion.tsv"
log() { echo "[$label] $*"; }
ui() { python3 "$here/ui.py" "$@"; }
shot() { adb exec-out screencap -p > "$out/$1.png" 2>/dev/null || true; }
back() { adb shell input keyevent KEYCODE_BACK; }

# --- A light phone, so drawing in software leaves some frames to look at -------------------------
sleep 40
adb shell wm size 540x1200; adb shell wm density 210
w=540; h=1200
adb shell locksettings set-disabled true > /dev/null 2>&1 || true
adb shell svc power stayon true
adb shell settings put global hide_error_dialogs 1
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural > /dev/null 2>&1 || true
adb uninstall "$pkg" > /dev/null 2>&1 || true
adb install -r -g "$apk" > /dev/null || { log "install failed"; exit 1; }
adb push "$music" /sdcard/Music/bench > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null
sleep 5
activity="$(adb shell cmd package resolve-activity --brief "$pkg" | tail -1 | tr -d '\r')"

# Does one movement and times it. The rest of the line is the command that starts it.
timed() {
  local name="$1"; shift
  adb shell dumpsys gfxinfo "$pkg" reset > /dev/null
  "$@"; sleep 1.6
  python3 "$here/frames.py" "$pkg" "$label" "$pass/$name" | tee -a "$results"
}
tap_at() { adb shell input tap "$1" "$2"; }
fling() { adb shell input swipe $((w / 2)) $((h * 3 / 4)) $((w / 2)) $((h / 4)) 120; }
back_swipe() { adb shell input swipe 2 $((h / 2)) $((w / 2)) $((h / 2)) 160; }
where() { ui where "$@" 2> /dev/null; }

journeys() {
  local i album library settings row
  library=$(where "Library") || { log "no Library"; shot "$pass-lost"; return; }
  for i in 1 2 3 4; do
    timed tab_to_library tap_at $library
    timed tab_back back
  done
  for i in 1 2 3; do timed home_scroll fling; done
  adb shell am start -n "$activity" > /dev/null
  tap_at $library; sleep 2
  ui tap "Tracks" > /dev/null; sleep 1
  for i in 1 2 3; do timed library_scroll fling; done
  ui tap "Albums" > /dev/null; sleep 2
  album=$(where "Bench Album 1" "Bench Album") || { log "no album"; shot "$pass-no-album"; return; }
  # The cover above the title.
  album="${album% *} $(( ${album#* } - 60 ))"
  shot "$pass-albums"
  for i in 1 2 3 4; do
    timed album_open tap_at $album
    [ "$i" = 1 ] && shot "$pass-album"
    timed album_back back
  done
  for i in 1 2 3 4; do
    tap_at $album; sleep 1.8
    timed album_back_swipe back_swipe
  done
  tap_at $album; sleep 2
  row=$(where "Bench Song" "Bench") && { tap_at $row; sleep 3; }
  ui tap "Pause" > /dev/null 2>&1; sleep 1
  shot "$pass-playing"
  ui has "Lyrics" "Queue" > /dev/null 2>&1 && ! ui has "Library" > /dev/null 2>&1 && { back; sleep 2; }
  for i in 1 2 3 4; do
    timed player_open tap_at $((w / 3)) $((h * 90 / 100))
    [ "$i" = 1 ] && shot "$pass-player"
    timed player_close back
  done
  back; sleep 2
  ui tap "Home" > /dev/null 2>&1 || back; sleep 2
  settings=$(where "Settings") || { log "no Settings"; shot "$pass-no-settings"; return; }
  for i in 1 2 3; do
    timed settings_open tap_at $settings
    timed settings_back back
  done
}

launch() {
  adb shell am force-stop "$pkg"; sleep 2
  printf '%s\t%s/cold_start\t%s\n' "$label" "$pass" \
    "$(adb shell am start -W -n "$activity" | tr -d '\r' | awk -F': ' '/TotalTime/ {print "ms=" $2}')" | tee -a "$results"
  sleep 8
}

pass=setup; launch
ui tap "Skip setup" "Skip" > /dev/null || log "no skip"
sleep 5
ui tap "Skip setup" > /dev/null 2>&1
sleep 25
ui tap "Later" > /dev/null 2>&1

pass=fresh; launch; journeys
log "compiling"
adb shell cmd package compile -m speed -f "$pkg"
pass=compiled; launch; journeys
log done
