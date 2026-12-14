package com.fft.optimized;

import com.fft.core.FFTResult;

/**
 * EXPERIMENT ONLY. Not registered and not part of src/main.
 *
 * <p>Same radix-2 recursion as the dedicated sizes, with leaves of 8 points from
 * {@link FFTOptimized8}. The difference is where scratch buffers come from: one
 * workspace per depth, fetched from a ThreadLocal once per top-level call, instead of
 * two ThreadLocal lookups at every recursion node.
 *
 * <p>Each level combines with 1/sqrt(2), as the dedicated classes do; the 8-point leaf
 * already carries its own normalisation.
 */
final class WorkspaceRadix2 {

    private static final int MAX_N = 16384;
    private static final int MAX_DEPTH = 12;
    private static final double LEVEL_SCALE = 1.0 / Math.sqrt(2.0);

    // Twiddle table for the largest size. W_n^k is entry k * (MAX_N / n).
    private static final double[] COS = new double[MAX_N];
    private static final double[] SIN = new double[MAX_N];

    static {
        for (int i = 0; i < MAX_N; i++) {
            double angle = 2.0 * Math.PI * i / MAX_N;
            COS[i] = Math.cos(angle);
            SIN[i] = Math.sin(angle);
        }
    }

    private final ThreadLocal<double[][][]> workspace =
        ThreadLocal.withInitial(WorkspaceRadix2::allocateWorkspace);

    private static double[][][] allocateWorkspace() {
        // ws[d][0], ws[d][1]: the even and odd child results at depth d, each of length MAX_N >> d.
        double[][][] ws = new double[MAX_DEPTH][2][];
        for (int d = 0; d < MAX_DEPTH; d++) {
            int len = MAX_N >> d;
            ws[d][0] = new double[len];
            ws[d][1] = new double[len];
        }
        return ws;
    }

    FFTResult transform(double[] real, double[] imaginary, boolean forward) {
        if (real == null || imaginary == null) {
            throw new IllegalArgumentException("Real and imaginary arrays cannot be null");
        }
        int n = real.length;
        if (imaginary.length != n || n < 8 || n > MAX_N || Integer.bitCount(n) != 1) {
            throw new IllegalArgumentException("Unsupported length " + n);
        }
        double[] result = new double[2 * n];
        recurse(real, imaginary, 0, 1, n, forward, result, 0, workspace.get());
        return FFTResult.fromTrustedArray(result);
    }

    private static void recurse(double[] re, double[] im, int offset, int stride, int n,
                                boolean forward, double[] out, int depth, double[][][] ws) {
        if (n == 8) {
            FFTOptimized8.transformToInterleaved(re, im, offset, stride, forward, out);
            return;
        }
        int half = n >> 1;
        double[] even = ws[depth][0];
        double[] odd = ws[depth][1];
        recurse(re, im, offset, stride * 2, half, forward, even, depth + 1, ws);
        recurse(re, im, offset + stride, stride * 2, half, forward, odd, depth + 1, ws);
        combine(n, half, even, odd, forward, out);
    }

    private static void combine(int n, int half, double[] even, double[] odd,
                                boolean forward, double[] out) {
        double sign = forward ? -1.0 : 1.0;
        int step = MAX_N / n;
        for (int k = 0; k < half; k++) {
            int idx = k * step;
            double wr = COS[idx];
            double wi = SIN[idx];
            int s = k << 1;
            double oR = odd[s];
            double oI = odd[s + 1];
            double tR = wr * oR + sign * wi * oI;
            double tI = wr * oI - sign * wi * oR;
            double eR = even[s];
            double eI = even[s + 1];
            int lower = (k + half) << 1;
            out[s] = (eR + tR) * LEVEL_SCALE;
            out[s + 1] = (eI + tI) * LEVEL_SCALE;
            out[lower] = (eR - tR) * LEVEL_SCALE;
            out[lower + 1] = (eI - tI) * LEVEL_SCALE;
        }
    }
}
