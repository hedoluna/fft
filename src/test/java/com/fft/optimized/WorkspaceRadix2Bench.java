package com.fft.optimized;

import com.fft.core.FFT;
import com.fft.core.FFTResult;
import com.fft.factory.DefaultFFTFactory;

import java.util.Arrays;
import java.util.Random;

/**
 * EXPERIMENT ONLY. In-process best-of-batches timing, not JMH.
 * Usage: WorkspaceRadix2Bench [size ...]. Default: 1024 2048 4096 8192 16384.
 */
public final class WorkspaceRadix2Bench {

    private static final int WARMUP = 10_000;
    private static final int ROUNDS = 12;

    public static void main(String[] args) {
        int[] sizes = args.length == 0
                ? new int[]{1024, 2048, 4096, 8192, 16384}
                : Arrays.stream(args).mapToInt(Integer::parseInt).toArray();
        DefaultFFTFactory factory = new DefaultFFTFactory();
        WorkspaceRadix2 proto = new WorkspaceRadix2();
        System.out.printf("warmup=%d per implementation, %d rounds, best-of-batches, not JMH%n", WARMUP, ROUNDS);
        for (int n : sizes) {
            Random random = new Random(1234L + n);
            double[] real = new double[n];
            double[] imag = new double[n];
            for (int i = 0; i < n; i++) {
                real[i] = random.nextDouble() - 0.5;
                imag[i] = random.nextDouble() - 0.5;
            }
            FFT current = factory.createFFT(n);
            int batch = Math.max(8, (int) (300.0 * 8192 / n));

            long sink = 0;
            for (int i = 0; i < WARMUP; i++) {
                sink += current.transform(real, imag, true).getInterleavedResult().length;
                sink += proto.transform(real, imag, true).getInterleavedResult().length;
            }

            double[] curNs = new double[ROUNDS];
            double[] protoNs = new double[ROUNDS];
            for (int r = 0; r < ROUNDS; r++) {
                boolean protoFirst = (r & 1) == 0;
                for (int pass = 0; pass < 2; pass++) {
                    boolean runProto = (pass == 0) == protoFirst;
                    long t0 = System.nanoTime();
                    for (int b = 0; b < batch; b++) {
                        FFTResult out = runProto
                                ? proto.transform(real, imag, true)
                                : current.transform(real, imag, true);
                        sink += out.getInterleavedResult().length;
                    }
                    double perOp = (System.nanoTime() - t0) / (double) batch;
                    if (runProto) {
                        protoNs[r] = perOp;
                    } else {
                        curNs[r] = perOp;
                    }
                }
            }
            System.out.printf("N=%-6d batch=%-5d current %10.2f us/op best %10.2f median | workspace %10.2f us/op best %10.2f median | ratio best %.3f median %.3f%n",
                    n, batch,
                    min(curNs) / 1000.0, median(curNs) / 1000.0,
                    min(protoNs) / 1000.0, median(protoNs) / 1000.0,
                    min(curNs) / min(protoNs), median(curNs) / median(protoNs));
            if (sink == 42) {
                System.out.println("sink");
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
