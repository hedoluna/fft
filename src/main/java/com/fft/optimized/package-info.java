/**
 * Dedicated FFTs for each power-of-two size from 8 through 65536.
 *
 * <p>{@link com.fft.optimized.FFTOptimized8} uses an unrolled kernel. Larger sizes
 * split the inputs into even and odd samples, transform each half with the
 * previous kernel and combine the results with precomputed twiddle factors.
 * The default factory discovers these implementations and selects by size
 * and priority.</p>
 *
 * @see com.fft.core.FFT For transform direction and normalization
 * @see com.fft.factory.DefaultFFTFactory For implementation selection
 */
package com.fft.optimized;
