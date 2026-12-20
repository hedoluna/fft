package com.fft.performance;

import com.fft.core.FFT;
import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import com.fft.optimized.FFTOptimized32;
import com.fft.optimized.FFTOptimized8;
import com.fft.optimized.FFTOptimized16;
import com.fft.optimized.FFTOptimized64;
import com.fft.optimized.FFTOptimized128;
import com.fft.optimized.FFTOptimized256;
import com.fft.optimized.FFTOptimized512;
import com.fft.optimized.FFTOptimized1024;
import com.fft.optimized.FFTOptimized2048;
import com.fft.optimized.FFTOptimized4096;
import com.fft.optimized.FFTOptimized8192;
import com.fft.optimized.FFTOptimized16384;
import com.fft.optimized.FFTOptimized32768;
import com.fft.optimized.FFTOptimized65536;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

/**
 * JMH benchmark: FFTBase vs dedicated optimized implementation for the
 * dedicated sizes (8..65536), using the real and complex
 * transform entry points with inputs prepared outside the measurement.
 *
 * <pre>
 * run-jmh-benchmarks.bat FFTOptimizedSizes
 * </pre>
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 5, time = 2)
@Measurement(iterations = 10, time = 2)
@Fork(value = 3, jvmArgs = {"-Xms2G", "-Xmx2G"})
public class FFTOptimizedSizesBenchmark {

    @Param({"8", "16", "32", "64", "128", "256", "512", "1024", "2048", "4096", "8192", "16384", "32768", "65536"})
    private int size;

    private FFTBase fftBase;
    private FFT optimized;
    private double[] testReal;
    private double[] testImag;

    @Setup
    public void setup() {
        fftBase = new FFTBase();
        optimized = switch (size) {
            // These fallback sizes allow benchmarkBase* to be measured with the
            // same harness. Do not compare benchmarkOptimized* for these sizes.
            case 1, 2, 4, 131072 -> new FFTBase();
            case 8 -> new FFTOptimized8();
            case 16 -> new FFTOptimized16();
            case 32 -> new FFTOptimized32();
            case 64 -> new FFTOptimized64();
            case 128 -> new FFTOptimized128();
            case 256 -> new FFTOptimized256();
            case 512 -> new FFTOptimized512();
            case 1024 -> new FFTOptimized1024();
            case 2048 -> new FFTOptimized2048();
            case 4096 -> new FFTOptimized4096();
            case 8192 -> new FFTOptimized8192();
            case 16384 -> new FFTOptimized16384();
            case 32768 -> new FFTOptimized32768();
            case 65536 -> new FFTOptimized65536();
            default -> throw new IllegalArgumentException("No optimized impl for size " + size);
        };
        testReal = new double[size];
        testImag = new double[size];
        for (int i = 0; i < size; i++) {
            testReal[i] = Math.sin(2 * Math.PI * 3 * i / size);
            testImag[i] = Math.cos(2 * Math.PI * 5 * i / size);
        }
    }

    @Benchmark
    public void benchmarkOptimized(Blackhole bh) {
        FFTResult result = optimized.transform(testReal, testImag, true);
        bh.consume(result);
    }

    @Benchmark
    public void benchmarkBase(Blackhole bh) {
        FFTResult result = fftBase.transform(testReal, testImag, true);
        bh.consume(result);
    }

    @Benchmark
    public void benchmarkOptimizedReal(Blackhole bh) {
        FFTResult result = optimized.transform(testReal, true);
        bh.consume(result);
    }

    @Benchmark
    public void benchmarkBaseReal(Blackhole bh) {
        FFTResult result = fftBase.transform(testReal, true);
        bh.consume(result);
    }
}
