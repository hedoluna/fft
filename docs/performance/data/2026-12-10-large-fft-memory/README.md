# Large FFT memory profile, December 10, 2026

For a cross-size explanation of allocated versus retained memory, see [FFT memory usage](../../FFT_MEMORY_USAGE.md).

The completed baseline covers FFTBase and the dedicated implementations at 8192, 32768 and 65536 points, with real and complex input and one or four workers. No production kernel changed. The benchmark now exercises both input overloads. [Benchmark source](../../../../src/test/java/com/fft/performance/FFTOptimizedSizesBenchmark.java)

- [Single-worker JMH data](jmh-1-thread.json) and [four-worker JMH data](jmh-4-threads.json) contain all 24 cases, with two forks per case and GC allocation counters.
- [Retained double arrays](retained-double-arrays.csv) records the HotSpot live-array histogram before and after the first transform by each worker. The workers remained alive and shared tables were already initialized. At 65536 points the optimized chain retained 2,097,312 bytes per worker and 8,389,248 bytes with four workers. FFTBase showed a zero delta in this measurement.
- [Exported allocation events](fftbase-allocation-events.json.gz) and the [sample summary](fftbase-allocation-sample-summary.csv) show boxed integers on the FFTBase twiddle lookup stacks. The JSON export contains 724 allocation sample events and excludes the original recording metadata, including environment variables. Sample weights are estimates.
- [SHA-256 manifest](SHA256SUMS) covers the stored evidence.

At 65536 points with one worker, the optimized overloads allocated about 1.0 MiB per complex transform and 1.5 MiB per real transform. The additional 0.5 MiB is the zero-filled imaginary input allocated per real call. The initial four-worker profile had large early-iteration swings for the 32768- and 65536-point optimized kernels. The follow-up used four workers, two forks, five 1 s warmup iterations and five 500 ms measurement iterations per fork, with a 2 GiB fixed heap. It covered the dedicated complex and real overloads at 32768 and 65536 points. The original four-worker run remains the baseline for comparisons with FFTBase. [JMH JSON](jmh-4-threads-longer-warmup.json) · [Console log](jmh-4-threads-longer-warmup-console.txt.gz)

| N | Complex (ms/op) | Real (ms/op) |
|---:|---:|---:|
| 32768 | 0.96 | 1.10 |
| 65536 | 4.70 | 4.83 |

To reproduce the baseline, compile with `mvn test-compile` and use the [JMH classpath instructions](../../../testing/JMH_BENCHMARKING_GUIDE.md). Run `FFTOptimizedSizesBenchmark` with `-p size=8192,32768,65536 -f 2 -wf 0 -wi 3 -w 350ms -i 5 -r 350ms -prof gc -foe true` for `-t 1` and `-t 4`, writing separate JSON outputs. The archived [retention probe](FFTRetainedArraysProbe.java) takes the implementation (`base` or `optimized`), size and worker count. Run it in a fresh HotSpot JVM for each combination with the same classpath.
