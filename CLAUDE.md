# OpenWolf

@.wolf/OPENWOLF.md

This project uses OpenWolf for context management. Read and follow .wolf/OPENWOLF.md every session. Check .wolf/cerebrum.md before generating code. Check .wolf/anatomy.md before reading files.


# CLAUDE.md

Java FFT library. Overview: [README](README.md). API, demos, tests and benchmark results: [documentation index](DOCUMENTATION_INDEX.md). Usage manual: [USER_GUIDE](USER_GUIDE.md).

Path-scoped rules in `.claude/rules/` add detail only when you work on that area:
- `optimized-fft.md`: `com.fft.optimized`, `com.fft.core`, `com.fft.factory`
- `audio-pitch.md`: demos, pitch detection, Parsons code, accuracy tests

## Requirements

- Java 17+ (the code uses Java 17 features; CI also runs Java 21)
- Maven 3.6.3+
- Windows 11 is the current dev environment; Linux/Mac work too

**Maven on this machine:** `mvn` is not on PATH. Use `C:\dev\tools\apache-maven-3.9.16\bin\mvn.cmd`, or add that `bin` folder to PATH.

## Commands

```bash
mvn clean compile test                       # full build + unit tests (run before committing)
mvn test -Dtest=FFTBaseTest                  # one class
mvn test -Dtest=FFTBaseTest#testForwardInverseCycle   # one method
mvn test -Dtest="*Optimized*Test"            # pattern
mvn verify                                   # unit + integration tests + JaCoCo + SpotBugs gates
mvn clean test                               # coverage report: target/site/jacoco/index.html
mvn package
```

Benchmarks use the helper scripts, not `mvn exec:java` (resource loading fails there):

```bash
.\run-jmh-benchmarks.bat FFT8     # Windows (recommended)
./run-jmh-benchmarks.sh FFT8      # Linux/Mac
mvn test -Dtest=FFTPerformanceBenchmarkTest   # quick, less rigorous; 5+ minutes
```

Demo entry points: see `audio-pitch.md`.

## Do not / always

**Do not:**
- Modify an optimized implementation without validating it against `FFTBase`
- Use `mvn exec:java` for JMH benchmarks
- Trust benchmarks run with fewer than 10,000 warmup iterations on optimized code
- Add manual optimizations before profiling
- Skip the `FFTBase` validation when you change core algorithms

**Always:**
- Run `mvn clean test` before committing
- Verify correctness before measuring performance
- Update tests when you add an optimized implementation
- Read `docs/performance/OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md` before optimization work

## Process safety

- **Never kill Node processes.** One may be Claude Code itself. Before killing any process, check its details.
- On Windows, use Task Manager or `taskkill /F /PID <pid>`, and only for a PID you have verified.

## Git

- Stage specific files (`git add <files>`) rather than `git add .`.
- `.wolf/cron-state.json` is OpenWolf state and shows as modified during normal work. Do not include it in a feature commit unless you mean to.
- Before starting: `git fetch && git pull`, then `git status` and `git log -5 --oneline`.

## Architecture

Packages:
- `com.fft.core`: `FFTBase` (reference implementation), `TwiddleFactorCache`, `BitReversalCache`
- `com.fft.optimized`: size-specific implementations, `FFTOptimized8` to `FFTOptimized65536` (powers of two, radix-2 chain)
- `com.fft.factory`: `DefaultFFTFactory`, `FFTImplementationDiscovery`
- `com.fft.utils`: `FFTUtils` (legacy API), `PitchDetectionUtils`
- `com.fft.demo`: audio demos

Factory selection:
1. Implementations are annotated `@FFTImplementation(size=X, priority=Y, characteristics={...})`.
2. `FFTImplementationDiscovery` scans `com.fft.optimized`, `com.fft.experimental`, `com.fft.custom` at startup.
3. `DefaultFFTFactory` caches the highest-priority supplier per size in `bestSuppliers` for O(1) lookup (invalidated on register/unregister). For positive powers of two without a registered implementation it falls back to `FFTBase`.

Design invariants:
- `FFTResult` is immutable and thread-safe.
- The factory uses double-checked locking for lazy initialization.
- Keep the legacy `FFTUtils` API backward compatible.

## Testing and quality gates

- Test suite is 100% JUnit 5 (`junit:4.13.2` and `junit-vintage-engine` removed).
- Unit tests: `src/test/java/**/*Test.java`. Surefire excludes `*IntegrationTest.java`; Failsafe runs them in `mvn verify` (`FFTFactoryIntegrationTest`, `FFTPipelineIntegrationTest`).
- E2E tests: `EndToEndAudioProcessingTest`, `EndToEndSignalFilteringTest`. Resilience tests: `FFTResilienceTest`.
- JaCoCo gate at `verify`: at least 90% line and 80% branch coverage. The demo package is excluded. Last measured (14 Dec 2026, `mvn clean verify`): line 92.6%, branch 83.5%, on library code.
- All tests must pass for the build to succeed.
- Property-based tests check Parseval's theorem and energy conservation.
- Known skipped test: `PerformanceRegressionTest$TwiddleCachePerformance` (too host-dependent).
- Timing tests use best-of-batches (`bestNanosPerOp`) to stay stable under host load (`PerformanceRegressionTest`, `FactoryAndRealPathPerformanceTest`).
- SpotBugs `4.8.6.1` runs automatically in `mvn verify` (`spotbugs:check`, configured with `spotbugs-exclude.xml`, 0 bugs / 0 errors).
- CI (`.github/workflows/ci.yml`) runs `mvn -B clean verify` on a Java 17 and 21 matrix, plus Codecov upload. `dependency-check.yml` runs weekly. `javadoc.yml` publishes on `main`.

Diagnosing failures:
- *Implementation not found*: check the `@FFTImplementation` annotation and that the package is scanned. Run `mvn test -Dtest=DefaultFFTFactoryTest`. Check one size with `FFTUtils.getImplementationInfo(n)`, or print the full registry with `getRegistryReport()`.
- *Performance regression*: check that the factory selects the optimized implementation, not the `FFTBase` fallback.
- *Audio failures*: verify sample rate (44100 Hz) and buffer size.
- *Coverage looks stale*: run `mvn clean test`.
- *Tests use SLF4J + Logback*: pass `-Dlogback.configurationFile=<path>` for a custom config.

## Windows notes

- Use `.\run-jmh-benchmarks.bat`, not the `.sh` script.
- Maven accepts both `/` and `\` in paths. Paths with spaces may need quotes.
- Use Git Bash for Unix-style tools such as `grep`.
- Git handles CRLF/LF through `.gitattributes`.
- The project lives at `C:\dev\fft`.

## Reference

- Benchmark methodology: `docs/testing/JMH_BENCHMARKING_GUIDE.md`
- Current per-size results: `docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md`
- Validation approach: `docs/testing/VALIDATION_FRAMEWORK.md`
- Refactoring history (phases 1 and 2): `REFACTORING_SUMMARY.md`
- Historical documents: `docs/archive/README.md`
