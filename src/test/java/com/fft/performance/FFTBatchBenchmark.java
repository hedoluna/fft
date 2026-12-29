package com.fft.performance;

import com.fft.core.FFTResult;
import com.fft.utils.FFTUtils;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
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

/** Batch of real frames: a plain loop, always parallel, and {@code fftBatch}. */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 5, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Fork(2)
public class FFTBatchBenchmark {

    @Param({"256", "1024", "4096"})
    private int size;

    @Param({"4", "16", "64", "256"})
    private int count;

    private double[][] frames;

    @Setup
    public void setup() {
        Random random = new Random(42);
        frames = new double[count][size];
        for (double[] frame : frames) {
            for (int i = 0; i < size; i++) {
                frame[i] = random.nextDouble() * 2 - 1;
            }
        }
    }

    @Benchmark
    public FFTResult[] loop() {
        FFTResult[] results = new FFTResult[frames.length];
        for (int i = 0; i < frames.length; i++) {
            results[i] = FFTUtils.fft(frames[i], true);
        }
        return results;
    }

    @Benchmark
    public FFTResult[] alwaysParallel() {
        return IntStream.range(0, frames.length).parallel()
                .mapToObj(i -> FFTUtils.fft(frames[i], true))
                .toArray(FFTResult[]::new);
    }

    @Benchmark
    public FFTResult[] batch() {
        return FFTUtils.fftBatch(frames, true);
    }
}
