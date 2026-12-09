package com.fft.performance;

import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

/**
 * Benchmark for large FFT sizes (512-4096) using the generic FFTBase implementation.
 *
 *  * <p>No size-specific optimized implementation exists for these sizes, so the
 * factory falls back to FFTBase with its universal caches (TwiddleFactorCache,
 * BitReversalCache). This benchmark extends the 32-256 range covered by
 * FFTBaseProfilingBenchmark to the sizes used by the audio demos
 * (4096-point spectral pitch detection).</p>
 *
 * <p>The input arrays are cloned per invocation, mirroring
 * FFTBaseProfilingBenchmark.benchmarkFullFFT, so numbers are directly
 * comparable across the 32-4096 range.</p>
 *
 * <p>Usage (via the project JMH runner):</p>
 * <pre>
 * run-jmh-benchmarks.bat FFTLargeSize
 * </pre>
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 5, time = 2)
@Measurement(iterations = 10, time = 2)
@Fork(value = 3, jvmArgs = {"-Xms2G", "-Xmx2G"})
public class FFTLargeSizeBenchmark {

    @Param({"512", "1024", "2048", "4096"})
    private int size;

    private FFTBase fftBase;
    private double[] testReal;
    private double[] testImag;

    @Setup
    public void setup() {
        fftBase = new FFTBase();
        testReal = new double[size];
        testImag = new double[size];

        // Initialize with sine wave for realistic data (same pattern as FFTBaseProfilingBenchmark)
        for (int i = 0; i < size; i++) {
            testReal[i] = Math.sin(2 * Math.PI * 3 * i / size);
            testImag[i] = Math.cos(2 * Math.PI * 5 * i / size);
        }
    }

    @Benchmark
    public void benchmarkLargeFFT(Blackhole bh) {
        FFTResult result = fftBase.transform(
            testReal.clone(),
            testImag.clone(),
            true
        );
        bh.consume(result);
    }
}
