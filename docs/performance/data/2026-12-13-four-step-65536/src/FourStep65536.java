package com.fft.optimized;

// Scratch prototype, NOT part of the repo.
// N = 65536 = 8 * 8192 (four-step). All strided moves are done in 64-element blocks so each
// block fits in L1: gather of leaf inputs, leaf output, extraction per m, output scatter.
public final class FourStep65536 {
    static final int N = 65536, N1 = 8, N2 = 8192, BLK = 64;
    static final double[] TW_COS = new double[N], TW_SIN = new double[N];
    static {
        for (int t = 0; t < N; t++) {
            double ang = 2.0 * Math.PI * t / N;
            TW_COS[t] = Math.cos(ang);
            TW_SIN[t] = Math.sin(ang);
        }
    }

    public static double[] transform(double[] re, double[] im, boolean forward, int twSign) {
        // 1. Gather (blocked): Q[c*8 + k] = x[c + k*N2]
        double[] qr = new double[N], qi = new double[N];
        for (int c0 = 0; c0 < N2; c0 += BLK)
            for (int k = 0; k < N1; k++) {
                int src = c0 + k * N2;
                for (int c = c0; c < c0 + BLK; c++) {
                    qr[c * N1 + k] = re[src + (c - c0)];
                    qi[c * N1 + k] = im[src + (c - c0)];
                }
            }
        // 2. Leaves: Y[c*8 + m] = 8-point DFT of block c (contiguous writes, natural layout)
        double[] yr = new double[N], yi = new double[N];
        double[] leaf = new double[2 * N1];
        for (int c = 0; c < N2; c++) {
            FFTOptimized8.transformToInterleaved(qr, qi, c * N1, 1, forward, leaf);
            System.arraycopy(leaf, 0, yr, 0, 0); // no-op, keeps leaf layout explicit below
            for (int m = 0; m < N1; m++) {
                yr[c * N1 + m] = leaf[2 * m];
                yi[c * N1 + m] = leaf[2 * m + 1];
            }
        }
        // 3. Twiddles: Y[c*8+m] *= W_N^(c*m); table index (c*m) mod N (N is a power of two)
        for (int c = 0; c < N2; c++)
            for (int m = 0; m < N1; m++) {
                int t = (c * m) & (N - 1);
                double wr = TW_COS[t], wi = twSign * TW_SIN[t];
                int idx = c * N1 + m;
                double a = yr[idx], b = yi[idx];
                yr[idx] = a * wr - b * wi;
                yi[idx] = a * wi + b * wr;
            }
        // 4. Extract per m (blocked over c), eight 8192-point transforms, blocked scatter.
        double[] result = new double[2 * N];
        double[] zr = new double[N2], zi = new double[N2], sub = new double[2 * N2];
        for (int m = 0; m < N1; m++) {
            for (int c0 = 0; c0 < N2; c0 += BLK)
                for (int c = c0; c < c0 + BLK; c++) {
                    zr[c] = yr[c * N1 + m];
                    zi[c] = yi[c * N1 + m];
                }
            FFTOptimized8192.transformToInterleaved(zr, zi, 0, 1, forward, sub);
            for (int g0 = 0; g0 < N2; g0 += BLK)
                for (int g = g0; g < g0 + BLK; g++) {
                    int f = m + N1 * g;
                    result[2 * f] = sub[2 * g];
                    result[2 * f + 1] = sub[2 * g + 1];
                }
        }
        return result;
    }
}
