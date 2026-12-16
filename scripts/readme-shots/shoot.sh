#!/usr/bin/env bash
# Takes the README's screenshots on a running emulator: installs Wanda, signs it in to the runner's
# Navidrome (reached from the emulator at 10.0.2.2, on port 80: the keyboard drops digits typed after a colon), gives it local files too, plays a few songs so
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
# The real time, frozen: Home greets by the hour, and a fixed 9:41 would contradict it.
demo clock -e hhmm "$(adb shell date +%H%M | tr -d '\r')"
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
sleep 2
ui tap-nth 1 "Sign in" || log "no Sign in"
ui wait 15 "Server address" || log "no login screen"
shot 02-login 1
# A field's name sits above its text box and takes no tap itself: tap the box under it.
field() { ui tap-under 55 "$1" && sleep 1.5 && type_text "$2" && sleep 1; }
field "Server address" "http://10.0.2.2"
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

# --- Let the server's shelves come in ------------------------------------------------------------
sleep 40
shot 05-home 2

# --- Library, an album, and its second song playing -----------------------------------------------
ui tap "Library" || log "no Library"
ui tap "Albums" > /dev/null 2>&1 || true
shot 06-library 3
ui tap "Ask That God" || log "no Ask That God"
shot 07-album 4
ui tap "Cherry Blossom" || log "no Cherry Blossom"
sleep 20

# --- Now Playing and its lyrics -------------------------------------------------------------------
ui tap-lowest "Cherry Blossom" || log "no mini player"
shot 08-player 4
ui tap "Lyrics" || log "no Lyrics"
shot 09-lyrics 6
back
shot 10-player-after-lyrics 1
back
back

# --- Search across sources, from the Library tab ---------------------------------------------------
shot 11-library-playing 1
search() {
  ui tap "Clear search" > /dev/null 2>&1 || true
  sleep 1
  type_text "$1"
  adb shell input keyevent KEYCODE_ESCAPE
  shot "$2" 10
}
ui tap "Search here" || log "no Search here"
sleep 2
search "sun" 12-search-sun
search "beside you" 13-search-lyric
ui tap "Subsonic" && shot 14-search-lyric-subsonic 12
back
back

# --- Home again, now with a past ----------------------------------------------------
# Never swipe down at the top of Home: that pulls it back in time, to an earlier hour's page.
shot 15-home-playing 3
swipe() { adb shell input swipe 540 "$1" 540 "$2" 400; sleep 2; }
swipe 1800 900; shot 16-home-2 1
swipe 1800 900; shot 17-home-3 1
log done
