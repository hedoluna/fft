/**
 * FFT selection, registration and implementation discovery.
 *
 * <p>{@link com.fft.factory.DefaultFFTFactory} selects the highest-priority
 * registered implementation for a requested size. Its generic fallback handles
 * other positive powers of two. The factory can accept sizes beyond its
 * enumerated list.</p>
 *
 * <p>{@link com.fft.factory.FFTImplementationDiscovery} scans configured
 * packages for classes marked with {@link com.fft.factory.FFTImplementation}.
 * Consumers may also register an implementation explicitly through
 * {@link com.fft.factory.FFTFactory}.</p>
 */
package com.fft.factory;
