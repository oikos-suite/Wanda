#!/usr/bin/env python3
"""Readies the README's Navidrome: creates its user, scans the library, then gives it a listening
past through the Subsonic API: plays spread over the last weeks, starred songs and albums, and a
few playlists. Wanda then shows a library someone lives in rather than a fresh import.

Usage: navidrome.py <base-url> <user> <password>
"""
import hashlib
import json
import random
import secrets
import sys
import time
import urllib.parse
import urllib.request

base, user, password = sys.argv[1:4]
random.seed(33)


def http(path, data=None):
    body = json.dumps(data).encode() if data is not None else None
    request = urllib.request.Request(base + path, data=body, headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.loads(response.read() or b"{}")


def api(method, *params):
    salt = secrets.token_hex(6)
    query = [("u", user), ("t", hashlib.md5((password + salt).encode()).hexdigest()), ("s", salt),
             ("v", "1.16.1"), ("c", "readme-shots"), ("f", "json"), *params]
    reply = http(f"/rest/{method}.view?{urllib.parse.urlencode(query)}")["subsonic-response"]
    if reply["status"] != "ok":
        raise RuntimeError(f"{method}: {reply.get('error')}")
    return reply


def wait_up():
    for _ in range(60):
        try:
            urllib.request.urlopen(base + "/ping", timeout=5).read()
            return
        except OSError:
            time.sleep(2)
    raise RuntimeError("Navidrome did not start")


def scan():
    api("startScan", ("fullScan", "true"))
    for _ in range(120):
        time.sleep(2)
        status = api("getScanStatus")["scanStatus"]
        if not status["scanning"]:
            print(f"scanned {status.get('count')} songs")
            return
    raise RuntimeError("scan did not finish")


def songs_by_album():
    albums = api("getAlbumList2", ("type", "alphabeticalByName"), ("size", "500"))["albumList2"]["album"]
    return {a["name"]: api("getAlbum", ("id", a["id"]))["album"] for a in albums}


def history(albums):
    """Plays over the last five weeks, weighted the way one person listens: a few favourites a lot."""
    weights = {name: random.uniform(0.3, 3) for name in albums}
    for name in ("Ask That God", "Ruby", "KPop Demon Hunters (Soundtrack from the Netflix Film)",
                 "Clair Obscur: Expedition 33 (Original Soundtrack)"):
        if name in weights:
            weights[name] = 6
    now = int(time.time() * 1000)
    plays = 0
    for name, album in albums.items():
        for song in album["song"]:
            for _ in range(int(random.expovariate(1 / weights[name]))):
                when = now - random.randint(1, 35 * 24 * 3600) * 1000
                api("scrobble", ("id", song["id"]), ("time", str(when)), ("submission", "true"))
                plays += 1
    print(f"{plays} plays")


def likes(albums):
    every = [s for a in albums.values() for s in a["song"]]
    for song in random.sample(every, k=min(28, len(every))):
        api("star", ("id", song["id"]))
    for album in random.sample(list(albums.values()), k=min(4, len(albums))):
        api("star", ("albumId", album["id"]))


def playlists(albums):
    every = [s for a in albums.values() for s in a["song"]]
    for name, size in (("Late night drive", 24), ("Focus", 18), ("Sunday morning", 15)):
        picks = random.sample(every, k=min(size, len(every)))
        api("createPlaylist", ("name", name), *[("songId", s["id"]) for s in picks])


wait_up()
try:
    http("/auth/createAdmin", {"username": user, "password": password})
except urllib.error.HTTPError as error:
    print(f"createAdmin: {error.code} (already made?)")
scan()
library = songs_by_album()
history(library)
likes(library)
playlists(library)
print(f"{len(library)} albums ready")
