# Extended CPU and allocation baseline, December 20, 2026

This collection records forward FFT measurements at 1024, 2048, 4096 and 8192 points. It compares `FFTBase` and the dedicated implementation for real and complex inputs at one and four JMH threads. The source revision is the repository state at commit `5e58c23`.

## Runs

The `*-exact-*` runs use end-anchored JMH method patterns so real and complex methods cannot overlap. Each used two forks, four 500 ms warmup iterations and five 500 ms measurement iterations with `-prof gc`. `summary-exact.csv` contains the 32 cases from these runs.

The `extended-*.json` runs include all four methods in one invocation, with three forks, five 500 ms warmup iterations and seven 500 ms measurements. `summary-extended.csv` contains these 32 cases, including JMH's reported score error and rounded allocation. The initial unanchored `benchmarkBase`/`benchmarkOptimized` files are retained as exploratory output; those method-name prefixes also matched the `*Real` variants, so do not use them for counts or comparisons.

All runs used JMH 1.37, Windows, AMD Ryzen 7 PRO 4750U, Temurin JDK 17.0.21.1 and the benchmark's fixed 2 GiB heap. Input arrays are prepared outside the measured operation and results are consumed. These are forward-transform measurements; they do not measure end-to-end application latency or peak heap.

## Interpretation

Use the extended run as the main baseline. Large score errors, especially with four threads, mean the timing estimate is inconclusive for that case. Allocation values are more stable in these runs. The exact runs provide a cross-check with separate method invocations. Compare future workspace candidates against the same source, settings, input and thread count, alternating baseline and candidate runs.

## Reproduce

From the repository root, compile benchmark metadata with `mvn test-compile`, then invoke JMH with exact method patterns. Quote the full pattern in the shell. Example:

```powershell
.\run-jmh-benchmarks.bat 'FFTOptimizedSizesBenchmark\.benchmarkBase$' -p size=1024,2048,4096,8192 -t 1 -f 3 -wi 5 -i 7 -w 500ms -r 500ms -prof gc -foe true -rf json -rff "$env:TEMP\fft-base-1.json"
```

Raw JSON and console logs are kept beside the summaries. `SHA256SUMS` records their hashes. See the [JMH guide](../../../testing/JMH_BENCHMARKING_GUIDE.md) for runtime and profiler notes.
