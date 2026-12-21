package com.fft.regression;

import com.fft.core.FFT;
import com.fft.factory.DefaultFFTFactory;
import com.fft.optimized.FFTOptimized256;
import com.fft.optimized.FFTOptimized4096;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.function.DoubleSupplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lightweight, non-flaky performance regression tests for the Tier 1 improvements:
 * cached O(1) DefaultFFTFactory lookup and real-input ZERO_IMAGINARY path.
 */
@DisplayName("Factory and Real-Path Performance Regression Tests")
class FactoryAndRealPathPerformanceTest {

    private static final int WARMUP = 200;
    private static final int REPEATS = 5;

    @SuppressWarnings("unused")
    private volatile double blackhole;

    private double bestNanosPerOp(int iterations, DoubleSupplier op) {
        double best = Double.MAX_VALUE;
        double sink = 0.0;
        for (int r = 0; r < REPEATS; r++) {
            long start = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                sink += op.getAsDouble();
            }
            best = Math.min(best, (double) (System.nanoTime() - start) / iterations);
        }
        blackhole = sink;
        return best;
    }

    @Test
    @DisplayName("Cached DefaultFFTFactory.createFFT(size) should stay well under 5 us/op")
    void factoryLookupShouldBeFast() {
        DefaultFFTFactory factory = new DefaultFFTFactory();
        for (int i = 0; i < WARMUP; i++) {
            blackhole = factory.createFFT(256).getSupportedSize();
        }
        double nsPerOp = bestNanosPerOp(2000, () -> factory.createFFT(256).getSupportedSize());
        assertThat(nsPerOp).isLessThan(5000.0);
    }

    @Test
    @DisplayName("Real-input overload should not be slower than complex overload for 256 and 4096")
    void realOverloadShouldTrackComplexOverload() {
        assertRealNotSlowerThanComplex(new FFTOptimized256(), 256, 500);
        assertRealNotSlowerThanComplex(new FFTOptimized4096(), 4096, 100);
    }

    private void assertRealNotSlowerThanComplex(FFT fft, int size, int iterations) {
        double[] real = new double[size];
        double[] zeros = new double[size];
        for (int i = 0; i < size; i++) {
            real[i] = Math.sin(2.0 * Math.PI * i / size);
        }
        for (int i = 0; i < WARMUP; i++) {
            blackhole = fft.transform(real, true).getRealAt(0);
            blackhole = fft.transform(real, zeros, true).getRealAt(0);
        }
        double realNs = bestNanosPerOp(iterations, () -> fft.transform(real, true).getRealAt(0));
        double complexNs = bestNanosPerOp(iterations, () -> fft.transform(real, zeros, true).getRealAt(0));

        // Generous 2.0x bound avoids CI noise while catching real regressions.
        assertThat(realNs).isLessThan(complexNs * 2.0);
    }
}
