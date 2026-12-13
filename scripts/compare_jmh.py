#!/usr/bin/env python3
"""Compare two JMH JSON result files case by case.

Cases are matched by class, method and parameters, so a file with extra or
missing cases still compares correctly. Each ratio is new/baseline. A case is
flagged when the ratio falls outside 1 +/- threshold, after adding the
reported 99.9% confidence interval of each side to the uncertainty.

Usage:
  python scripts/compare_jmh.py BASELINE.json NEW.json
  python scripts/compare_jmh.py BASELINE.json NEW.json --filter "FFTOptimized|FFTPerformance"
  python scripts/compare_jmh.py BASELINE.json NEW.json --threshold 0.10
"""
import argparse
import json
import re
import statistics
import sys


def load(path):
    cases = {}
    with open(path, encoding="utf-8") as fh:
        for row in json.load(fh):
            name = row["benchmark"]
            short = ".".join(name.split(".")[-2:])
            params = tuple(sorted((row.get("params") or {}).items()))
            metric = row["primaryMetric"]
            ci = metric.get("scoreConfidence") or [metric["score"], metric["score"]]
            half = max(abs(ci[1] - metric["score"]), abs(metric["score"] - ci[0]))
            cases[(short, params)] = {
                "score": metric["score"],
                "half": half,
                "unit": metric.get("scoreUnit", ""),
            }
    return cases


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("baseline")
    ap.add_argument("new")
    ap.add_argument("--filter", help="regex on Class.method; only matching cases are compared")
    ap.add_argument("--threshold", type=float, default=0.10, help="relative change to flag (default 0.10)")
    args = ap.parse_args()

    base = load(args.baseline)
    new = load(args.new)
    pattern = re.compile(args.filter) if args.filter else None

    rows = []
    only_new = 0
    for key, n in new.items():
        if pattern and not pattern.search(key[0]):
            continue
        b = base.get(key)
        if b is None:
            only_new += 1
            continue
        if b["score"] == 0:
            continue
        ratio = n["score"] / b["score"]
        # Relative uncertainty of both measurements, so noisy cases are not flagged.
        noise = (n["half"] / n["score"] if n["score"] else 0) + (b["half"] / b["score"])
        significant = abs(ratio - 1) > args.threshold and abs(ratio - 1) > noise
        rows.append((ratio, key, b, n, noise, significant))

    if not rows:
        print("No matching cases in both files.")
        return 1

    rows.sort(key=lambda r: r[0])
    ratios = [r[0] for r in rows]
    print(f"Compared {len(rows)} cases (new-only: {only_new}, baseline-only: {len(set(base) - set(new))})")
    print(f"Median new/baseline: {statistics.median(ratios):.3f}")
    print(f"Flagged (|ratio-1| > {args.threshold:.0%} and above measured noise): "
          f"{sum(1 for r in rows if r[5])}")
    print()
    print(f"{'ratio':>7} {'noise':>6}  flag  case")
    for ratio, key, b, n, noise, sig in rows:
        params = ",".join(f"{k}={v}" for k, v in key[1]) or "-"
        flag = "  *  " if sig else "     "
        print(f"{ratio:7.3f} {noise:6.1%} {flag} {key[0]} [{params}]  "
              f"{b['score']:.1f} -> {n['score']:.1f} {n['unit']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
