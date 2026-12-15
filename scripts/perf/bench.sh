#!/usr/bin/env bash
# Drives one Wanda build on a running emulator through the journeys that feel slow (scrolling,
# album pages, opening the player, settings) and measures them: frame times and jank from
# `dumpsys gfxinfo`, frames drawn while nobody touches the screen, and the app's CPU time while
# it plays with the screen on and off. Writes results.tsv and a screenshot per step to OUT.
#
# Usage: bench.sh <apk> <music-folder> <out-folder> <label>
set -uo pipefail

apk="$1"; music="$2"; out="$3"; label="$4"
pkg=com.wander.android.debug
here="$(cd "$(dirname "$0")" && pwd)"
ui() { python3 "$here/ui.py" "$@"; }
mkdir -p "$out"
results="$out/results.tsv"
log() { echo "[$label] $*"; }
shot() { adb exec-out screencap -p > "$out/$1.png" 2>/dev/null || true; }

read -r width height < <(adb shell wm size | awk -F'[ x]' '/Physical/ {print $3, $4}')
cx=$((width / 2)); upper=$((height / 4)); lower=$((height * 3 / 4))

swipe_up() { adb shell input swipe "$cx" "$lower" "$cx" "$upper" 220; sleep 0.6; }
swipe_down() { adb shell input swipe "$cx" "$upper" "$cx" "$lower" 220; sleep 0.6; }

gfx_reset() { adb shell dumpsys gfxinfo "$pkg" reset > /dev/null; }

# One row per measured scenario: frames, janky %, frame-time percentiles, and the slow-stage
# counters that say whether the UI thread or the GPU was late.
gfx_record() {
  local name="$1" dump
  dump="$(adb shell dumpsys gfxinfo "$pkg")"
  echo "$dump" > "$out/$name.gfxinfo.txt"
  local total janky p50 p90 p95 p99 gpu90 slowui slowdraw
  total=$(echo "$dump" | awk -F': ' '/Total frames rendered/ {print $2; exit}')
  janky=$(echo "$dump" | awk -F'[(%]' '/Janky frames:/ && !/legacy/ {print $2; exit}')
  p50=$(echo "$dump" | awk '/^50th percentile/ {print $3; exit}')
  p90=$(echo "$dump" | awk '/^90th percentile/ {print $3; exit}')
  p95=$(echo "$dump" | awk '/^95th percentile/ {print $3; exit}')
  p99=$(echo "$dump" | awk '/^99th percentile/ {print $3; exit}')
  gpu90=$(echo "$dump" | awk '/^90th gpu percentile/ {print $4; exit}')
  slowui=$(echo "$dump" | awk -F': ' '/Number Slow UI thread/ {print $2; exit}')
  slowdraw=$(echo "$dump" | awk -F': ' '/Number Slow issue draw commands/ {print $2; exit}')
  printf '%s\t%s\tframes=%s\tjanky=%s%%\tp50=%s\tp90=%s\tp95=%s\tp99=%s\tgpu90=%s\tslowUI=%s\tslowDraw=%s\n' \
    "$label" "$name" "$total" "$janky" "$p50" "$p90" "$p95" "$p99" "$gpu90" "$slowui" "$slowdraw" | tee -a "$results"
}

# The app's user+system CPU ticks (1/100 s), summed over all its processes.
cpu_ticks() {
  local sum=0 pid
  for pid in $(adb shell "ps -A -o PID,NAME" | awk -v p="$pkg" '$2 ~ "^"p {print $1}'); do
    sum=$((sum + $(adb shell cat "/proc/$pid/stat" 2>/dev/null | awk '{print $14 + $15}')))
  done
  echo "$sum"
}

measure_cpu() {
  local name="$1" seconds="$2" before after
  python3 "$here/threads.py" snap "$pkg" "$out/$name.before"
  before=$(cpu_ticks); sleep "$seconds"; after=$(cpu_ticks)
  python3 "$here/threads.py" snap "$pkg" "$out/$name.after"
  printf '%s\t%s\tcpu=%s%%\t(%s ticks in %ss)\n' "$label" "$name" \
    "$(awk -v d=$((after - before)) -v s="$seconds" 'BEGIN {printf "%.1f", d / s}')" \
    "$((after - before))" "$seconds" | tee -a "$results"
  python3 "$here/threads.py" diff "$out/$name.before" "$out/$name.after" "$seconds" | tee -a "$results"
}

# The emulator's own launcher sometimes stops answering under the load of a boot: wait it out
# rather than let its dialog cover the app.
unstick() { ui tap "Wait" > /dev/null 2>&1 && log "dismissed a not-responding dialog"; true; }

# Let the freshly booted emulator settle before anything is timed.
sleep 45
unstick

# --- Install with a library and every runtime permission granted ---------------------------------
adb shell locksettings set-disabled true > /dev/null 2>&1 || true
adb shell svc power stayon true
adb uninstall "$pkg" > /dev/null 2>&1 || true
adb install -r -g "$apk" > /dev/null || { log "install failed"; exit 1; }
adb shell rm -rf /sdcard/Music/bench
adb push "$music" /sdcard/Music/bench > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null
sleep 5
activity="$(adb shell cmd package resolve-activity --brief "$pkg" | tail -1 | tr -d '\r')"

# --- Cold start, three times ---------------------------------------------------------------------
for i in 1 2 3; do
  adb shell am force-stop "$pkg"; sleep 2
  t=$(adb shell am start -W -n "$activity" | awk -F': ' '/TotalTime/ {print $2}' | tr -d '\r')
  printf '%s\tcold_start_%s\tms=%s\n' "$label" "$i" "$t" | tee -a "$results"
  sleep 4
done
shot 01-first-screen

# --- Past the welcome screens into the app -------------------------------------------------------
unstick
ui tap "Skip setup" || ui tap "Skip" || log "no skip on the first screen"
sleep 4
ui tap "Skip setup" 2> /dev/null || true
sleep 6
shot 02-home

gfx_reset
for _ in 1 2 3; do swipe_up; done
for _ in 1 2 3; do swipe_down; done
gfx_record home_scroll

# --- Library, an album, a song -------------------------------------------------------------------
ui tap "Library" || log "no Library tab"
sleep 3
shot 03-library
gfx_reset
for _ in 1 2 3; do swipe_up; done
for _ in 1 2 3; do swipe_down; done
gfx_record library_scroll

ui tap "Albums" 2> /dev/null && sleep 2
gfx_reset
ui tap "Bench Album 1" || log "no album card"
sleep 3
shot 04-album
for _ in 1 2; do swipe_up; done
for _ in 1 2; do swipe_down; done
gfx_record album_open_scroll

ui tap "Bench Song 1-1" || log "no song row"
sleep 5
shot 05-playing

# The page with the playing row on it, untouched: every frame drawn here is drawn for nothing.
gfx_reset; sleep 10; gfx_record idle_album_playing_10s

# Back to the album list, back to Home.
adb shell input keyevent KEYCODE_BACK; sleep 2
adb shell input keyevent KEYCODE_BACK; sleep 3
unstick
shot 06-home-playing
gfx_reset; sleep 10; gfx_record idle_home_playing_10s
measure_cpu cpu_screen_on_playing 30

# --- Open and close the player -------------------------------------------------------------------
gfx_reset
for _ in 1 2 3; do
  ui tap-lowest "Bench Song" > /dev/null || log "no mini player"
  sleep 2
  adb shell input keyevent KEYCODE_BACK
  sleep 2
done
gfx_record player_open_close

ui tap-lowest "Bench Song" > /dev/null; sleep 3; shot 07-player
gfx_reset; sleep 10; gfx_record idle_player_open_10s
adb shell input keyevent KEYCODE_BACK; sleep 2

# --- Settings ------------------------------------------------------------------------------------
ui tap "Settings" || ui tap "Paramètres" || log "no Settings entry"
sleep 3
shot 08-settings
gfx_reset
for _ in 1 2 3; do swipe_up; done
for _ in 1 2 3; do swipe_down; done
gfx_record settings_scroll
adb shell input keyevent KEYCODE_BACK; sleep 2

# --- Screen off while it plays: the battery a listening hour actually costs ----------------------
adb shell input keyevent KEYCODE_SLEEP; sleep 5
measure_cpu cpu_screen_off_playing 60
adb shell input keyevent KEYCODE_WAKEUP; sleep 2
adb shell dumpsys media_session | grep -m1 -o "state=PlaybackState {state=[0-9]*" | sed "s/^/[$label] after screen off: /"
shot 09-after-screen-off
adb shell dumpsys jobscheduler | grep -A3 "$pkg" | grep -E "JOB #|Constraints|running" | head -20 | sed "s/^/[$label] job: /"
log done
