# Performance evidence catalog

This catalog locates measured documents and data under `docs/performance/data`. Filenames use the collection date, topic and measurement role. SHA-256 identifies byte-for-byte identical files; it does not prove that two different files describe different experiments. Each dated collection also has its own README and hash manifest.

| Collection | Contents | Index |
|---|---|---|
| `2026-12-10-fft-validation` | Numerical audit, per-size timings, test reports and JMH runs | [Collection README](2026-12-10-fft-validation/README.md) |
| `2026-12-10-large-fft-memory` | Large-size JMH allocation data and retained-array probe | [Collection README](2026-12-10-large-fft-memory/README.md) |
| `2026-12-20-fft256` | Alternating baseline/candidate measurements for the FFT-256 real-input optimization | [Collection README](2026-12-20-fft256/README.md) |
| `2026-12-20-fft-memory` | Base versus optimized FFT-256 allocations | [Collection README](2026-12-20-fft-memory/README.md) |
| `2026-12-20-fft-memory-all` | Allocations and retained arrays across dedicated sizes and fallback examples | [Collection README](2026-12-20-fft-memory-all/README.md) |
| `2026-12-20-all-sizes` | Uniform JMH CPU and allocation comparison for all dedicated sizes, real/complex input, one/four threads | [Collection README](2026-12-20-all-sizes/README.md) |

## Search by SHA-256

Run the inventory tool from the repository root to regenerate `FILE_INVENTORY.csv` and `DUPLICATE_HASHES.csv`. The scan covers collected evidence files and collection READMEs. It omits the catalog and inventory tooling/output files, so the inventory does not contain a changing self-hash:

```powershell
python .\docs\performance\data\inventory_files.py
```

`FILE_INVENTORY.csv` records the relative path, byte count and SHA-256 for each evidence file, including the dated collections' README and manifests. `DUPLICATE_HASHES.csv` lists hashes occurring at more than one path. Identical hashes mean identical bytes, even if filenames differ.

The manifests inside dated collections are the authoritative hashes for the raw payloads collected in those runs. The inventory provides cross-collection lookup and duplicate detection.
