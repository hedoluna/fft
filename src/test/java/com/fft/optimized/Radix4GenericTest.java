package com.fft.optimized;

import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@DisplayName("Radix-4 generic prototype (experiment)")
class Radix4GenericTest {

    private static final int[] SIZES = {32, 128, 1024, 4096, 8192, 16384, 32768, 65536};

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

    private static void assertClose(FFTResult actual, FFTResult expected, int n, double tol) {
        assertThat(actual.size()).isEqualTo(n);
        for (int i = 0; i < n; i++) {
            assertThat(actual.getRealAt(i)).isCloseTo(expected.getRealAt(i), within(tol));
            assertThat(actual.getImaginaryAt(i)).isCloseTo(expected.getImaginaryAt(i), within(tol));
        }
    }

    @Test
    @DisplayName("Forward and inverse match FFTBase for every supported size")
    void matchesReferenceAllSizes() {
        for (int n : SIZES) {
            double[][] s = signal(n, 1000L + n);
            FFTBase reference = new FFTBase();
            assertClose(Radix4Generic.transform(s[0], s[1], true),
                    reference.transform(s[0], s[1], true), n, 1e-9);
            assertClose(Radix4Generic.transform(s[0], s[1], false),
                    reference.transform(s[0], s[1], false), n, 1e-9);
        }
    }

    @Test
    @DisplayName("Matches the current dedicated implementation for each size")
    void matchesDedicatedImplementation() {
        for (int n : SIZES) {
            double[][] s = signal(n, 7L * n);
            FFTResult current = new com.fft.factory.DefaultFFTFactory().createFFT(n)
                    .transform(s[0], s[1], true);
            assertClose(Radix4Generic.transform(s[0], s[1], true), current, n, 1e-9);
        }
    }

    @Test
    @DisplayName("Energy is preserved (Parseval) for every supported size")
    void parseval() {
        for (int n : SIZES) {
            double[][] s = signal(n, 31L * n);
            double timeEnergy = 0.0;
            for (int i = 0; i < n; i++) {
                timeEnergy += s[0][i] * s[0][i] + s[1][i] * s[1][i];
            }
            FFTResult f = Radix4Generic.transform(s[0], s[1], true);
            double freqEnergy = 0.0;
            for (int i = 0; i < n; i++) {
                freqEnergy += f.getRealAt(i) * f.getRealAt(i) + f.getImaginaryAt(i) * f.getImaginaryAt(i);
            }
            assertThat(freqEnergy).isCloseTo(timeEnergy, within(1e-9 * timeEnergy));
        }
    }
}
