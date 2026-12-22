#!/usr/bin/env python3
"""Find a node on the emulator's screen by its text or content description and tap its centre.

Usage: ui.py tap <label> [<label> ...]   taps the first node whose text or description matches
                                         one of the labels (exact, then prefix), exits 1 if none
       ui.py tap-lowest <label> [...]    the same, taking the match lowest on screen
       ui.py has <label>               exits 0 when such a node is on screen
       ui.py where <label> [...]       prints that node's centre as "x y", to be tapped later
       ui.py where-lowest <label> [...]  the same, taking the match lowest on screen
"""
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

BOUNDS = re.compile(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]")


def dump():
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml"], capture_output=True, check=False)
    xml = subprocess.run(["adb", "exec-out", "cat", "/sdcard/ui.xml"], capture_output=True, check=True).stdout
    return ET.fromstring(xml)


def find(root, labels, lowest=False):
    nodes = list(root.iter("node"))
    if lowest:
        # The node lowest on screen first: the mini player's title sits under any list row
        # carrying the same song.
        nodes.sort(key=lambda n: -int(BOUNDS.match(n.get("bounds", "[0,0][0,0]")).group(2)))
    for exact in (True, False):
        for label in labels:
            for node in nodes:
                for attr in ("text", "content-desc"):
                    value = node.get(attr, "")
                    if (value == label) if exact else value.startswith(label):
                        match = BOUNDS.match(node.get("bounds", ""))
                        if match:
                            left, top, right, bottom = map(int, match.groups())
                            return (left + right) // 2, (top + bottom) // 2
    return None


def screen():
    """The screen, after waiting out any "isn't responding" dialog the busy emulator put over it."""
    root = dump()
    for _ in range(3):
        if not any(n.get("text", "").endswith("isn't responding") for n in root.iter("node")):
            break
        point = find(root, ["Wait"])
        if point is None:
            break
        subprocess.run(["adb", "shell", "input", "tap", str(point[0]), str(point[1])], check=True)
        print("ui: waited out a not-responding dialog", file=sys.stderr)
        root = dump()
    return root


def main():
    command, labels = sys.argv[1], sys.argv[2:]
    point = find(screen(), labels, lowest=command.endswith("-lowest"))
    if point is None:
        print(f"ui: none of {labels} on screen", file=sys.stderr)
        sys.exit(1)
    if command in ("where", "where-lowest"):
        print(point[0], point[1])
        return
    if command in ("tap", "tap-lowest"):
        subprocess.run(["adb", "shell", "input", "tap", str(point[0]), str(point[1])], check=True)
    print(f"ui: {command} {labels} at {point}")


if __name__ == "__main__":
    main()
