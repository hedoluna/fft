package com.fft.optimized;

import com.fft.core.FFTResult;

import java.util.Arrays;
import java.util.Random;

/**
 * EXPERIMENT ONLY. In-process best-of-batches timing, not JMH.
 * Run with the compiled test classes on the classpath.
 */
public final class Radix4Prototype8192Bench {

    private static final int N = 8192;
    private static final int WARMUP = 10_000;
    private static final int ROUNDS = 12;
    private static final int BATCH = 300;

    public static void main(String[] args) {
        Random random = new Random(1234L);
        double[] real = new double[N];
        double[] imag = new double[N];
        for (int i = 0; i < N; i++) {
            real[i] = random.nextDouble() - 0.5;
            imag[i] = random.nextDouble() - 0.5;
        }
        FFTOptimized8192 current = new FFTOptimized8192();

        // Warm-up, interleaved so both see the same JIT state.
        long sink = 0;
        for (int i = 0; i < WARMUP; i++) {
            sink += current.transform(real, imag, true).getInterleavedResult().length;
            sink += Radix4Prototype8192.transform(real, imag, true).getInterleavedResult().length;
        }

        double[] currentNs = new double[ROUNDS];
        double[] protoNs = new double[ROUNDS];
        for (int r = 0; r < ROUNDS; r++) {
            boolean protoFirst = (r & 1) == 0;
            for (int pass = 0; pass < 2; pass++) {
                boolean runProto = (pass == 0) == protoFirst;
                long t0 = System.nanoTime();
                for (int b = 0; b < BATCH; b++) {
                    FFTResult out = runProto
                            ? Radix4Prototype8192.transform(real, imag, true)
                            : current.transform(real, imag, true);
                    sink += out.getInterleavedResult().length;
                }
                double perOp = (System.nanoTime() - t0) / (double) BATCH;
                if (runProto) {
                    protoNs[r] = perOp;
                } else {
                    currentNs[r] = perOp;
                }
            }
        }

        System.out.printf("N=%d, warmup=%d per implementation, %d rounds x %d calls%n",
                N, WARMUP, ROUNDS, BATCH);
        report("FFTOptimized8192 (current)", currentNs);
        report("Radix4Prototype8192", protoNs);
        System.out.printf("ratio (current / prototype), best-of: %.3f%n", min(currentNs) / min(protoNs));
        System.out.printf("ratio (current / prototype), median:  %.3f%n", median(currentNs) / median(protoNs));
        System.out.println("sink=" + sink);
    }

    private static void report(String name, double[] ns) {
        System.out.printf("%-28s best %9.1f us/op   median %9.1f us/op%n",
                name, min(ns) / 1000.0, median(ns) / 1000.0);
    }

    private static double min(double[] a) {
        double m = Double.MAX_VALUE;
        for (double v : a) {
            m = Math.min(m, v);
        }
        return m;
    }

    private static double median(double[] a) {
        double[] c = a.clone();
        Arrays.sort(c);
        return c[c.length / 2];
    }
}
