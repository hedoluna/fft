# OpenWolf

@.wolf/OPENWOLF.md

This project uses OpenWolf for context management. Read and follow .wolf/OPENWOLF.md every session. Check .wolf/cerebrum.md before generating code. Check .wolf/anatomy.md before reading files.


# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

See the [README](README.md) for the library overview and the [documentation index](DOCUMENTATION_INDEX.md) for the API, audio demos, tests and benchmark results.

## ⚙️ Prerequisites

- **Java 17+** (required - project uses Java 17 features)
- **Maven 3.6.3+** (build system)
- **Docker Desktop** (for database-dependent projects in workspace - not needed for FFT)
- **Windows 11** (current development environment) or Linux/Mac

## ⚡ Quick Reference (Most Common Commands)

**Build & Test:**
```bash
mvn clean compile test                    # Full build + tests
mvn test -Dtest=FFTBaseTest              # Single test class
mvn clean test             # Coverage report
```

**Benchmarking:**
```bash
.\run-jmh-benchmarks.bat FFT8            # Windows (RECOMMENDED)
./run-jmh-benchmarks.sh FFT8             # Linux/Mac (RECOMMENDED)
mvn test -Dtest=FFTPerformanceBenchmarkTest  # Quick benchmark (less rigorous)
```

**Demos:**
```bash
mvn exec:java -Dexec.mainClass="com.fft.demo.PitchDetectionDemo"
mvn exec:java -Dexec.mainClass="com.fft.demo.SongRecognitionDemo"
```

See the [documentation index](DOCUMENTATION_INDEX.md) for results, guides and historical engineering reports.

## Platform-Specific Notes

**Windows Environment** (current setup):
- Use `.\run-jmh-benchmarks.bat` for JMH benchmarks (not .sh)
- Git Bash, CMD, or PowerShell all work for Maven commands
- Maven handles both `/` and `\` path separators automatically
- Use Git Bash for Unix-style commands (grep, etc.)

**Linux/Mac Environment**:
- Use `./run-jmh-benchmarks.sh` for JMH benchmarks
- All bash commands work natively

## Build Commands

**Standard Workflow:**
```bash
# Full build with tests
mvn clean compile test

# Unit tests only (excludes *IntegrationTest.java)
mvn test

# Integration tests
mvn verify

# Code coverage report (target/site/jacoco/index.html)
mvn clean test

# Static analysis
mvn spotbugs:check

# Package JAR
mvn package
```

**Running Specific Tests:**
```bash
# Specific test class
mvn test -Dtest=FFTBaseTest

# Specific test method
mvn test -Dtest=FFTBaseTest#testForwardInverseCycle

# Pattern matching
mvn test -Dtest="*Optimized*Test"

# Performance benchmarks (takes 5+ minutes)
mvn test -Dtest=FFTPerformanceBenchmarkTest
```

**Demo Execution:**
```bash
# 🎵 NEW! Real-time song recognition from microphone (whistle/hum a melody!)
mvn exec:java -Dexec.mainClass="com.fft.demo.RealTimeSongRecognitionDemo"

# Real-time pitch detection (spectral FFT + YIN validation)
mvn exec:java -Dexec.mainClass="com.fft.demo.PitchDetectionDemo"

# Simulated song recognition (Parsons code)
mvn exec:java -Dexec.mainClass="com.fft.demo.SongRecognitionDemo"

# Chord recognition (harmonic analysis, major/minor/7th detection)
mvn exec:java -Dexec.mainClass="com.fft.demo.ChordRecognitionDemo"

# Simulated pitch detection (testing framework without microphone)
mvn exec:java -Dexec.mainClass="com.fft.demo.SimulatedPitchDetectionDemo"

# Architecture showcase (factory pattern, optimized implementations)
mvn exec:java -Dexec.mainClass="com.fft.demo.RefactoringDemo"
```

## ⚠️ Common Mistakes to Avoid

**DO NOT:**
- ❌ Modify optimized implementations without validating against FFTBase
- ❌ Use `mvn exec:java` for JMH benchmarks (resource loading fails)
- ❌ Trust benchmarks with <10,000 warmup iterations for optimized code
- ❌ Kill node processes without checking for Claude Code instance
- ❌ Add manual optimizations before profiling (profile first!)
- ❌ Skip FFTBase validation when changing core algorithms

**ALWAYS:**
- ✅ Run `mvn clean test` before committing
- ✅ Use helper scripts (`.bat` or `.sh`) for JMH benchmarks
- ✅ Verify correctness before measuring performance
- ✅ Check `docs/performance/OPTIMIZATION_COMPLETION_SUMMARY_JAN2026.md` before optimization work
- ✅ Update tests when adding new optimized implementations

## Git Workflow

**Before Starting Work:**
```bash
git fetch && git pull              # Update from remote
git status                         # Check current state
git log -5 --oneline              # View recent commits
```

**During Development:**
```bash
git status                         # Review changes
git diff                           # Review code changes
git diff --staged                  # Review staged changes
```

**Committing Changes:**
```bash
git add <files>                    # Stage specific files
git add .                          # Stage all changes
git commit -m "descriptive message"  # Commit with message
```

**After Completing Features:**
```bash
git push                           # Push to remote (main branch)
git push origin <branch>           # Push to feature branch
```

**Important Git Safety:**
- ⚠️ **NEVER kill Node processes** - may terminate Claude Code itself!
- When killing node for testing, ensure you don't kill Claude Code instance
- Always verify process details before terminating

## Core Architecture

**Package Structure:**
- `com.fft.core`: Core FFT implementation (FFTBase) plus performance caches (TwiddleFactorCache, BitReversalCache)
- `com.fft.optimized`: Size-specific implementations (FFTOptimized8 through FFTOptimized65536, powers of two — radix-2 decomposition chain)
- `com.fft.factory`: Factory pattern and auto-discovery (DefaultFFTFactory, FFTImplementationDiscovery)
- `com.fft.utils`: FFTUtils (legacy API), PitchDetectionUtils (spectral + YIN methods)
- `com.fft.demo`: Audio processing demos (pitch detection, song recognition, chord recognition)

**Factory Pattern & Auto-Discovery:**
1. Implementations annotated with `@FFTImplementation(size=X, priority=Y, characteristics={...})`
2. `FFTImplementationDiscovery` scans packages at initialization: `com.fft.optimized`, `com.fft.experimental`, `com.fft.custom`
3. Auto-registration in `DefaultFFTFactory` with priority-based selection
4. Factory selects highest-priority implementation for requested size, falls back to FFTBase for positive power-of-two sizes without a registered implementation

**Key Design Patterns:**
- **Immutable Results**: FFTResult provides thread-safe access to magnitudes, phases, power spectrum
- **Lazy Initialization**: Factory uses double-checked locking to avoid static initialization order issues
- **Auto-Discovery**: No manual registration needed when adding new optimized implementations

## Implementation Strategy

**Adding New Optimized Implementations:**
1. Implement FFT interface
2. Add annotation: `@FFTImplementation(size=X, priority=Y, description="...", characteristics={...})`
3. Place in `com.fft.optimized` package (auto-discovered)
4. Create corresponding test class in `src/test/java/com/fft/optimized/`
5. Verify with: `mvn test -Dtest=YourNewTest`

**Modifying Core Interfaces:**
- Maintain backward compatibility with legacy FFTUtils API
- FFTResult objects must remain immutable
- Update both unit tests and integration tests
- Verify with full test suite: `mvn clean test`

## Performance Optimization

Use the [JMH guide](docs/testing/JMH_BENCHMARKING_GUIDE.md) for measurement and the [December 2026 report](docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md) for current per-size results. Check implementation selection through `FFTUtils.getImplementationInfo(n)` before comparing timings.

## Testing & Quality

**Test Organization:**
- Unit tests: `src/test/java/**/*Test.java`
- **Skipped Tests**: 1 test skipped - `PerformanceRegressionTest$TwiddleCachePerformance` (too environment-dependent: cache speedup varies wildly across hosts). No tests are disabled for YIN — the subharmonic defect was fixed (see PITCH_DETECTION_ANALYSIS.md).
- **Timing tests**: `PerformanceRegressionTest` micro-benchmarks use a best-of-batches measurement (`bestNanosPerOp`) to stay stable under host load rather than failing intermittently.
- Accuracy tests: `src/test/java/com/fft/analysis/PitchDetectionAccuracyTest.java` (4 test scenarios)
- Integration tests: `src/test/java/**/*IntegrationTest.java`
- Performance tests: Nested classes within test files (e.g., `PerformanceTests`)
- Surefire excludes `*IntegrationTest.java` by default
- Failsafe runs integration tests during `mvn verify`

**Quality Gates:**
- JaCoCo `check` gate at `verify`: ≥90% line / ≥80% branch (demo package excluded from the report and gate; branch floor recalibrated Dec 2026 from an unattainable 85% — measured 82.4%)
- The [Maven configuration](pom.xml) disables SpotBugs for this build.
- All tests must pass for build success
- Property-based testing validates Parseval's theorem, energy conservation

**Common Test Issues:**
- **Implementation not found**: Verify `@FFTImplementation` annotation and package is scanned
- **Performance regression**: Check factory is selecting optimized implementation, not FFTBase fallback
- **Audio processing failures**: Verify sample rate (44100 Hz) and buffer size match expected values
- **Coverage issues**: Run `mvn clean test` for fresh report

## Audio processing and demos

The hybrid pitch detector uses the spectral estimate first and cross-checks with YIN. For validation data, see the [pitch detection analysis](docs/testing/PITCH_DETECTION_ANALYSIS.md). For demo entry points and microphone requirements, see the [demo guide](docs/demos/DEMO_DOCUMENTATION.md).

## Debugging & Troubleshooting

Run `mvn test -Dtest=DefaultFFTFactoryTest` to exercise factory registration and selection. Check a specific size through `FFTUtils.getImplementationInfo(n)`. For the complete registry report, call `getRegistryReport()` on a `DefaultFFTFactory` instance.

The tests use SLF4J with Logback. To use a custom Logback configuration, pass `-Dlogback.configurationFile=<path>` to Maven.

**Common Issues:**
- **Build failures**: Check Java 17 is active, run `mvn clean compile`
- **Test timeouts**: Performance benchmarks can take 5+ minutes
- **Static initialization errors**: FFTUtils now uses lazy initialization with double-checked locking
- **Coverage report issues**: Run `mvn clean test` to regenerate the report with fresh execution data
- **Microphone access issues**: Demos requiring audio input may need system permissions

**Windows-Specific Troubleshooting:**
- **JMH benchmarks fail**: Use `.\run-jmh-benchmarks.bat` instead of .sh script
- **Script not found**: Ensure you're in project root directory (D:\repos\fft)
- **Path issues**: Windows paths with spaces may need quotes in some contexts
- **Line endings**: Git should handle CRLF/LF automatically (check .gitattributes)
- **Process killing**: Use Task Manager or `taskkill /F /PID <pid>` (but never kill Claude Code!)
- **Grep commands**: Install Git Bash for Unix-style commands, or use PowerShell equivalents

**Dependencies:**
- **SLF4J 2.0.9**: Logging API (compile scope)
- **Logback 1.5.19**: Logging implementation (test scope only) - **Updated Oct 2025**
- **JUnit Jupiter 5.9.2**: Primary testing framework
  - **JUnit Jupiter API**: Explicit dependency for test annotations
  - **JUnit Jupiter Params**: Explicit dependency for parameterized tests
- **JUnit 4.13.2 + Vintage Engine**: Backward compatibility for legacy tests
- **AssertJ 3.27.7**: Fluent assertion library (upgraded March 2026, fixes CVE-2026-24400 XXE)
- **Mockito 5.1.1**: Mocking framework
- **JMH 1.37**: Benchmarking (test scope) with annotation processor configured
- **Minimal runtime dependencies**: FFT kernels use the JDK. The artifact includes SLF4J and the demo JSON loader uses Gson. See [pom.xml](pom.xml).

## CI/CD & Infrastructure

**GitHub Actions Workflows:**
- **ci.yml**: Automated build and test on push/PR to main/develop
  - Runs on Java 17 and Java 21 (matrix build)
  - Executes full test suite with coverage
  - Uploads coverage to Codecov
  - Badge status visible on README.md
- **dependency-check.yml**: Weekly automated dependency security checks
  - Runs Monday at 00:00 UTC
  - Checks for outdated dependencies (`mvn versions:display-dependency-updates`)
  - Reports unused and undeclared dependencies (`mvn dependency:analyze`)
- **javadoc.yml**: Automated Javadoc deployment to GitHub Pages
  - Deploys on push to main branch
  - Generates API documentation with `mvn javadoc:javadoc`
  - Published at project's GitHub Pages URL

**Code Style & Formatting:**
- **.editorconfig**: Consistent formatting across editors/IDEs
  - Java: 4 spaces indent, max line 120, UTF-8
  - XML/YAML/JSON: Configured appropriately
  - Prevents formatting conflicts in pull requests
  - Supported by all major editors (VS Code, IntelliJ, Eclipse, etc.)

**Code Coverage:**
- **Codecov Integration**: Automated coverage tracking
  - Badge on README.md shows current coverage
  - CI uploads coverage reports after each build
  - Trend analysis for coverage changes over time

**Build Configuration:**
- **JMH Annotation Processor**: Configured in pom.xml for proper benchmark support
  - Generates META-INF/BenchmarkList during test compilation
  - Enables rigorous performance benchmarking with JMH
  - Run benchmarks: `./run-jmh-benchmarks.bat` (Windows) or `./run-jmh-benchmarks.sh` (Linux/Mac)
  - Note: Helper scripts use direct `java -cp` instead of exec-maven-plugin to avoid resource loading issues

## Development Guidelines

**Architecture Principles:**
- Factory pattern provides automatic implementation selection based on size and priority
- **FFTOptimized8…65536** (every power of two): dedicated optimized implementations (radix-2 decomposition chain: each size = two halves of the previous + twiddle combine)
- **Other positive powers of two**: Use FFTBase with universal cache optimizations (TwiddleFactorCache, BitReversalCache)
- FFTBase is the reference implementation and correctness baseline
- Never modify implementations without verifying correctness against test suite

**Performance Work:**
- Always verify correctness before measuring performance
- Use property-based tests (Parseval's theorem, energy conservation)
- Future optimizations should be measured in production context, not isolated benchmarks
- Document all optimizations with TDD methodology (RED phase, GREEN phase, REFACTOR phase)

**Audio Processing:**
- ⚠️ **CRITICAL**: Spectral method is primary; YIN is a validation pass (less robust to noise). See PITCH_DETECTION_ANALYSIS.md for canonical accuracy figures.
- Always verify correctness when modifying pitch detection to avoid regressions
- Test with PitchDetectionAccuracyTest.java to validate algorithm changes
- Spectral method in PitchDetectionUtils is the reference implementation
- YIN's harmonic sieve (`applyHarmonicSieve`) rejects subharmonic periods; keep it when modifying YIN
- Voicing detection prevents false positives from background noise
- Parsons code generation requires stable pitch tracking
- See docs/testing/PITCH_DETECTION_ANALYSIS.md for complete accuracy analysis

**Key Files for Reference:**

**⭐ Start Here:**
- `DOCUMENTATION_INDEX.md`: **Master index** - organized navigation to all docs by role/category
- `USER_GUIDE.md`: **Complete user manual** - step-by-step guide to using FFTs (1000+ lines, 4 complete examples)

**Performance & Optimization (v2.1 Complete):**
- ✅ **v2.1 Verification**: All optimizations tested and verified (1.06-1.09x overall, zero regressions)
- `docs/performance/BASELINE_MEASUREMENT_JAN2026.md`: v2.1 baseline with all optimizations active
- `docs/performance/PHASE_3_BUTTERFLY_OPTIMIZATION_REPORT.md`: Butterfly optimization analysis (+67% isolated, -5% production, correctly REJECTED)
- **Archived Historical Docs** (see `docs/archive/README.md`):
  - `FASE_2_LESSONS_LEARNED.md`: October 2025 FASE 2 analysis
  - `FASE2_FINAL_REPORT.md`: October 2025 FASE 2 completion
  - `PROFILING_RESULTS.md`: Initial profiling data
  - `PERFORMANCE_MEASUREMENT_CRISIS.md`: Measurement methodology investigation
  - `CONSENSUS_ANALYSIS.md`: Multi-agent variance analysis

**Testing & Benchmarking:**
- `docs/testing/JMH_BENCHMARKING_GUIDE.md`: Rigorous performance measurement methodology (10K+ warmup essential)
- `docs/testing/VALIDATION_FRAMEWORK.md`: Final-output comparison with stage snapshots for debugging
- `docs/testing/TESTING_COMPLIANCE.md`: Test coverage requirements and quality gates

**Audio Processing & Accuracy:**
- `docs/testing/PITCH_DETECTION_ANALYSIS.md`: **Complete pitch detection accuracy analysis** — canonical source for all pitch-detection figures
- `src/test/java/com/fft/analysis/PitchDetectionAccuracyTest.java`: Comprehensive accuracy test suite (4 scenarios, 10 frequencies)

**Implementation Reports:**
- `docs/implementation/P0_IMPLEMENTATION_SUMMARY.md`: JMH + accurate documentation recommendations
- `docs/implementation/P1_IMPLEMENTATION_SUMMARY.md`: Profiling + validation + test fixes (✅ COMPLETED)

**Architecture:**
- `REFACTORING_SUMMARY.md`: Phase 1-2 refactoring summary (package structure, factory pattern)

**Core Implementation:**
- `src/main/java/com/fft/core/TwiddleFactorCache.java`: Precomputed cos/sin tables
- `src/main/java/com/fft/core/BitReversalCache.java`: O(n) vs O(n log n) precomputed tables (universal)
- `src/main/java/com/fft/core/FFTBase.java`: Reference implementation with universal cache optimizations
- `src/main/java/com/fft/optimized/FFTOptimized8.java`: Complete loop unrolling
- `src/main/java/com/fft/optimized/FFTOptimized16.java`: Radix-2 split built on two FFTOptimized8 blocks
- `FFTOptimized32.java` / `64` / `128`: Dedicated radix-2 implementations.
- `FFTOptimized256.java` / `512` / `1024` / `2048` / `4096`: Dedicated radix-2 implementations.
- `FFTOptimized8192.java` / `16384` / `32768` / `65536`: Dedicated radix-2 implementations.
- `src/main/java/com/fft/optimized/OptimizedFFTFramework.java`: DEPRECATED (framework overhead eliminated)

The [archive index](docs/archive/README.md) lists the historical documents. SLF4J is the logging API and Logback is configured in test scope.

# RTK (Rust Token Killer)

@~/.claude/RTK.md

Always prefix CLI commands with 
tk (e.g. 
tk git status, 
tk pytest, 
tk pnpm test) to save 60-90% tokens.
