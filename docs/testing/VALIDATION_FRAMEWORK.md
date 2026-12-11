# FFT validation framework

`FFTValidationFramework` is a test helper in `src/test/java`. Use it to compare an implementation's final, normalized output with `FFTBase` and retain intermediate snapshots for debugging. Use an independent DFT or FFT reference when validating the shared sign and normalization conventions. [December 2026 audit](../performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md)

## Validate a transform

Add the following example to a test source set. Both directions use the same comparison workflow.

```java
import com.fft.core.FFTResult;
import com.fft.optimized.FFTOptimized8;
import com.fft.validation.FFTValidationFramework;

public class FFTValidationExample {
    public static void main(String[] args) {
        double[] real = {1, 2, 3, 4, 5, 6, 7, 8};
        double[] imaginary = new double[real.length];
        FFTValidationFramework validator = new FFTValidationFramework(real.length, 1e-10);
        validator.setInput(real, imaginary, true);

        FFTResult result = new FFTOptimized8().transform(real, imaginary, true);
        validator.captureStage("FINAL", result.getRealParts(), result.getImaginaryParts());

        FFTValidationFramework.ValidationReport report = validator.validate();
        if (!report.isValid()) {
            throw new AssertionError(report.getDetailedReport());
        }
    }
}
```

## Read a report

- `setInput(real, imaginary, forward)` and `captureStage(name, real, imaginary)` copy their arrays. Each array must have the length given to the constructor.
- `validate()` compares only the **last capture**, using an absolute tolerance on each real and imaginary component. Earlier captures appear in the detailed report as diagnostic snapshots. Capture the final values after ordering and normalization.
- Validation fails when no final output was captured or when the comparison yields a non-finite error. The tolerance must be finite and nonnegative.
- Call `reset()` before reusing a validator for another input.

Run `mvn test -Dtest=FFTValidationFrameworkTest` to exercise the helper, including comparisons and error reports. [Test cases](../../src/test/java/com/fft/validation/FFTValidationFrameworkTest.java) · [Framework source](../../src/test/java/com/fft/validation/FFTValidationFramework.java)
