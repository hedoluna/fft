package com.fft.optimized;

import com.fft.core.FFTResult;

/**
 * EXPERIMENT ONLY. Not registered with the factory and not part of src/main.
 *
 * <p>8192-point transform as a single radix-4 decimation over four 2048-point
 * sub-transforms (the existing {@link FFTOptimized2048} kernel, called with
 * stride*4). One combine pass replaces the two radix-2 levels of the current
 * {@link FFTOptimized8192} recursion (8192 -> 4096 -> 2048).
 *
 * <p>Sign convention matches the library: the twiddle for exponent m is
 * {@code cos - i*sign*sin} with {@code sign = -1} for forward.
 * Scale: each 2048 sub-transform carries 1/sqrt(2048); the combine uses 1/2,
 * so the total is 1/sqrt(8192), the same normalization as the library.
 */
final class Radix4Prototype8192 {

    static final int SIZE = 8192;
    static final int QUARTER = 2048;
    private static final double COMBINE_SCALE = 0.5;

    private static final double[] COS = new double[SIZE];
    private static final double[] SIN = new double[SIZE];

    static {
        for (int m = 0; m < SIZE; m++) {
            double angle = 2.0 * Math.PI * m / SIZE;
            COS[m] = Math.cos(angle);
            SIN[m] = Math.sin(angle);
        }
    }

    // Four interleaved 2048-point sub-results per thread.
    private static final ThreadLocal<double[][]> SUB =
        ThreadLocal.withInitial(() -> new double[4][QUARTER * 2]);

    private Radix4Prototype8192() {
    }

    static FFTResult transform(double[] real, double[] imaginary, boolean forward) {
        if (real == null || imaginary == null) {
            throw new IllegalArgumentException("Real and imaginary arrays cannot be null");
        }
        if (real.length != SIZE || imaginary.length != SIZE) {
            throw new IllegalArgumentException("Arrays must be of length " + SIZE);
        }
        double[] result = new double[SIZE * 2];
        double[][] sub = SUB.get();
        for (int j = 0; j < 4; j++) {
            FFTOptimized2048.transformToInterleaved(real, imaginary, j, 4, forward, sub[j]);
        }
        combine(sub, forward, result);
        return FFTResult.fromTrustedArray(result);
    }

    /**
     * X[k + q*QUARTER] = sum_j W^{jk} Y_j[k] * (-i*sign)^{jq}, where Y_j is the
     * 2048-point transform of x[4m + j].
     */
    private static void combine(double[][] sub, boolean forward, double[] result) {
        double sign = forward ? -1.0 : 1.0;
        // The 4-point roots: T1 = (0, c), T2 = -1, T3 = (0, -c), with c = -sign.
        // Written out so no per-k arrays or index tables are needed.
        double c = -sign;
        double[] s0 = sub[0];
        double[] s1 = sub[1];
        double[] s2 = sub[2];
        double[] s3 = sub[3];

        for (int k = 0; k < QUARTER; k++) {
            int m1 = k;
            int m2 = 2 * k;
            int m3 = 3 * k;

            // a_j = W^{jk} * Y_j[k], with W^m = cos(m) - i*sign*sin(m)
            double a0r = s0[2 * k];
            double a0i = s0[2 * k + 1];

            double w1r = COS[m1];
            double w1i = -sign * SIN[m1];
            double y1r = s1[2 * k];
            double y1i = s1[2 * k + 1];
            double a1r = w1r * y1r - w1i * y1i;
            double a1i = w1r * y1i + w1i * y1r;

            double w2r = COS[m2];
            double w2i = -sign * SIN[m2];
            double y2r = s2[2 * k];
            double y2i = s2[2 * k + 1];
            double a2r = w2r * y2r - w2i * y2i;
            double a2i = w2r * y2i + w2i * y2r;

            double w3r = COS[m3];
            double w3i = -sign * SIN[m3];
            double y3r = s3[2 * k];
            double y3i = s3[2 * k + 1];
            double a3r = w3r * y3r - w3i * y3i;
            double a3i = w3r * y3i + w3i * y3r;

            // 4-point DFT over (a0..a3) with the roots above.
            // (0, t) * (x + iy) = (-t*y) + i(t*x)
            // X0 = a0 + a1 + a2 + a3
            // X1 = a0 + a1*T1 - a2 + a3*T3
            // X2 = a0 - a1 + a2 - a3
            // X3 = a0 + a1*T3 - a2 + a3*T1
            double t1a1r = -c * a1i;
            double t1a1i = c * a1r;
            double t1a3r = -c * a3i;
            double t1a3i = c * a3r;
            double t3a1r = c * a1i;
            double t3a1i = -c * a1r;
            double t3a3r = c * a3i;
            double t3a3i = -c * a3r;

            int base0 = k << 1;
            int base1 = (k + QUARTER) << 1;
            int base2 = (k + 2 * QUARTER) << 1;
            int base3 = (k + 3 * QUARTER) << 1;

            result[base0] = (a0r + a1r + a2r + a3r) * COMBINE_SCALE;
            result[base0 + 1] = (a0i + a1i + a2i + a3i) * COMBINE_SCALE;

            result[base1] = (a0r + t1a1r - a2r + t3a3r) * COMBINE_SCALE;
            result[base1 + 1] = (a0i + t1a1i - a2i + t3a3i) * COMBINE_SCALE;

            result[base2] = (a0r - a1r + a2r - a3r) * COMBINE_SCALE;
            result[base2 + 1] = (a0i - a1i + a2i - a3i) * COMBINE_SCALE;

            result[base3] = (a0r + t3a1r - a2r + t1a3r) * COMBINE_SCALE;
            result[base3 + 1] = (a0i + t3a1i - a2i + t1a3i) * COMBINE_SCALE;
        }
    }
}
