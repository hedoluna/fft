"""Summarize archived JMH allocations and live double-array deltas."""
import csv
import json
import argparse
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--directory", type=Path, default=Path(__file__).resolve().parent,
                    help="directory containing the archived JMH JSON and retained-array CSV")
root = parser.parse_args().directory.resolve()
scores = {}
for name in ("dedicated-1", "fallback-1", "dedicated-4", "fallback-4",
             "dedicated-long-1", "dedicated-long-4"):
    for item in json.loads((root / (name + ".json")).read_text(encoding="utf-8-sig")):
        size = int(item["params"]["size"])
        threads = item["threads"]
        method = item["benchmark"].rsplit(".", 1)[-1]
        value = item["secondaryMetrics"]["gc.alloc.rate.norm"]["score"]
        scores[size, threads, method] = round(value)

retained = {}
with (root / "retained-double-arrays.csv").open(encoding="utf-8-sig", newline="") as source:
    for row in csv.DictReader(source):
        retained[int(row["size"]), int(row["workers"]), row["implementation"]] = int(row["delta_bytes"])

methods = ("benchmarkBase", "benchmarkOptimized", "benchmarkBaseReal", "benchmarkOptimizedReal")
columns = [f"{m}_{t}t_B_op" for t in (1, 4) for m in methods]
columns += [f"retained_{kind}_{t}t_B" for t in (1, 4) for kind in ("base", "optimized")]
with (root / "summary.csv").open("w", encoding="utf-8", newline="") as out:
    writer = csv.writer(out)
    writer.writerow(["size", *columns])
    for size in sorted({key[0] for key in scores}):
        row = [scores.get((size, t, method), "") for t in (1, 4) for method in methods]
        row += [retained.get((size, t, kind), "") for t in (1, 4) for kind in ("base", "optimized")]
        writer.writerow([size, *row])
