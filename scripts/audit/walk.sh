#!/usr/bin/env bash
# Walks Wanda's screens on a running emulator the way someone with a particular phone would, and
# keeps each one's picture and node tree for check.py. Signed in to the runner's Navidrome, with
# local files too (the README's library, see scripts/readme-shots).
#
# Usage: walk.sh <mode> <apk> <device-music-folder> <out-folder> <navidrome-user> <navidrome-password>
# Modes: regular  a Pixel 6, light theme
#        large    the largest text the system offers, light theme
#        small    a 360 x 640 dp phone, dark theme
#        offline  regular, with the network gone once the library is in
set -uo pipefail

mode="$1"; apk="$2"; music="$3"; out="$4"; user="$5"; password="$6"
pkg=com.wander.android.debug
here="$(cd "$(dirname "$0")" && pwd)"
ui() { python3 "$here/../readme-shots/ui.py" "$@"; }
log() { echo "[audit] $*"; }
mkdir -p "$out"
unstick() { ui tap "Close app" > /dev/null 2>&1 && log "closed a not-responding app"; true; }
n=0
shot() {
  sleep "${2:-2}"
  n=$((n + 1))
  local name; name="$(printf '%02d' "$n")-$1"
  adb exec-out screencap -p > "$out/$name.png" 2> /dev/null || true
  ui dump "$out/$name.xml" || true
  log "$name"
}
type_text() { adb shell input text "$(printf '%s' "$1" | sed 's/ /%s/g')"; }
back() { adb shell input keyevent KEYCODE_BACK; sleep 1.5; }
tap() { ui tap "$@" > /dev/null || { log "no $1"; return 1; }; }
# Presses back until the label is on screen, and never once more: from Home, back leaves the app.
back_to() {
  for _ in 1 2 3 4 5 6; do ui wait 1 "$1" > /dev/null 2>&1 && return 0; back; done
  log "never got back to $1"
}
size="$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1)"
if [ "$mode" = small ]; then
  adb shell wm size 720x1280; adb shell wm density 320; size=720x1280
fi
width="${size%x*}"; height="${size#*x}"
# Up the page by about two thirds of a screen.
down() { adb shell input swipe $((width / 2)) $((height * 3 / 4)) $((width / 2)) $((height / 5)) 500; sleep 1.5; }
# To the top of a list, and a quarter of a screen further down it.
top() { for _ in 1 2 3; do adb shell input swipe $((width / 2)) $((height * 2 / 5)) $((width / 2)) $((height * 9 / 10)) 200; done; sleep 1.5; }
nudge() { adb shell input swipe $((width / 2)) $((height / 2)) $((width / 2)) $((height / 4)) 500; sleep 1.5; }
# A page from its top to as far as the count of screens says.
page() {
  shot "$1" "${3:-3}"
  for i in $(seq 2 "${2:-1}"); do down; shot "$1-$i" 1; done
}

# --- The phone -------------------------------------------------------------------------------------
sleep 30
unstick
adb shell locksettings set-disabled true > /dev/null 2>&1 || true
adb shell svc power stayon true
adb shell settings put global hide_error_dialogs 1
adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural > /dev/null 2>&1 || true
[ "$mode" = large ] && adb shell settings put system font_scale 2.0
if [ "$mode" = small ]; then adb shell cmd uimode night yes; else adb shell cmd uimode night no; fi
adb shell wm density > "$out/density.txt"

# --- Setup -----------------------------------------------------------------------------------------
adb install -r -g "$apk" > /dev/null || { log "install failed"; exit 1; }
adb push "$music/." /sdcard/Music/ > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null
sleep 4
adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
ui wait 60 "Skip setup" "Next" || log "no welcome screen"
unstick
page welcome 2
adb shell input swipe $((width / 2)) $((height / 4)) $((width / 2)) $((height * 3 / 4)) 400; sleep 1
ui wait 2 "Sign in" > /dev/null 2>&1 || down
ui tap-nth 1 "Sign in" || log "no Sign in"
ui wait 15 "Server address" || log "no login screen"
shot login 1
# The field is under its name: tap there, where the text goes.
under=55; [ "$mode" = large ] && under=85; [ "$mode" = small ] && under=42
field() { ui tap-under "$under" "$1" && sleep 1.5 && type_text "$2" && sleep 1; adb shell input keyevent KEYCODE_ESCAPE; sleep 1; }
field "Server address" "http://10.0.2.2"
field "Username" "$user"
field "Password" "$password"
shot login-filled 0
tap "Sign in" || { down; tap "Sign in"; }
sleep 8
for i in 1 2; do shot "welcome-step-$i" 0; tap "Next"; sleep 2; done
shot welcome-last 0
tap "Start listening"
sleep 20
unstick
shot home-first 1
ui tap "Don't show again" > /dev/null 2>&1 || true
sleep 30
if [ "$mode" = offline ]; then
  adb shell cmd connectivity airplane-mode enable
  adb shell svc wifi disable; adb shell svc data disable
  sleep 6
fi

# --- Home, Library and what they open ---------------------------------------------------------------
page home 4
adb shell am force-stop "$pkg"; adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
shot home-relaunched 8
tap "Library"
for tab in Tracks Albums Playlists Genres Artists Podcasts; do
  tap "$tab" && shot "library-$(echo "$tab" | tr '[:upper:]' '[:lower:]')" 2
done
tap "Subscriptions" "Add a podcast" && { shot podcast-subscriptions; back_to "Playlists"; }
tap "Albums"
sleep 1
ui wait 1 "Ask That God" > /dev/null 2>&1 || down
if tap "Ask That God"; then
  page album 2 4
  ui hold "Changes" > /dev/null || log "no Changes to hold"
  shot track-menu
  down; shot track-menu-2 1
  back_to "Cherry Blossom"
  tap "Cherry Blossom"; sleep 6
  shot mini-player 0
  back_to "Playlists"
fi
tap "Playlists"
ui hold "Late night drive" > /dev/null && { shot playlist-menu; back; }
tap "Late night drive" && { page playlist 1 3; tap "More options" && { shot playlist-overflow 1; back; }; back_to "Playlists"; }
tap "Listening history" && { shot history; back_to "Playlists"; }
tap "Albums"

# --- The player -------------------------------------------------------------------------------------
if ui tap-lowest "Cherry Blossom" > /dev/null; then
  shot player 4
  tap "Lyrics" && { shot lyrics 4; tap "Lyrics"; }
  sleep 1
  tap "More options" && { shot player-menu; back; }
  tap "Open queue" && { shot queue; back; }
  tap "Sleep timer" && { shot sleep-timer; back; }
  back_to "Playlists"
fi

# --- Search ----------------------------------------------------------------------------------------
if tap "Search here"; then
  shot search-start 1
  type_text "sun"
  adb shell input keyevent KEYCODE_ESCAPE
  page search-results 2 8
  tap "Clear search"; sleep 1
  type_text "zzqqxx"
  adb shell input keyevent KEYCODE_ESCAPE
  shot search-nothing 8
fi
back_to "Settings"

# --- Friends and settings --------------------------------------------------------------------------
tap "Friends" && { shot friends; back_to "Settings"; }
if tap "Settings"; then
  page settings 2
  for category in "Connections" "Sync" "Look and feel" "Playback and storage" "External" "Privacy" "About"; do
    ui wait 1 "$category" > /dev/null 2>&1 || { back_to "Settings"; tap "Settings"; sleep 1; }
    # From the top each time, and clear of the mini player: a tap on a tile's edge under it opens
    # the player instead.
    top
    for _ in 1 2 3; do ui wait 1 "$category" > /dev/null 2>&1 && break; down; nudge; done
    name="$(echo "$category" | tr '[:upper:] ' '[:lower:]-')"
    tap "$category" && { page "settings-$name" 4 2; back; }
  done
fi
log done
