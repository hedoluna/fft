# FFT validation and benchmarks, December 10, 2026

The run covered every power of two from 1 through 131072. The factory selected all 14 dedicated implementations from 8 through 65536. The remaining measured sizes used `FFTBase`. See the user guide for the distinction between the factory's enumerated sizes and the sizes it accepts. [Size selection](../../USER_GUIDE.md#optimal-sizes-for-this-library)

The dated evidence archive contains the raw JMH JSON, numerical audit source and output, Maven reports, console logs and referenced URLs. [Evidence inventory and SHA-256 verification](data/2026-12-10-fft-validation/README.md)

These are historical December 10 measurements. The later [FFT-256 experiment](FFT256_EXPERIMENT_2026-12-20.md) evaluates a real-input allocation change separately; its timings and workload should not be substituted into the complex-transform table below.

## Numerical validation

The audit compared both directions and all complex output bins with Apache Commons Math 3.6.1 using unitary normalization. The library's positive-exponent forward transform corresponds to Commons Math's inverse direction. Inputs included a shifted impulse, DC, a tone with Nyquist content, seeded random real data and seeded random complex data. The audit checked output length, input preservation, the real-input overloads and reconstruction in both orders.

A direct DFT using compensated summation checked all bins through N=256 and 15 selected bins at each larger size. The maximum absolute complex difference was 3.45e-10 against Commons Math across all bins and 2.84e-13 against the sampled direct DFT. The maximum round-trip error was 4.34e-15. The acceptance limits were 1e-8 for the all-bin comparison and reconstruction and 1e-10 for the direct DFT.

`mvn -B -o verify` passed. Surefire recorded 751 passes and one skip. Failsafe recorded eight passes. JaCoCo met the coverage gates.

Re-run on 14 December 2026 with `mvn clean verify` (Windows 11, Maven 3.9.16): Surefire recorded 755 unit tests, 754 passed and one skipped (the known skip in `PerformanceRegressionTest$TwiddleCachePerformance`). Failsafe recorded eight integration tests, all passed. JaCoCo on library code, excluding demos: line 92.6%, branch 83.5%, instruction 94.7%. The gates are 90% line and 80% branch. The benchmark tables above were not re-run on 14 December.

## JMH results

Windows 11 Pro, AMD Ryzen 7 PRO 4750U, Eclipse Temurin 17.0.21.1 and JMH 1.37. The suite ran 131 parameterized cases across 34 benchmark methods. The general run used one fork, two 200 ms warmup iterations and three 200 ms measurement iterations. The comparison below times complex forward transforms.

| N | FFTBase (µs/op) | Dedicated (µs/op) | Base / dedicated | Max direct DFT error |
|---:|---:|---:|---:|---:|
| 1 † | 0.085 | — | — | 0.00e+00 |
| 2 † | 0.116 | — | — | 1.08e-16 |
| 4 † | 0.177 | — | — | 1.11e-16 |
| 8 * | 0.174 | 0.021 | 8.51× | 4.52e-16 |
| 16 * | 0.313 | 0.055 | 5.74× | 6.75e-16 |
| 32 | 0.749 | 0.187 | 4.01× | 8.88e-16 |
| 64 | 1.878 | 0.531 | 3.54× | 2.67e-15 |
| 128 | 4.380 | 1.125 | 3.89× | 3.55e-15 |
| 256 | 9.273 | 2.577 | 3.60× | 7.11e-15 |
| 512 | 21.467 | 5.753 | 3.73× | 1.07e-14 |
| 1024 | 48.247 | 13.448 | 3.59× | 1.78e-14 |
| 2048 | 97.528 | 28.896 | 3.38× | 2.84e-14 |
| 4096 | 226.173 | 71.195 | 3.18× | 4.97e-14 |
| 8192 * | 523.403 | 130.535 | 4.01× | 7.10e-14 |
| 16384 | 1144.073 | 526.107 | 2.17× | 1.14e-13 |
| 32768 * | 2294.138 | 699.417 | 3.28× | 1.71e-13 |
| 65536 * | 5940.803 | 3542.625 | 1.68× | 2.84e-13 |
| 131072 † | 15606.136 | — | — | 1.15e-13 |

† The four additional fallback measurements include cloning both input arrays before the transform.

\* The marked comparisons use two forks, three 400 ms warmup iterations and five 400 ms measurement iterations. The longer runs addressed high variability in the first measurements. Ratios use unrounded scores. Compare these timings only with runs that control the environment and benchmark configuration.

## Reproduction

Run `mvn -B verify` for the maintained test suite. Each dedicated size has tests under [com.fft.optimized](../../src/test/java/com/fft/optimized). Use the archived Java source and its classpath instructions to rerun the independent audit. [Audit source and commands](data/2026-12-10-fft-validation/README.md#find-the-data)

Use the [JMH guide](../testing/JMH_BENCHMARKING_GUIDE.md) to compile the benchmarks and start JMH. Pass each line as arguments after `org.openjdk.jmh.Main`. Quote the benchmark regex and comma-separated `size=...` argument in your shell. Each command writes a separate result file.

```text
.*Benchmark.* -f 1 -wf 0 -wi 2 -w 200ms -i 3 -r 200ms -foe true -rf json -rff target/fft-jmh.json
FFTLargeSizeBenchmark -p size=1,2,4,131072 -f 1 -wf 0 -wi 2 -w 200ms -i 3 -r 200ms -foe true -rf json -rff target/fft-jmh-fallback.json
FFTPerformanceBenchmark.*(?<!WithInputClone)$ -f 2 -wf 0 -wi 3 -w 400ms -i 5 -r 400ms -foe true -rf json -rff target/fft-jmh-small-repeat.json
FFTOptimizedSizesBenchmark -p size=8192,32768,65536 -f 2 -wf 0 -wi 3 -w 400ms -i 5 -r 400ms -foe true -rf json -rff target/fft-jmh-large-repeat.json
```
