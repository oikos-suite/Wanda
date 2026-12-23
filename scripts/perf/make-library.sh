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
make_album() {
  local a="$1" cover pattern name t freq
  cover="$out/cover-$a.jpg"
  pattern="${patterns[$(((a - 1) % ${#patterns[@]}))]}"
  ffmpeg -loglevel error -y -f lavfi -i "$pattern=size=600x600" -frames:v 1 \
    -vf "hue=h=$((a * 45))" "$cover"
  # Past the eight journey albums, filler named to sort after them, so the taps still find theirs.
  name=Bench; ((a > 8)) && name=Filler
  for t in $(seq 1 "$tracks"); do
    freq=$((180 + a * 40 + t * 15))
    ffmpeg -loglevel error -y \
      -f lavfi -i "sine=frequency=$freq:duration=$seconds:sample_rate=44100" -i "$cover" \
      -map 0:a -map 1:v -c:a libmp3lame -b:a 64k -ac 1 -c:v mjpeg -id3v2_version 3 \
      -metadata title="$name Song $a-$t" -metadata artist="$name Artist $(((a - 1) % 4 + 1))" \
      -metadata album="$name Album $a" -metadata track="$t" -metadata date="$((2000 + a))" \
      -metadata genre="Bench" -metadata:s:v comment="Cover (front)" \
      "$out/a$(printf %02d "$a")-t$(printf %02d "$t").mp3"
  done
  rm "$cover"
}
# Several at a time: a library the size of a real one is thousands of files.
for a in $(seq 1 "$albums"); do
  while (($(jobs -rp | wc -l) >= $(nproc))); do wait -n; done
  make_album "$a" &
done
wait
# One album whose titles never fit a phone's row, so the scrolling titles have something to scroll.
ffmpeg -loglevel error -y -f lavfi -i "mandelbrot=size=600x600" -frames:v 1 -vf "hue=h=200" "$out/cover-long.jpg"
for t in 1 2; do
  ffmpeg -loglevel error -y \
    -f lavfi -i "sine=frequency=$((300 + t * 20)):duration=$seconds:sample_rate=44100" -i "$out/cover-long.jpg" \
    -map 0:a -map 1:v -c:a libmp3lame -b:a 64k -ac 1 -c:v mjpeg -id3v2_version 3 \
    -metadata title="Bench Long $t, A Title Far Too Long To Fit In Any Row On A Phone Screen" \
    -metadata artist="Bench Artist With A Name That Also Runs On And On" \
    -metadata album="Bench Album Long" -metadata track="$t" -metadata:s:v comment="Cover (front)" \
    "$out/long-t0$t.mp3"
done
rm "$out/cover-long.jpg"
ls "$out" | wc -l
