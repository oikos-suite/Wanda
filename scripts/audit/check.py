#!/usr/bin/env python3
"""Reads the node trees walk.sh kept and lists what someone could not press or could not hear named.

Usage: check.py <folder> [--strict]

For every control of the app on every screen:
- small: its touch area is under 48 x 48 dp, Android's minimum (cut off by a screen or list edge
  does not count);
- nameless: a screen reader has nothing to say for it, no text and no description, on it or in it.

The findings go to the standard output as Markdown, one line for each distinct control.
--strict exits 1 when there are any.
"""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.wander.android.debug"
MINIMUM_DP = 48
# A pixel of rounding either side.
SLACK_DP = 1
BOUNDS = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


def bounds(node):
    match = BOUNDS.match(node.get("bounds", ""))
    return tuple(map(int, match.groups())) if match else None


def name(node):
    """What a screen reader would say: the node's own words, or those of what is inside it."""
    words = []
    for part in node.iter("node"):
        if part is not node and part.get("clickable") == "true":
            continue
        words += [part.get(key, "").strip() for key in ("content-desc", "text")]
    return " ".join(word for word in words if word)


def cut_off(box, frame):
    return box[0] <= frame[0] or box[1] <= frame[1] or box[2] >= frame[2] or box[3] >= frame[3]


def walk(node, frame, found, density):
    box = bounds(node)
    if box and node.get("scrollable") == "true":
        frame = (max(frame[0], box[0]), max(frame[1], box[1]), min(frame[2], box[2]), min(frame[3], box[3]))
    pressable = node.get("clickable") == "true" or node.get("long-clickable") == "true"
    if box and pressable and node.get("package") == PACKAGE and box[2] > box[0] and box[3] > box[1]:
        width, height = ((box[2] - box[0]) / density, (box[3] - box[1]) / density)
        said = name(node)
        if min(width, height) < MINIMUM_DP - SLACK_DP and not cut_off(box, frame):
            found.append(("small", said or node.get("class", ""), f"{width:.0f} x {height:.0f} dp"))
        if not said and not cut_off(box, frame):
            found.append(("nameless", node.get("class", ""), f"{width:.0f} x {height:.0f} dp at {box[0]},{box[1]}"))
    for child in node:
        walk(child, frame, found, density)


def main():
    folder = Path(sys.argv[1])
    density = int(re.findall(r"\d+", (folder / "density.txt").read_text())[-1]) / 160
    findings = {}
    screens = 0
    for path in sorted(folder.glob("*.xml")):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            print(f"- {path.stem}: no tree")
            continue
        screens += 1
        boxes = [bounds(node) for node in root.iter("node")]
        screen = (0, 0, max(b[2] for b in boxes if b), max(b[3] for b in boxes if b)) if any(boxes) else (0, 0, 0, 0)
        found = []
        for node in root:
            walk(node, screen, found, density)
        for finding in found:
            findings.setdefault(finding, []).append(path.stem)
    print(f"{screens} screens, {len(findings)} findings\n")
    for (kind, said, size), where in sorted(findings.items()):
        print(f"- **{kind}** {said[:80]!r} {size} ({', '.join(where[:3])}{', …' if len(where) > 3 else ''})")
    if findings and "--strict" in sys.argv:
        sys.exit(1)


if __name__ == "__main__":
    main()
