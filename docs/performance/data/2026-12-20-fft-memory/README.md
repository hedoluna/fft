# FFT-256 base and optimized allocation measurements

These results support the [FFT memory usage guide](../../FFT_MEMORY_USAGE.md). On December 20, 2026, `FFTOptimizedSizesBenchmark` measured forward real and complex transforms at N=256 for `FFTBase` and `FFTOptimized256`, using the source at commit `c148b88`. The machine was an AMD Ryzen 7 PRO 4750U running Windows and Temurin JDK 17.0.21.1; JMH 1.37 used one worker, two forks, four 500 ms warmup iterations and six 500 ms measurement iterations per fork, with a fixed 2 GiB heap and GC allocation profiling. The benchmark prepares input arrays outside the measured operation and consumes each result.

Find this collection and other performance evidence in the [catalog](../CATALOG.md).

- [Raw JMH JSON](jmh-256.json): individual scores, iterations and GC counters.
- [Console output](jmh-256-console.txt): compilation and benchmark log.
- [SHA-256 hashes](SHA256SUMS): raw evidence integrity. Git preserves these files byte-for-byte.

From the repository root on Windows, with JDK 17 and Maven available, reproduce with the existing runner. Write output elsewhere to avoid overwriting archived evidence:

```powershell
.\run-jmh-benchmarks.bat 'FFTOptimizedSizesBenchmark.benchmark.*' -p size=256 -t 1 -f 2 -wi 4 -i 6 -w 500ms -r 500ms -prof gc -foe true -rf json -rff "$env:TEMP\fft-memory-256.json"
```

If Maven is not on PATH, the batch runner also checks its configured local Maven path or the `MVN` environment variable. Values are allocation per operation, not retained memory or peak heap; see the guide for the distinction.
