#!/usr/bin/env bash
# A small library, a real one, then the small one again.
here="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$1-small"; cp "$1"/a0[1-9]-* "$1"/a[1-5][0-9]-* "$1"/long-* "$1-small/"
export ROUNDS=1
bash "$here/motion.sh" "$1-small" "$2" songs-360 "$3" -
bash "$here/motion.sh" "$1" "$2" songs-4682 "$3" -
bash "$here/motion.sh" "$1-small" "$2" songs-360 "$3" -
