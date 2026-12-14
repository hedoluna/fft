package com.fft.optimized;

import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import com.fft.factory.DefaultFFTFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@DisplayName("Workspace radix-2 prototype (experiment: buffers passed down, no per-node ThreadLocal)")
class WorkspaceRadix2Test {

    private static final int[] SIZES = {16, 64, 1024, 2048, 4096, 8192, 16384};

    private static double[][] signal(int n, long seed) {
        Random random = new Random(seed);
        double[] real = new double[n];
        double[] imag = new double[n];
        for (int i = 0; i < n; i++) {
            real[i] = random.nextDouble() - 0.5;
            imag[i] = random.nextDouble() - 0.5;
        }
        return new double[][]{real, imag};
    }

    private static void assertClose(FFTResult actual, FFTResult expected, int n) {
        assertThat(actual.size()).isEqualTo(n);
        for (int i = 0; i < n; i++) {
            assertThat(actual.getRealAt(i)).isCloseTo(expected.getRealAt(i), within(1e-9));
            assertThat(actual.getImaginaryAt(i)).isCloseTo(expected.getImaginaryAt(i), within(1e-9));
        }
    }

    @Test
    @DisplayName("Forward and inverse match FFTBase for each size")
    void matchesReference() {
        WorkspaceRadix2 fft = new WorkspaceRadix2();
        FFTBase reference = new FFTBase();
        for (int n : SIZES) {
            double[][] s = signal(n, 500L + n);
            assertClose(fft.transform(s[0], s[1], true), reference.transform(s[0], s[1], true), n);
            assertClose(fft.transform(s[0], s[1], false), reference.transform(s[0], s[1], false), n);
        }
    }

    @Test
    @DisplayName("Matches the factory's dedicated implementation for each size")
    void matchesDedicated() {
        WorkspaceRadix2 fft = new WorkspaceRadix2();
        DefaultFFTFactory factory = new DefaultFFTFactory();
        for (int n : SIZES) {
            double[][] s = signal(n, 900L + n);
            assertClose(fft.transform(s[0], s[1], true), factory.createFFT(n).transform(s[0], s[1], true), n);
        }
    }

    @Test
    @DisplayName("Repeated calls with different sizes reuse the workspace correctly")
    void reuseAcrossSizes() {
        WorkspaceRadix2 fft = new WorkspaceRadix2();
        FFTBase reference = new FFTBase();
        for (int round = 0; round < 3; round++) {
            for (int n : new int[]{4096, 64, 16384, 2048}) {
                double[][] s = signal(n, 77L * round + n);
                assertClose(fft.transform(s[0], s[1], true), reference.transform(s[0], s[1], true), n);
            }
        }
    }
}
