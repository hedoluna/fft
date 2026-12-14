package com.fft.optimized;

import com.fft.core.FFT;

// Scratch probe, NOT part of the repo. For N = 8192, 16384, 65536: time the leaf sweep at the
// leaf stride the recursion uses (N/8), and the full optimized transform, in one JVM.
public class StrideProbeN {
    static double sink;

    static long bestSweep(double[] re, double[] im, double[] out, int n, int stride, int reps) {
        long best = Long.MAX_VALUE;
        int leaves = n / 8;
        for (int r = 0; r < reps; r++) {
            long t0 = System.nanoTime();
            if (stride == 1) {
                for (int b = 0; b < leaves; b++) FFTOptimized8.transformToInterleaved(re, im, b * 8, 1, true, out);
            } else {
                for (int b = 0; b < leaves; b++) FFTOptimized8.transformToInterleaved(re, im, b, stride, true, out);
            }
            best = Math.min(best, System.nanoTime() - t0);
            sink += out[0];
        }
        return best;
    }

    public static void main(String[] a) {
        for (int n : new int[]{Integer.parseInt(System.getProperty("n"))}) {
            double[] re = new double[n], im = new double[n], out = new double[16];
            java.util.Random r = new java.util.Random(n);
            for (int i = 0; i < n; i++) { re[i] = r.nextGaussian(); im[i] = r.nextGaussian(); }
            FFT t = FFTFactoryHolder.optimized(n);
            for (int w = 0; w < 5; w++) { bestSweep(re, im, out, n, n / 8, 3); t.transform(re, im, true); }
            long strided = bestSweep(re, im, out, n, n / 8, 30);
            long contig = bestSweep(re, im, out, n, 1, 30);
            long total = Long.MAX_VALUE;
            for (int k = 0; k < 30; k++) {
                long t0 = System.nanoTime();
                com.fft.core.FFTResult fr = t.transform(re, im, true); sink += fr.size();
                total = Math.min(total, System.nanoTime() - t0);
            }
            System.out.printf("N=%6d  leaves strided %8.1f us  contiguous %7.1f us  full transform %8.1f us  strided share %4.1f%%%n",
                    n, strided / 1e3, contig / 1e3, total / 1e3, 100.0 * strided / total);
        }
        System.out.println("sink=" + sink);
    }
}
