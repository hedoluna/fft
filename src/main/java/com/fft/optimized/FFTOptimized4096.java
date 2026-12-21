package com.fft.optimized;

import com.fft.core.FFT;
import com.fft.core.FFTResult;
import com.fft.factory.FFTImplementation;

/**
 * Optimized FFT implementation for 4096-element arrays.
 *
 * <p>This implementation decomposes the 4096-point transform into two 2048-point
 * transforms, reusing the optimized FFTOptimized2048 path and combining the sub-results
 * with precomputed FFT4096 twiddle factors. Each sub-transform applies a
 * 1/sqrt(2048) scale, so the combine step applies the remaining 1/sqrt(2)
 * to reach the library-wide 1/sqrt(4096) normalization.</p>
 */
@FFTImplementation(
    size = 4096,
    priority = 5,
    description = "Optimized with FFTOptimized2048 decomposition for size 4096",
    characteristics = {"fftoptimized2048-decomposition", "precomputed-twiddles", "size-4096"}
)
public class FFTOptimized4096 implements FFT {

    private static final int SIZE = 4096;
    private static final int HALF_SIZE = 2048;
    private static final double COMBINE_SCALE = 1.0 / Math.sqrt(2.0);
    // Used only by exact instances: subclasses may override transform and mutate its input.
    private static final double[] ZERO_IMAGINARY = new double[SIZE];

    private static final double[] W4096_COS = new double[HALF_SIZE];
    private static final double[] W4096_SIN = new double[HALF_SIZE];

    static {
        for (int k = 0; k < HALF_SIZE; k++) {
            double angle = 2.0 * Math.PI * k / SIZE;
            W4096_COS[k] = Math.cos(angle);
            W4096_SIN[k] = Math.sin(angle);
        }
    }

    private static final ThreadLocal<double[]> EVEN_BUFFER =
        ThreadLocal.withInitial(() -> new double[HALF_SIZE * 2]);

    private static final ThreadLocal<double[]> ODD_BUFFER =
        ThreadLocal.withInitial(() -> new double[HALF_SIZE * 2]);

    @Override
    public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
        if (real == null || imaginary == null) {
            throw new IllegalArgumentException("Real and imaginary arrays cannot be null");
        }
        if (real.length != SIZE || imaginary.length != SIZE) {
            throw new IllegalArgumentException("Arrays must be of length " + SIZE);
        }
        double[] result = new double[SIZE * 2];
        transformToInterleaved(real, imaginary, 0, 1, forward, result);
        return FFTResult.fromTrustedArray(result);
    }

    /**
     * Computes the 4096-point transform of strided input, writing interleaved
     * results contiguously into {@code result} (length {@code SIZE * 2}).
     * Package-private for composition by larger sizes.
     */
    static void transformToInterleaved(
            double[] real,
            double[] imaginary,
            int offset,
            int stride,
            boolean forward,
            double[] result) {
        double[] even = EVEN_BUFFER.get();
        double[] odd = ODD_BUFFER.get();

        FFTOptimized2048.transformToInterleaved(real, imaginary, offset, stride * 2, forward, even);
        FFTOptimized2048.transformToInterleaved(real, imaginary, offset + stride, stride * 2, forward, odd);

        double sign = forward ? -1.0 : 1.0;

        for (int k = 0; k < HALF_SIZE; k++) {
            int sourceIndex = k << 1;
            double evenReal = even[sourceIndex];
            double evenImag = even[sourceIndex + 1];
            double oddReal = odd[sourceIndex];
            double oddImag = odd[sourceIndex + 1];
            double tReal = W4096_COS[k] * oddReal + sign * W4096_SIN[k] * oddImag;
            double tImag = W4096_COS[k] * oddImag - sign * W4096_SIN[k] * oddReal;

            int lowerIndex = (k + HALF_SIZE) << 1;
            result[sourceIndex] = (evenReal + tReal) * COMBINE_SCALE;
            result[sourceIndex + 1] = (evenImag + tImag) * COMBINE_SCALE;
            result[lowerIndex] = (evenReal - tReal) * COMBINE_SCALE;
            result[lowerIndex + 1] = (evenImag - tImag) * COMBINE_SCALE;
        }
    }

    @Override
    public FFTResult transform(double[] real, boolean forward) {
        return transform(real, getClass() == FFTOptimized4096.class ? ZERO_IMAGINARY : new double[SIZE], forward);
    }

    @Override
    public int getSupportedSize() {
        return SIZE;
    }

    @Override
    public boolean supportsSize(int size) {
        return size == SIZE;
    }

    @Override
    public String getDescription() {
        return "Optimized FFT implementation (size 4096 via FFTOptimized2048 decomposition)";
    }
}
