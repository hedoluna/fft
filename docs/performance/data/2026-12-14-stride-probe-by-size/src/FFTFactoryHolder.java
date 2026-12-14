package com.fft.optimized;

import com.fft.core.FFT;

// Scratch helper: picks the dedicated implementation for a size without touching the repo.
final class FFTFactoryHolder {
    static FFT optimized(int n) {
        switch (n) {
            case 8192: return new FFTOptimized8192();
            case 16384: return new FFTOptimized16384();
            case 65536: return new FFTOptimized65536();
            default: throw new IllegalArgumentException("size " + n);
        }
    }
}
