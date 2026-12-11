/**
 * Java FFTs, implementation selection and audio analysis.
 *
 * <p>Use {@link com.fft.utils.FFTUtils} for a one-off transform or
 * {@link com.fft.factory.DefaultFFTFactory} to choose and reuse an implementation.
 * The {@link com.fft.core.FFT} interface defines transform direction and normalization.
 * {@link com.fft.core.FFTResult} provides access to the complex bins and derived spectra.</p>
 */
package com.fft;
