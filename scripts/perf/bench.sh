#!/usr/bin/env bash
# Drives one Wanda build on a running emulator and measures it: frame times and jank while
# scrolling and opening the player (`dumpsys gfxinfo`), and above all what it draws and burns
# while nobody touches the screen, state by state (card or not, playing or paused, which page),
# with the threads doing it. Writes results.tsv and a screenshot per state to OUT.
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


# Let the freshly booted emulator settle before anything is timed.
sleep 45
ui has "Wait" > /dev/null 2>&1 || true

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

# Ten seconds untouched in the current state: frames drawn and the threads that worked. A still
# screen should draw about twice a second while playing (the progress bar) and not at all paused.
idle() {
  local name="$1"
  sleep 2
  shot "idle-$name"
  gfx_reset
  python3 "$here/threads.py" snap "$pkg" "$out/$name.before"
  sleep 10
  python3 "$here/threads.py" snap "$pkg" "$out/$name.after"
  local frames
  frames=$(adb shell dumpsys gfxinfo "$pkg" | awk -F': ' '/Total frames rendered/ {print $2; exit}')
  printf '%s\tidle_%s\tframes_in_10s=%s\n' "$label" "$name" "$frames" | tee -a "$results"
  python3 "$here/threads.py" diff "$out/$name.before" "$out/$name.after" 10 | head -4 | tee -a "$results"
}

scroll_test() {
  local name="$1"
  gfx_reset
  for _ in 1 2 3; do swipe_up; done
  for _ in 1 2 3; do swipe_down; done
  gfx_record "$name"
}

# The mini player is the top line of the bar, at about 85% of the screen's height.
tap_mini() { adb shell input tap $((width / 3)) $((height * 85 / 100)); sleep 3; }

back_home() {
  local _
  for _ in 1 2 3 4; do
    ui has "Good morning" "Good afternoon" "Good evening" "Good night" > /dev/null 2>&1 && return 0
    adb shell input keyevent KEYCODE_BACK; sleep 2
  done
  log "could not get back to Home"
}

# --- Cold start, three times ---------------------------------------------------------------------
for i in 1 2 3; do
  adb shell am force-stop "$pkg"; sleep 2
  t=$(adb shell am start -W -n "$activity" | awk -F': ' '/TotalTime/ {print $2}' | tr -d '\r')
  printf '%s\tcold_start_%s\tms=%s\n' "$label" "$i" "$t" | tee -a "$results"
  sleep 4
done

# --- Home, nothing playing ---------------------------------------------------------------------
ui tap "Skip setup" || ui tap "Skip" || log "no skip on the first screen"
sleep 4
ui tap "Skip setup" 2> /dev/null || true
sleep 8
idle home_paused_with_replay_card
ui tap "Later" || log "no Replay card"
idle home_paused_no_card
scroll_test home_scroll

# --- Library and the player --------------------------------------------------------------------
ui tap "Library" || log "no Library tab"
sleep 3
ui tap "Tracks" 2> /dev/null; sleep 2
scroll_test library_scroll
ui tap "Bench Song 1-1" || log "no song row"
sleep 5
shot player-after-tapping-a-song
if ! ui has "Pause" > /dev/null 2>&1; then tap_mini; fi
idle player_open_playing
ui tap "Pause" && idle player_open_paused
ui tap "Play" || log "no Play button"
adb shell input keyevent KEYCODE_BACK; sleep 3
idle library_tracks_playing

gfx_reset
for _ in 1 2 3; do tap_mini; adb shell input keyevent KEYCODE_BACK; sleep 2; done
gfx_record player_open_close

ui tap "Albums" || log "no Albums tab"
sleep 2
ui tap "Bench Album 2" || log "no second album"
sleep 3
scroll_test album_scroll
idle album_not_playing
adb shell input keyevent KEYCODE_BACK; sleep 2
ui tap "Bench Album 1" || log "no first album"
sleep 3
idle album_playing

back_home
idle home_playing
measure_cpu cpu_screen_on_playing_home 30

# --- A title too long for the mini player ------------------------------------------------------
ui tap "Library" > /dev/null && sleep 3
ui tap "Tracks" > /dev/null 2>&1; sleep 2
for _ in 1 2 3; do swipe_down; done
if ui tap "Bench Long 1" > /dev/null; then
  sleep 3
  back_home
  # Long enough for titles that scroll a few times and then rest to have come to rest.
  sleep 25
  idle home_playing_long_title
else
  log "no long title"
fi

# --- Settings ----------------------------------------------------------------------------------
ui tap "Settings" || log "no Settings entry"
sleep 3
scroll_test settings_scroll
idle settings
back_home

# --- The same still screens with frosted glass turned off -----------------------------------------
glass_off=0
ui tap "Settings" > /dev/null && sleep 3
ui tap "Look and feel" "Appearance" > /dev/null && sleep 3
for _ in 1 2 3 4 5; do
  if ui tap "Frosted glass" > /dev/null 2>&1; then glass_off=1; break; fi
  swipe_up
done
shot glass-switch
if [ "$glass_off" = 1 ]; then
  sleep 2
  back_home
  idle home_playing_glass_off
  ui tap "Library" > /dev/null && sleep 3
  idle library_tracks_playing_glass_off
  ui tap "Settings" > /dev/null 2>&1 || true
  back_home
else
  log "no Frosted glass switch"
  back_home
fi

# --- Screen off while it plays: the battery a listening hour actually costs ----------------------
adb shell input keyevent KEYCODE_SLEEP; sleep 5
measure_cpu cpu_screen_off_playing 60
adb shell input keyevent KEYCODE_WAKEUP; sleep 2
adb shell dumpsys media_session | grep -m1 -o "state=PlaybackState {state=[0-9]*" | sed "s/^/[$label] after screen off: /"
shot after-screen-off
log done
