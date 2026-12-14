package com.fft.optimized;

import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@DisplayName("Radix-4 prototype for 8192 (experiment)")
class Radix4Prototype8192Test {

    private static final double EPSILON = 1e-9;
    private static final int N = Radix4Prototype8192.SIZE;

    private static double[][] signal(long seed) {
        Random random = new Random(seed);
        double[] real = new double[N];
        double[] imag = new double[N];
        for (int i = 0; i < N; i++) {
            real[i] = random.nextDouble() - 0.5;
            imag[i] = random.nextDouble() - 0.5;
        }
        return new double[][]{real, imag};
    }

    private static void assertMatchesReference(double[] real, double[] imag, boolean forward) {
        FFTResult prototype = Radix4Prototype8192.transform(real, imag, forward);
        FFTResult reference = new FFTBase().transform(real, imag, forward);
        assertThat(prototype.size()).isEqualTo(N);
        for (int i = 0; i < N; i++) {
            assertThat(prototype.getRealAt(i)).isCloseTo(reference.getRealAt(i), within(EPSILON));
            assertThat(prototype.getImaginaryAt(i)).isCloseTo(reference.getImaginaryAt(i), within(EPSILON));
        }
    }

    @Test
    @DisplayName("Forward transform matches FFTBase on random complex input")
    void forwardMatchesReference() {
        double[][] s = signal(42L);
        assertMatchesReference(s[0], s[1], true);
    }

    @Test
    @DisplayName("Inverse transform matches FFTBase on random complex input")
    void inverseMatchesReference() {
        double[][] s = signal(7L);
        assertMatchesReference(s[0], s[1], false);
    }

    @Test
    @DisplayName("Matches the current FFTOptimized8192 output")
    void matchesCurrentDedicatedImplementation() {
        double[][] s = signal(99L);
        FFTResult prototype = Radix4Prototype8192.transform(s[0], s[1], true);
        FFTResult current = new FFTOptimized8192().transform(s[0], s[1], true);
        for (int i = 0; i < N; i++) {
            assertThat(prototype.getRealAt(i)).isCloseTo(current.getRealAt(i), within(EPSILON));
            assertThat(prototype.getImaginaryAt(i)).isCloseTo(current.getImaginaryAt(i), within(EPSILON));
        }
    }

    @Test
    @DisplayName("Round trip recovers the input (energy and identity)")
    void roundTripRecoversInput() {
        double[][] s = signal(3L);
        FFTResult forward = Radix4Prototype8192.transform(s[0], s[1], true);
        FFTResult back = Radix4Prototype8192.transform(forward.getRealParts(), forward.getImaginaryParts(), false);
        for (int i = 0; i < N; i++) {
            assertThat(back.getRealAt(i)).isCloseTo(s[0][i], within(EPSILON));
            assertThat(back.getImaginaryAt(i)).isCloseTo(s[1][i], within(EPSILON));
        }
    }

    @Test
    @DisplayName("Parseval: energy is preserved with the library's 1/sqrt(N) normalization")
    void parsevalHolds() {
        double[][] s = signal(11L);
        double timeEnergy = 0.0;
        for (int i = 0; i < N; i++) {
            timeEnergy += s[0][i] * s[0][i] + s[1][i] * s[1][i];
        }
        FFTResult f = Radix4Prototype8192.transform(s[0], s[1], true);
        double freqEnergy = 0.0;
        for (int i = 0; i < N; i++) {
            freqEnergy += f.getRealAt(i) * f.getRealAt(i) + f.getImaginaryAt(i) * f.getImaginaryAt(i);
        }
        assertThat(freqEnergy).isCloseTo(timeEnergy, within(1e-9 * timeEnergy));
    }
}
