# Full-size FFT CPU and allocation comparison, December 20, 2026

This JMH campaign compares `FFTBase` and each dedicated implementation for forward transforms at all 14 dedicated sizes, with real and complex inputs and one or four JMH threads. It uses JMH 1.37 on Windows with an AMD Ryzen 7 PRO 4750U and Temurin JDK 17.0.21.1. Input arrays are prepared outside the measured operation and each result is consumed. The fixed heap is 2 GiB.

Each thread-count run contains 56 cases: 14 sizes × four methods. Each case used two forks, four 400 ms warmup iterations and five 400 ms measurement iterations, with `-prof gc`. `summary.csv` records the JMH score, reported score error, and rounded `gc.alloc.rate.norm` in bytes per operation. The score is average time per operation; at four threads it is not wall-clock throughput. Large uncertainties and outliers are retained and should be treated as inconclusive rather than hidden.

Files `all-methods-1.*` and `all-methods-4.*` contain raw JMH JSON and console logs. The exact benchmark regex was anchored to each of `benchmarkBase`, `benchmarkOptimized`, `benchmarkBaseReal`, and `benchmarkOptimizedReal`; each JSON contains exactly 56 cases. `SHA256SUMS` records hashes for raw data, summaries and this README.

Reproduce from the repository root on Windows after `mvn test-compile`, with JDK 17 and JMH dependencies in the default Maven local repository:

```powershell
$fftJmhCp = @('target/test-classes', 'target/classes',
  "$env:USERPROFILE/.m2/repository/org/openjdk/jmh/jmh-core/1.37/jmh-core-1.37.jar",
  "$env:USERPROFILE/.m2/repository/net/sf/jopt-simple/jopt-simple/5.0.4/jopt-simple-5.0.4.jar",
  "$env:USERPROFILE/.m2/repository/org/apache/commons/commons-math3/3.6.1/commons-math3-3.6.1.jar",
  "$env:USERPROFILE/.m2/repository/org/slf4j/slf4j-api/2.0.9/slf4j-api-2.0.9.jar") -join ';'
java -cp $fftJmhCp org.openjdk.jmh.Main 'FFTOptimizedSizesBenchmark\.(benchmarkBase|benchmarkOptimized|benchmarkBaseReal|benchmarkOptimizedReal)$' -p size=8,16,32,64,128,256,512,1024,2048,4096,8192,16384,32768,65536 -t 1 -f 2 -wi 4 -i 5 -w 400ms -r 400ms -prof gc -foe true -rf json -rff "$env:TEMP/fft-all-sizes-1.json"
```

Repeat with `-t 4` and a different output path. Use the same heap, JVM and machine state for comparisons. This is a transform microbenchmark, not an end-to-end application or peak-heap measurement. For memory-retention measurements see the [FFT memory guide](../../FFT_MEMORY_USAGE.md); for the cross-collection evidence index see the [catalog](CATALOG.md).
