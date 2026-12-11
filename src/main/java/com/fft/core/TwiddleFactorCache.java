package com.fft.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Cache for precomputed twiddle factors (complex exponentials) used in FFT computation.
 *
 * <p>The powers of two from 8 through 4096 use precomputed cosine and sine
 * values. Other positive powers of two compute these values on demand.
 * The precomputed tables are immutable after initialization.</p>
 *
 * <p>The cache's direction flag selects the negative sine for
 * {@code forward=true}. The FFT kernel's sign convention is documented by
 * {@link FFT#transform(double[], double[], boolean)}.</p>
 *
 * @author Claude Code (2025) - Based on profiling insights from PROFILING_RESULTS.md
 * @since 2.0
 */
public final class TwiddleFactorCache {

    /**
     * Precomputed twiddle factors for common FFT sizes.
     * Key: size (N), Value: TwiddleFactorTable for that size
     */
    private static final Map<Integer, TwiddleFactorTable> CACHE = new HashMap<>();

    /**
     * Common FFT sizes to precompute (powers of 2 from 8 to 4096).
     * These cover the most frequently used sizes in practice.
     */
    private static final int[] PRECOMPUTED_SIZES = {
        8, 16, 32, 64, 128, 256, 512, 1024, 2048, 4096
    };

    static {
        // Precompute twiddle factors for common sizes at class initialization
        for (int size : PRECOMPUTED_SIZES) {
            CACHE.put(size, new TwiddleFactorTable(size));
        }
    }

    /**
     * Gets cosine component of twiddle factor W_N^k for forward transform.
     *
     * @param n FFT size
     * @param k twiddle index (0 &le; k &lt; n)
     * @param forward true for forward transform, false for inverse
     * @return cos(±2πk/n) where sign depends on forward flag
     */
    public static double getCos(int n, int k, boolean forward) {
        if (!FFTMath.isPowerOfTwo(n)) {
            throw new IllegalArgumentException("Size must be a power of 2, got: " + n);
        }
        TwiddleFactorTable table = CACHE.get(n);
        if (table != null) {
            return table.getCos(k);
        }
        // Fallback to on-the-fly computation for uncommon sizes
        double arg = (forward ? -2.0 : 2.0) * Math.PI * k / n;
        return Math.cos(arg);
    }

    /**
     * Gets sine component of twiddle factor W_N^k for forward transform.
     *
     * @param n FFT size
     * @param k twiddle index (0 &le; k &lt; n)
     * @param forward true for forward transform, false for inverse
     * @return sin(±2πk/n) where sign depends on forward flag
     */
    public static double getSin(int n, int k, boolean forward) {
        if (!FFTMath.isPowerOfTwo(n)) {
            throw new IllegalArgumentException("Size must be a power of 2, got: " + n);
        }
        TwiddleFactorTable table = CACHE.get(n);
        if (table != null) {
            return forward ? table.getSin(k) : -table.getSin(k);
        }
        // Fallback to on-the-fly computation for uncommon sizes
        double arg = (forward ? -2.0 : 2.0) * Math.PI * k / n;
        return Math.sin(arg);
    }

    /**
     * Checks if twiddle factors for a given size are precomputed.
     *
     * @param n FFT size
     * @return true if precomputed, false if will fall back to on-the-fly
     */
    public static boolean isPrecomputed(int n) {
        return CACHE.containsKey(n);
    }

    /**
     * Gets memory usage statistics for the cache.
     *
     * @return string describing cache memory usage
     */
    public static String getCacheStats() {
        long totalEntries = CACHE.values().stream()
            .mapToLong(t -> t.size)
            .sum();
        long totalBytes = totalEntries * 16; // 2 doubles per twiddle factor

        return String.format("TwiddleFactorCache: %d sizes cached, %d twiddle factors, ~%.1f KB",
            CACHE.size(), totalEntries, totalBytes / 1024.0);
    }

    /**
     * Immutable table of precomputed twiddle factors for a specific FFT size.
     */
    private static final class TwiddleFactorTable {
        private final int size;
        private final double[] cosTable;
        private final double[] sinTable;

        /**
         * Constructs a twiddle factor table for the given FFT size.
         * Precomputes cos(2πk/n) and sin(2πk/n) for k = 0 to n-1.
         *
         * @param n FFT size (must be power of 2)
         */
        TwiddleFactorTable(int n) {
            this.size = n;
            this.cosTable = new double[n];
            this.sinTable = new double[n];

            // Precompute all twiddle factors for this size
            for (int k = 0; k < n; k++) {
                double arg = -2.0 * Math.PI * k / n;
                cosTable[k] = Math.cos(arg);
                sinTable[k] = Math.sin(arg);
            }
        }

        /**
         * Gets cosine component for twiddle factor k.
         *
         * @param k twiddle index (0 ≤ k < n)
         * @return cos(-2πk/n)
         */
        double getCos(int k) {
            return cosTable[k % size];
        }

        /**
         * Gets sine component for twiddle factor k.
         *
         * @param k twiddle index (0 ≤ k < n)
         * @return sin(-2πk/n)
         */
        double getSin(int k) {
            return sinTable[k % size];
        }
    }

    // Private constructor to prevent instantiation
    private TwiddleFactorCache() {
        throw new AssertionError("Utility class should not be instantiated");
    }
}
