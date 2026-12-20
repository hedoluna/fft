# JMH benchmarking guide

Use JMH for timing comparisons and the [validation framework](VALIDATION_FRAMEWORK.md) for numerical checks. The [December 2026 report](../performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md) records the configuration and results of the latest per-size run.

## Run benchmarks

With Java 17 or later and Maven on PATH, run the helper from the repository root. Use the Bash runner with a native Unix Java installation and the batch runner with Windows Java. Supply a benchmark-name pattern to select a subset.

```bash
./run-jmh-benchmarks.sh
./run-jmh-benchmarks.sh FFTOptimizedSizesBenchmark -f 1 -wi 2 -i 3
```

```powershell
.\run-jmh-benchmarks.bat
.\run-jmh-benchmarks.bat FFTOptimizedSizesBenchmark -f 1 -wi 2 -i 3
```

Both scripts run `mvn clean test-compile`. Store results that must survive another script run outside `target`. The scripts expect the default Maven local repository. Pass JMH options after the optional benchmark pattern. Quote patterns containing shell metacharacters. Both runners return Maven's exit status if compilation fails and JMH's exit status after a successful compilation.

### Run Java directly

Run `mvn test-compile` once. The helper scripts show the classpath entries for `target/test-classes`, `target/classes` and the JMH runtime dependencies. The following PowerShell block builds the same runtime classpath and lists the generated benchmarks.

```powershell
$fftJarPaths = @(
    'org/openjdk/jmh/jmh-core/1.37/jmh-core-1.37.jar'
    'net/sf/jopt-simple/jopt-simple/5.0.4/jopt-simple-5.0.4.jar'
    'org/apache/commons/commons-math3/3.6.1/commons-math3-3.6.1.jar'
    'org/slf4j/slf4j-api/2.0.9/slf4j-api-2.0.9.jar'
)
$fftClasspath = (@('target/test-classes', 'target/classes') + @(
    $fftJarPaths | ForEach-Object { Join-Path "$env:USERPROFILE/.m2/repository" $_ }
)) -join ';'
java -cp $fftClasspath org.openjdk.jmh.Main -l
java -cp $fftClasspath org.openjdk.jmh.Main FFTOptimizedSizesBenchmark -p 'size=4096,65536' -rf json -rff target/fft-comparison.json
```

On Linux and macOS, use `:` as the classpath separator and paths under `$HOME/.m2/repository`. Add the Logback JARs from the scripts if you need logging output. If JMH cannot find `META-INF/BenchmarkList`, first check that Maven generated it under `target/test-classes` and that the directory is on the runtime classpath.

## Benchmark coverage

| Benchmark | Workload |
|---|---|
| `FFTPerformanceBenchmark` | `FFTBase` vs dedicated at 8 and 16, with and without explicit input clones |
| `FFTOptimizedSizesBenchmark` | `FFTBase` vs dedicated for powers of two from 8 to 65536, without explicit input clones; sizes 1, 2, 4 and 131072 may be selected for `benchmarkBase*` fallback measurements |
| `FFTLargeSizeBenchmark` | `FFTBase` at 512, 1024, 2048 and 4096 by default, with input clones. Override with `-p size=...` |
| `FFTBaseProfilingBenchmark` | Full transform with input cloning and isolated kernels at 32, 64, 128 and 256 |
| `BitReversalBenchmark`, `ButterflyBenchmark`, `FFTBaseArrayCopyBenchmark` and `ArrayAllocationBenchmark` | Component-level experiments |
| `PitchDetectionBenchmark` | YIN pitch detection |

## Compare results

Keep the JDK, heap, machine load, sizes and input-cloning behavior consistent across runs. JMH reports how many measurements contributed to each score and the uncertainty around the estimate. Compare scores in the same mode and units. For average-time benchmarks, lower is better. Use additional forks and longer warmup and measurement periods when uncertainty obscures the difference. Use `-prof gc` to investigate allocations.

Common JMH options include `-f` for forks, `-wf` for warmup forks, `-wi` and `-w` for warmup count and duration, `-i` and `-r` for measurement count and duration, and `-foe true` to stop on errors. Use `-rf json -rff <path>` to retain results and `-h` to list options. Check the full FFT before applying a change suggested by an isolated component benchmark.

For an example using alternating baseline/candidate runs, GC allocation profiling and a complex-input control, see the [FFT-256 comparison and reproduction script](../performance/FFT256_EXPERIMENT_2026-12-20.md#extended-comparison). Its measurements are specific to the recorded machine and JVM.

For allocation and retained-array measurements across all dedicated sizes, including one and four workers, see [FFT memory usage](../performance/FFT_MEMORY_USAGE.md) and its [full evidence archive](../performance/data/2026-12-20-fft-memory-all/README.md).

## CI smoke check

On Windows and Linux with Java 17, CI checks that an invalid JMH option returns a nonzero exit status. It then runs one 100 ms measurement of the 8-point optimized transform in a single fork and checks that the JSON contains the selected benchmark and a positive score. The result is uploaded as a per-platform artifact. Compare performance using a separate run with warmup and multiple measurements. [CI workflow](../../.github/workflows/ci.yml)
