package com.fft.integration;

import com.fft.core.FFTResult;
import com.fft.utils.FFTUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Failsafe integration tests exercising the full FFTUtils -> DefaultFFTFactory ->
 * FFTOptimized* / FFTBase fallback pipeline across all dedicated sizes plus fallback.
 */
@DisplayName("FFT Pipeline Integration Tests")
class FFTPipelineIntegrationTest {

    private static final double ROUND_TRIP_EPSILON = 1e-9;
    private static final double PARSEVAL_EPSILON = 1e-7;

    private static double[] deterministicSignal(int size) {
        Random random = new Random(1234L + size);
        double[] signal = new double[size];
        for (int i = 0; i < size; i++) {
            signal[i] = random.nextDouble() - 0.5;
        }
        return signal;
    }

    @ParameterizedTest(name = "size={0}")
    @ValueSource(ints = {8, 16, 32, 64, 128, 256, 512, 1024, 2048, 4096, 8192, 16384, 32768, 65536})
    @DisplayName("Full pipeline forward/inverse round-trip and Parseval's theorem across all dedicated sizes")
    void shouldSatisfyRoundTripAndParseval(int size) {
        double[] signal = deterministicSignal(size);
        double timeEnergy = 0.0;
        for (double v : signal) {
            timeEnergy += v * v;
        }

        FFTResult spectrum = FFTUtils.fft(signal);
        FFTResult complexSpectrum = FFTUtils.fft(signal, new double[size], true);

        double freqEnergy = 0.0;
        for (int i = 0; i < size; i++) {
            assertThat(spectrum.getRealAt(i)).isCloseTo(complexSpectrum.getRealAt(i), within(ROUND_TRIP_EPSILON));
            assertThat(spectrum.getImaginaryAt(i)).isCloseTo(complexSpectrum.getImaginaryAt(i), within(ROUND_TRIP_EPSILON));
            double re = spectrum.getRealAt(i);
            double im = spectrum.getImaginaryAt(i);
            freqEnergy += re * re + im * im;
        }

        // Because the library uses unitary 1/sqrt(N) normalization, energy is preserved identically.
        assertThat(freqEnergy).isCloseTo(timeEnergy, within(Math.max(PARSEVAL_EPSILON, timeEnergy * PARSEVAL_EPSILON)));

        FFTResult reconstructed = FFTUtils.fft(spectrum.getRealParts(), spectrum.getImaginaryParts(), false);
        for (int i = 0; i < size; i++) {
            assertThat(reconstructed.getRealAt(i)).isCloseTo(signal[i], within(ROUND_TRIP_EPSILON));
            assertThat(reconstructed.getImaginaryAt(i)).isCloseTo(0.0, within(ROUND_TRIP_EPSILON));
        }
    }
}
