package com.fft.optimized;

import com.fft.core.FFT;
import com.fft.core.FFTResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Random;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@DisplayName("FFTOptimized real-input ZERO_IMAGINARY safety tests")
class FFTOptimizedRealOverloadTest {

    private static final double EPSILON = 1e-9;

    static Stream<Object[]> allOptimizedImplementations() {
        return Stream.of(
            new Object[]{8, (Supplier<FFT>) FFTOptimized8::new, (Supplier<FFT>) () -> new FFTOptimized8() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{16, (Supplier<FFT>) FFTOptimized16::new, (Supplier<FFT>) () -> new FFTOptimized16() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{32, (Supplier<FFT>) FFTOptimized32::new, (Supplier<FFT>) () -> new FFTOptimized32() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{64, (Supplier<FFT>) FFTOptimized64::new, (Supplier<FFT>) () -> new FFTOptimized64() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{128, (Supplier<FFT>) FFTOptimized128::new, (Supplier<FFT>) () -> new FFTOptimized128() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{256, (Supplier<FFT>) FFTOptimized256::new, (Supplier<FFT>) () -> new FFTOptimized256() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{512, (Supplier<FFT>) FFTOptimized512::new, (Supplier<FFT>) () -> new FFTOptimized512() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{1024, (Supplier<FFT>) FFTOptimized1024::new, (Supplier<FFT>) () -> new FFTOptimized1024() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{2048, (Supplier<FFT>) FFTOptimized2048::new, (Supplier<FFT>) () -> new FFTOptimized2048() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{4096, (Supplier<FFT>) FFTOptimized4096::new, (Supplier<FFT>) () -> new FFTOptimized4096() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{8192, (Supplier<FFT>) FFTOptimized8192::new, (Supplier<FFT>) () -> new FFTOptimized8192() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{16384, (Supplier<FFT>) FFTOptimized16384::new, (Supplier<FFT>) () -> new FFTOptimized16384() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{32768, (Supplier<FFT>) FFTOptimized32768::new, (Supplier<FFT>) () -> new FFTOptimized32768() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }},
            new Object[]{65536, (Supplier<FFT>) FFTOptimized65536::new, (Supplier<FFT>) () -> new FFTOptimized65536() {
                @Override
                public FFTResult transform(double[] real, double[] imaginary, boolean forward) {
                    assertThat(imaginary).containsOnly(0.0);
                    imaginary[0] = 123.0;
                    return super.transform(real, imaginary, forward);
                }
            }}
        );
    }

    @ParameterizedTest(name = "size={0}")
    @MethodSource("allOptimizedImplementations")
    void realOverloadMatchesZeroImaginaryForForwardAndInverse(int size, Supplier<FFT> factory, Supplier<FFT> subclassFactory) {
        FFT fft = factory.get();
        double[] real = new double[size];
        Random random = new Random(42 + size);
        for (int i = 0; i < size; i++) {
            real[i] = random.nextDouble() - 0.5;
        }
        for (boolean forward : new boolean[]{true, false}) {
            FFTResult twoArg = fft.transform(real, forward);
            FFTResult threeArg = fft.transform(real, new double[size], forward);
            for (int i = 0; i < size; i++) {
                assertThat(twoArg.getRealAt(i)).isCloseTo(threeArg.getRealAt(i), within(EPSILON));
                assertThat(twoArg.getImaginaryAt(i)).isCloseTo(threeArg.getImaginaryAt(i), within(EPSILON));
            }
        }
    }

    @ParameterizedTest(name = "size={0}")
    @MethodSource("allOptimizedImplementations")
    void realOverloadProtectsZeroBufferFromMutatingSubclass(int size, Supplier<FFT> factory, Supplier<FFT> subclassFactory) {
        FFT subclass = subclassFactory.get();
        subclass.transform(new double[size], true);
        subclass.transform(new double[size], false);

        FFT exact = factory.get();
        assertThat(exact.transform(new double[size], true).getMagnitudes()).containsOnly(0.0);
    }
}
