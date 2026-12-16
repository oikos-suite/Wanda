#!/usr/bin/env python3
"""Readies the README's Agro in two steps.

`seed`, before the phone starts: Wanda's account, a few friends with a listening past, all friends
with it. Prints the agro://connect link the phone pairs with, and keeps the friends' tokens in
<state.json>.

`live`, right before the social screens, because all of it runs on the clock: a jam the account
hosts with the friends in it, two friends listening right now, and the account's tablet and desktop
online, the desktop mid-song.

Every name is made up; every track is one of the README library's own (tracks.json, written by
make-library.py), so the phone finds each one it is shown.

Usage: agro.py seed <base-url> <tracks.json> <state.json> <user> <log-file> <server-url-for-the-phone>
       agro.py live <base-url> <tracks.json> <state.json> <user>
"""
import datetime
import json
import random
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

mode, base, tracks_file, state_file, user = sys.argv[1:6]
random.seed(8700)
FRIENDS = [("lea", "Léa"), ("sam", "Sam"), ("noor", "Noor"), ("theo", "Théo"), ("mika", "Mika")]


def http(path, data, token=None, address=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if address:
        # Each friend signs up from their own (documentation-range) address, as friends would:
        # the sign-in limiter allows ten attempts per address, and one runner is one address.
        headers["X-Forwarded-For"] = address
    request = urllib.request.Request(base + path, data=json.dumps(data).encode(), headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return json.loads(response.read() or b"{}")
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"{path}: {error.code} {error.read().decode()[:300]}") from None


def gql(token, query, **variables):
    reply = http("/graphql", {"query": query, "variables": variables}, token)
    if reply.get("errors"):
        raise RuntimeError(f"{query.split('(')[0]}: {reply['errors']}")
    return reply["data"]


def setup_token(log_file):
    for _ in range(60):
        try:
            with open(log_file, encoding="utf-8", errors="replace") as f:
                found = re.search(r"#setup=([A-Za-z0-9_-]+)", f.read())
            if found:
                return found.group(1)
        except OSError:
            pass
        time.sleep(1)
    raise RuntimeError("Agro printed no setup token")


def account(username, invite, address):
    signed = http("/api/v1/signup", {"username": username, "inviteCode": invite, "label": "Phone"},
                  address=address)
    login = http("/api/v1/login", {"username": username, "passphrase": signed["passphrase"], "label": "Phone"},
                 address=address)
    return login["token"]


def ago(**delta):
    moment = datetime.datetime.now(datetime.timezone.utc) - datetime.timedelta(**delta)
    return moment.strftime("%Y-%m-%dT%H:%M:%SZ")


def listening_past(token, name, tracks):
    """A few weeks of plays, leaning on a handful of favourite albums like a real person's."""
    albums = sorted({t["album"] for t in tracks})
    favourites = random.sample(albums, 3)
    pool = [t for t in tracks if t["album"] in favourites] * 4 + tracks
    entries = [
        {"trackTitle": t["title"], "artistName": t["artist"], "albumName": t["album"], "genre": t["genre"],
         "durationSecs": t["seconds"], "playedAt": ago(hours=random.uniform(0.5, 24 * 30))}
        for t in random.sample(pool, 90)
    ]
    gql(token, """mutation($u: String!, $e: [ScrobbleInput!]!) {
        recordScrobbles(userId: $u, deviceName: "Phone", clientType: "wanda", entries: $e) }""",
        u=name, e=entries)


def jam(host, friends, tracks):
    room = gql(host, 'mutation { createJam(mode: "democracy") { code } }')["createJam"]["code"]
    for token in friends.values():
        gql(token, "mutation($c: String!) { joinJam(code: $c) { id } }", c=room)
    members = [host, *friends.values()]
    picks = random.sample([t for t in tracks if t["where"] == "server"], 7)
    for n, track in enumerate(picks):
        adder = members[n % len(members)]
        added = gql(adder, """mutation($u: String!, $t: String!, $a: String!, $art: String, $d: Int) {
            addJamTrack(trackUri: $u, title: $t, artist: $a, artworkUrl: $art, durationMs: $d) {
            proposals { id title } } }""",
            u=f"search:{track['artist']} {track['title']}", t=track["title"], a=track["artist"],
            art=track["artwork"], d=track["seconds"] * 1000)["addJamTrack"]
        track_id = next(p["id"] for p in added["proposals"] if p["title"] == track["title"])
        # The room votes most suggestions in; the last two still wait on a vote or two.
        voters = [m for m in members if m is not adder][: 3 if n < 5 else n - 4]
        for voter in voters:
            gql(voter, "mutation($i: String!) { approveJamTrack(trackId: $i) { id } }", i=track_id)
    return room


def other_devices(token, tracks):
    """The account's tablet and desktop, the desktop mid-song: what Wanda offers to pick up."""
    for device, kind, name in [("tablet-1", "wanda", "Pixel Tablet"), ("desk-1", "wander", "Desk")]:
        gql(token, """mutation($u: String!, $d: String!, $k: String!, $n: String) {
            registerNode(userId: $u, deviceId: $d, clientType: $k, deviceName: $n) { deviceId } }""",
            u=user, d=device, k=kind, n=name)
    song = next(t for t in tracks if t["title"] == "Timber Hearth")
    gql(token, "mutation($i: HandoffInput!) { updateHandoff(input: $i) }", i={
        "userId": user, "deviceId": "desk-1", "trackUri": f"search:{song['artist']} {song['title']}",
        "trackTitle": song["title"], "artistName": song["artist"], "albumName": song["album"],
        "artworkUrl": song["artwork"], "durationMs": song["seconds"] * 1000, "positionMs": 83000,
        "isPlaying": True,
    })


def friend_listening(friends, tracks):
    """Two friends mid-song, as Wanda publishes it for a friend whose devices have no key yet."""
    for name, title in [("lea", "Golden"), ("noor", "Lumière")]:
        song = next((t for t in tracks if t["title"] == title), random.choice(tracks))
        gql(friends[name], "mutation($i: HandoffInput!) { updateHandoff(input: $i) }", i={
            "userId": name, "deviceId": f"{name}-phone", "trackUri": f"search:{song['artist']} {song['title']}",
            "trackTitle": song["title"], "artistName": song["artist"], "albumName": song["album"],
            "artworkUrl": song["artwork"], "durationMs": song["seconds"] * 1000,
            "positionMs": random.randint(20, 90) * 1000, "isPlaying": True,
        })


def seed(tracks, log_file, phone_server):
    admin = http("/api/v1/bootstrap", {"setupToken": setup_token(log_file), "username": user})["token"]
    invite = gql(admin, "mutation { createInvite(maxUses: 10, ttlHours: 24) { code } }")["createInvite"]["code"]
    friends = {name: account(name, invite, f"198.51.100.{n + 10}") for n, (name, _) in enumerate(FRIENDS)}
    for (name, shown), token in zip([(user, "Wanda"), *FRIENDS], [admin, *friends.values()]):
        gql(token, "mutation($n: String) { updateProfile(displayName: $n) { username } }", n=shown)
        gql(token, """mutation { setVisibility(showNowPlaying: true, showStats: true, discoverable: true,
            showActivity: true) { username } }""")
    for name, token in friends.items():
        gql(admin, "mutation($u: String!) { sendFriendRequest(username: $u) }", u=name)
        gql(token, "mutation($u: String!) { acceptFriendRequest(username: $u) }", u=user)
        listening_past(token, name, tracks)
    with open(state_file, "w", encoding="utf-8") as f:
        json.dump({"admin": admin, "friends": friends}, f)
    pairing = gql(admin, """mutation($u: String!) { pairDevice(userId: $u, label: "Pixel 6") { token } }""",
                  u=user)["pairDevice"]
    query = urllib.parse.urlencode({"username": user, "token": pairing["token"], "server": phone_server})
    print(f"agro://connect?{query}")


def live(tracks):
    with open(state_file, encoding="utf-8") as f:
        state = json.load(f)
    print(f"jam {jam(state['admin'], state['friends'], tracks)}", file=sys.stderr)
    friend_listening(state["friends"], tracks)
    other_devices(state["admin"], tracks)


def main():
    with open(tracks_file, encoding="utf-8") as f:
        tracks = json.load(f)
    if mode == "seed":
        seed(tracks, *sys.argv[6:8])
    else:
        live(tracks)


if __name__ == "__main__":
    main()
