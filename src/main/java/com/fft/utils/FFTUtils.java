package com.fft.utils;

import com.fft.core.FFT;
import com.fft.core.FFTResult;
import com.fft.factory.DefaultFFTFactory;
import com.fft.factory.FFTFactory;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * FFT Utility Class - Comprehensive helper methods and automatic implementation selection.
 * 
 * <p>This utility class provides a convenient interface to the FFT library with automatic
 * selection of the most appropriate optimized implementation based on input size. It also
 * includes helper methods for common signal processing tasks, data manipulation, and
 * result extraction.</p>
 * 
 * <h2>Key Features:</h2>
 * <ul>
 * <li><b>Automatic Implementation Selection:</b> Chooses the fastest available FFT implementation</li>
 * <li><b>Convenient Wrapper Methods:</b> Simplified interfaces for common use cases</li>
 * <li><b>Signal Generation:</b> Tools for creating test signals with known frequency content</li>
 * <li><b>Result Processing:</b> Extract magnitude, phase, and component arrays from FFT results</li>
 * <li><b>Input Validation:</b> Comprehensive error checking and helpful error messages</li>
 * <li><b>Zero Padding:</b> Automatic extension of signals to power-of-2 lengths</li>
 * </ul>
 * 
 * <h2>Usage Examples:</h2>
 * <pre>{@code
 * // Simple FFT with automatic implementation selection
 * double[] signal = {1, 2, 3, 4, 5, 6, 7, 8};
 * FFTResult result = FFTUtils.fft(signal);
 * double[] magnitudes = result.getMagnitudes();
 * 
 * // Signal analysis
 * double[] testSignal = FFTUtils.generateTestSignal(1024, 1000.0, 
 *                                                   new double[]{50, 120}, 
 *                                                   new double[]{1.0, 0.5});
 * FFTResult spectrum = FFTUtils.fft(testSignal);
 * 
 * // Handle arbitrary-length signals
 * double[] arbitrarySignal = new double[300]; // Not power of 2
 * double[] paddedSignal = FFTUtils.zeroPadToPowerOfTwo(arbitrarySignal);
 * FFTResult result = FFTUtils.fft(paddedSignal);
 * }</pre>
 * 
 * @author Engine AI Assistant (comprehensive implementation, 2025)
 * @since 2.0.0
 * @see FFTFactory for implementation selection details
 * @see FFTResult for result processing methods
 */
public class FFTUtils {

    private static volatile FFTFactory DEFAULT_FACTORY;
    private static final java.util.Random RANDOM = new java.util.Random(42);

    /**
     * Returns the default {@link FFTFactory} instance.
     *
     * <p>The factory is lazily created on first access using double-checked
     * locking and reused for subsequent calls.</p>
     */
    private static FFTFactory getDefaultFactory() {
        FFTFactory factory = DEFAULT_FACTORY;
        if (factory == null) {
            synchronized (FFTUtils.class) {
                factory = DEFAULT_FACTORY;
                if (factory == null) {
                    DEFAULT_FACTORY = factory = new DefaultFFTFactory();
                }
            }
        }
        return factory;
    }
    
    /**
     * Performs FFT using the most appropriate implementation for the given size.
     * Automatically selects optimized versions when available.
     * 
     * @param inputReal real part of input (must be power of 2 length)
     * @param inputImag imaginary part of input (must be power of 2 length)
     * @param forward true for forward transform, false for inverse
     * @return FFT result containing the transformed data
     * @throws IllegalArgumentException if either array is null, lengths differ, or the length is not a positive power of two
     */
    public static FFTResult fft(double[] inputReal, double[] inputImag, boolean forward) {
        if (inputReal == null || inputImag == null) {
            throw new IllegalArgumentException("Input arrays must not be null");
        }
        if (inputReal.length != inputImag.length) {
            throw new IllegalArgumentException("Real and imaginary arrays must have same length");
        }
        
        if (!isPowerOfTwo(inputReal.length)) {
            throw new IllegalArgumentException("Array length must be a power of 2");
        }
        
        FFT fft = getDefaultFactory().createFFT(inputReal.length);
        return fft.transform(inputReal, inputImag, forward);
    }
    
    /**
     * Performs FFT on real-valued input (imaginary part assumed to be zero).
     * 
     * @param inputReal real-valued input array
     * @param forward true for forward transform, false for inverse
     * @return FFT result containing the transformed data
     * @throws IllegalArgumentException if input is null or its length is not a positive power of two
     */
    public static FFTResult fft(double[] inputReal, boolean forward) {
        if (inputReal == null) {
            throw new IllegalArgumentException("Input array must not be null");
        }
        if (!isPowerOfTwo(inputReal.length)) {
            throw new IllegalArgumentException("Array length must be a power of 2");
        }
        
        FFT fft = getDefaultFactory().createFFT(inputReal.length);
        return fft.transform(inputReal, forward);
    }
    
    /**
     * Performs forward FFT on real-valued input.
     * 
     * @param inputReal real-valued input array
     * @return FFT result containing the transformed data
     * @throws IllegalArgumentException if input is null or its length is not a positive power of two
     */
    public static FFTResult fft(double[] inputReal) {
        return fft(inputReal, true);
    }
    
    /**
     * Samples in a batch from which {@link #fftBatch(double[][], boolean)} uses
     * the common fork/join pool. Below it, handing work to other threads tends
     * to cost more than it saves.
     */
    static final int PARALLEL_BATCH_SAMPLES = 1 << 14;

    /**
     * Transforms many real-valued frames, for example the windows of a signal.
     *
     * <p>Results are identical to calling {@link #fft(double[], boolean)} on each
     * frame and keep the order of the input. Large batches are spread over the
     * common fork/join pool; small ones run on the calling thread.</p>
     *
     * @param frames real-valued frames, each with a power-of-two length
     * @param forward true for forward transform, false for inverse
     * @return one result per frame
     * @throws IllegalArgumentException if the batch or a frame is null, or a
     *         length is not a positive power of two; nothing is transformed then
     */
    public static FFTResult[] fftBatch(double[][] frames, boolean forward) {
        if (frames == null) {
            throw new IllegalArgumentException("Frames must not be null");
        }
        long samples = 0;
        for (double[] frame : frames) {
            if (frame == null || !isPowerOfTwo(frame.length)) {
                throw new IllegalArgumentException("Every frame must have a power of 2 length");
            }
            samples += frame.length;
        }

        IntStream indices = IntStream.range(0, frames.length);
        if (runsInParallel(frames.length, samples)) {
            indices = indices.parallel();
        }
        return indices.mapToObj(i -> fft(frames[i], forward)).toArray(FFTResult[]::new);
    }

    static boolean runsInParallel(int frames, long samples) {
        return frames > 1 && samples >= PARALLEL_BATCH_SAMPLES;
    }

    /**
     * Generates a sum of sinusoids.
     *
     * @param size number of output samples
     * @param sampleRate sample rate in hertz
     * @param frequencies sinusoid frequencies in hertz
     * @param amplitudes amplitude for each frequency
     * @return the generated samples
     * @throws IllegalArgumentException if the frequency and amplitude counts differ
     */
    public static double[] generateTestSignal(int size, double sampleRate, 
                                            double[] frequencies, double[] amplitudes) {
        if (frequencies.length != amplitudes.length) {
            throw new IllegalArgumentException("Frequencies and amplitudes arrays must have the same length");
        }
        
        double[] signal = new double[size];
        double dt = 1.0 / sampleRate;
        
        for (int i = 0; i < size; i++) {
            double t = i * dt;
            for (int j = 0; j < frequencies.length; j++) {
                signal[i] += amplitudes[j] * Math.sin(2 * Math.PI * frequencies[j] * t);
            }
        }
        return signal;
    }
    
    /**
     * Generates a simple sine wave test signal.
     * 
     * @param size size of the signal
     * @param frequency frequency of the sine wave
     * @param sampleRate sampling rate in Hz
     * @return generated sine wave signal
     */
    public static double[] generateSineWave(int size, double frequency, double sampleRate) {
        return generateTestSignal(size, sampleRate, new double[]{frequency}, new double[]{1.0});
    }
    
    /**
     * Generates a test signal of a named predefined type for testing purposes.
     *
     * @param size size of the signal
     * @param type type of signal ("impulse", "dc", "sine", "cosine", "mixed", "random")
     * @return generated signal
     */
    public static double[] generateTypedSignal(int size, String type) {
        if (size < 0) {
            throw new IllegalArgumentException("Signal size must not be negative, got: " + size);
        }
        double[] signal = new double[size];
        
        switch (type.toLowerCase(Locale.ROOT)) {
            case "impulse":
                if (size > 0) signal[0] = 1.0;
                break;
                
            case "dc":
                for (int i = 0; i < size; i++) {
                    signal[i] = 1.0;
                }
                break;
                
            case "sine":
                for (int i = 0; i < size; i++) {
                    signal[i] = Math.sin(2.0 * Math.PI * 5 * i / size); // 5 cycles
                }
                break;
                
            case "cosine":
                for (int i = 0; i < size; i++) {
                    signal[i] = Math.cos(2.0 * Math.PI * 3 * i / size); // 3 cycles
                }
                break;
                
            case "mixed":
                for (int i = 0; i < size; i++) {
                    signal[i] = Math.sin(2.0 * Math.PI * 5 * i / size) + 
                               0.5 * Math.cos(2.0 * Math.PI * 10 * i / size) +
                               0.25 * Math.sin(2.0 * Math.PI * 15 * i / size);
                }
                break;
                
            case "random":
                for (int i = 0; i < size; i++) {
                    signal[i] = RANDOM.nextGaussian();
                }
                break;
                
            default:
                throw new IllegalArgumentException("Unknown signal type: " + type);
        }
        
        return signal;
    }
    
    /**
     * Checks if a number is a power of 2.
     *
     * @param n the number to check
     * @return true if n is a power of 2, false otherwise
     * @see com.fft.core.FFTMath#isPowerOfTwo(int)
     */
    public static boolean isPowerOfTwo(int n) {
        return com.fft.core.FFTMath.isPowerOfTwo(n);
    }
    
    /**
     * Finds the next power of 2 greater than or equal to n.
     * 
     * @param n the input number
     * @return the smallest power of two greater than or equal to n, or 1 for nonpositive n
     * @throws IllegalArgumentException if n exceeds 2^30
     */
    public static int nextPowerOfTwo(int n) {
        if (n <= 0) return 1;
        // Bit-twiddling overflows to Integer.MIN_VALUE for n > 2^30 (largest
        // representable power of two); fail loudly instead of returning garbage.
        if (n > (1 << 30)) {
            throw new IllegalArgumentException(
                "nextPowerOfTwo overflows int for n=" + n + " (max supported: " + (1 << 30) + ")");
        }
        n--;
        n |= n >> 1;
        n |= n >> 2;
        n |= n >> 4;
        n |= n >> 8;
        n |= n >> 16;
        return n + 1;
    }
    
    /**
     * Returns a new array with its length rounded up to a power of two.
     * The input samples are copied and any additional elements are zero.
     * 
     * @param input the input array
     * @return the padded copy, or one zero for an empty input
     * @throws NullPointerException if input is null
     */
    public static double[] zeroPadToPowerOfTwo(double[] input) {
        int newSize = nextPowerOfTwo(input.length);
        double[] padded = new double[newSize];
        System.arraycopy(input, 0, padded, 0, input.length);
        return padded;
    }
    
    /**
     * Returns information about which FFT implementation would be used for a given size.
     * 
     * @param size the array size
     * @return string describing the implementation that would be used
     */
    public static String getImplementationInfo(int size) {
        return getDefaultFactory().getImplementationInfo(size);
    }
    
    /**
     * Returns a list of all sizes supported by the default factory.
     * 
     * @return list of supported sizes
     */
    public static java.util.List<Integer> getSupportedSizes() {
        return getDefaultFactory().getSupportedSizes();
    }
    
    /**
     * Creates a custom FFT factory instance.
     * 
     * @return new DefaultFFTFactory instance
     */
    public static FFTFactory createFactory() {
        return new DefaultFFTFactory();
    }
    
    // Legacy compatibility methods that return double[] arrays
    
    /**
     * Legacy method: Performs FFT and returns interleaved result array.
     * 
     * @deprecated Use {@link #fft(double[], double[], boolean)} which returns FFTResult
     * @param inputReal real part of input
     * @param inputImag imaginary part of input
     * @param direct true for forward transform, false for inverse
     * @return interleaved result array [real0, imag0, real1, imag1, ...]
     */
    @Deprecated
    public static double[] fftLegacy(double[] inputReal, double[] inputImag, boolean direct) {
        FFTResult result = fft(inputReal, inputImag, direct);
        return result.getInterleavedResult();
    }
    
    /**
     * Legacy method: Extracts real parts from interleaved FFT result.
     * 
     * @deprecated Use FFTResult.getRealParts() instead
     * @param fftResult interleaved real/imaginary result from FFT
     * @return array containing only the real parts
     */
    @Deprecated
    public static double[] getRealParts(double[] fftResult) {
        return new FFTResult(fftResult).getRealParts();
    }
    
    /**
     * Legacy method: Extracts imaginary parts from interleaved FFT result.
     * 
     * @deprecated Use FFTResult.getImaginaryParts() instead
     * @param fftResult interleaved real/imaginary result from FFT
     * @return array containing only the imaginary parts
     */
    @Deprecated
    public static double[] getImagParts(double[] fftResult) {
        return new FFTResult(fftResult).getImaginaryParts();
    }
    
    /**
     * Legacy method: Computes magnitudes from interleaved FFT result.
     * 
     * @deprecated Use FFTResult.getMagnitudes() instead
     * @param fftResult interleaved real/imaginary result from FFT
     * @return array containing the magnitudes
     */
    @Deprecated
    public static double[] getMagnitudes(double[] fftResult) {
        return new FFTResult(fftResult).getMagnitudes();
    }
    
    /**
     * Legacy method: Computes phases from interleaved FFT result.
     * 
     * @deprecated Use FFTResult.getPhases() instead
     * @param fftResult interleaved real/imaginary result from FFT
     * @return array containing the phase angles in radians
     */
    @Deprecated
    public static double[] getPhases(double[] fftResult) {
        return new FFTResult(fftResult).getPhases();
    }
}
