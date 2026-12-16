#!/usr/bin/env python3
"""Finds a node on the emulator's screen by its text or content description.

Usage: ui.py tap <label> [<label> ...]      taps the first match (exact, then prefix); exit 1 if none
       ui.py tap-nth <n> <label> [...]      taps the n-th exact match, top to bottom, from 1
       ui.py tap-lowest <label> [...]       taps the exact match lowest on screen (the mini player)
       ui.py tap-under <dy> <label>         taps dy pixels below the label (a field under its name)
       ui.py hold <label> [...]             presses and holds the first match, as a long press
       ui.py wait <seconds> <label> [...]   waits until one of the labels is on screen; exit 1 if not
       ui.py dump <file>                    saves the screen's node tree, to see what can be tapped
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

BOUNDS = re.compile(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]")


def raw():
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml"], capture_output=True, check=False)
    return subprocess.run(["adb", "exec-out", "cat", "/sdcard/ui.xml"], capture_output=True, check=True).stdout


def centre(node):
    match = BOUNDS.match(node.get("bounds", ""))
    if not match:
        return None
    left, top, right, bottom = map(int, match.groups())
    return (left + right) // 2, (top + bottom) // 2


def matches(labels, exact):
    try:
        nodes = list(ET.fromstring(raw()).iter("node"))
    except ET.ParseError:
        return []
    found = []
    for label in labels:
        for node in nodes:
            for attr in ("text", "content-desc"):
                value = node.get(attr, "")
                if (value == label) if exact else value.startswith(label):
                    point = centre(node)
                    if point and point not in found:
                        found.append(point)
        if found:
            break
    return found


def tap(point):
    subprocess.run(["adb", "shell", "input", "tap", str(point[0]), str(point[1])], check=True)


def main():
    command, args = sys.argv[1], sys.argv[2:]
    if command == "dump":
        with open(args[0], "wb") as f:
            f.write(raw())
        return
    if command == "wait":
        deadline = time.time() + float(args[0])
        while time.time() < deadline:
            if matches(args[1:], exact=False):
                return
            time.sleep(1)
        sys.exit(f"ui: none of {args[1:]} after {args[0]}s")
    if command == "hold":
        found = matches(args, exact=True)
        if not found:
            sys.exit(f"ui: none of {args} on screen")
        x, y = map(str, found[0])
        subprocess.run(["adb", "shell", "input", "swipe", x, y, x, y, "900"], check=True)
        return
    if command == "tap-lowest":
        found = sorted(matches(args, exact=True), key=lambda p: p[1])
        if not found:
            sys.exit(f"ui: none of {args} on screen")
        tap(found[-1])
        return
    if command == "tap-under":
        found = matches(args[1:], exact=True)
        if not found:
            sys.exit(f"ui: none of {args[1:]} on screen")
        tap((found[0][0], found[0][1] + int(args[0])))
        return
    if command == "tap-nth":
        found = sorted(matches(args[1:], exact=True), key=lambda p: (p[1], p[0]))
        index = int(args[0]) - 1
        if index >= len(found):
            sys.exit(f"ui: no match {args[0]} of {args[1:]}")
        tap(found[index])
        return
    found = matches(args, exact=True) or matches(args, exact=False)
    if not found:
        sys.exit(f"ui: none of {args} on screen")
    tap(found[0])
    print(f"ui: tapped {args} at {found[0]}")


if __name__ == "__main__":
    main()
