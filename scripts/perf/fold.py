#!/usr/bin/env python3
"""Folds simpleperf recordings into one text file of stacks for each, for a flame graph to be drawn
from: `thread;frame;frame <CPU microseconds>`, every frame as `name\\x1flibrary`, root first.

Usage: fold.py <simpleperf-scripts-folder> <recordings-folder> <out-folder>
"""
import collections
import pathlib
import sys

scripts, source, out = map(pathlib.Path, sys.argv[1:4])
sys.path.insert(0, str(scripts))
from simpleperf_report_lib import ReportLib  # noqa: E402


def frame(symbol):
    name = symbol.symbol_name.replace(";", ",").replace("\n", " ")
    return f"{name}\x1f{symbol.dso_name.rsplit('/', 1)[-1]}"


out.mkdir(parents=True, exist_ok=True)
for recording in sorted(source.glob("*.data")):
    lib = ReportLib()
    lib.SetRecordFile(str(recording))
    lib.ShowArtFrames(False)
    stacks, lost = collections.Counter(), 0
    while (sample := lib.GetNextSample()) is not None:
        chain = lib.GetCallChainOfCurrentSample()
        frames = [frame(chain.entries[i].symbol) for i in range(chain.nr)][::-1]
        frames.append(frame(lib.GetSymbolOfCurrentSample()))
        stacks[";".join([sample.thread_comm.replace(";", ","), *frames])] += sample.period
    lib.Close()
    target = out / f"{recording.stem}.folded"
    target.write_text("".join(f"{s} {n // 1000}\n" for s, n in stacks.most_common()))
    print(f"{recording.stem}: {sum(stacks.values()) / 1e9:.1f} s of CPU, {len(stacks)} stacks")
