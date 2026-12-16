#!/usr/bin/env python3
"""Builds the README screenshots' music library from real albums.

Each album in albums.tsv is looked up on the iTunes Search API: its real track list, durations,
genre, year and cover. Every track becomes an MP3 of a quiet tone of the track's real length,
tagged with that metadata and the cover. Synced lyrics come from LRCLIB, as an .lrc beside the
track, which Navidrome serves. Nothing here is committed: covers, lyrics and audio are fetched and
made on the CI runner, for the screenshots only.

Usage: make-library.py <albums.tsv> <out>   writes <out>/server/... and <out>/device/...,
and <out>/tracks.json: every track's tags and cover link, for the Agro friends' listening.
"""
import json
import os
import re
import subprocess
import sys
import time
import urllib.parse
import urllib.request

AGENT = {"User-Agent": "Wanda-readme-shots (https://github.com/oikos-suite/Wanda)"}


def get(url, tries=4):
    for attempt in range(tries):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=AGENT), timeout=30) as r:
                return r.read()
        except Exception as error:  # noqa: BLE001 - retried, then raised
            if attempt == tries - 1 or getattr(error, "code", None) == 404:
                raise
            print(f"retrying {url}: {error}", file=sys.stderr)
            time.sleep(3 * (attempt + 1))


def safe(name):
    return re.sub(r'[\\/:*?"<>|]', "_", name).strip()[:80]


def lyrics(artist, title, album, seconds):
    query = urllib.parse.urlencode(
        {"artist_name": artist, "track_name": title, "album_name": album, "duration": seconds}
    )
    try:
        found = json.loads(get(f"https://lrclib.net/api/get?{query}", tries=2))
    except Exception:  # noqa: BLE001 - a track without lyrics is a normal outcome
        return None
    return found.get("syncedLyrics")


def track_file(folder, track, cover, index):
    seconds = round(track["trackTimeMillis"] / 1000)
    name = f"{track.get('discNumber', 1)}-{track['trackNumber']:02d} {safe(track['trackName'])}"
    path = os.path.join(folder, name + ".mp3")
    # A different pitch per track, so no two tracks sound (or fingerprint) alike.
    freq = 160 + (index * 37) % 500
    subprocess.run(
        [
            "ffmpeg", "-loglevel", "error", "-y",
            "-f", "lavfi", "-i", f"sine=frequency={freq}:duration={seconds}:sample_rate=44100",
            "-i", cover, "-map", "0:a", "-map", "1:v",
            "-af", "volume=0.05", "-c:a", "libmp3lame", "-b:a", "128k", "-ac", "2",
            "-c:v", "copy", "-id3v2_version", "3", "-metadata:s:v", "comment=Cover (front)",
            "-metadata", f"title={track['trackName']}",
            "-metadata", f"artist={track['artistName']}",
            "-metadata", f"album_artist={track['collectionArtistName']}",
            "-metadata", f"album={track['collectionName']}",
            "-metadata", f"track={track['trackNumber']}/{track['trackCount']}",
            "-metadata", f"disc={track.get('discNumber', 1)}",
            "-metadata", f"date={track['releaseDate'][:10]}",
            "-metadata", f"genre={track['primaryGenreName']}",
            path,
        ],
        check=True,
    )
    synced = lyrics(track["artistName"], track["trackName"], track["collectionName"], seconds)
    if synced:
        with open(os.path.join(folder, name + ".lrc"), "w", encoding="utf-8") as f:
            f.write(synced)
    return synced is not None


def album(collection, where, max_tracks, out, index, made):
    found = json.loads(get(f"https://itunes.apple.com/lookup?id={collection}&entity=song&country=US"))
    head, *songs = found["results"]
    songs = [s for s in songs if s.get("wrapperType") == "track" and s.get("trackTimeMillis")]
    songs.sort(key=lambda s: (s.get("discNumber", 1), s["trackNumber"]))
    artist = head["artistName"]
    # As a library names them: "Chaotic & Confused", not the store's "Chaotic & Confused - EP".
    title = re.sub(r" - (EP|Single)$", "", head["collectionName"])
    for song in songs:
        song["collectionName"] = title
    folder = os.path.join(out, where, safe(artist), safe(title))
    os.makedirs(folder, exist_ok=True)
    cover = os.path.join(folder, "cover.jpg")
    with open(cover, "wb") as f:
        f.write(get(head["artworkUrl100"].replace("100x100bb", "1200x1200bb")))
    with_lyrics = 0
    for song in songs[:max_tracks]:
        song["collectionArtistName"] = artist
        index += 1
        with_lyrics += track_file(folder, song, cover, index)
        made.append({
            "title": song["trackName"], "artist": song["artistName"], "album": title,
            "genre": song["primaryGenreName"], "seconds": round(song["trackTimeMillis"] / 1000),
            "artwork": head["artworkUrl100"].replace("100x100bb", "600x600bb"), "where": where,
        })
    print(f"{where}: {artist} - {title}: {min(len(songs), max_tracks)} tracks, "
          f"{with_lyrics} with lyrics")
    return index


def main(albums, out):
    index = 0
    made = []
    with open(albums, encoding="utf-8") as f:
        for line in f:
            if line.strip() and not line.startswith("#"):
                collection, where, max_tracks = line.split()
                index = album(collection, where, int(max_tracks), out, index, made)
    with open(os.path.join(out, "tracks.json"), "w", encoding="utf-8") as f:
        json.dump(made, f, ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main(*sys.argv[1:])
