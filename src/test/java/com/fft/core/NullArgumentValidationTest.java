package com.fft.core;

import com.fft.optimized.FFTOptimized16;
import com.fft.optimized.FFTOptimized8;
import com.fft.utils.FFTUtils;
import com.fft.utils.PitchDetectionUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Null-argument validation for FFT transform entry points.
 *
 * <p>All implementations must reject null arrays with
 * {@link IllegalArgumentException} (consistent with {@link FFTResult}
 * constructors and the {@link FFT} contract, which declares only IAE),
 * instead of leaking a raw {@link NullPointerException}.</p>
 */
class NullArgumentValidationTest {

    private final FFTBase fftBase = new FFTBase();
    private final FFTOptimized8 fft8 = new FFTOptimized8();
    private final FFTOptimized16 fft16 = new FFTOptimized16();

    @Test
    void fftBaseRejectsNullRealThreeArg() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> fftBase.transform(null, new double[8], true));
        assertTrue(e.getMessage().contains("cannot be null"));
    }

    @Test
    void fftBaseRejectsNullImaginaryThreeArg() {
        assertThrows(IllegalArgumentException.class,
            () -> fftBase.transform(new double[8], null, true));
    }

    @Test
    void fftBaseRejectsNullRealTwoArg() {
        assertThrows(IllegalArgumentException.class,
            () -> fftBase.transform(null, true));
    }

    @Test
    void fftOptimized8RejectsNullArrays() {
        assertThrows(IllegalArgumentException.class,
            () -> fft8.transform(null, new double[8], true));
        assertThrows(IllegalArgumentException.class,
            () -> fft8.transform(new double[8], null, true));
    }

    @Test
    void fftOptimized16RejectsNullArrays() {
        assertThrows(IllegalArgumentException.class,
            () -> fft16.transform(null, new double[16], true));
        assertThrows(IllegalArgumentException.class,
            () -> fft16.transform(new double[16], null, true));
    }

    @Test
    void fftUtilsRejectsNullArrays() {
        assertThrows(IllegalArgumentException.class,
            () -> FFTUtils.fft(null, new double[8], true));
        assertThrows(IllegalArgumentException.class,
            () -> FFTUtils.fft(new double[8], null, true));
        assertThrows(IllegalArgumentException.class,
            () -> FFTUtils.fft(null, true));
        assertThrows(IllegalArgumentException.class,
            () -> FFTUtils.fft(null));
    }

    @Test
    void detectPitchSpectralRejectsNullSpectrum() {
        assertThrows(IllegalArgumentException.class,
            () -> PitchDetectionUtils.detectPitchSpectral(null, 44100.0));
    }
}
