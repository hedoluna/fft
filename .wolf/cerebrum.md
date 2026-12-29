# Cerebrum

> OpenWolf's learning memory. Updated automatically as the AI learns from interactions.
> Do not edit manually unless correcting an error.
> Last updated: 2026-08-31

## User Preferences

<!-- How the user likes things done. Code style, tools, patterns, communication. -->

## Key Learnings

- **Project:** fft
- **Description:** [![CI Build](https://github.com/hedoluna/fft/actions/workflows/ci.yml/badge.svg)](https://github.com/hedoluna/fft/actions/workflows/ci.yml)

## Do-Not-Repeat

<!-- Mistakes made and corrected. Each entry prevents the same mistake recurring. -->
<!-- Format: [YYYY-MM-DD] Description of what went wrong and what to do instead. -->

## Decision Log

<!-- Significant technical decisions with rationale. Why X was chosen over Y. -->

## Key Learnings (session 2026-12-09, historical)

For the current FFT size and sign conventions, see [FFT.java](../src/main/java/com/fft/core/FFT.java) and the [user guide](../USER_GUIDE.md#optimal-sizes-for-this-library).

- **`tk` wrapper does not exist** despite RTK instructions saying "prefix with tk". The installed binary is `rtk` (winget). Use `rtk <cmd>` or plain commands.
- **Toolchain (this machine, C:\dev):** JDK 17 = Temurin 17.0.21 at `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.102-hotspot`; Maven 3.9.16 at `C:\dev\tools\apache-maven-3.9.16` (zip install; winget id `Apache.Maven` does not exist). Neither is on PATH and JAVA_HOME is unset: export both per shell before mvn. Run Maven via `cmd /c "C:\dev\tools\mvn.bat <goals>"` (wrapper sets JAVA_HOME+PATH; direct `sh bin/mvn` and bash->cmd inline quoting both fail).
- **FFT sign convention:** all three implementations (FFTBase, FFTOptimized8, FFTOptimized16) compute kernel e^(+2πijk/n) for `forward=true` — i.e. the textbook INVERSE — while Javadocs document e^(-2πijk/n). Self-consistent: round-trips correct, magnitudes unaffected, which is why the 675-test suite passes. DO NOT "fix" the kernel without auditing every phase consumer (FFTResult.getPhase, correlations).
- **FFT algorithm structure (FFTOptimized8):** DIF variant with twiddle distribution shifted toward later stages (stage twiddle powers: [0,0,0,0], [0,0,2,2], [0,2,1,3]); verified numerically equivalent to FFTBase.

## Key Learnings (session 2026-12-09)

- **`tk` wrapper does not exist** despite RTK instructions saying "prefix with tk". The installed binary is `rtk` (winget). Use `rtk <cmd>` or plain commands.
- **Toolchain (this machine, C:\dev):** JDK 17 = Temurin 17.0.21 at `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.102-hotspot`; Maven 3.9.16 at `C:\dev\tools\apache-maven-3.9.16` (zip install; winget id `Apache.Maven` does not exist). Neither is on PATH and JAVA_HOME is unset: export both per shell before mvn. Run Maven via `cmd /c "C:\dev\tools\mvn.bat <goals>"` (wrapper sets JAVA_HOME+PATH; direct `sh bin/mvn` and bash->cmd inline quoting both fail).
- **FFT sign convention:** all three implementations (FFTBase, FFTOptimized8, FFTOptimized16) compute kernel e^(+2*pi*i*j*k/n) for `forward=true` — i.e. the textbook INVERSE — while Javadocs document e^(-2*pi*i*j*k/n). Self-consistent: round-trips correct, magnitudes unaffected, which is why the 675-test suite passes. DO NOT "fix" the kernel without auditing every phase consumer (FFTResult.getPhase, correlations).
- **FFT algorithm structure (FFTOptimized8):** DIF variant with twiddle distribution shifted toward later stages (stage twiddle powers: [0,0,0,0], [0,0,2,2], [0,2,1,3]); verified numerically equivalent to FFTBase.

- **JaCoCo gate NOT enforced by the build**: pom has only prepare-agent + report executions, no check goal - CLAUDE.md's "enforces 90% line / 85% branch" claim does not match the pom. Coverage is reported, never enforced.
- **JAR-path verification recipe** (for auto-discovery changes): `mvn package -DskipTests`, then run a launcher with `-cp <project jar>;<~/.m2 slf4j-api jar>;...` (SLF4J is compile-scope, not shaded into the jar; jar lacks META-INF/services). Set MSYS2_ARG_CONV_EXCL='*' + MSYS_NO_PATHCONV=1 to keep Windows-style `;` classpaths intact from bash.
- **FFTResult.getMagnitudes() returns length n (full spectrum)**: valid bins are 0..n/2, upper half mirrors. Any harmonic/peak indexing must bound at n/2.
- **PitchDetectionDemo pins capture at AudioConstants.SAMPLE_RATE** (AudioFormat line 105) - default-rate bin conversions in demos are consistent today; don't "fix" callers without wiring format.getSampleRate() through.

- **TargetDataLine.read in loops**: fills are partial-capable; always loop until frame complete. A pacing sleep INSIDE the capture loop overflows the line buffer (audio dropped) - block on read instead; 4096-sample frames pace the loop naturally (~93 ms at 44.1 kHz).
- **PitchDetectionUtils fingerprint now spread-samples the window and hashes length** (bug-009). If touching cache logic again: quantize to 1e-3, stride = len/min(32,len), include len + RMS.
- **Demo "BACKWARD COMPATIBILITY WRAPPER METHODS"** in PitchDetectionDemo exist for reflection-based tests; PitchDetectionDemoTest does NOT exercise processAudioStream (hardware path untested by design).

- **Javadoc heading hierarchy (enforced by strict doclint in javadoc:javadoc)**: class/package docs = implicit H1 -> use `<h2>` for sections; method docs = implicit H3 -> use `<h4>`; escape raw `<` in `@param` text as `&lt;` (e.g. ranges "0 <= k < n"). `mvn javadoc:javadoc` (maven-javadoc-plugin 3.12) now passes strict; keep it that way.
- **ci javadoc.yml runs `mvn javadoc:javadoc`** - it must have been failing/red before this fix (strict doclint errors repo-wide).

- **grep for callers misses Windows-backslash paths via xargs** (paths arrive with backslashes, eaten unquoted): sed file lists directly with forward slashes, or per-file.
- **discoverImplementations() now returns equal-valued unmodifiable snapshots** - reference identity is NOT a stable contract; DiscoveredImplementation has no equals(), but cached instances are shared so list equals holds.
- **Spectral confidence semantics (PitchDetectionResult from detectPitchSpectral)**: [0,1) = in-band energy fraction within +-2 bins of peak; YIN confidence = 1 - cmnd/YIN_THRESHOLD (+0.2 bonus). Both amplitude-invariant now.
- **generateTestSignal(int,String) renamed to generateTypedSignal** - update any new code accordingly.

- **YIN CMND is now textbook (de Cheveigne & Kawahara 2002)**: diff function computes tau from 1; cmnd = d*tau/sum(d(1..tau)). Search still starts at minPeriod (=sr/MAX_FREQUENCY); applyHarmonicSieve and findBestTau keep minPeriod bounds. YIN mean error on the complex-tone suite is now ~0.9% with a uniform sub-1% low bias (tau*weight tilts minima to longer periods); pre-fix deviant normalization measured ~0.83%.
- **PitchDetectionUtilsTest: YIN pure-tone tolerance is RELATIVE (1.5%)**, spectral keeps absolute 5 Hz. Don't merge the two semantics.
- **Silence in YIN yields cmnd=NaN** (0/0) which findBestTau rejects (NaN < min is false) -> unvoiced result; do not add a runningSum==0 guard that changes this.
- [2026-12] Full session reconstruction + lessons: docs/implementation/SESSION_RECONSTRUCTION_DEC2026.md — read it before optimization/CI/coverage work.
- [2026-12] Toolchain on this machine: C:\dev\tools\mvn.bat wraps Temurin 17 + Maven 3.9.16 (not on PATH). Bash prefix binary is rtk, not tk.
- [2026-12] CI (`CI Build and Test`) was re-enabled on 29 Dec 2026 after being disabled_manually (bug-025). It runs on push and pull request only, with no manual trigger. Do not claim CI green from the badge: check the run of the commit.
- [2026-12] JaCoCo excludes must live at plugin level (agent+report+check same list); demos excluded, LINE>=0.90 BRANCH>=0.80 measured honestly.
- [2026-12] Timing tests: best-of-batches only, never single-shot nanoTime comparisons (structurally flaky).
- [2026-12] Optimized FFT chain 8..65536: each size = 2×previous + twiddle combine via transformToInterleaved; coped pattern/template files FFTOptimized4096(+Test); grep output for leftover literals (fftoptimized64 characteristic bug).
- [2026-12] JMH headline: 3-4x up to 32768, 1.57x at 65536 (cache/strided ceiling — do not extend beyond 65536 without measuring).
- [2026-12] Demos must delegate to PitchDetectionUtils (bug-021 divergence); degenerate inputs (n=1 windows, nulls) are the recurring bug class (bug-022/024).

## Key Learnings (session 2026-12-10)

- Public bit-reversal lookups return independent copies. Keep the package-private cached array read-only in the FFT path to preserve transform correctness and avoid per-transform allocations.
- Use call when invoking mvn.cmd from a Windows batch file. Check if errorlevel 1 at runtime inside parenthesized blocks, assign classpath variables before percent expansion of those blocks, and escape literal CMD redirection characters in messages.
- This Windows session ran Maven directly from C:/dev/tools/apache-maven-3.9.16/bin/mvn.cmd in PowerShell. Offline clean verification on Java 17 passed, including JaCoCo.

## Learnings (December 29)
- JDK 17 is now at `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot` (older noted path is gone).
- Parallel JMH cases need long warmup (`-wi 10 -w 1s`); with 1.5 s they were still speeding up during measurement.
- `mvn clean` deletes JMH JSON in `target/`: copy results out before verifying.

## Learnings from the December 13 session (benchmarks, launchers, profiling)

- Anchor JMH regexes with `$`. An unanchored `benchmarkFFT8_Optimized` also selects `benchmarkFFT8_Optimized_WithInputClone`, which gave a wrong first warmup comparison. Details: buglog bug-039.
- JMH allows one run at a time: a lock file `jmh.lock` in the temp folder blocks a second run. Wait for the running `jmh.Main` PID to exit; do not kill it blindly.
- Do not run `mvn clean` while JMH forks use `target/`. Wait for the forks to exit first.
- Hypotheses about allocations need a JFR allocation profile before any code change. The leaf `new double[8]` hypothesis was falsified: 2283 of 2414 allocation samples for 65536 come from the output array at `FFTOptimized65536.java:53`.
- Strided leaf access is expensive: about 1.4–1.9 ms per sweep for the 8-point leaves at stride 8192, against 0.1–0.26 ms contiguous. This explains about half the 65536 transform, but a four-step rewrite did not beat the current code (0.87–0.97×). Do not retry the leaf-gather idea for 65536 unless the sub-transform cost (8 × 8192) changes first.
- Never call `Math.cos`/`Math.sin` inside a transform loop. A per-element version of the prototype was about 1.8× slower. Precompute tables outside the timed path.
- Reported numbers must come from the saved JSON or log files. Record the file name with each number.
- Git Bash: Java needs `;` separators and drive paths on the classpath. `cygpath -pw` handles that. Use an absolute path when calling `cmd.exe //c` from Git Bash.
- Git identity on `C:\dev\tools` is not configured. Use `-c user.name=... -c user.email=...` for one commit; do not change the config. Check the remote head after every push that follows a failed commit.
- Status line: `.claude/settings.json` in this repository overrides the global `statusLine`. The OpenWolf segment prints only when activity is queued, so an empty segment is not a fault.
- Warmup: a single-benchmark 10,000-warmup comparison was inconclusive (22.995 ± 21.207 µs against 24.581 ± 34.554 µs). Do not change the warmup policy on that evidence.

## Learnings from December 14 (leaf-stride probe by size)

- Run one JVM per size for transform probes. Running 8192, 16384 and 65536 in one process gave inconsistent totals (16384 at 814 µs against 290 µs in JMH).
- Keep result copies out of the timed region. Calling `getRealParts()` inside the loop inflated the totals. Use `size()` or keep the result object only.
- Absolute times from a non-JMH probe are above JMH for small sizes. Use ratios and shares, and say so in the notes.
- The leaf stride penalty is about 13× at 65536, about 2.7× at 16384 (about 15% of its time) and about 1.07× at 8192. A layout change for 8192 cannot gain much; do not repeat that hypothesis without new evidence.

<!-- openwolf:native-memory-index:begin -->
## Native memory index (Claude Code, this machine)

Topics Claude Code recorded in its own memory. The files live in the
machine-local auto-memory directory, not in this repo; ask the person who
owns this machine, or re-derive, if you need the detail.

- [Evidence and no invention](feedback_evidence_and_no_invention.md) — decide from measured data; report only numbers from saved files
- [Git workflow](feedback_git_workflow.md) — branch, merge into main directly (no PRs), keep .wolf logs untracked, inventory before deleting branches
- [FFT performance state, Dec 2026](project_fft_perf_dec2026.md) — experiments closed, noise floor about 4%, priorities by size; register in docs/performance/EXPERIMENTS_DEC2026.md
- [Status line, Dec 2026](project_statusline_combined.md) — combined status line now shows in the project; project statusLine removed; check .claude/settings.json if it disappears
- [JMH runbook](reference_jmh_runbook.md) — launchers, compare script, JFR command, Maven path on this machine
<!-- openwolf:native-memory-index:end -->
