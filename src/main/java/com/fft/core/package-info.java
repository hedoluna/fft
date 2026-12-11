/**
 * Transform contracts, complex results and the generic FFT.
 *
 * <p>{@link com.fft.core.FFTBase} accepts positive powers of two. It uses cached
 * twiddle factors and bit-reversal indices. {@link com.fft.core.FFTResult}
 * exposes scalar bin accessors and returns copies from bulk array accessors.
 * See {@link com.fft.core.FFT} for the sign and scaling of both directions.</p>
 */
package com.fft.core;
