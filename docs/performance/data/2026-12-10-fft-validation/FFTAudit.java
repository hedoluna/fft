import com.fft.core.*;
import com.fft.factory.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.apache.commons.math3.transform.*;

class FFTAudit {
    static final FastFourierTransformer REF = new FastFourierTransformer(DftNormalization.UNITARY);
    static final double LIMIT = 1e-8;
    static double compare(FFTResult result, Complex[] expected) {
        if (result.size() != expected.length) throw new AssertionError("Wrong number of bins");
        double max = 0;
        for (int k = 0; k < expected.length; k++) {
            double error = Math.hypot(result.getRealAt(k) - expected[k].getReal(),
                                      result.getImaginaryAt(k) - expected[k].getImaginary());
            if (!(error <= LIMIT)) throw new AssertionError("Bin " + k + ": " + error);
            max = Math.max(max, error);
        }
        return max;
    }
    static double dft(FFTResult result, Complex[] input, boolean forward) {
        int n = input.length;
        int[] sample = n <= 256 ? java.util.stream.IntStream.range(0,n).toArray()
            : new int[]{0, 1, 2, 3, 5, n/4, n/3, n/2-1, n/2, n/2+1, 2*n/3, n-5, n-3, n-2, n-1};
        double max = 0;
        for (int k : sample) {
            double[] real = new double[n], imag = new double[n];
            for (int j = 0; j < n; j++) {
                double angle = (forward ? 2 : -2) * Math.PI * (((long) j*k) % n) / n;
                double cos = Math.cos(angle), sin = Math.sin(angle);
                real[j] = input[j].getReal()*cos - input[j].getImaginary()*sin;
                imag[j] = input[j].getReal()*sin + input[j].getImaginary()*cos;
            }
            double error = Math.hypot(result.getRealAt(k) - Arrays.stream(real).sum()/Math.sqrt(n),
                                      result.getImaginaryAt(k) - Arrays.stream(imag).sum()/Math.sqrt(n));
            if (!(error <= 1e-10)) throw new AssertionError("DFT bin " + k + ": " + error);
            max = Math.max(max, error);
        }
        return max;
    }
    public static void main(String[] args) {
        var factory = new DefaultFFTFactory();
        System.out.println("Advertised: " + factory.getSupportedSizes());
        System.out.println("N,implementation,max_bin_error,max_round_trip_error,max_direct_dft_error");
        for (int n = 1; n <= 131072; n *= 2) {
            FFT selected = factory.createFFT(n);
            if (n >= 8 && n <= 65536 && !selected.getClass().getSimpleName().equals("FFTOptimized" + n)) {
                throw new AssertionError("Missing optimized selection at " + n);
            }
            for (FFT fft : selected instanceof FFTBase ? List.of(selected) : List.of(new FFTBase(), selected)) {
                double max = 0, roundTrip = 0, direct = 0;
                var random = new Random(20261210L + n);
                for (int signal = 0; signal < 5; signal++) {
                    double[] real = new double[n], imag = new double[n];
                    Complex[] input = new Complex[n];
                    for (int j = 0; j < n; j++) {
                        real[j] = switch (signal) {
                            case 0 -> j == n / 3 ? 1 : 0;
                            case 1 -> 0.75;
                            case 2 -> Math.cos(2 * Math.PI * 3 * j / n) + 0.25 * (j % 2 == 0 ? 1 : -1);
                            default -> random.nextDouble() * 2 - 1;
                        };
                        imag[j] = signal == 4 ? random.nextDouble() * 2 - 1 : 0;
                        input[j] = new Complex(real[j], imag[j]);
                    }
                    for (boolean forward : new boolean[]{true, false}) {
                        Complex[] expected = REF.transform(input, forward ? TransformType.INVERSE : TransformType.FORWARD);
                        FFTResult result = fft.transform(real, imag, forward);
                        max = Math.max(max, compare(result, expected));
                        direct = Math.max(direct, dft(result, input, forward));
                        roundTrip = Math.max(roundTrip, compare(fft.transform(result.getRealParts(), result.getImaginaryParts(), !forward), input));
                        if (signal < 4) {
                            max = Math.max(max, compare(fft.transform(real, forward), expected));
                            if (forward) max = Math.max(max, compare(fft.transform(real), expected));
                        }
                        for (int j = 0; j < n; j++) {
                            if (real[j] != input[j].getReal() || imag[j] != input[j].getImaginary()) {
                                throw new AssertionError("Input modified at " + j);
                            }
                        }
                    }
                }
                System.out.printf(Locale.ROOT, "%d,%s,%.3e,%.3e,%.3e%n", n, fft.getClass().getSimpleName(), max, roundTrip, direct);
            }
        }
    }
}

