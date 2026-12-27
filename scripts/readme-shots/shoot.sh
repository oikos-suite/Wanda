#!/usr/bin/env bash
# Takes the README's screenshots on a running emulator: installs Wanda, signs it in to the runner's
# Navidrome (reached from the emulator at 10.0.2.2, on port 80: the keyboard drops digits typed
# after a colon), gives it local files too, then visits each screen the README shows, in light and
# then dark theme, and saves it with its node tree beside it to aim the next run's taps. Last, it
# pairs with the runner's Agro for the social screens (social.sh). SOCIAL_ONLY=1 takes only those.
#
# Usage: shoot.sh <apk> <device-music-folder> <out-folder> <navidrome-user> <navidrome-password>
#                 <agro-folder> <tracks.json>
set -uo pipefail

apk="$1"; music="$2"; out="$3"; user="$4"; password="$5"; agro="$6"; tracks="$7"
pkg=com.wander.android.debug
here="$(cd "$(dirname "$0")" && pwd)"
ui() { python3 "$here/ui.py" "$@"; }
log() { echo "[shots] $*"; }
mkdir -p "$out/trees"
shot() {
  sleep "${2:-2}"
  unstick
  adb exec-out screencap -p > "$out/$1.png" 2>/dev/null || true
  ui dump "$out/trees/$1.xml" || true
  log "shot $1"
}
type_text() { adb shell input text "$(printf '%s' "$1" | sed 's/ /%s/g')"; }
back() { adb shell input keyevent KEYCODE_BACK; sleep 1.5; }
# The emulator's launcher sometimes stops answering under the load of a boot, and its dialog sits
# over the app: close the launcher (the app is in front anyway), and before every screenshot.
unstick() { ui tap "Close app" > /dev/null 2>&1 && log "closed a not-responding app"; true; }

# --- A phone at rest: light theme, gesture bar, a tidy status bar ---------------------------------
sleep 40
unstick
adb shell locksettings set-disabled true > /dev/null 2>&1 || true
adb shell svc power stayon true
# No not-responding or crash dialogs at all, where the system honours it.
adb shell settings put global hide_error_dialogs 1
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
sleep 8
unstick
ui wait 60 "Skip setup" "Next" || log "no welcome screen"
shot 01-welcome

# --- Setup: this phone's files, then the server ---------------------------------------------------
sleep 2
unstick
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
ui tap "Don’t show again" > /dev/null 2>&1 || true
shot 04-home-first 3

# --- Let the server's shelves come in ------------------------------------------------------------
sleep 40
shot 05-home 2

# --- The README's screens, from Home and back to it, in one theme ----------------------------------
search() {
  ui tap "Clear search" > /dev/null 2>&1 || true
  sleep 1
  type_text "$1"
  adb shell input keyevent KEYCODE_ESCAPE
  shot "$2" 10
}
swipe() { adb shell input swipe 540 "$1" 540 "$2" 400; sleep 2; }

# Presses back until the label is on screen, and never once more: a back too many on Home leaves
# the app. A page under the player still shows in the node tree, so aim at a label it lacks.
back_to() {
  for _ in 1 2 3 4 5; do ui wait 1 "$1" > /dev/null 2>&1 && return 0; back; done
  log "never got back to $1"
}

journey() {
  local t="$1"
  shot "$t-home" 3

  # Library, an album, its menu and artist, and its second song playing.
  ui tap "Library" || log "no Library"
  ui tap "Albums" > /dev/null 2>&1 || true
  shot "$t-library" 3
  ui tap "Ask That God" || log "no Ask That God"
  shot "$t-album" 4
  ui hold "Changes" || log "no Changes to hold"
  shot "$t-hold-menu" 3
  back
  ui tap "Empire Of The Sun" || log "no artist under the title"
  shot "$t-artist" 5
  back
  ui tap "Cherry Blossom" || log "no Cherry Blossom"
  sleep 20

  # Now Playing, its lyrics and the queue.
  ui tap-lowest "Cherry Blossom" || log "no mini player"
  shot "$t-player" 4
  ui tap "Lyrics" || log "no Lyrics"
  shot "$t-lyrics" 6
  ui tap "Lyrics" > /dev/null 2>&1 || true
  sleep 1
  ui tap "Open queue" || log "no queue"
  shot "$t-queue" 3
  back_to "Playlists"

  # The library's other ways in: playlists, genres, history.
  ui tap "Playlists" || log "no Playlists tab"
  shot "$t-playlists" 3
  ui tap "Late night drive" || log "no Late night drive"
  shot "$t-playlist" 4
  back
  ui tap "Genres" || log "no Genres tab"
  shot "$t-genres" 3
  ui tap "Listening history" || log "no history"
  shot "$t-history" 3
  back
  ui tap "Albums" > /dev/null 2>&1 || true

  # Search across sources, from the Library tab, then back Home and into Settings. Never swipe
  # down at the top of Home: that pulls it back in time, to an earlier hour's page.
  ui tap "Search" || log "no Search"
  sleep 2
  search "sun" "$t-search"
  back_to "Quick picks"
  shot "$t-home-playing" 3
  ui tap "Settings" || log "no Settings"
  shot "$t-settings" 3
  back
}

# shellcheck source=social.sh
. "$here/social.sh"
if [ "${SOCIAL_ONLY:-0}" = 1 ]; then
  social
  log done
  exit 0
fi

journey light
adb shell cmd uimode night yes
sleep 6
journey dark

# --- A second album in dark: a soundtrack, found by search, and lower down Home -------------------
ui tap "Library" || log "no Library"
ui tap "Search" || log "no Search"
sleep 2
search "outer wilds" dark-search-2
ui tap "Outer Wilds (Original Soundtrack)" || log "no Outer Wilds album"
shot dark-album-2 4
ui tap "Timber Hearth" || log "no Timber Hearth"
sleep 8
ui tap-lowest "Timber Hearth" || log "no mini player"
shot dark-player-2 4
back_to "Playlists"
back_to "Quick picks"
swipe 1800 900
shot dark-home-2 2
swipe 1800 900
shot dark-home-3 2
social
log done
