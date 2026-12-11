/**
 * FFT convenience methods, audio processing and frequency conversion.
 *
 * <p>{@link com.fft.utils.FFTUtils} routes transforms through the factory and
 * provides padding helpers. {@link com.fft.utils.PitchDetectionUtils} provides
 * spectral and YIN pitch estimation. Its hybrid method starts with spectral
 * estimation and uses YIN to cross-check the result or as a fallback.
 * {@link com.fft.utils.AudioProcessingUtils} handles sample conversion, windowing
 * and other audio preprocessing.</p>
 */
package com.fft.utils;
