package com.fft.integration;

import com.fft.core.FFTResult;
import com.fft.utils.FFTUtils;
import com.fft.utils.PitchDetectionUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * End-to-end DSP test verifying a complete frequency-domain band-pass filtering workflow:
 * synthesis -> zero-padding -> FFT -> spectral masking (Hermitian symmetric) -> IFFT -> pitch recovery.
 */
@DisplayName("End-to-End Signal Filtering Workflow Tests")
class EndToEndSignalFilteringTest {

    private static final double SAMPLE_RATE = 44100.0;

    @Test
    @DisplayName("Should isolate 440 Hz tone from low-frequency hum and high-frequency noise via FFT band-pass filter")
    void shouldIsolateTargetToneWithBandPassFilter() {
        int numSamples = 16384;
        double targetFreq = 440.0;
        double lowHumFreq = 80.0;
        double highNoiseFreq = 3000.0;

        double[] mixed = new double[numSamples];
        double[] cleanTarget = new double[numSamples];
        for (int i = 0; i < numSamples; i++) {
            double t = i / SAMPLE_RATE;
            cleanTarget[i] = Math.sin(2.0 * Math.PI * targetFreq * t);
            mixed[i] = cleanTarget[i]
                + 0.8 * Math.sin(2.0 * Math.PI * lowHumFreq * t)
                + 0.9 * Math.sin(2.0 * Math.PI * highNoiseFreq * t);
        }

        double[] padded = FFTUtils.zeroPadToPowerOfTwo(mixed);
        int n = padded.length;
        FFTResult spectrum = FFTUtils.fft(padded);

        double[] real = spectrum.getRealParts();
        double[] imag = spectrum.getImaginaryParts();
        double binWidth = SAMPLE_RATE / n;

        // Zero bins outside [300 Hz, 600 Hz], preserving Hermitian symmetry.
        for (int k = 0; k <= n / 2; k++) {
            double freq = k * binWidth;
            if (freq < 300.0 || freq > 600.0) {
                real[k] = 0.0;
                imag[k] = 0.0;
                if (k > 0 && k < n / 2) {
                    real[n - k] = 0.0;
                    imag[n - k] = 0.0;
                }
            }
        }

        FFTResult filteredSpectrum = new FFTResult(real, imag);
        FFTResult filteredTime = FFTUtils.fft(real, imag, false);

        // Verify reconstructed imaginary part is negligible (symmetry preserved).
        double maxImag = 0.0;
        for (int i = 0; i < n; i++) {
            maxImag = Math.max(maxImag, Math.abs(filteredTime.getImaginaryAt(i)));
        }
        assertThat(maxImag).isLessThan(1e-9);

        // Verify filtered signal closely matches the clean 440 Hz target (ignoring brief edge region).
        double filteredError = 0.0;
        double originalError = 0.0;
        for (int i = 1000; i < numSamples - 1000; i++) {
            double fe = filteredTime.getRealAt(i) - cleanTarget[i];
            double oe = mixed[i] - cleanTarget[i];
            filteredError += fe * fe;
            originalError += oe * oe;
        }
        assertThat(filteredError).isLessThan(originalError * 0.02);

        // Verify pitch detection recovers 440 Hz cleanly from the filtered spectrum.
        PitchDetectionUtils.PitchResult pitch =
            PitchDetectionUtils.detectPitchSpectral(filteredSpectrum, SAMPLE_RATE);
        assertThat(pitch.isVoiced).isTrue();
        assertThat(pitch.frequency).isCloseTo(targetFreq, within(5.0));
    }
}
