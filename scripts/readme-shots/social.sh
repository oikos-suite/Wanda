# Sourced by shoot.sh, after its helpers. The screens that need an Agro: Wanda pairs with the
# runner's server through the link its pairing QR would carry, then visits this account's other
# devices, Friends, the jam it hosts and a playlist shared through Agro. Each screen is taken in
# both themes in place, since the jam and the devices' online state run on the clock.
#
# Needs: $agro, the folder agro.py seeded (link, state.json), and $tracks, the library's tracks.json.

# Takes the screen as it is in light, then again in dark, and leaves it light.
both() {
  shot "light-$1" "${2:-3}"
  adb shell cmd uimode night yes
  shot "dark-$1" 5
  adb shell cmd uimode night no
  sleep 4
}

pair_agro() {
  adb shell am start -a android.intent.action.VIEW -d "\"$(cat "$agro/link")\"" "$pkg" > /dev/null
  ui wait 15 "Pair with" || log "no pairing prompt"
  shot pair-prompt 1
  ui tap "Pair" || log "no Pair"
  shot after-pair 10
  # The app keeps the link as its intent and asks again whenever the theme change recreates it:
  # start it afresh from the launcher, paired.
  adb shell am force-stop "$pkg"
  adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1
  sleep 10
  unstick
}

social() {
  adb shell cmd uimode night no
  sleep 4
  back_to "Quick picks"
  pair_agro
  back_to "Quick picks"
  shot home-agro 8

  # This account's tablet and desktop, the desktop mid-song. Live now: a device the server has
  # not heard from for 45 seconds shows as away.
  python3 "$here/agro.py" live http://localhost:8700 "$tracks" "$agro/state.json" "$user" || log "no live Agro"
  ui tap "Settings" || log "no Settings"
  sleep 2
  ui tap "Sync" || log "no Sync"
  sleep 3
  swipe 1800 700
  swipe 1800 1100
  both devices
  back_to "Quick picks"
  back_to "Quick picks"

  # Friends, and what they are playing.
  ui tap "Friends" || log "no Friends"
  both friends 6
  swipe 1800 900
  both friends-2
  back_to "Quick picks"

  # The jam this account hosts, opened from its card on Friends, with its queue and the
  # suggestions still being voted on.
  ui tap "Friends" || log "no Friends"
  sleep 3
  ui tap "Open" || log "no jam card"
  both jam 6
  swipe 1800 900
  both jam-2
  back_to "Quick picks"

  # A playlist shared through Agro: made a Wanda playlist, opened to friends, then who can edit it.
  ui tap "Library" || log "no Library"
  ui tap "Playlists" || log "no Playlists tab"
  ui tap "Late night drive" || log "no Late night drive"
  sleep 3
  ui tap "Share" || log "no Share"
  both share-sheet
  ui tap "Through Agro" || log "no Through Agro"
  both visibility-sheet
  ui tap "Friends" || log "no Friends visibility"
  sleep 8
  # Publishing opens the system's share sheet with the new link: put it away.
  shot shared-link 1
  back
  shot shared-playlist 1
  ui tap "Share" || log "no Share on the copy"
  both shared-sheet
  ui tap "Who can edit it" || log "no Who can edit it"
  both collab-sheet
  back
}
