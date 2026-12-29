# Status — fft

Maintenance state as of December 14, 2026. Start with the [documentation index](../DOCUMENTATION_INDEX.md) for user and contributor guides.

## Done on December 29

- `FFTUtils.fftBatch` with test `FFTUtilsBatchTest` and JMH `FFTBatchBenchmark`; `USER_GUIDE.md` section. `mvn clean verify` passed (JDK 17, offline). Parallel from 16384 samples. The raw JMH JSON was lost to `mvn clean`; rerun before archiving numbers.

## Done on December 14

- Documentation of the December 13 and 14 sessions merged into `main` as PR #69 (merge commit `f4aafa7`). Its branches were deleted, local and remote.
- Four-step experiment for 65536 is on `main`: [note](../docs/performance/FOUR_STEP_65536_EXPERIMENT_DEC2026.md) and [evidence](../docs/performance/data/2026-12-13-four-step-65536/).
- Leaf-stride probe by size, with evidence on `main` under `docs/performance/data/2026-12-14-stride-probe-by-size/`. The stride penalty does not explain the 8192 kernel (ratio 1.07×, leaves about 16% of the transform). At 16384 it is small (2.7× on leaves, about 15% of the time). It is large only at 65536 (about 13×), where the four-step attempt did not recover it. Details: [session notes, December 14](../docs/performance/SESSION_NOTES_2026-12-14.md).
- The combined Claude Code status line is merged into `C:\dev\tools` `master` as PR #1 (merge commit `7b2e4a6`). It is a user-level setting, not part of this repository.

## Done later on December 14

- Status line in this repo: the project `.claude/settings.json` `statusLine` was removed, so the global combined bar (with the OpenWolf segment) shows inside `C:\dev\fft` too. Merged into `main` directly.
- Session files no longer tracked: `.wolf/token-ledger.json` and `.wolf/cron-state.json` (runtime state, now ignored).
- Validation numbers updated from a `mvn clean verify` run on 14 December: 755 unit tests (754 passed, 1 skipped), 8 integration tests passed, line coverage 92.6%, branch 83.5%. The 10 December report keeps its record and gets a dated note.
- Performance experiments closed (test-scope records, `src/main` unchanged): radix-4 (slower at most sizes), buffers passed down instead of `ThreadLocal` per node (no gain), A/A noise floor about 4%. Register with numbers: [performance experiments, December 2026](../docs/performance/EXPERIMENTS_DEC2026.md).
- Priorities by use case: audio and music 1024–4096 (demos use 4096 at 44.1 kHz), finance 128–1024, 16384 and above mostly specialised.

## Done in the December 13 session

- The JMH launchers work on Windows: `run-jmh-benchmarks.bat` uses `%MVN%`, and `run-jmh-benchmarks.sh` converts the classpath with `cygpath` on Git Bash. Merged as PR #68 (squash `cec136f`). The PR had only Vercel checks; the Java CI did not run on it.
- `scripts/compare_jmh.py` compares JMH JSON files case by case.
- Profiling of sizes 16384 and 65536 with JFR and a two-fork repeat. The 65536 gap to `FFTBase` (1.60×) is reproduced. The 16384 ratio of 2.17× from December was not reproduced (3.66× here).
- Four-step decomposition for 65536 tested: correct (error 6e-15 against `FFTBase`) but not faster than the current implementation (0.87–0.97×). Not adopted.

Full record, with who asked what and what did not work: [session notes, December 13](../docs/performance/SESSION_NOTES_2026-12-13.md).

## Verified on December 15

- On Windows with Maven 3.9.9 and JDK 24, `mvn -B clean verify` reported 766 unit tests (765 passed, 1 skipped) and 8 integration tests passed. JaCoCo gates passed.
- `run_tests.bat` completed the full unit suite and produced a positive JMH JSON result for `benchmarkFFT8_Optimized`. `run-jmh-benchmarks.bat -l FFTOptimizedSizes` listed all four selected benchmarks. Both launchers use the resolved `mvn.cmd` path when falling back to PATH.
- An A/A repeat with 10,000 warm-up calls per instance gave median A/B ratios of 0.809–1.010 at 1024, 0.982–1.155 at 2048, 0.876–1.260 at 4096, and 0.981–1.008 at 8192. These are three repeats per size on this Windows machine.
- A separate JFR recording at 8192 had 1,219 main-thread execution samples. The leading FFT frames were 8-point (244), 64-point (223) and 16-point (209). The 8192-point frame had 89 samples. JFR sampled Java execution. Hardware counter measurements for the combine passes are still open.
- A follow-up A/A run used three separate JVMs, three repeats per size per JVM, and a different size order in each JVM. The ranges of median A/B ratios were 0.886–1.111 at 1024, 0.784–1.129 at 2048, 0.911–1.154 at 4096, and 0.934–1.008 at 8192. Separate JVMs did not eliminate the spread. Raw logs are in `C:\temp\fft-aa-forks-20261215-235515`.
- WPR listed cache-miss counters. In the non-elevated session, Xperf failed to configure `CacheMisses`, and WPR reported no active PMC sources. No hardware-counter data was collected.

## Open

- Benchmark warmup policy, decided 14 Dec 2026: every new measurement of optimized code uses at least 10,000 warmup iterations, as `CLAUDE.md` requires. The 10 Dec report keeps its original protocol (2 warmup, 200 ms) as a historical record and is not re-run. Any comparison that uses the old protocol must say so.
- The 8192 dedicated kernel is the largest remaining cost among the dedicated sizes. The leaf-stride, radix-4 and buffer-passing hypotheses were not supported. A hardware-counter profile can test whether the combine passes are memory-bound. Use the local A/A spread when evaluating candidate gains.
- GitHub reported `CI Build and Test` as `disabled_manually` on 15 Dec 2026. The owner had it re-enabled on 29 Dec 2026: [run on `339a411`](https://github.com/hedoluna/fft/actions/runs/52629672601) passed on Java 17 and 21 and both JMH runner jobs.

## Tooling

- Launch JMH from the repository root with `.\run-jmh-benchmarks.bat` on Windows, or `./run-jmh-benchmarks.sh` elsewhere.
- Compare results with `python scripts/compare_jmh.py BASELINE.json NEW.json --filter "..."`.
- On the Windows checkout at `D:\repos\fft`, PATH resolves Maven 3.9.9 at `D:\apache-maven-3.9.9\bin\mvn.cmd`.
