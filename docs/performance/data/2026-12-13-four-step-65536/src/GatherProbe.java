package com.fft.optimized;

// Scratch probe, NOT part of the repo. Cost of gathering the leaf inputs into contiguous
// 8-element blocks (transpose of 8192 x 8), versus the strided leaf sweep it replaces.
public class GatherProbe {
    static final int N = 65536, L = 8192;
    static double sink;

    // Leaf b needs re[b + k*L] for k = 0..7. Naive: inner loop strides by L.
    static void naive(double[] src, double[] dst) {
        for (int b = 0; b < L; b++)
            for (int k = 0; k < 8; k++)
                dst[b * 8 + k] = src[b + k * L];
    }

    // Blocked: process 64 leaves at a time so each k-stream is read contiguously.
    static void blocked(double[] src, double[] dst) {
        final int BLK = 64;
        for (int b0 = 0; b0 < L; b0 += BLK)
            for (int k = 0; k < 8; k++) {
                int base = k * L + b0;
                for (int b = b0; b < b0 + BLK; b++)
                    dst[b * 8 + k] = src[base + (b - b0)];
            }
    }

    static long best(Runnable r, int reps) {
        long m = Long.MAX_VALUE;
        for (int i = 0; i < reps; i++) { long t = System.nanoTime(); r.run(); m = Math.min(m, System.nanoTime() - t); }
        return m;
    }

    public static void main(String[] args) {
        double[] re = new double[N], im = new double[N];
        double[] pr = new double[N], pi = new double[N], out = new double[N * 2];
        for (int i = 0; i < N; i++) { re[i] = Math.sin(i * 0.001); im[i] = Math.cos(i * 0.002); }

        Runnable strided = () -> { for (int b = 0; b < L; b++) FFTOptimized8.transformToInterleaved(re, im, b, L, true, out); };
        Runnable contigLeaves = () -> { for (int b = 0; b < L; b++) FFTOptimized8.transformToInterleaved(pr, pi, b * 8, 1, true, out); };
        Runnable gatherBlocked = () -> { blocked(re, pr); blocked(im, pi); };
        Runnable gatherNaive = () -> { naive(re, pr); naive(im, pi); };

        for (int w = 0; w < 5; w++) { strided.run(); contigLeaves.run(); gatherBlocked.run(); gatherNaive.run(); }
        long s = best(strided, 20), c = best(contigLeaves, 20), gb = best(gatherBlocked, 20), gn = best(gatherNaive, 20);
        sink += out[0] + pr[5] + pi[7];
        System.out.printf("strided leaves (now)        : %8.1f us%n", s / 1e3);
        System.out.printf("contiguous leaves           : %8.1f us%n", c / 1e3);
        System.out.printf("gather blocked (re+im)      : %8.1f us%n", gb / 1e3);
        System.out.printf("gather naive   (re+im)      : %8.1f us%n", gn / 1e3);
        System.out.printf("blocked gather + contig     : %8.1f us  vs strided %.1f us%n", (gb + c) / 1e3, s / 1e3);
        System.out.println("sink=" + sink);
    }
}
