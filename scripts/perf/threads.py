#!/usr/bin/env python3
"""Per-thread CPU of the app between two snapshots, to name what is burning it.

Usage: threads.py snap <package> <file>          writes every thread's user+system ticks
       threads.py diff <before> <after> <seconds> prints the busiest threads, % of one core
"""
import collections
import re
import subprocess
import sys

STAT = re.compile(r"^(\d+) \((.*)\) \S+ (?:\S+ ){10}(\d+) (\d+) \S+ \S+ \S+ (-?\d+)")


def snap(package, path):
    ps = subprocess.run(["adb", "shell", "ps", "-A", "-o", "PID,NAME"], capture_output=True, text=True).stdout
    pids = [line.split()[0] for line in ps.splitlines()[1:] if line.split()[-1].startswith(package)]
    with open(path, "w") as out:
        for pid in pids:
            stats = subprocess.run(
                ["adb", "shell", f"cat /proc/{pid}/task/*/stat"], capture_output=True, text=True
            ).stdout
            for line in stats.splitlines():
                match = STAT.match(line)
                if match:
                    tid, name, utime, stime, nice = match.groups()
                    # Named with its nice value, so work kept in the background shows as such.
                    out.write(f"{tid}\t{name} nice={nice}\t{int(utime) + int(stime)}\n")


def load(path):
    rows = {}
    with open(path) as handle:
        for line in handle:
            tid, name, ticks = line.rstrip("\n").split("\t")
            rows[tid] = (name, int(ticks))
    return rows


def diff(before_path, after_path, seconds):
    before, after = load(before_path), load(after_path)
    by_name = collections.Counter()
    for tid, (name, ticks) in after.items():
        # A thread born in the window counts from zero.
        by_name[re.sub(r"[-#]?\d+( nice=)", r"\1", name)] += ticks - before.get(tid, (name, 0))[1]
    for name, ticks in by_name.most_common(12):
        if ticks > 0:
            print(f"    {ticks / float(seconds):6.1f}%  {name}")


if __name__ == "__main__":
    if sys.argv[1] == "snap":
        snap(sys.argv[2], sys.argv[3])
    else:
        diff(sys.argv[2], sys.argv[3], sys.argv[4])
