package com.fft.optimized;

import com.fft.core.FFTBase;
import com.fft.core.FFTResult;

public class FourStepCheck {
    public static void main(String[] a) {
        int N = 65536;
        java.util.Random rnd = new java.util.Random(42);
        double[] re = new double[N], im = new double[N];
        for (int i = 0; i < N; i++) { re[i] = rnd.nextGaussian(); im[i] = rnd.nextGaussian(); }
        FFTBase ref = new FFTBase();
        for (boolean fwd : new boolean[]{true, false}) {
            FFTResult r = ref.transform(re.clone(), im.clone(), fwd);
            double[] rr = r.getRealParts(), ri = r.getImaginaryParts();
            for (int sgn : new int[]{1, -1}) {
                double[] o = FourStep65536.transform(re, im, fwd, sgn);
                double maxErr = 0, maxRef = 0;
                for (int f = 0; f < N; f++) {
                    maxErr = Math.max(maxErr, Math.hypot(o[2*f] - rr[f], o[2*f+1] - ri[f]));
                    maxRef = Math.max(maxRef, Math.hypot(rr[f], ri[f]));
                }
                System.out.printf("forward=%-5b twSign=%+d  maxAbsErr=%.3e  (max|X|=%.3f)%n", fwd, sgn, maxErr, maxRef);
            }
        }
    }
}
