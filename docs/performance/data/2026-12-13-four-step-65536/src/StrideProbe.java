package com.fft.optimized;

// Scratch probe, NOT part of the repo. Times the 8-point leaf kernel on the same
// 65536-element buffer with contiguous (stride 1) and large-stride access patterns.
public class StrideProbe {
    static final int N = 65536;
    static double sink;

    static long run(double[] re, double[] im, double[] out, int stride, int leaves, int reps) {
        long best = Long.MAX_VALUE;
        for (int r = 0; r < reps; r++) {
            long t0 = System.nanoTime();
            for (int b = 0; b < leaves; b++) {
                // Offsets cover all N elements exactly once per sweep: offset = b for stride-1 case.
                int offset = (b * 8) % N;
                FFTOptimized8.transformToInterleaved(re, im, offset, stride, true, out);
            }
            long dt = System.nanoTime() - t0;
            best = Math.min(best, dt);
            sink += out[0];
        }
        return best;
    }

    public static void main(String[] args) {
        double[] re = new double[N], im = new double[N], out = new double[N * 2];
        for (int i = 0; i < N; i++) { re[i] = Math.sin(i * 0.001); im[i] = Math.cos(i * 0.002); }
        // Each leaf reads 8 elements at offset+k*stride, so the batch must stay inside the array:
        // use stride 1 (contiguous) and stride 8192 (the top-level stride of 65536 = 8 * 8192).
        int leavesContig = N / 8;               // 8192 leaves, offsets 0,8,16,... contiguous
        for (int w = 0; w < 3; w++) { run(re, im, out, 1, leavesContig, 1); }
        long contig = run(re, im, out, 1, leavesContig, 15);
        // Strided: the 8192 leaves all sweep offset 0..8191 with stride 8192 (same element count).
        long strided = Long.MAX_VALUE;
        for (int r = 0; r < 15; r++) {
            long t0 = System.nanoTime();
            for (int b = 0; b < 8192; b++) {
                FFTOptimized8.transformToInterleaved(re, im, b, 8192, true, out);
            }
            strided = Math.min(strided, System.nanoTime() - t0);
        }
        System.out.printf("contiguous leaves: %.1f us/sweep%n", contig / 1000.0);
        System.out.printf("strided leaves   : %.1f us/sweep%n", strided / 1000.0);
        System.out.printf("ratio strided/contiguous = %.2f%n", (double) strided / contig);
        System.out.println("sink=" + sink);
    }
}
