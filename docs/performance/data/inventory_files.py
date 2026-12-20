"""Inventory performance evidence by SHA-256 and report identical files."""
import csv
import hashlib
from collections import defaultdict
from pathlib import Path

root = Path(__file__).resolve().parent
inventory_path = root / "FILE_INVENTORY.csv"
duplicates_path = root / "DUPLICATE_HASHES.csv"
files = sorted(p for p in root.rglob("*") if p.is_file() and p not in
               (inventory_path, duplicates_path, root / "CATALOG.md", Path(__file__).resolve()))
groups = defaultdict(list)
records = []
for path in files:
    digest = hashlib.sha256(path.read_bytes()).hexdigest()
    relative = path.relative_to(root).as_posix()
    records.append((relative, path.stat().st_size, digest))
    groups[digest].append(relative)

with inventory_path.open("w", encoding="utf-8", newline="") as output:
    writer = csv.writer(output, lineterminator="\n")
    writer.writerow(("relative_path", "bytes", "sha256"))
    writer.writerows(records)

with duplicates_path.open("w", encoding="utf-8", newline="") as output:
    writer = csv.writer(output, lineterminator="\n")
    writer.writerow(("sha256", "copies", "relative_paths"))
    for digest, paths in sorted(groups.items()):
        if len(paths) > 1:
            writer.writerow((digest, len(paths), " | ".join(paths)))

print(f"Inventoried {len(records)} evidence files; {sum(len(v) > 1 for v in groups.values())} duplicate hash groups.")
