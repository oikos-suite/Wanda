#!/usr/bin/env bash
# Records where Wanda's CPU time goes, activity by activity, on a running emulator: one simpleperf
# recording per activity, with the call stacks of every thread of the app, kernel included.
# The build is `nonMinified`: release code with its names readable, compiled by its own profile as a
# phone has it after a night on the charger. Signed in to the runner's Navidrome, with a few of the
# same albums on the phone.
#
# Usage: flame.sh <apk> <device-music-folder> <out-folder> <navidrome-user> <navidrome-password>
set -uo pipefail

apk="$1"; music="$2"; out="$3"; user="$4"; password="$5"
pkg=com.wander.android.debug
here="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$out/shots"
log() { echo "[flame] $(date +%T) $*"; }
ui() { python3 "$here/../readme-shots/ui.py" "$@"; }
tap() { ui tap "$@" > /dev/null || { log "no $1"; return 1; }; }
shot() { adb exec-out screencap -p > "$out/shots/$1.png" 2> /dev/null || true; }
back() { adb shell input keyevent KEYCODE_BACK; sleep "${1:-1.5}"; }
key() { adb shell input keyevent "$1"; }
type_text() { adb shell input text "$(printf '%s' "$1" | sed 's/ /%s/g')"; }
unstick() { ui tap "Close app" "Wait" > /dev/null 2>&1; true; }
back_to() {
  for _ in 1 2 3 4 5 6; do ui wait 1 "$1" > /dev/null 2>&1 && return 0; back; done
  log "never got back to $1"
}
w=540; h=1200
fling() { adb shell input swipe $((w / 2)) $((h * 7 / 10)) $((w / 2)) $((h / 4)) 120; sleep 1; }
# Starts on the upper half and ends on the lower: never at the very top, which pulls Home back in time.
unfling() { adb shell input swipe $((w / 2)) $((h * 4 / 10)) $((w / 2)) $((h * 8 / 10)) 120; sleep 1; }

# Records one activity: record <name> <function that does it>. The app is running already, unless
# the function starts it: simpleperf then waits for it.
record() {
  local name="$1"; shift
  shot "$name-before"
  adb shell "simpleperf record --app $pkg -e cpu-clock -f 1000 -g --user-buffer-size 512M \
    -o /data/local/tmp/$name.data > /data/local/tmp/$name.log 2>&1" &
  local recorder=$!
  sleep 3
  local start=$SECONDS
  "$@"
  local took=$((SECONDS - start))
  shot "$name-after"
  adb shell pkill -INT simpleperf
  wait "$recorder"
  adb pull "/data/local/tmp/$name.data" "$out/$name.data" > /dev/null
  adb pull "/data/local/tmp/$name.log" "$out/$name.log" > /dev/null
  adb shell rm -f "/data/local/tmp/$name.data"
  printf '%s\t%s\n' "$name" "$took" >> "$out/seconds.tsv"
  log "$name: ${took}s, $(grep -o 'Samples recorded.*' "$out/$name.log" | head -1)"
}

# --- The phone -----------------------------------------------------------------------------------
sleep 40
adb root; sleep 3; adb wait-for-device
adb shell "echo 0 > /proc/sys/kernel/kptr_restrict; echo -1 > /proc/sys/kernel/perf_event_paranoid"
adb shell setprop security.perf_harden 0
adb shell wm size ${w}x${h}; adb shell wm density 210
adb shell locksettings set-disabled true > /dev/null 2>&1 || true
adb shell svc power stayon true
adb shell settings put global hide_error_dialogs 1
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural > /dev/null 2>&1 || true
unstick
adb push "$music" /sdcard/Music/bench > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null
adb install --no-incremental -r -g "$apk" > /dev/null || { log "install failed"; exit 1; }
adb shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE "$pkg/androidx.profileinstaller.ProfileInstallReceiver"
sleep 2; adb shell am force-stop "$pkg"
adb shell cmd package compile -m speed-profile -f "$pkg"
adb shell dumpsys package dexopt | grep -A3 "\[$pkg\]" | tee "$out/dexopt.txt"
activity="$(adb shell cmd package resolve-activity --brief "$pkg" | tail -1 | tr -d '\r')"
start_app() { adb shell am start -W -n "$activity" > /dev/null; }
# Home, as a new launch shows it, so an activity that loses its way costs only itself.
fresh() { adb shell am force-stop "$pkg"; sleep 1; start_app; sleep 5; }

# --- Setup, then the first sync ------------------------------------------------------------------
start_app; sleep 8
ui wait 60 "Skip setup" "Next" || log "no welcome screen"
ui tap-nth 1 "Sign in" || log "no Sign in"
ui wait 15 "Server address" || log "no login screen"
# Enter goes to the next field and, on the last, signs in. Escape would leave the page.
next_field() { sleep 1; key KEYCODE_ENTER; sleep 1; }
shot login
ui tap-under 28 "Server address"; sleep 2
type_text "http://10.0.2.2"; next_field; next_field
type_text "$user"; next_field
type_text "$password"; sleep 1
shot login-filled

first_sync() {
  key KEYCODE_ENTER; sleep 6
  ui wait 1 "Connect Subsonic" > /dev/null 2>&1 && tap "Sign in"
  sleep 4
  for _ in 1 2; do tap "Next"; sleep 2; done
  tap "Start listening"
  sleep 60
}
record first-sync first_sync
ui tap "Don’t show again" > /dev/null 2>&1; ui tap "Later" > /dev/null 2>&1
ui wait 20 "Library" || { log "never reached Home"; shot no-home; ui dump "$out/no-home.xml"; exit 1; }

# --- The app left alone while it works through the library -----------------------------------------
record library-analysis sleep 60

# --- Cold starts: a recording follows one process, so each start has its own -----------------------
cold() { start_app; sleep 5; }
for i in 1 2 3; do
  adb shell am force-stop "$pkg"; sleep 2
  record "cold-start-$i" cold
done

# --- Movements ------------------------------------------------------------------------------------
home() { for _ in 1 2 3 4; do fling; done; for _ in 1 2 3; do unfling; done; }
record home-scroll home

library() {
  for _ in 1 2 3; do tap "Library"; sleep 1.5; back; done
  tap "Library"; sleep 2; tap "Tracks"; sleep 2
  for _ in 1 2 3 4 5; do fling; done
  tap "Albums"; sleep 2
  for _ in 1 2 3 4; do fling; done
}
record library-scroll library
fresh

tap "Library"; sleep 2; tap "Albums"; sleep 2
album="$(python3 "$here/ui.py" where "Bench Album 1" "Bench Album")" || { log "no album"; shot no-album; }
albums() {
  for _ in 1 2 3 4; do adb shell input tap $album; sleep 2; fling; back; done
}
record album-pages albums

tap "Tracks"; sleep 2
search_songs() {
  tap "Search"; sleep 2
  for query in "filler 21" "bench long" "artst 3" "mandel"; do
    for ((i = 0; i < ${#query}; i++)); do type_text "${query:$i:1}"; sleep 0.15; done
    sleep 3
    ui tap "Clear search" > /dev/null 2>&1; sleep 1
  done
}
record search search_songs
fresh

# --- A song playing ------------------------------------------------------------------------------
tap "Library"; sleep 2; tap "Tracks"; sleep 2
song="$(python3 "$here/ui.py" where "Bench Song 1-1" "Bench Song")" || { log "no song"; shot no-song; }
menu() {
  for _ in 1 2 3 4; do adb shell input swipe $song $song 700; sleep 1.5; back; done
}
record hold-menu menu
adb shell input tap $song; sleep 4
ui wait 1 "Library" > /dev/null 2>&1 || back 2
mini="$(python3 "$here/ui.py" where-lowest "Bench Song 1-1" "Bench Song")" || { log "no mini player"; shot no-mini; }
player() {
  for _ in 1 2 3 4; do adb shell input tap $mini; sleep 2; back 2; done
}
record player-open-close player

skips() { for _ in 1 2 3 4 5 6 7 8 9 10; do key KEYCODE_MEDIA_NEXT; sleep 1.5; done; }
adb shell input tap $mini; sleep 3
record song-change skips

queue_lyrics() {
  for _ in 1 2; do
    tap "Lyrics"; sleep 3; ui tap "Lyrics" > /dev/null 2>&1; sleep 1
    tap "Open queue"; sleep 2; fling; back 2
    ui wait 1 "Lyrics" > /dev/null 2>&1 || { adb shell input tap $mini; sleep 2; }
  done
}
record lyrics-queue queue_lyrics

settings() {
  for _ in 1 2 3; do tap "Settings"; sleep 2; fling; tap "Look and feel" > /dev/null 2>&1 && { sleep 2; back; }; back_to "Good"; done
}
fresh
record settings settings

# --- Left playing: what an hour of listening costs --------------------------------------------------
fresh
tap "Library"; sleep 2; tap "Tracks"; sleep 2; adb shell input tap $song; sleep 4; back_to "Good"; sleep 5
record playing-screen-on sleep 45
playing_dark() { key KEYCODE_SLEEP; sleep 60; }
record playing-screen-off playing_dark
adb shell dumpsys media_session | grep -m1 -o "state=PlaybackState {state=[0-9A-Z_()]*"
key KEYCODE_WAKEUP
log done
