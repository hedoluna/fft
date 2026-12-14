package com.fft.optimized;

import com.fft.core.FFTBase;
import com.fft.core.FFTResult;

public class FourStepTime {
    static double sink;
    static long bestOf(Runnable r, int batches, int iters) {
        long best = Long.MAX_VALUE;
        for (int b = 0; b < batches; b++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < iters; i++) r.run();
            best = Math.min(best, (System.nanoTime() - t0) / iters);
        }
        return best;
    }
    public static void main(String[] a) {
        int N = 65536;
        java.util.Random rnd = new java.util.Random(7);
        double[] re = new double[N], im = new double[N];
        for (int i = 0; i < N; i++) { re[i] = rnd.nextGaussian(); im[i] = rnd.nextGaussian(); }
        FFTBase base = new FFTBase();
        FFTOptimized65536 cur = new FFTOptimized65536();
        Runnable rb = () -> { FFTResult r = base.transform(re, im, true); sink += r.getRealParts()[1]; };
        Runnable rc = () -> { FFTResult r = cur.transform(re, im, true); sink += r.getRealParts()[1]; };
        Runnable rp = () -> { double[] o = FourStep65536.transform(re, im, true, 1); sink += o[2]; };
        for (int w = 0; w < 3; w++) { rb.run(); rc.run(); rp.run(); }
        for (int round = 1; round <= 3; round++) {
            long tb = bestOf(rb, 8, 20), tc = bestOf(rc, 8, 20), tp = bestOf(rp, 8, 20);
            System.out.printf("round %d: FFTBase %8.1f us | current 65536 %8.1f us | four-step %8.1f us | four-step vs current %.2fx%n",
                    round, tb / 1e3, tc / 1e3, tp / 1e3, (double) tc / tp);
        }
        System.out.println("sink=" + sink);
    }
}
