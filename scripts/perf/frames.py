#!/usr/bin/env python3
"""What the last movement on screen cost, frame by frame, from `dumpsys gfxinfo <package> framestats`.

An emulator's picture is drawn in software, so a frame's whole length says little about a phone.
What the app does on its own UI thread for each frame (reading the touch, animating, composing,
laying out, recording the drawing) is real work either way, so that is timed apart from the rest.

Usage: frames.py <package> <label> <name> <cpu>   prints one tab-separated row
       <cpu>  the time the UI thread ran on a processor during the movement, in microseconds
"""
import subprocess
import sys

GAP_NS = 200_000_000


def rows(package):
    dump = subprocess.run(
        ["adb", "shell", "dumpsys", "gfxinfo", package, "framestats"], capture_output=True, text=True
    ).stdout
    header, frames = None, []
    for line in dump.splitlines():
        line = line.strip().rstrip(",")
        if line.startswith("Flags,"):
            header = line.split(",")
        elif header and line and line[0].isdigit() and line.count(",") == len(header) - 1:
            frames.append(dict(zip(header, map(int, line.split(",")))))
    # The same frame can be listed under more than one window.
    unique = {f["IntendedVsync"]: f for f in frames if f["FrameCompleted"] > f["IntendedVsync"]}
    return [unique[key] for key in sorted(unique)]


def percentile(values, share):
    values = sorted(values)
    return values[min(len(values) - 1, int(len(values) * share))] if values else 0.0


def main():
    package, label, name = sys.argv[1:4]
    cpu = int(sys.argv[4]) / 1000
    frames = rows(package)
    # The movement itself: from the first frame on, until nothing is drawn for a while.
    burst = frames[:1]
    for frame in frames[1:]:
        if frame["IntendedVsync"] - burst[-1]["FrameCompleted"] > GAP_NS:
            break
        burst.append(frame)
    ui = [(f["SyncQueued"] - f["HandleInputStart"]) / 1e6 for f in burst]
    parts = {
        "anim": [(f["PerformTraversalsStart"] - f["AnimationStart"]) / 1e6 for f in burst],
        "layout": [(f["DrawStart"] - f["PerformTraversalsStart"]) / 1e6 for f in burst],
        "record": [(f["SyncQueued"] - f["DrawStart"]) / 1e6 for f in burst],
    }
    render = [(f["FrameCompleted"] - f["SyncStart"]) / 1e6 for f in burst]
    span = (burst[-1]["FrameCompleted"] - burst[0]["IntendedVsync"]) / 1e6 if burst else 0
    print("\t".join([
        label, name, f"cpu={cpu:.1f}", f"frames={len(burst)}", f"span={span:.0f}",
        f"ui_p50={percentile(ui, .5):.1f}", f"ui_p90={percentile(ui, .9):.1f}", f"ui_max={max(ui, default=0):.1f}",
        f"ui_total={sum(ui):.0f}", *(f"{key}={sum(value):.0f}" for key, value in parts.items()),
        f"render_p50={percentile(render, .5):.1f}", f"render_p90={percentile(render, .9):.1f}",
    ]))


if __name__ == "__main__":
    main()
