package com.fft.optimized;

import com.fft.core.FFTResult;

/**
 * EXPERIMENT ONLY. Not registered with the factory and not part of src/main.
 *
 * <p>Generalises {@link Radix4Prototype8192} to any N = 4*M where M is a size with
 * a dedicated kernel (8 through 16384): N = 32 through 65536. One radix-4 decimation
 * over four M-point sub-transforms, called with stride*4.
 *
 * <p>Sign convention and scale are the same as the library: twiddle for exponent m is
 * {@code cos - i*sign*sin}, sign = -1 for forward; each sub-transform carries 1/sqrt(M),
 * the combine uses 1/2, total 1/sqrt(N).
 */
final class Radix4Generic {

    static final int MAX_N = 65536;
    static final int MAX_M = MAX_N / 4;

    // One table for the largest size; a size-N twiddle W_N^m is entry m * (MAX_N / N).
    private static final double[] COS = new double[MAX_N];
    private static final double[] SIN = new double[MAX_N];

    static {
        for (int i = 0; i < MAX_N; i++) {
            double angle = 2.0 * Math.PI * i / MAX_N;
            COS[i] = Math.cos(angle);
            SIN[i] = Math.sin(angle);
        }
    }

    // Four interleaved sub-results per thread, large enough for any supported M.
    private static final ThreadLocal<double[][]> SUB =
        ThreadLocal.withInitial(() -> new double[4][2 * MAX_M]);

    private Radix4Generic() {
    }

    static boolean supports(int n) {
        return n >= 32 && n <= MAX_N && Integer.bitCount(n) == 1;
    }

    static FFTResult transform(double[] real, double[] imaginary, boolean forward) {
        if (real == null || imaginary == null) {
            throw new IllegalArgumentException("Real and imaginary arrays cannot be null");
        }
        int n = real.length;
        if (imaginary.length != n || !supports(n)) {
            throw new IllegalArgumentException("Unsupported length " + n);
        }
        int m = n / 4;
        double[] result = new double[n * 2];
        double[][] sub = SUB.get();
        for (int j = 0; j < 4; j++) {
            subTransform(m, real, imaginary, j, 4, forward, sub[j]);
        }
        combine(n, m, sub, forward, result);
        return FFTResult.fromTrustedArray(result);
    }

    private static void subTransform(int m, double[] re, double[] im, int offset, int stride,
                                     boolean forward, double[] out) {
        switch (m) {
            case 8 -> FFTOptimized8.transformToInterleaved(re, im, offset, stride, forward, out);
            case 16 -> FFTOptimized16.transformToInterleaved(re, im, offset, stride, forward, out);
            case 32 -> FFTOptimized32.transformToInterleaved(re, im, offset, stride, forward, out);
            case 64 -> FFTOptimized64.transformToInterleaved(re, im, offset, stride, forward, out);
            case 128 -> FFTOptimized128.transformToInterleaved(re, im, offset, stride, forward, out);
            case 256 -> FFTOptimized256.transformToInterleaved(re, im, offset, stride, forward, out);
            case 512 -> FFTOptimized512.transformToInterleaved(re, im, offset, stride, forward, out);
            case 1024 -> FFTOptimized1024.transformToInterleaved(re, im, offset, stride, forward, out);
            case 2048 -> FFTOptimized2048.transformToInterleaved(re, im, offset, stride, forward, out);
            case 4096 -> FFTOptimized4096.transformToInterleaved(re, im, offset, stride, forward, out);
            case 8192 -> FFTOptimized8192.transformToInterleaved(re, im, offset, stride, forward, out);
            case 16384 -> FFTOptimized16384.transformToInterleaved(re, im, offset, stride, forward, out);
            default -> throw new IllegalArgumentException("No kernel for sub-size " + m);
        }
    }

    /**
     * X[k + q*M] = sum_j W_N^{jk} Y_j[k] * (-i*sign)^{jq}, with Y_j the M-point transform
     * of x[4p + j]. The 4-point roots are T1 = (0, c), T2 = -1, T3 = (0, -c), c = -sign.
     */
    private static void combine(int n, int m, double[][] sub, boolean forward, double[] result) {
        double sign = forward ? -1.0 : 1.0;
        double c = -sign;
        int step = MAX_N / n;
        double[] s0 = sub[0];
        double[] s1 = sub[1];
        double[] s2 = sub[2];
        double[] s3 = sub[3];
        double scale = 0.5;

        for (int k = 0; k < m; k++) {
            int i1 = k * step;
            int i2 = 2 * k * step;
            int i3 = 3 * k * step;

            double a0r = s0[2 * k];
            double a0i = s0[2 * k + 1];

            double w1r = COS[i1];
            double w1i = -sign * SIN[i1];
            double y1r = s1[2 * k];
            double y1i = s1[2 * k + 1];
            double a1r = w1r * y1r - w1i * y1i;
            double a1i = w1r * y1i + w1i * y1r;

            double w2r = COS[i2];
            double w2i = -sign * SIN[i2];
            double y2r = s2[2 * k];
            double y2i = s2[2 * k + 1];
            double a2r = w2r * y2r - w2i * y2i;
            double a2i = w2r * y2i + w2i * y2r;

            double w3r = COS[i3];
            double w3i = -sign * SIN[i3];
            double y3r = s3[2 * k];
            double y3i = s3[2 * k + 1];
            double a3r = w3r * y3r - w3i * y3i;
            double a3i = w3r * y3i + w3i * y3r;

            // (0, t) * (x + iy) = (-t*y) + i(t*x)
            double t1a1r = -c * a1i;
            double t1a1i = c * a1r;
            double t1a3r = -c * a3i;
            double t1a3i = c * a3r;
            double t3a1r = c * a1i;
            double t3a1i = -c * a1r;
            double t3a3r = c * a3i;
            double t3a3i = -c * a3r;

            int base0 = k << 1;
            int base1 = (k + m) << 1;
            int base2 = (k + 2 * m) << 1;
            int base3 = (k + 3 * m) << 1;

            result[base0] = (a0r + a1r + a2r + a3r) * scale;
            result[base0 + 1] = (a0i + a1i + a2i + a3i) * scale;

            result[base1] = (a0r + t1a1r - a2r + t3a3r) * scale;
            result[base1 + 1] = (a0i + t1a1i - a2i + t3a3i) * scale;

            result[base2] = (a0r - a1r + a2r - a3r) * scale;
            result[base2 + 1] = (a0i - a1i + a2i - a3i) * scale;

            result[base3] = (a0r + t3a1r - a2r + t1a3r) * scale;
            result[base3 + 1] = (a0i + t3a1i - a2i + t1a3i) * scale;
        }
    }
}
