#!/usr/bin/env bash
# Builds a small fake music library for the benchmark: ALBUMS albums of TRACKS tracks, each track a
# few minutes of quiet tone with real tags and a textured cover, so lists, album pages and the
# blur under the dock have real pictures to draw.
set -euo pipefail

out="${1:?output folder}"
albums="${ALBUMS:-8}"
tracks="${TRACKS:-6}"
seconds="${SECONDS_PER_TRACK:-180}"
mkdir -p "$out"

patterns=(mandelbrot testsrc2 smptehdbars rgbtestsrc cellauto life mandelbrot testsrc2)
for a in $(seq 1 "$albums"); do
  cover="$out/cover-$a.jpg"
  pattern="${patterns[$(((a - 1) % ${#patterns[@]}))]}"
  ffmpeg -loglevel error -y -f lavfi -i "$pattern=size=600x600" -frames:v 1 \
    -vf "hue=h=$((a * 45))" "$cover"
  for t in $(seq 1 "$tracks"); do
    freq=$((180 + a * 40 + t * 15))
    ffmpeg -loglevel error -y \
      -f lavfi -i "sine=frequency=$freq:duration=$seconds:sample_rate=44100" -i "$cover" \
      -map 0:a -map 1:v -c:a libmp3lame -b:a 64k -ac 1 -c:v mjpeg -id3v2_version 3 \
      -metadata title="Bench Song $a-$t" -metadata artist="Bench Artist $(((a - 1) % 4 + 1))" \
      -metadata album="Bench Album $a" -metadata track="$t" -metadata date="$((2000 + a))" \
      -metadata genre="Bench" -metadata:s:v comment="Cover (front)" \
      "$out/a$(printf %02d "$a")-t$(printf %02d "$t").mp3"
  done
  rm "$cover"
done
ls "$out" | wc -l
