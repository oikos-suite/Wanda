#!/usr/bin/env bash
# Times the app's movements on a running emulator, in two builds taking turns on it: opening a page
# and coming back from it, by button and by swipe, changing tab, the player, scrolling, settings.
# Two emulators are never equally fast, so numbers only compare within one run of this.
#
# Each build is timed twice over:
#   fresh     as just installed from an APK, when Android has compiled none of it
#   profiled  with only what its baseline profile names compiled, as a phone does the next time it
#             is idle and charging
# Every section starts the app again, so one that loses its way costs only itself.
#
# Usage: motion.sh <music-folder> <out-folder> <label> <apk> [<label> <apk> ...]
set -uo pipefail

music="$1"; out="$2"; shift 2
pkg=com.wander.android.debug
here="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$out"
results="$out/results.tsv"
log() { echo "[${label:-motion}] $*"; }
ui() { python3 "$here/ui.py" "$@"; }
shot() { adb exec-out screencap -p > "$out/$label-$1.png" 2>/dev/null || true; }
back() { adb shell input keyevent KEYCODE_BACK; }

# --- A light phone, so drawing in software leaves some frames to look at -------------------------
sleep 40
adb shell wm size 540x1200; adb shell wm density 210
w=540; h=1200
adb shell locksettings set-disabled true > /dev/null 2>&1 || true
adb shell svc power stayon true
adb shell settings put global hide_error_dialogs 1
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural > /dev/null 2>&1 || true
adb push "$music" /sdcard/Music/bench > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null
sleep 5

# Does one movement and times it. The rest of the line is the command that starts it.
timed() {
  local name="$1"; shift
  adb shell dumpsys gfxinfo "$pkg" reset > /dev/null
  "$@"; sleep 1.6
  python3 "$here/frames.py" "$pkg" "$label" "$pass/$name" | tee -a "$results"
}
tap_at() { adb shell input tap "$1" "$2"; }
fling() { adb shell input swipe $((w / 2)) $((h * 7 / 10)) $((w / 2)) $((h / 4)) 120; }
# Back down the page, which also brings the dock back.
unfling() { adb shell input swipe $((w / 2)) $((h / 3)) $((w / 2)) $((h * 3 / 4)) 120; sleep 1; }
back_swipe() { adb shell input swipe 2 $((h / 2)) $((w / 2)) $((h / 2)) 160; }
where() { ui where "$@" 2> /dev/null; }
lost() { log "$pass: no $1"; shot "$pass-no-$1"; }

restart() {
  adb shell am force-stop "$pkg"; sleep 1
  adb shell am start -W -n "$activity" | tr -d '\r' | awk -F': ' '/TotalTime/ {print "ms=" $2}'
  sleep "${1:-5}"
}

tabs() {
  local library i
  restart > /dev/null
  library=$(where "Library") || { lost library; return; }
  for i in 1 2 3; do timed tab_to_library tap_at $library; timed tab_back back; done
  for i in 1 2 3; do timed home_scroll fling; done
}

albums() {
  local album i
  restart > /dev/null
  ui tap "Library" > /dev/null || { lost library; return; }
  sleep 2
  ui tap "Tracks" > /dev/null; sleep 2
  for i in 1 2 3; do timed library_scroll fling; done
  for i in 1 2 3 4; do unfling; done
  ui tap "Albums" > /dev/null; sleep 2
  album=$(where "Bench Album 1" "Bench Album") || { lost album; return; }
  # The cover above the title.
  album="${album% *} $(( ${album#* } - 60 ))"
  for i in 1 2 3; do timed album_open tap_at $album; timed album_back back; done
  for i in 1 2 3; do tap_at $album; sleep 1.6; timed album_back_swipe back_swipe; done
}

player() {
  local mini i
  restart > /dev/null
  ui tap "Library" > /dev/null; sleep 2
  ui tap "Tracks" > /dev/null; sleep 2
  ui tap "Bench Song 1-1" "Bench Song" > /dev/null || { lost song; return; }
  sleep 3
  adb shell input keyevent KEYCODE_MEDIA_PAUSE; sleep 1
  ui has "Library" > /dev/null 2>&1 || { back; sleep 2; }
  mini=$(ui where-lowest "Bench Song 1-1" "Bench Song" 2> /dev/null) || { lost mini; return; }
  for i in 1 2 3; do
    timed player_open tap_at $mini
    [ "$i" = 1 ] && shot "$pass-player"
    timed player_close back
  done
}

settings() {
  local settings i
  restart > /dev/null
  settings=$(where "Settings") || { lost settings; return; }
  for i in 1 2 3; do timed settings_open tap_at $settings; timed settings_back back; done
}

journeys() {
  printf '%s\t%s/cold_start\t%s\n' "$label" "$pass" "$(restart)" | tee -a "$results"
  tabs; albums; player; settings
}

state() { adb shell dumpsys package dexopt | grep -A3 "\[$pkg\]" | grep -o "status=[^]]*\] \[reason=[^]]*" | head -1; }

# One build, from installing it to its last journey.
turn() {
  label="$1"
  adb uninstall "$pkg" > /dev/null 2>&1 || true
  adb install -r -g "$2" > /dev/null || { log "install failed"; exit 1; }
  activity="$(adb shell cmd package resolve-activity --brief "$pkg" | tail -1 | tr -d '\r')"

  # Through setup, and past the first launch's indexing.
  pass=setup
  restart 8 > /dev/null
  ui tap "Skip setup" "Skip" > /dev/null || log "no skip"
  sleep 5
  ui tap "Skip setup" > /dev/null 2>&1
  sleep 20
  ui tap "Later" > /dev/null 2>&1

  log "fresh: $(state)"
  pass=fresh; journeys
  # Its own profile alone, without what the journeys above have just taught Android about it.
  adb shell am force-stop "$pkg"
  adb shell pm art clear-app-profiles "$pkg"
  adb shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE "$pkg/androidx.profileinstaller.ProfileInstallReceiver"
  sleep 2
  adb shell am force-stop "$pkg"
  adb shell cmd package compile -m speed-profile -f "$pkg"
  log "profiled: $(state)"
  pass=profiled; journeys
}

# Twice round, so a runner that slows down half way through slows both.
for round in 1 2; do
  builds=("$@")
  while [ "${#builds[@]}" -ge 2 ]; do
    turn "${builds[0]}" "${builds[1]}"
    builds=("${builds[@]:2}")
  done
done
log done
