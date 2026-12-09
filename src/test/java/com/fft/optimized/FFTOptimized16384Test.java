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

@DisplayName("FFT Optimized 16384 Implementation Tests")
class FFTOptimized16384Test {

    private static final double EPSILON = 1e-9;

    private FFTOptimized16384 fft;
    private FFTBase referenceFft;

    @BeforeEach
    void setUp() {
        fft = new FFTOptimized16384();
        referenceFft = new FFTBase();
    }

    private double[][] deterministicSignal() {
        double[] real = new double[16384];
        double[] imag = new double[16384];
        Random random = new Random(42);
        for (int i = 0; i < 16384; i++) {
            real[i] = Math.sin(2 * Math.PI * i / 16384) + 0.25 * Math.cos(6 * Math.PI * i / 16384) + random.nextDouble() - 0.5;
            imag[i] = 0.1 * Math.cos(2 * Math.PI * 2 * i / 16384) + random.nextDouble() - 0.5;
        }
        return new double[][]{real, imag};
    }

    private void assertMatchesReference(boolean forward) {
        double[][] signal = deterministicSignal();
        FFTResult optimized = fft.transform(signal[0], signal[1], forward);
        FFTResult reference = referenceFft.transform(signal[0], signal[1], forward);
        for (int i = 0; i < 16384; i++) {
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
        for (int i = 0; i < 16384; i++) {
            assertThat(inverse.getRealAt(i)).isCloseTo(signal[0][i], within(EPSILON));
            assertThat(inverse.getImaginaryAt(i)).isCloseTo(signal[1][i], within(EPSILON));
        }
    }

    @Test
    @DisplayName("Two-arg overload should match three-arg with zero imaginary")
    void testTwoArgOverload() {
        double[][] signal = deterministicSignal();
        FFTResult twoArg = fft.transform(signal[0], true);
        FFTResult threeArg = fft.transform(signal[0], new double[16384], true);
        for (int i = 0; i < 16384; i++) {
            assertThat(twoArg.getRealAt(i)).isCloseTo(threeArg.getRealAt(i), within(EPSILON));
        }
    }

    @Test
    @DisplayName("Should reject null arrays and wrong lengths")
    void testInvalidArguments() {
        assertThatThrownBy(() -> fft.transform(null, new double[16384], true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[16384], null, true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[16384 - 1], new double[16384 - 1], true))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Should be thread-safe under concurrent transforms")
    void testConcurrentConsistency() throws Exception {
        double[][] signal = deterministicSignal();
        FFTResult expected = referenceFft.transform(signal[0], signal[1], true);
        FFTOptimized16384 shared = new FFTOptimized16384();

        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            futures.add(executor.submit(() -> {
                for (int iter = 0; iter < 50; iter++) {
                    FFTResult r = shared.transform(signal[0], signal[1], true);
                    for (int i = 0; i < 16384; i++) {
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
