package com.fft.optimized;

import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

@DisplayName("FFT Optimized 256 Implementation Tests")
class FFTOptimized256Test {

    private static final double EPSILON = 1e-9;

    private FFTOptimized256 fft;
    private FFTBase referenceFft;

    @BeforeEach
    void setUp() {
        fft = new FFTOptimized256();
        referenceFft = new FFTBase();
    }

    private double[][] deterministicSignal() {
        double[] real = new double[256];
        double[] imag = new double[256];
        Random random = new Random(42);
        for (int i = 0; i < 256; i++) {
            real[i] = Math.sin(2 * Math.PI * i / 256) + 0.25 * Math.cos(6 * Math.PI * i / 256) + random.nextDouble() - 0.5;
            imag[i] = 0.1 * Math.cos(2 * Math.PI * 2 * i / 256) + random.nextDouble() - 0.5;
        }
        return new double[][]{real, imag};
    }

    private void assertMatchesReference(boolean forward) {
        double[][] signal = deterministicSignal();
        FFTResult optimized = fft.transform(signal[0], signal[1], forward);
        FFTResult reference = referenceFft.transform(signal[0], signal[1], forward);
        for (int i = 0; i < 256; i++) {
            assertThat(optimized.getRealAt(i)).isCloseTo(reference.getRealAt(i), within(EPSILON));
            assertThat(optimized.getImaginaryAt(i)).isCloseTo(reference.getImaginaryAt(i), within(EPSILON));
        }
    }

    @Test
    @DisplayName("Should produce same forward results as reference implementation")
    void testForwardConsistencyWithReference() {
        assertMatchesReference(true);
    }

    @Test
    @DisplayName("Should produce same inverse results as reference implementation")
    void testInverseConsistencyWithReference() {
        assertMatchesReference(false);
    }

    @Test
    @DisplayName("Should perform perfect forward/inverse transform cycle")
    void testForwardInverseCycle() {
        double[][] signal = deterministicSignal();
        FFTResult forward = fft.transform(signal[0], signal[1], true);
        FFTResult inverse = fft.transform(forward.getRealParts(), forward.getImaginaryParts(), false);
        for (int i = 0; i < 256; i++) {
            assertThat(inverse.getRealAt(i)).isCloseTo(signal[0][i], within(EPSILON));
            assertThat(inverse.getImaginaryAt(i)).isCloseTo(signal[1][i], within(EPSILON));
        }
    }

    @Test
    @DisplayName("Two-arg overload should match three-arg with zero imaginary")
    void testTwoArgOverload() {
        double[][] signal = deterministicSignal();
        for (boolean forward : new boolean[]{true, false}) {
            FFTResult twoArg = fft.transform(signal[0], forward);
            FFTResult threeArg = fft.transform(signal[0], new double[256], forward);
            for (int i = 0; i < 256; i++) {
                assertThat(twoArg.getRealAt(i)).isCloseTo(threeArg.getRealAt(i), within(EPSILON));
                assertThat(twoArg.getImaginaryAt(i)).isCloseTo(threeArg.getImaginaryAt(i), within(EPSILON));
            }
        }
    }

    @Test
    void realOverloadPreservesSubclassDispatchAndFreshImaginaryInput() {
        class MutatingSubclass extends FFTOptimized256 {
            int calls;
            @Override
            public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                assertThat(imaginary).containsOnly(0.0);
                imaginary[0] = 123;
                calls++;
                return super.transform(real, imaginary, forward);
            }
        }
        MutatingSubclass subclass = new MutatingSubclass();
        subclass.transform(new double[256], true);
        subclass.transform(new double[256], false);
        assertThat(subclass.calls).isEqualTo(2);
        assertThat(fft.transform(new double[256], true).getMagnitudes()).containsOnly(0.0);
    }

    @Test
    void realOverloadIsSafeAcrossThreads() throws Exception {
        double[] input = deterministicSignal()[0];
        FFTResult expected = referenceFft.transform(input, true);
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < 4; t++) {
                futures.add(executor.submit(() -> {
                    for (int iteration = 0; iteration < 50; iteration++) {
                        FFTResult result = fft.transform(input, true);
                        for (int i = 0; i < 256; i++) {
                            assertThat(result.getRealAt(i)).isCloseTo(expected.getRealAt(i), within(EPSILON));
                            assertThat(result.getImaginaryAt(i)).isCloseTo(expected.getImaginaryAt(i), within(EPSILON));
                        }
                    }
                }));
            }
            for (Future<?> future : futures) future.get();
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("Should reject null arrays and wrong lengths")
    void testInvalidArguments() {
        assertThatThrownBy(() -> fft.transform(null, new double[256], true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[256], null, true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[256 - 1], new double[256 - 1], true))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Should be thread-safe under concurrent transforms")
    void testConcurrentConsistency() throws Exception {
        double[][] signal = deterministicSignal();
        FFTResult expected = referenceFft.transform(signal[0], signal[1], true);
        FFTOptimized256 shared = new FFTOptimized256();

        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            futures.add(executor.submit(() -> {
                for (int iter = 0; iter < 50; iter++) {
                    FFTResult r = shared.transform(signal[0], signal[1], true);
                    for (int i = 0; i < 256; i++) {
                        if (Math.abs(r.getRealAt(i) - expected.getRealAt(i)) > EPSILON) return false;
                        if (Math.abs(r.getImaginaryAt(i) - expected.getImaginaryAt(i)) > EPSILON) return false;
                    }
                }
                return true;
            }));
        }
        for (Future<Boolean> f : futures) {
            assertThat(f.get()).isTrue();
        }
        executor.shutdown();
    }
}
