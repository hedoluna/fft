package com.fft.resilience;

import com.fft.core.FFT;
import com.fft.core.FFTBase;
import com.fft.core.FFTResult;
import com.fft.factory.DefaultFFTFactory;
import com.fft.optimized.FFTOptimized1024;
import com.fft.optimized.FFTOptimized256;
import com.fft.optimized.FFTOptimized4096;
import com.fft.optimized.FFTOptimized64;
import com.fft.optimized.FFTOptimized8;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/**
 * Resilience tests verifying graceful handling of extreme/pathological inputs,
 * recovery from invalid arguments, and thread-safe factory mutations.
 */
@DisplayName("FFT Resilience Tests")
class FFTResilienceTest {

    private static final double EPSILON = 1e-9;

    private static FFT createOptimized(int size) {
        return switch (size) {
            case 8 -> new FFTOptimized8();
            case 64 -> new FFTOptimized64();
            case 256 -> new FFTOptimized256();
            case 1024 -> new FFTOptimized1024();
            case 4096 -> new FFTOptimized4096();
            default -> throw new IllegalArgumentException("Unexpected size: " + size);
        };
    }

    private static double[] validSignal(int size, long seed) {
        Random random = new Random(seed);
        double[] data = new double[size];
        for (int i = 0; i < size; i++) {
            data[i] = random.nextDouble() - 0.5;
        }
        return data;
    }

    @ParameterizedTest(name = "size={0}")
    @ValueSource(ints = {8, 64, 256, 1024, 4096})
    @DisplayName("ThreadLocal buffers and ZERO_IMAGINARY must not be poisoned by NaN or Infinity")
    void shouldNotPoisonSubsequentCallsAfterNaNOrInfinity(int size) {
        FFT fft = createOptimized(size);
        FFT reference = new FFTBase();

        double[] baselineInput = validSignal(size, 100 + size);
        FFTResult expected = reference.transform(baselineInput, true);

        // Feed NaN
        double[] nanInput = new double[size];
        nanInput[0] = Double.NaN;
        FFTResult nanResult = fft.transform(nanInput, true);
        assertThat(Double.isNaN(nanResult.getRealAt(0))).isTrue();

        // Feed +Infinity and -Infinity
        double[] infInput = new double[size];
        infInput[0] = Double.POSITIVE_INFINITY;
        infInput[size - 1] = Double.NEGATIVE_INFINITY;
        fft.transform(infInput, infInput.clone(), true);

        // Verify subsequent valid call on the same thread is completely clean
        FFTResult recovered = fft.transform(baselineInput, true);
        for (int i = 0; i < size; i++) {
            assertThat(recovered.getRealAt(i)).isCloseTo(expected.getRealAt(i), within(EPSILON));
            assertThat(recovered.getImaginaryAt(i)).isCloseTo(expected.getImaginaryAt(i), within(EPSILON));
        }
    }

    @ParameterizedTest(name = "size={0}")
    @ValueSource(ints = {8, 64, 256, 1024})
    @DisplayName("Should handle subnormals, very small, very large, and all-zero inputs without throwing")
    void shouldHandleExtremeMagnitudes(int size) {
        FFT fft = createOptimized(size);

        double[] subnormal = new double[size];
        subnormal[0] = Double.MIN_VALUE;
        FFTResult subRes = fft.transform(subnormal, true);
        assertThat(subRes.size()).isEqualTo(size);

        double[] tiny = new double[size];
        tiny[0] = 1e-100;
        FFTResult tinyRes = fft.transform(tiny, true);
        assertThat(tinyRes.getMagnitudeAt(0)).isGreaterThanOrEqualTo(0.0);

        double[] huge = new double[size];
        huge[0] = 1e100;
        FFTResult hugeRes = fft.transform(huge, true);
        assertThat(Double.isFinite(hugeRes.getMagnitudeAt(0))).isTrue();

        double[] zeros = new double[size];
        FFTResult zeroRes = fft.transform(zeros, true);
        assertThat(zeroRes.getMagnitudes()).containsOnly(0.0);
    }

    @Test
    @DisplayName("Should recover cleanly after invalid argument exceptions")
    void shouldRecoverAfterInvalidArguments() {
        FFT fft = new FFTOptimized256();
        double[] valid = validSignal(256, 7);

        assertThatThrownBy(() -> fft.transform(null, true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[256], null, true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[100], true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[256], new double[128], true))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> fft.transform(new double[0], true))
            .isInstanceOf(IllegalArgumentException.class);

        FFTResult ok = fft.transform(valid, true);
        assertThat(ok.size()).isEqualTo(256);
    }

    @Test
    @DisplayName("DefaultFFTFactory should remain resilient under concurrent register/unregister/createFFT")
    void factoryShouldBeResilientUnderConcurrentMutations() throws Exception {
        DefaultFFTFactory factory = new DefaultFFTFactory();
        int threads = 8;
        int iterations = 200;
        CountDownLatch start = new CountDownLatch(1);
        AtomicBoolean failed = new AtomicBoolean(false);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int tid = t;
                futures.add(pool.submit(() -> {
                    try {
                        start.await();
                        for (int i = 0; i < iterations; i++) {
                            if (tid % 4 == 0 && i % 10 == 0) {
                                factory.unregisterImplementations(256);
                                factory.registerImplementation(256, FFTOptimized256.class, FFTOptimized256::new, 25);
                            }
                            FFT fft = factory.createFFT(256);
                            assertThat(fft).isNotNull();
                            assertThat(fft.supportsSize(256)).isTrue();
                        }
                    } catch (Throwable ex) {
                        failed.set(true);
                        throw new RuntimeException(ex);
                    }
                }));
            }
            start.countDown();
            for (Future<?> f : futures) {
                f.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }

        assertThat(failed).isFalse();

        // Explicit fallback check when unregistered
        factory.unregisterImplementations(256);
        assertThat(factory.createFFT(256)).isInstanceOf(FFTBase.class);
        factory.registerImplementation(256, FFTOptimized256.class, FFTOptimized256::new, 25);
        assertThat(factory.createFFT(256)).isInstanceOf(FFTOptimized256.class);
    }
}
