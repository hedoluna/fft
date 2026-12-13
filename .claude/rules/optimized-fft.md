---
paths:
  - "src/main/java/com/fft/optimized/**"
  - "src/main/java/com/fft/core/**"
  - "src/main/java/com/fft/factory/**"
  - "src/test/java/com/fft/optimized/**"
  - "src/test/java/com/fft/core/**"
  - "src/test/java/com/fft/factory/**"
---

# Optimized FFT implementations

- `FFTBase` is the reference implementation and the correctness baseline. Check any change to an optimized implementation against it.
- Profile before you optimize. Do not add manual optimizations without profiling data.
- Document each optimization with TDD: RED (failing test), GREEN (passing), REFACTOR.
- Verify correctness before you measure performance. A faster result that is wrong is a regression.
- Use property-based tests (Parseval, energy conservation) for numerical changes.
- Future optimizations should be measured in the production context, not only in isolated benchmarks.

## Adding an implementation

1. Implement the FFT interface.
2. Annotate it: `@FFTImplementation(size=X, priority=Y, description="...", characteristics={...})`.
3. Place it in `com.fft.optimized`. It is auto-discovered, with no manual registration.
4. Add a test class in `src/test/java/com/fft/optimized/`.
5. Verify with `mvn test -Dtest=YourNewTest`, then run `mvn clean test` before committing.

## Changing core interfaces

- Keep backward compatibility with the legacy `FFTUtils` API.
- `FFTResult` must stay immutable.
- Update both unit and integration tests.
- Run the full suite: `mvn clean test`.

## Benchmarking

- Use the JMH guide: `docs/testing/JMH_BENCHMARKING_GUIDE.md`. Use at least 10,000 warmup iterations for optimized code.
- Check which implementation is selected with `FFTUtils.getImplementationInfo(n)` before comparing timings.
- Latest per-size numbers: `docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md`.
- Before any optimization work, read `docs/performance/OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md`. It records optimizations that were already tried and rejected, such as the butterfly change in `docs/performance/PHASE_3_BUTTERFLY_OPTIMIZATION_REPORT.md` (+67% isolated, -5% in production, rejected).

## Structure of the optimized sizes

- `FFTOptimized8` uses complete loop unrolling.
- `FFTOptimized16` is a radix-2 split of two `FFTOptimized8` blocks.
- `FFTOptimized32` to `FFTOptimized65536` are dedicated radix-2 implementations. Each size is two halves of the previous size plus a twiddle combine.
- `OptimizedFFTFramework` is deprecated. Do not build on it.
