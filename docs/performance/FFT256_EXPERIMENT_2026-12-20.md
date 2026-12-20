# FFT-256 exploratory measurements, 20 December 2026

Starting point: commit `38da935`. Measurements used Windows, JDK 17.0.21.1 and JMH 1.37 on the local machine. The existing `FFTOptimizedSizesBenchmark` measured forward transforms with inputs prepared outside the timed operation. These short sequential runs are exploratory; they are not a controlled, replicated A/B study.

## Scaling the combine coefficients

A temporary candidate incorporated `1/sqrt(2)` into the precomputed 256-point twiddle coefficients and scaled each even component before the butterfly. This reduces multiplications in the combine loop but changes floating-point evaluation order. Two forks, three 300 ms warmup iterations and four 300 ms measurements per fork gave:

| Transform | Size | Baseline ns/op | Candidate ns/op |
|---|---:|---:|---:|
| Complex | 256 | 2245 ± 308 | 2178 ± 175 |
| Real | 256 | 2441 ± 40 | 2403 ± 52 |
| Complex | 512 | 4940 ± 223 | 4817 ± 211 |
| Real | 512 | 5253 ± 57 | 5205 ± 106 |

Uncertainties are JMH's 99.9% confidence intervals. The intervals overlap, and the measurements were not interleaved or replicated; they do not establish an improvement. The candidate was discarded without a numerical validation campaign.

## Zero-imaginary allocation

A separate temporary candidate reused a private zero-filled array in the real-input overload. With two forks, four 300 ms warmup iterations, five 300 ms measurement iterations and JMH `-prof gc`, the candidate measured 2256 ± 33 ns/op and 4136 B/op; the baseline measured 2477 ± 23 ns/op and 6200 B/op. These sequential runs suggest an opportunity, but need interleaved replication.

The candidate was discarded: the real overload delegates to an overridable public complex overload, so a subclass could receive and mutate the shared array. An implementation must preserve subclass dispatch and prevent the shared buffer from escaping before this approach can be considered. No correctness or concurrency validation was performed on the discarded candidate.

## Exact-class zero-buffer candidate

A subsequent candidate reuses the zero buffer only for exact `FFTOptimized256` instances. Subclasses still receive a fresh array through the overridable complex overload. The input array is only read by the exact-class implementation. Tests cover forward and inverse real transforms, concurrent real transforms and a subclass that mutates its imaginary input.

The original class and candidate were measured in order baseline, candidate, candidate, baseline using the same benchmark, one fork per run, four 300 ms warmup iterations and five 300 ms measurements with `-prof gc`. The two baseline runs measured 3175 and 2664 ns/op, both at 6200 B/op; the candidate runs measured 2383 and 2313 ns/op, both at 4136 B/op. These measurements confirm the allocation reduction in this environment, while the large baseline timing variation limits the strength of the latency comparison. The optimization only affects direct calls to the 256-point real-input overload; larger transforms use the complex internal composition path.

Run the benchmarks using `run-jmh-benchmarks.bat` and the `FFTOptimizedSizesBenchmark.benchmarkOptimized` or `benchmarkOptimizedReal` pattern, selecting sizes with `-p size=256,512`. Include `-prof gc` when comparing allocation rates. Check larger sizes as well: they compose the 256-point implementation.

## Extended comparison

The exact-class candidate was measured against baseline commit `38da935` on an AMD Ryzen 7 PRO 4750U (8 cores, 16 logical processors), Windows, Temurin JDK 17.0.21.1 and JMH 1.37. The candidate source SHA-256 was `5275e56eef6e0fc1153df7c221b130744339f5bdf00ce462d853faf1645a19aa`. For each scenario, runs were ordered baseline, candidate, candidate, baseline. Each run used two forks, four 500 ms warmup iterations and six 500 ms measurement iterations per fork, with `-prof gc`, `-Xms2G -Xmx2G`, and inputs prepared outside the measurement. The test uses shared benchmark state; in the four-thread scenario JMH reports average time per operation, not total elapsed wall-clock time divided by total operations.

| Input | Threads | Baseline 1 / 2 (ns/op) | Candidate 1 / 2 (ns/op) | Baseline / candidate (B/op) |
|---|---:|---:|---:|---:|
| Real | 1 | 2443 / 2353 | 2267 / 2231 | 6200 / 4136 |
| Complex control | 1 | 2250 / 2183 | 2176 / 2077 | 4136 / 4136 |
| Real | 4 | 3544 / 3693 | 3297 / 3325 | 6200 / 4136 |
| Complex control | 4 | 3273 / 3459 | 3354 / 2992 | 4136 / 4136 |

The real-input allocation reduction of 2064 B/op (33.3%) was stable across the runs. Averaging the two run scores within each variant gives approximately 6.2% lower real-input time at one thread and 8.5% at four threads. These are descriptive estimates, not confidence bounds: the complex control, which does not use the changed real overload, also varied substantially, and the four-thread JMH confidence intervals are wide. Do not treat the timing differences as a portable speedup guarantee. The study covers forward transforms at 256 points on one machine; inverse correctness was tested separately, not benchmarked here.

The [raw JSON, logs and comparison script](data/2026-12-20-fft256/) preserve individual iterations and GC measurements. To reproduce, compile the candidate and JMH metadata with Maven `test-compile`, ensure `java` and `javac` are on PATH and dependencies are in the local Maven repository, then run `docs/performance/data/2026-12-20-fft256/run-comparison.ps1`. The script compiles the baseline class from Git and gives it classpath precedence; it writes results into its output directory, overwriting matching files.
