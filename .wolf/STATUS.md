# Status â€” fft

Maintenance state as of December 11, 2026. Start with the [documentation index](../DOCUMENTATION_INDEX.md) for user and contributor guides.

- Java 17 FFT library built with Maven. CI tests on Java 17 and 21.
- The factory selects dedicated implementations for powers of two from 8 through 65536.
- Benchmark data, logs, the numerical audit source and SHA-256 checksums are in the [December evidence archive](../docs/performance/data/2026-12-10-fft-validation/README.md).

The December 11 Windows and Java 17 verification recorded 754 unit tests passed, one skipped, eight integration tests passed and all coverage gates met. The [large FFT memory profile](../docs/performance/data/2026-12-10-large-fft-memory/README.md) includes the four-worker follow-up with longer warmup.

The OpenWolf 2.5.3 hook runtime is included in the repository. Claude Code uses project-relative hook paths. Anatomy and cron state are generated per checkout.

From the repository root, run `mvn verify` for tests and coverage or `mvn javadoc:javadoc` for the API reference. See the [JMH guide](../docs/testing/JMH_BENCHMARKING_GUIDE.md) for benchmarks.
