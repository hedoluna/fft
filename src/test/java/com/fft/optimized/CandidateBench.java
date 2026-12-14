package com.fft.optimized;

import com.fft.core.FFT;
import com.fft.core.FFTResult;
import com.fft.factory.DefaultFFTFactory;

import java.util.Arrays;
import java.util.Random;

/**
 * EXPERIMENT ONLY. Replicated A/B: current factory implementation (A) against one candidate (B),
 * interleaved, REPEATS independent repeats per size, each with the full warm-up.
 * Usage: CandidateBench radix4|workspace [size ...]. Default sizes: 1024 2048 4096 8192.
 */
public final class CandidateBench {

    private static final int WARMUP = 10_000;
    private static final int ROUNDS = 12;
    private static final int REPEATS = Integer.getInteger("repeats", 3);

    public static void main(String[] args) {
        String candidate = args[0];
        int[] sizes = args.length == 1
                ? new int[]{1024, 2048, 4096, 8192}
                : Arrays.stream(args, 1, args.length).mapToInt(Integer::parseInt).toArray();
        DefaultFFTFactory factory = new DefaultFFTFactory();
        WorkspaceRadix2 workspace = new WorkspaceRadix2();
        System.out.printf("candidate=%s warmup=%d rounds=%d repeats=%d%n", candidate, WARMUP, ROUNDS, REPEATS);
        for (int n : sizes) {
            Random random = new Random(1234L + n);
            double[] real = new double[n];
            double[] imag = new double[n];
            for (int i = 0; i < n; i++) {
                real[i] = random.nextDouble() - 0.5;
                imag[i] = random.nextDouble() - 0.5;
            }
            int batch = Math.max(8, (int) (300.0 * 8192 / n));
            FFT a = factory.createFFT(n);
            for (int rep = 0; rep < REPEATS; rep++) {
                long sink = 0;
                for (int i = 0; i < WARMUP; i++) {
                    sink += a.transform(real, imag, true).getInterleavedResult().length;
                    sink += candidate(candidate, real, imag, workspace).getInterleavedResult().length;
                }
                double[] aNs = new double[ROUNDS];
                double[] bNs = new double[ROUNDS];
                for (int r = 0; r < ROUNDS; r++) {
                    boolean aFirst = (r & 1) == 0;
                    for (int pass = 0; pass < 2; pass++) {
                        boolean runA = (pass == 0) == aFirst;
                        long t0 = System.nanoTime();
                        for (int k = 0; k < batch; k++) {
                            FFTResult out = runA
                                    ? a.transform(real, imag, true)
                                    : candidate(candidate, real, imag, workspace);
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
                System.out.printf("N=%-6d rep=%d  current best %9.2f us  candidate best %9.2f us  ratio best %.3f  ratio median %.3f%n",
                        n, rep, min(aNs) / 1000.0, min(bNs) / 1000.0,
                        min(aNs) / min(bNs), median(aNs) / median(bNs));
                if (sink == 42) {
                    System.out.println("sink");
                }
            }
        }
    }

    private static FFTResult candidate(String name, double[] real, double[] imag, WorkspaceRadix2 workspace) {
        return switch (name) {
            case "radix4" -> Radix4Generic.transform(real, imag, true);
            case "workspace" -> workspace.transform(real, imag, true);
            default -> throw new IllegalArgumentException("unknown candidate " + name);
        };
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
