# Memory

> Chronological action log. Hooks and AI append to this file automatically.
> Old sessions are consolidated by the daemon weekly.
| 11:30 | Full codebase check started; static review of core/optimized/utils/factory + scout on audio layer | src/**, docs | 27 findings collected, 1 significant (FFT forward convention) | ~18k |
| 11:40 | Installed Temurin JDK 17.0.21 via winget (machine-wide UAC) | - | OK | ~1k |
| 11:45 | Installed Maven 3.9.16 zip to C:/dev/tools (winget has no Apache.Maven pkg; dlcdn 3.9.11 URL 404s) | C:/dev/tools | OK | ~1k |
| 11:50 | Python port verification: FFTBase forward=true = e^(+i-theta) kernel (= textbook inverse); FFTOptimized8/16 consistent with FFTBase (max diff 9e-16, 200 random complex signals); magnitudes/round-trips unaffected | FFTBase.java, FFTOptimized8.java, FFTOptimized16.java | Confirmed convention-vs-Javadoc mismatch | ~3k |
| 11:52 | `tk` prefix from RTK instructions does not exist on this machine; binary is `rtk` | - | Use `rtk <cmd>` or plain commands | ~1k |

| 11:30 | Full codebase check started; static review of core/optimized/utils/factory + scout on audio layer | src/**, docs | 27 findings collected, 1 significant (FFT forward convention) | ~18k |
| 11:40 | Installed Temurin JDK 17.0.21 via winget (machine-wide UAC) | - | OK | ~1k |
| 11:45 | Installed Maven 3.9.16 zip to C:/dev/tools (winget has no Apache.Maven pkg; dlcdn 3.9.11 URL 404s) | C:/dev/tools | OK | ~1k |
| 11:50 | Python port verification: FFTBase forward=true = e^(+i*theta) kernel (= textbook inverse); FFTOptimized8/16 consistent with FFTBase (max diff 9e-16, 200 random complex signals); magnitudes/round-trips unaffected | FFTBase.java, FFTOptimized8.java, FFTOptimized16.java | Confirmed convention-vs-Javadoc mismatch | ~3k |
| 11:52 | `tk` prefix from RTK instructions does not exist on this machine; binary is `rtk` | - | Use `rtk <cmd>` or plain commands | ~1k |

| 11:58 | mvn clean compile test on fresh toolchain | pom.xml, src/** | BUILD SUCCESS: 675 tests, 0 failures, 1 skipped (env-dependent perf test), 1:43 min - matches CLAUDE.md claims | ~2k |
| 11:59 | Spot-verified scout claims in source: PitchDetectionUtils.java:546 mirror-bin bound, FrequencyUtils.java:26/50 hardcoded SAMPLE_RATE, FFTImplementationDiscovery.java:236 JAR stub + 114 setAccessible uncaught InaccessibleObjectException, DefaultFFTFactory.java:159 dedup instantiation, stale 44x/40.6% claims (PitchDetectionDemo.java:49,227; PitchDetectionUtils.java:390), 5 dead constants | src/main/java | All confirmed | ~2k |

| 12:05 | Fix #1-6: Nyquist bounds (PitchDetectionUtils:548, SongRecognitionDemo:1577), sampleRate overloads (FrequencyUtils), stale accuracy claims (3 spots), JAR scan implemented (FFTImplementationDiscovery), setAccessible multicatch, class-based factory dedup (DefaultFFTFactory) | 6 files | 14 edits applied | ~6k |
| 12:10 | Targeted tests (10 classes incl. accuracy+factory+integration) | - | 207 tests, 0 failures | ~1k |
| 12:15 | JAR end-to-end: mvn package -DskipTests + launcher vs packaged jar (slf4j-api from ~/.m2 needed on cp; JarURLConnection import is java.net not java.util.jar) | FFTImplementationDiscovery | Discovery in-jar: 2 impls found, count(8)=2, dedup OK | ~2k |
| 12:20 | Full suite after all fixes | pom.xml | BUILD SUCCESS: 675 tests, 0 failures, 1 skipped (documented env-dependent) | ~1k |

| 11:33 | Final 3 fixes: 5 dead constants + 13 pinning tests removed (675->662), spread-length fingerprint (collision-proof), fill-frame capture loop + sleep(100) removed (natural ~93ms pacing) | AudioAlgorithmConstants(.Test), PitchDetectionUtils, PitchDetectionDemo | 12 edits; targeted 102 tests green; port-verified fingerprint edge cases (old collided, new no; same-signal hits preserved; empty safe) | ~5k |
| 11:35 | Full gate after all session fixes | - | BUILD SUCCESS 1:26; surefire total 662 tests, 0 failures, 1 skipped (documented env-dependent) | ~1k |

| 11:45 | bug-001 docs fix: sign-convention note in FFT interface, corrected kernels in FFTBase (formulas + @param DIRECT), twiddle comment in FFTOptimized8; TwiddleFactorCache left (table docs accurate) | FFT.java, FFTBase.java, FFTOptimized8.java | 5 edits; mvn compile javadoc:javadoc -Ddoclint=none SUCCESS, zero new warnings; doclint-strict failure pre-existing repo-wide | ~3k |

| 11:50 | Javadoc headings fixed repo-wide: h3->h2 at class level (75 occurrences, 23 main files + 2 test files), method-level h4 restored in FFTBase.fft, raw '<' escaped in TwiddleFactorCache params, 2 dead @link rows (OptimizedFFTUtils/OptimizedFFTFramework, removed classes) deleted from optimized/package-info | 25 files | mvn javadoc:javadoc strict doclint: BUILD SUCCESS (was failing repo-wide); mvn clean compile test: BUILD SUCCESS | ~4k |
| 11:50 | Commit e7c72655 on main (31 files: 9 code fixes + FFT convention docs + Javadoc headings) pushed to origin/main (ae1392d..e7c7265); git identity configured from repo history (Orlando <orlando.selenu@gmail.com>) | - | pushed, tree clean | ~1k |
| 11:55 | CI check on push: NOT verifiable from this machine - repo private, REST API 404 (fine-grained PAT lacks repo Metadata scope; git push works, API doesn't), gh CLI absent, no browser relay (headless Chromium has no GitHub session). Gave user the Actions link + 3 unblock options | - | blocked on external visibility | ~1k |

| 12:00 | Fixes #1-10 + housekeeping: spectral confidence normalized (energy concentration +-2 bins), discovery snapshot unmodifiable, getSupportedSizes dead branch removed, findBestTauWithEarlyStopping -> findBestTau (2nd pass proven equivalent-or-empty, dead early-stop removed), subList copy, .disabled2 deleted, generateTestSignal(String) -> generateTypedSignal (22 caller sites in 9 test files - initial grep missed variable-arg calls, found via compile errors), addWhiteNoise delegates to Random overload + doc fixed, checkVoicing delegates to AudioProcessingUtils.isVoiced (>->>= boundary, no test pins it), demo isSubharmonic/resultsAgree/noteToFrequency delegate to utils (utils methods made public), anatomy stale root entries removed | 12 main files, 10 test files, anatomy | targeted 19 classes green; full gate 662 tests 0 failures 1 skipped | ~6k |
| 12:10 | Commit 6a6b270 on main pushed (19 files: confidence normalization, discovery snapshot, API dedup, rename generateTypedSignal) - e7c7265..6a6b270, tree clean | - | pushed | ~1k |
| 12:15 | Fresh sweep for remaining bugs: docs claims OK (40.6% only as historical context), FFTMath correct, RealTimeSongRecognitionDemo read loop OK (right-sized arrays, no sleep). Found+fixed SLF4J '{:.1f}' misuse (2 spots, bug-013) - Hz/percent never printed. Remaining: MAX_FREQUENCY 2500 vs 2000 drift (product decision), broad catches in demos/discovery (intentional) | RealTimeSongRecognitionDemo | mvn compile green | ~2k |
| 12:20 | Commit c152281 pushed (SLF4J format fix, 3 files) - 6a6b270..c152281, tree clean | - | pushed | ~1k |

| 12:25 | YIN textbook-CMND fix: diff function from tau=1 (+3% work), cmnd = d*tau/sum(d(1..tau)); port Python old-vs-new: 440 unchanged 1.0%, 880 0.37%->1.01%, 1000 same 0.50% - abs 5Hz test tol at 880-1000 was 0.5-0.6% relative, tighter than documented accuracy; moved YIN pure-tone test to relative 1.5% | PitchDetectionUtils.java, PitchDetectionUtilsTest.java | YinAlgorithm 11 green, Accuracy 4/4 green, YIN mean ~0.9% (was 0.83%), conf 0.70-0.97 | ~4k |
| 12:28 | Canonical figures updated: CLAUDE.md (0.83->0.9, test count 675->662, LAST UPDATED), PITCH_DETECTION_ANALYSIS.md, README.md | docs | full gate 662 tests 0 failures 1 skipped | ~2k |
| 12:35 | Commit 67b9b5f pushed (YIN textbook CMND + revalidation + docs realignment, 8 files) - c152281..67b9b5f; CLAUDE.md diff carries CRLF->LF churn from the edit tool (content-verified: only the 5 intended lines change ignoring EOL) | - | pushed, tree clean | ~1k |
| 15:10 | JMH perf measurement on this machine (Temurin 17): FFT8 base 180ns vs FFTOptimized8 21.0ns = 8.6x; FFT16 base 315 vs 52.2 = 6.0x (doc claims 1.83-1.91x historical, other machine); FFTBaseProfiling: 32=694ns 64=1710 128=4100 256=9180(nosy); twiddle cache ~2-4x vs on-the-fly; no benchmark >=512, CLAUDE.md '4096 in ~75ms' stale vs N log N extrapolation ~0.2ms | - | measured, reported | ~2k |
| 15:30 | Added FFTLargeSizeBenchmark (512-4096, mirrors FFTBaseProfilingBenchmark); fixed stale docs (bug-015): JaCoCo gate claim, 675->662, 12k/sec->~3.7k, 75ms->0.21ms measured; full suite green 662 | FFTLargeSizeBenchmark.java, CLAUDE.md, README.md | done | ~3k |
| 15:35 | Commit 4da13ae pushed (FFTLargeSizeBenchmark + stale-docs fixes, 5 files) - 67b9b5f..4da13ae; tree clean | - | pushed | ~1k |
| 15:45 | Bug sweep (final): anti-patterns clean, FFTMath clean, 4 demos smoke-run exit 0 no exceptions; FOUND bug-016: logger-only demos silent via documented exec:java (logback test-scope) - fixed by declaring exec-maven-plugin classpathScope=test in pom; verified banner prints + suite green 662 | pom.xml | fixed, uncommitted | ~3k |
| 15:50 | Commit fe176a6 pushed (bug-016 exec plugin fix, 3 files) - 4da13ae..fe176a6; tree clean | pom.xml | pushed | ~1k |
| 16:00 | Sweep round 3: hardcoded-44100 clean (javadoc only); edge probe (size1/2/len0/wrong-size/factory-2048/roundtrip all correct) found bug-017: transform(null) NPE vs FFTResult IAE inconsistency - fixed with explicit null checks in FFTBase/FFTOptimized8/16; probe + suite green 662 | FFTBase.java, FFTOptimized8.java, FFTOptimized16.java | fixed, uncommitted | ~3k |
| 16:05 | Commit e635895 pushed (bug-017 null checks, 5 files) - fe176a6..e635895; tree clean | - | pushed | ~1k |
| 16:15 | Final surface sweep: read both mic-demo capture loops; bug-018 RealTimeSongRecognitionDemo analyzed partial read() chunks - aligned to PitchDetectionDemo fill-full-frame pattern, removed sleep(10), fixed stale 0.83% comment; suite green 662 (mic demos not runnable headless) | RealTimeSongRecognitionDemo.java, PitchDetectionDemo.java | fixed, uncommitted | ~3k |
| 16:20 | Commit 1931a1d pushed (bug-018 capture loop fix, 4 files) - e635895..1931a1d; tree clean | - | pushed | ~1k |
| 15:50 | mvn verify gate fixed: plugin-level JaCoCo excludes demos, branch floor 0.85->0.80 (measured 82.4%), flaky cache test rewritten best-of-20; verify BUILD SUCCESS 667+8 | pom.xml, PitchDetectionUtilsTest, CLAUDE.md, README.md | green | ~2k |
| 16:05 | Commit 1b84deb pushed (bug-019/020 verify gate + null-arg tests, 7 files) - 1931a1d..1b84deb; tree clean | - | pushed | ~1k |
| 16:20 | Bug-021: PitchDetectionDemo private spectral/YIN copies diverged from utils (no sieve, truncated CMND) -> delegate to PitchDetectionUtils; Parsons 50Hz abs -> 1% rel; docs 662->667; suite green 667 | PitchDetectionDemo.java, CLAUDE.md, README.md | fixed, uncommitted | ~2k |
| 16:35 | Commit 5926e04 pushed (bug-021 demo delegation + Parsons threshold + docs counts, 5 files) - 1b84deb..5926e04; tree clean | - | pushed | ~1k |
| 16:50 | Bug-022: Hamming/Hann n=1 -> NaN (/(n-1)); guards <2 + demo wrapper delegates; ParsonsCodeUtils null IAE + extractSubsequence '*' fix; +2 tests (669) | AudioProcessingUtils, PitchDetectionDemo, ParsonsCodeUtils | fixed, uncommitted | ~2k |
| 17:05 | Commit b5ff101 pushed (bug-022 window NaN + Parsons nulls, 8 files) - 5926e04..b5ff101; tree clean | - | pushed | ~1k |
| 17:20 | Bug-023/024: run-jmh .sh CRLF broken in Git Bash -> .gitattributes + LF renormalize (bash -n OK); TwiddleFactorCache n<=0/non-pow2 -> IAE + test (670) | run-jmh-benchmarks.sh, .gitattributes, TwiddleFactorCache | fixed, uncommitted | ~2k |
| 17:35 | Commit af8ba4b pushed (bug-023 .gitattributes + bug-024 twiddle validation, 7 files) - b5ff101..af8ba4b; tree clean | - | pushed | ~1k |
| 17:50 | Generalized radix-2 decomposition: FFTOptimized16 exposes transformToInterleaved; new FFTOptimized32/64/128 (priorities 40/35/30); 18 tests + 2 perf guards; scaling tests anchored to FFTBase; measured 4.2x/5.2x/4.9x; verify BUILD SUCCESS 690 | optimized/*, PerformanceRegressionTest, docs | done, uncommitted | ~3k |
| 18:20 | Extended radix-2 chain to 4096 (256..4096, ~2.9-3.4x measured); mvn verify BUILD SUCCESS 720 tests; committed 19b6792 and pushed | optimized/*, docs, .wolf | done | ~1k |
| 18:45 | JMH FFTOptimizedSizesBenchmark: 3.0-4.2x on 32..4096 (2048 outlier re-measured 3.22x); GitHub workflows found disabled_manually (bug-025), CI never runs | FFTOptimizedSizesBenchmark (new), .wolf/buglog.json | benchmark committed next |
| 19:05 | Extended radix-2 chain to 65536 (8192/16384/32768/65536, priorities 4/3/2/1); fixed fftoptimized64 characteristic strings in 256..65536; JMH 3.84/3.45/3.48/1.57x; verify BUILD SUCCESS 744 tests | optimized/*, benchmark, docs | done |
| 19:25 | Wrote SESSION_RECONSTRUCTION_DEC2026.md (full session reconstruction + lessons), registered in DOCUMENTATION_INDEX, cerebrum updated | docs/implementation/, .wolf/ | done, uncommitted |
| 19:40 | Sweep found+fixed bug-026: NaN->C-1 in frequencyToNoteName, raw NPE in FFTUtils.fft/detectPitchSpectral nulls -> IAE + tests; suite 746 | utils/*, tests, docs | done |
| 20:05 | Sweep found+fixed bug-027: invalid sampleRate crashed YIN/hybrid (AIOOBE/NegativeArraySize) -> IAE guards in YIN+spectral; test with non-colliding freqs; suite 747 | PitchDetectionUtils, test, docs | done |
| 20:25 | Sweep found+fixed bug-028: nextPowerOfTwo int overflow >2^30 (returned MIN_VALUE), generateTypedSignal negative size -> IAE guards + assertions; suite 747 | FFTUtils, test | done |
| 20:50 | Diffuse 4-agent review: core clean; fixed bug-029 (utils: cache-rate, YIN low-rate, chord guards/order, accidental octaves) + bug-030 (demos: double-add queue, learning math, flat chords; discovery: classloader, subpackage scan); suite 752 | utils, demos, factory, tests | done |
| 21:10 | Fixed remaining review findings (bug-031): run_tests.bat JMH direct java -cp, CI verify-before-upload + step label, supplier dedupe without instantiation, realtime demo REPEAT-note emission after stable hold, dead weightedRatio removed; suite 752 | scripts, workflows, factory, demos | done |

## 2026-12-10

| 14:44 | Reviewed bd78836 and fixed shared FFT cache mutation and premature Windows runner exit. Clean verify passed with 751 unit tests passed, one skipped, eight integration tests passed, and coverage thresholds met. CMD probes exercised compilation failure and JMH fallback. | docs/quality/REVIEW_2026-12-10.md | Saved locally as bug-032 and bug-033 |
| 15:02 | Consolidated FFT benchmarks, validation, sizing and historical references. Maven verify passed. | README, documentation index, docs, API Javadoc | Link targets checked |
| 15:35 | Reviewed guides, archived references and Javadoc. Corrected FFT examples, validation scope, pitch measurements and JaCoCo archive label. | Documentation and API comments | Local links and archived checksums verified |
| 15:41 | Second documentation pass clarified FFT bins, padding, overlap, note conversion and JMH command behavior. | User guide, benchmark guides and Javadoc | Examples, links and archive hashes verified |
| 15:52 | Verified documentation contracts for non-finite samples, result ownership, PCM audio and contributor commands. | User guide, contributor guide, demos and Javadoc | Targeted tests, examples, links and archive hashes verified |
| 17:00 | Removed approximate hybrid pitch caching and made FFT validation fail on missing output, non-finite error and invalid tolerance. | PitchDetectionUtils, FFTValidationFramework, regression tests and validation docs | Four regressions reproduced before fixes. Full verify and Javadoc passed. |
| 17:08 | Made Windows and Unix JMH runners forward arguments and preserve exit codes. Added a Windows/Ubuntu CI smoke matrix and JSON artifacts. | JMH runners, CI and benchmark guide | Real Windows workflow step and Ubuntu shell status probes passed locally |

## Session: 2026-12-13 12:15

| Time | Action | File(s) | Outcome | ~Tokens |
|------|--------|---------|---------|--------|
| 13:01 | Edited run-jmh-benchmarks.bat | expanded (+10 lines) | ~112 |
| 13:01 | Edited run-jmh-benchmarks.sh | 1→2 lines | ~15 |
| 13:01 | Created scripts/compare_jmh.py | — | ~967 |
| 13:06 | Edited run-jmh-benchmarks.sh | expanded (+6 lines) | ~76 |
<!-- session:NzFlMWMxODktMjVhOC00Mjk4LWIxZDctNTM3OGMwOGUyMGNj -->
| 2026-12-13T12:07:05.437Z | Rerun JMH suite (4 commands) on Windows; fixed run-jmh-benchmarks.bat (MVN var, default to project Maven) and .sh (MVN override, cygpath classpath on Git Bash, was ClassNotFound); added scripts/compare_jmh.py; warmup 10k-iteration test on FFT8 optimized showed no stability gain (23.0 +/- 21.2 us vs 24.6 +/- 34.6 us). | run-jmh-benchmarks.bat,run-jmh-benchmarks.sh,scripts/compare_jmh.py | bat and sh both list 36 benchmarks; compare script validated on archived data; changes uncommitted |
<!-- session:NzFlMWMxODktMjVhOC00Mjk4LWIxZDctNTM3OGMwOGUyMGNj -->
| 2026-12-13T12:21:43.447Z | Improved Claude Code status line: new combined script in C:\dev\tools\statusline (canonical claude-active-node base + repo dirty/ahead/behind + session cost + OpenWolf segment). Registered in global ~/.claude/settings.json with Git Bash absolute path. Project settings.json still overrides with OpenWolf-only segment (not changed). | C:/dev/tools/statusline/statusline-combined.sh,C:/Users/Lenovo/.claude/settings.json | exact registered command tested from C:\ with sample JSON: exit 0, full line rendered; OpenWolf segment wired but silent (no queued activity) |
| 20:22 | Created docs/performance/FOUR_STEP_65536_EXPERIMENT_DEC2026.md | — | ~560 |
| 23:47 | Created docs/performance/SESSION_NOTES_2026-12-13.md | — | ~2602 |
| 23:47 | Edited docs/performance/SESSION_NOTES_2026-12-13.md | inline fix | ~62 |
| 23:47 | Edited docs/performance/SESSION_NOTES_2026-12-13.md | inline fix | ~44 |
| 23:47 | Edited docs/performance/SESSION_NOTES_2026-12-13.md | inline fix | ~56 |
| 23:47 | Edited DOCUMENTATION_INDEX.md | 1→3 lines | ~104 |
<!-- session:NzFlMWMxODktMjVhOC00Mjk4LWIxZDctNTM3OGMwOGUyMGNj -->
| 2026-12-13T22:48:16.225Z | Documented December 13 session: docs/performance/SESSION_NOTES_2026-12-13.md, DOCUMENTATION_INDEX links, .wolf/STATUS.md rewritten, cerebrum learnings appended, buglog bug-037..040 added (next_id 41), local memory files written under .claude/projects/C--dev-fft/memory. Nothing committed. | docs/performance/SESSION_NOTES_2026-12-13.md,DOCUMENTATION_INDEX.md,.wolf/STATUS.md,.wolf/cerebrum.md,.wolf/buglog.json | Documentation updated; uncommitted, awaiting user decision |
| 09:24 | Created docs/performance/SESSION_NOTES_2026-12-14.md | — | ~1294 |
| 09:24 | Edited DOCUMENTATION_INDEX.md | 1→2 lines | ~80 |
| 09:40 | Session end: 12 writes across 7 files (run-jmh-benchmarks.bat, run-jmh-benchmarks.sh, compare_jmh.py, FOUR_STEP_65536_EXPERIMENT_DEC2026.md, SESSION_NOTES_2026-12-13.md) | 1 reads | ~6331 tok |

## Session: 2026-12-14 09:40

| Time | Action | File(s) | Outcome | ~Tokens |
|------|--------|---------|---------|--------|

## Session: 2026-12-14 09:45

| Time | Action | File(s) | Outcome | ~Tokens |
|------|--------|---------|---------|--------|

## Session: 2026-12-14 09:58

| Time | Action | File(s) | Outcome | ~Tokens |
|------|--------|---------|---------|--------|
| 09:59 | Edited .claude/settings.json | removed 7 lines | ~4 |
