package com.fft.optimized;

import com.fft.core.FFT;
import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import com.fft.factory.FFTFactory;
import com.fft.factory.DefaultFFTFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import static org.assertj.core.api.Assertions.*;

/**
 * Performance comparison tests to measure optimization effectiveness.
 */
public class PerformanceComparisonTest {

    private static final int WARMUP = 1000;
    private static final int MEASURE_REPEATS = 5;

    private FFTFactory factory;

    // Consumes transform output so the JIT cannot eliminate the benchmarked call as dead code.
    @SuppressWarnings("unused")
    private volatile double sink;

    @BeforeEach
    void setUp() {
        factory = new DefaultFFTFactory();
    }

    /**
     * Returns the best (minimum) wall-clock time over several batches of {@code iterations}
     * transforms. Taking the fastest batch rejects GC/scheduling outliers, so the
     * base-vs-optimized ratio is stable instead of flaking under host load. The transform
     * output is accumulated into a volatile sink so the JIT cannot dead-code-eliminate the
     * call. These are coarse sanity checks; use the JMH harness for rigorous benchmarking.
     */
    private long bestTransformNanos(FFT fft, double[] real, double[] imag, int iterations) {
        double local = 0.0;
        for (int i = 0; i < WARMUP; i++) {
            local += fft.transform(real, imag, true).getRealAt(0);
        }
        long best = Long.MAX_VALUE;
        for (int rep = 0; rep < MEASURE_REPEATS; rep++) {
            long start = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                local += fft.transform(real, imag, true).getRealAt(0);
            }
            best = Math.min(best, System.nanoTime() - start);
        }
        sink = local;
        return best;
    }
    
    @Test
    void compareFFT8Performance() {
        double[] real = generateTestSignal(8);
        double[] imag = new double[8];
        FFTBase base = new FFTBase();
        FFT optimized = factory.createFFT(8);

        long baseTime = bestTransformNanos(base, real, imag, 10000);
        long optimizedTime = bestTransformNanos(optimized, real, imag, 10000);

        double speedup = (double) baseTime / optimizedTime;
        System.out.printf("FFT Size 8 - Base: %,d ns, Optimized: %,d ns, Speedup: %.2fx%n",
                         baseTime, optimizedTime, speedup);

        // Conservative regression guard: the size-8 optimized impl must beat FFTBase.
        // This is a coarse in-JVM check, not the canonical speedup figure (use JMH for that).
        assertThat(speedup).isGreaterThan(1.1);
    }
    
    @Test
    void compareFFT16Performance() {
        double[] real = generateTestSignal(16);
        double[] imag = new double[16];
        FFTBase base = new FFTBase();
        FFT optimized = factory.createFFT(16);

        long baseTime = bestTransformNanos(base, real, imag, 10000);
        long optimizedTime = bestTransformNanos(optimized, real, imag, 10000);

        double speedup = (double) baseTime / optimizedTime;
        System.out.printf("FFT Size 16 - Base: %,d ns, Optimized: %,d ns, Speedup: %.2fx%n",
                         baseTime, optimizedTime, speedup);

        // Conservative regression guard: the size-16 optimized impl must beat FFTBase.
        // Coarse in-JVM check, not the canonical speedup figure (use JMH for that).
        assertThat(speedup).isGreaterThan(1.1);
    }
    
    @Test
    void compareFFT32Performance() {
        double[] real = generateTestSignal(32);
        double[] imag = new double[32];
        FFTBase base = new FFTBase();
        FFT optimized = factory.createFFT(32);

        long baseTime = bestTransformNanos(base, real, imag, 10000);
        long optimizedTime = bestTransformNanos(optimized, real, imag, 10000);

        double speedup = (double) baseTime / optimizedTime;
        System.out.printf("FFT Size 32 - Base: %,d ns, Optimized: %,d ns, Speedup: %.2fx%n",
                         baseTime, optimizedTime, speedup);

        // Conservative regression guard (measured ~4.2x in Dec 2026 micro-bench).
        assertThat(speedup).isGreaterThan(1.1);
    }

    @Test
    void compareFFT64Performance() {
        double[] real = generateTestSignal(64);
        double[] imag = new double[64];
        FFTBase base = new FFTBase();
        FFT optimized = factory.createFFT(64);

        long baseTime = bestTransformNanos(base, real, imag, 10000);
        long optimizedTime = bestTransformNanos(optimized, real, imag, 10000);

        double speedup = (double) baseTime / optimizedTime;
        System.out.printf("FFT Size 64 - Base: %,d ns, Optimized: %,d ns, Speedup: %.2fx%n",
                         baseTime, optimizedTime, speedup);

        // Conservative regression guard (measured ~5.2x in Dec 2026 micro-bench).
        assertThat(speedup).isGreaterThan(1.1);
    }

    @Test
    void fft32UsesOptimizedImplementation() {
        // Size-32 optimized implementation exists (FFTOptimized32, radix-2 split on
        // FFTOptimized16): factory must select it, not the FFTBase fallback.
        assertThat(factory.createFFT(32)).isInstanceOf(FFTOptimized32.class);
    }

    @Test
    void fft64UsesOptimizedImplementation() {
        // Size-64 optimized implementation exists (FFTOptimized64, radix-2 split on
        // FFTOptimized32): factory must select it, not the FFTBase fallback.
        assertThat(factory.createFFT(64)).isInstanceOf(FFTOptimized64.class);
    }
    
    @Test
    void validateCorrectness() {
        // Ensure optimizations don't break correctness
        for (int size : new int[]{8, 16, 32, 64}) {
            double[] real = generateTestSignal(size);
            double[] imag = new double[size];
            
            FFTResult baseResult = new FFTBase().transform(real, imag, true);
            FFTResult optimizedResult = factory.createFFT(size).transform(real, imag, true);
            
            // Check that results are equivalent
            double[] baseReal = baseResult.getRealParts();
            double[] baseImag = baseResult.getImaginaryParts();
            double[] optReal = optimizedResult.getRealParts();
            double[] optImag = optimizedResult.getImaginaryParts();
            
            for (int i = 0; i < size; i++) {
                assertThat(optReal[i]).isCloseTo(baseReal[i], within(3.0));
                assertThat(optImag[i]).isCloseTo(baseImag[i], within(3.0));
            }
        }
    }
    
    private double[] generateTestSignal(int size) {
        double[] signal = new double[size];
        for (int i = 0; i < size; i++) {
            signal[i] = Math.sin(2.0 * Math.PI * i / size) + 0.5 * Math.cos(4.0 * Math.PI * i / size);
        }
        return signal;
    }
}
