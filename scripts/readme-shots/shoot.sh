#!/usr/bin/env bash
# Takes the README's screenshots on a running emulator: installs Wanda, signs it in to the runner's
# Navidrome (reached from the emulator at 10.0.2.2), gives it local files too, plays a few songs so
# Home has a past, then visits each screen the README shows and saves it, with its node tree beside
# it to aim the next run's taps.
#
# Usage: shoot.sh <apk> <device-music-folder> <out-folder> <navidrome-user> <navidrome-password>
set -uo pipefail

apk="$1"; music="$2"; out="$3"; user="$4"; password="$5"
pkg=com.wander.android.debug
here="$(cd "$(dirname "$0")" && pwd)"
ui() { python3 "$here/ui.py" "$@"; }
log() { echo "[shots] $*"; }
mkdir -p "$out/trees"
shot() {
  sleep "${2:-2}"
  adb exec-out screencap -p > "$out/$1.png" 2>/dev/null || true
  ui dump "$out/trees/$1.xml" || true
  log "shot $1"
}
type_text() { adb shell input text "$(printf '%s' "$1" | sed 's/ /%s/g')"; }
back() { adb shell input keyevent KEYCODE_BACK; sleep 1.5; }
unstick() { ui tap "Wait" > /dev/null 2>&1 && log "dismissed a not-responding dialog"; true; }

# --- A phone at rest: light theme, gesture bar, a tidy status bar ---------------------------------
sleep 40
unstick
adb shell locksettings set-disabled true > /dev/null 2>&1 || true
adb shell svc power stayon true
adb shell cmd uimode night no
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural > /dev/null 2>&1 || true
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" > /dev/null; }
demo enter
demo clock -e hhmm 0941
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4 -e mobile hide
demo notifications -e visible false

# --- Install, with music on the phone too ---------------------------------------------------------
adb install -r -g "$apk" > /dev/null || { log "install failed"; exit 1; }
adb push "$music/." /sdcard/Music/ > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null
sleep 5
adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
ui wait 60 "Skip setup" "Next" || log "no welcome screen"
shot 01-welcome

# --- Setup: this phone's files, then the server ---------------------------------------------------
ui tap "Grant access" || log "no Grant access"
sleep 2
ui tap-nth 1 "Sign in" || log "no Sign in"
ui wait 15 "Server address" || log "no login screen"
shot 02-login 1
# Each field is focused a moment after its tap: type only once it is.
field() { ui tap "$1" && sleep 1.5 && type_text "$2" && sleep 1; }
field "Server address" "http://10.0.2.2:4533"
field "Username" "$user"
field "Password" "$password"
adb shell input keyevent KEYCODE_ESCAPE
sleep 1
ui tap "Sign in" || log "no Sign in on the login screen"
sleep 8
shot 03-after-login
for _ in 1 2; do ui tap "Next" || log "no Next"; sleep 2; done
ui tap "Start listening" || log "no Start listening"
sleep 25
unstick
ui tap "Don't show again" > /dev/null 2>&1 || true
shot 04-home-first 3

# --- A past: play a few songs, a little of each ---------------------------------------------------
ui tap "Library" || log "no Library"
sleep 3
ui tap "Albums" > /dev/null 2>&1 || true
shot 05-library 3
ui tap "Ask That God" || log "no Ask That God"
shot 06-album 4
ui tap "Cherry Blossom" || log "no Cherry Blossom"
sleep 6
for _ in 1 2 3; do adb shell input keyevent KEYCODE_MEDIA_NEXT; sleep 6; done
back; back
ui tap "Golden" > /dev/null 2>&1 || true

# --- Search across sources ------------------------------------------------------------------------
ui tap "Search here" || log "no Search here"
sleep 2
type_text "golden"
adb shell input keyevent KEYCODE_ESCAPE
shot 07-search 4
back; back

# --- Now Playing and its lyrics -------------------------------------------------------------------
shot 08-home-playing 3
ui tap "Cherry Blossom" "Changes" "Music On The Radio" > /dev/null 2>&1 || log "no mini player title"
shot 09-player 4
ui tap "Lyrics" || log "no Lyrics"
shot 10-lyrics 5
back; back

# --- Settings and Stats, to see where they are ----------------------------------------------------
ui tap "Settings" || log "no Settings"
shot 11-settings 3
back
ui tap "Stats" > /dev/null 2>&1 || log "no Stats on Home"
shot 12-stats 3
log done
