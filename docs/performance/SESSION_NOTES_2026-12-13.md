# Session notes: benchmarks, launchers and FFT profiling (December 13, 2026)

Factual record of one working session: what was asked, what was done, what worked, what did not, and what to do next. Numbers come from the JSON and log files named in each section. Times are as recorded in the logs.

## 1. Requests, in order

| # | Request (translated from Italian) | Outcome |
|---|---|---|
| 1 | "Rerun the benchmarks" | Ran the four JMH commands from the December report. Done. |
| 2 | "Any improvement ideas?" | Five candidates listed (warmup policy, launcher, comparison script, runner shell, FFT-only report). |
| 3 | "Try everything and evaluate pros, cons, impact, consequences" | Each candidate was tried and evaluated. |
| 4 | "Commit and push" (launcher and comparison script) | Pushed to a feature branch, then PR #68. |
| 5 | "Merge everything" | Not done as asked. `gh` was missing. Merge was confirmed separately. |
| 6 | "Install what you need" | `gh` 2.106.1 installed via winget. Login completed by the user in the browser. |
| 7 | "Yes, merge PR 68" | Squash-merged. |
| 8 | "Improve the Claude Code status line, use what is in C:\dev\tools" | Combined script written, registered in the global settings. |
| 9 | "Commit the status line script" | Blocked once by the automatic classifier. Pushed after the user said "vabbè vai". |
| 10 | "Are there other performance improvements?" | Proposed profiling 16384 and 65536 before changing code. |
| 11 | "Follow your recommendations" | JFR profiles and a two-fork repeat were run. |
| 12 | "Show me the profile results" / "So? What to do?" | Results shown, next steps proposed. |
| 13 | "I don't know what the truth is, but field evidence is the way. Test and verify" | Allocation profile, stride probe, four-step prototype. |
| 14 | "Commit and push" (four-step note) | Pushed to `docs/four-step-65536-experiment`. |
| 15 | This note and local memory | This document. |

Assistant recommendations that the user accepted: profile before changing code (cited from `CLAUDE.md`); branch before committing on `main`; ask before merging. The user explicitly asked not to invent results.

## 2. Outcomes

### Launchers and tooling (succeeded)

- `run-jmh-benchmarks.bat` called bare `mvn`, which is not on PATH on this machine. It now uses `%MVN%`, defaulting to the project's local Maven.
- `run-jmh-benchmarks.sh` failed on Git Bash with `ClassNotFoundException: org.openjdk.jmh.Main`. Root cause: Java got `:` separators and `/c/...` paths. Fixed with `cygpath -pw` when available. Verified: both launchers list the 36 benchmarks with `-l`.
- `scripts/compare_jmh.py` matches JMH cases by class, method and parameters. Verified on the December archive.
- Merged as PR #68 (squash `cec136f`, 2026-12-13T12:19:27Z). The PR had only Vercel checks. The Java CI did not run on it, so the Maven suite was not run on this branch.

### Benchmarks (December figures confirmed)

Full JMH suite and comparison with `docs/performance/data/2026-12-10-fft-validation`:

- FFT8 optimized 20.6 µs vs 20.5 archived. FFT16 optimized 53.4 µs vs 54.5. FFT16 base 306.5 µs vs 313.1.
- Optimized 8192 132.0 µs vs 130.5. Optimized 32768 674.6 µs vs 699.4. Optimized 65536 3.62 ms vs 3.54 ms.
- Median ratio new/archived across 131 matched cases: 0.94. The full-suite comparison is noisy, because the copy-array cases have very wide intervals in short runs.

### Warmup policy test (inconclusive)

Single benchmark `FFTPerformanceBenchmark.benchmarkFFT8_Optimized`, one fork, three measurement iterations:

- Report configuration (2 warmup, 200 ms): 22.995 ± 21.207 µs.
- 10,000 warmup iterations (1 ms each): 24.581 ± 34.554 µs.

The means are within 7%, and the 10,000-warmup run is wider. This does not justify changing the warmup policy. The conflict between the report protocol and the `CLAUDE.md` rule is still open.

### Profiling 65536 and 16384 (succeeded, with one correction)

Two-fork repeat (`target/fft-16k-64k-repeat2fork.json`):

- 16384: FFTBase 1061.8 µs ± 165.7, optimized 290.5 µs ± 21.4. Ratio **3.66×**.
- 65536: FFTBase 5870.8 µs ± 259.8, optimized 3665.2 µs ± 278.4. Ratio **1.60×**.

The December 16384 ratio of 2.17× was not reproduced; the short December protocol is the likely cause. The 65536 gap was reproduced (1.68× in December, 1.60× here).

JFR, 65536: 53% of samples are in the 8-point leaf `FFTOptimized8.transformToInterleaved`. Hot lines are 75–82, the strided loads.

JFR, 16384: time is spread over several levels, no single hotspot.

### Hypothesis tests (one falsified, one partly supported)

- **Falsified: per-leaf allocations.** Allocation profile for 65536: 2283 of 2414 samples come from `FFTOptimized65536.java:53`, the `new double[SIZE * 2]` output array. Only 126 samples come from the leaf. The leaf's `new double[8]` arrays are not the cause of GC activity.
- **Supported: strided leaf access is expensive.** Isolated probe with the real leaf stride (8192): 1403–1873 µs per sweep, against 111–261 µs contiguous. That is about half the transform, consistent with the 53% JFR share.
- **Four-step prototype, not faster.** Correct: max error 6.3e-15 against `FFTBase`, both directions. Speed against the current 65536 in one JVM: 0.87–0.97×. The strided cost moves into the extra passes and into the eight 8192-point sub-transforms (about 1 ms together). Not merged into `src/main`.

### Status line (succeeded)

- New script `C:\dev\tools\statusline\statusline-combined.sh`. Base is the canonical `claude-active-node` variant, plus repo dirty count, ahead/behind, session cost and the OpenWolf segment. Tested with the exact registered command from another directory: exit 0 and full line.
- Registered in `C:\Users\Lenovo\.claude\settings.json` as `statusLine` with the absolute Git Bash path.
- Committed on `feat/statusline-combined` in the `C:\dev\tools` repo (commit `8618a76`, pushed). No PR opened.

## 3. What did not work, and corrections

- **Warmup comparison run used a regex that matched two benchmarks** (`benchmarkFFT8_Optimized` and `..._WithInputClone`). The later run anchored the pattern with `$`.
- **Second warmup run was blocked by JMH's lock** (`jmh.lock`) left by a background run still in progress. I did not kill any process; I waited for the PID to exit.
- **`mvn clean test-compile` cannot run while JMH forks use `target/`.** I waited before testing the launchers.
- **`cmd.exe` launched from Git Bash did not find the `.bat`** because the working directory was wrong. The absolute path worked.
- **First four-step prototype was about 1.8× slower** (ratio 0.56 against the current 65536) because of `Math.cos`/`Math.sin` computed per element. Fixed with a precomputed table. Measured again after the fix.
- **Second four-step version still lost** after the strided passes were blocked. The reason is in section 2.
- **Commit to the tools repo failed** with "Author identity unknown". The branch push had already published the old commit `c63684b`. Fixed by committing with `-c user.name` and `-c user.email` for that commit only, then pushing the new commit (`8618a76`).
- **Automatic classifier blocked the first commit-and-push** of the status line script. The user approved it with "vabbè vai", and it went through.
- **I first stated that the leaf `new double[8]` arrays were the likely GC source.** The allocation profile falsified it. Recorded as a correction in section 2.
- **I first called the status line complete without verifying the OpenWolf segment.** The segment is wired and runs with exit 0, but it prints only when there is queued activity, so it was never seen rendering live.

## 4. Who said what (decisions that shaped the session)

- The user asked to rerun the benchmarks (request 1), then asked for ideas, then asked to try them all and evaluate.
- The user said "merge everything" and later "yes, merge PR 68". The merge happened only after the second message, which the assistant asked for explicitly.
- The user said "install what you need". `gh` was installed, and login was completed by the user in the browser.
- The user said "commit and push" twice, and "commit the status line script" once (later approved with "vabbè vai" after the classifier block). Each commit was made on a new branch, because the working branch was `main` or `master`.
- The user said field evidence is the way to decide. This became the rule for the performance work.
- Automatic systems (the commit classifier, and a `Notification` hook that appeared in `~/.claude/settings.json` on disk between reads) are not user decisions. The hook was not added by the assistant; it is recorded here only as observed.

## 5. Open items

- `docs/four-step-65536-experiment` branch (commit `936dee2`) has no PR yet. Decide whether to open one, and whether the note should be linked from `DOCUMENTATION_INDEX.md`.
- `feat/statusline-combined` in `C:\dev\tools` has no PR yet.
- Project `.claude/settings.json` (tracked) still sets `statusLine` to the OpenWolf segment only. Changing it needs a commit in `fft`.
- Warmup policy: the report protocol (2 warmup, 200 ms) conflicts with the `CLAUDE.md` rule (10,000 warmup iterations for optimized code). Needs a decision, then a larger test with more forks.
- The Java CI did not run on PR #68. Run `mvn clean verify` before relying on the launcher changes in CI.
- The 8192 kernel is the largest remaining cost among the dedicated sizes. No hypothesis is ready for it yet.
- The machine-setup inventory describes a canonical status line that no longer exists at `~/.claude/statusline-command.sh`.

## 6. Evidence locations

- Benchmarks: `target/fft-jmh.json`, `target/fft-jmh-fallback.json`, `target/fft-jmh-small-repeat.json`, `target/fft-jmh-large-repeat.json`, `target/fft-16k-64k-repeat2fork.json` (these are build outputs, not committed).
- Four-step experiment: `docs/performance/FOUR_STEP_65536_EXPERIMENT_DEC2026.md` and `docs/performance/data/2026-12-13-four-step-65536/`.
- JFR recordings: scratchpad folder `jfr\`, not committed.
