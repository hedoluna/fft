# FFT memory measurements by size, December 20, 2026

This evidence supports the [FFT memory guide](../../FFT_MEMORY_USAGE.md). It covers all dedicated sizes, 8 through 65536, and `FFTBase` fallback examples 1, 2, 4 and 131072. The generic implementation also accepts other positive powers of two, subject to available memory; an infinite range cannot be measured exhaustively.

For cross-collection path and SHA-256 lookup, see the [performance evidence catalog](../CATALOG.md).

JMH 1.37 on Windows, AMD Ryzen 7 PRO 4750U and Temurin JDK 17.0.21.1 measured forward real and complex transforms, with prepared input and a consumed result. Initial runs used 1 or 4 threads, two forks, two 200 ms warmup iterations and three 200 ms measurement iterations, a fixed 2 GiB heap and `-prof gc`. The optimized paths for 4096 through 65536 were repeated with four 500 ms warmup and four 500 ms measurement iterations per fork; `summary.csv` uses these longer runs for those cases. The short and longer runs are kept separately because allocation measurements, particularly for large sizes and four threads, can vary with JIT warmup and runtime conditions.

`retained-double-arrays.csv` records the change in live `double[]` histogram bytes after the first complex transform on each of 1 or 4 live worker threads, after initializing shared tables on a separate thread. It measures neither all retained objects nor peak heap. Each case used a fresh JVM. The [probe source](FFTRetainedArraysProbe.java) is adapted from the [December 10 version](../2026-12-10-large-fft-memory/FFTRetainedArraysProbe.java), adding support for N=1.

Files named `dedicated-*` include the four combinations of base/optimized and real/complex for dedicated sizes. `fallback-*` includes only base for the four fallback sizes. `dedicated-long-*` holds the longer optimized runs. `summary.csv` combines scores and retained-array deltas; `summarize.py` regenerates it. JSON contains raw JMH metrics; `.txt` files contain console output. `SHA256SUMS` records hashes of the evidence files.

To reproduce on Windows with Java 17 and Maven, first run `mvn test-compile`, then use an empty output directory so the archived evidence is not overwritten:

```powershell
.\docs\performance\data\2026-12-20-fft-memory-all\run-all.ps1 -OutputDirectory "$env:TEMP\fft-memory-all-new"
.\docs\performance\data\2026-12-20-fft-memory-all\run-retention.ps1 -OutputDirectory "$env:TEMP\fft-memory-all-new"
python .\docs\performance\data\2026-12-20-fft-memory-all\summarize.py --directory "$env:TEMP\fft-memory-all-new"
```

The scripts expect JMH and SLF4J dependencies in the default Maven local repository, `java` and `javac` on PATH, and `jcmd` in the active JDK's `bin` directory. The summary command reads measurements from the supplied directory and writes `summary.csv` there. Runs are illustrative and do not guarantee results on another machine or JVM.
