package com.fft.optimized;

import com.fft.core.FFT;
import com.fft.core.FFTResult;
import com.fft.factory.DefaultFFTFactory;

import java.util.Arrays;
import java.util.Random;

/**
 * EXPERIMENT ONLY. A/A test: the same implementation is timed against itself, through two
 * independent instances, to measure the noise floor of the in-process harness.
 * If the ratio spread is wider than the effects we test, those effects cannot be resolved.
 * Usage: AaNoiseBench [size ...]. Default: 1024 2048 4096 8192.
 */
public final class AaNoiseBench {

    private static final int WARMUP = 10_000;
    private static final int ROUNDS = 12;
    private static final int REPEATS = 3;

    public static void main(String[] args) {
        int[] sizes = args.length == 0
                ? new int[]{1024, 2048, 4096, 8192}
                : Arrays.stream(args).mapToInt(Integer::parseInt).toArray();
        DefaultFFTFactory factory = new DefaultFFTFactory();
        System.out.printf("A/A noise floor: warmup=%d, %d rounds, %d repeats per size%n", WARMUP, ROUNDS, REPEATS);
        for (int n : sizes) {
            Random random = new Random(1234L + n);
            double[] real = new double[n];
            double[] imag = new double[n];
            for (int i = 0; i < n; i++) {
                real[i] = random.nextDouble() - 0.5;
                imag[i] = random.nextDouble() - 0.5;
            }
            int batch = Math.max(8, (int) (300.0 * 8192 / n));
            for (int rep = 0; rep < REPEATS; rep++) {
                FFT a = factory.createFFT(n);
                FFT b = factory.createFFT(n);
                long sink = 0;
                for (int i = 0; i < WARMUP; i++) {
                    sink += a.transform(real, imag, true).getInterleavedResult().length;
                    sink += b.transform(real, imag, true).getInterleavedResult().length;
                }
                double[] aNs = new double[ROUNDS];
                double[] bNs = new double[ROUNDS];
                for (int r = 0; r < ROUNDS; r++) {
                    boolean aFirst = (r & 1) == 0;
                    for (int pass = 0; pass < 2; pass++) {
                        boolean runA = (pass == 0) == aFirst;
                        long t0 = System.nanoTime();
                        for (int k = 0; k < batch; k++) {
                            FFTResult out = runA ? a.transform(real, imag, true) : b.transform(real, imag, true);
                            sink += out.getInterleavedResult().length;
                        }
                        double perOp = (System.nanoTime() - t0) / (double) batch;
                        if (runA) {
                            aNs[r] = perOp;
                        } else {
                            bNs[r] = perOp;
                        }
                    }
                }
                System.out.printf("N=%-6d rep=%d  A best %9.2f us  B best %9.2f us  ratio best %.3f  ratio median %.3f%n",
                        n, rep, min(aNs) / 1000.0, min(bNs) / 1000.0,
                        min(aNs) / min(bNs), median(aNs) / median(bNs));
                if (sink == 42) {
                    System.out.println("sink");
                }
            }
        }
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
