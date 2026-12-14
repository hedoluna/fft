# Status — fft

Maintenance state as of December 14, 2026. Start with the [documentation index](../DOCUMENTATION_INDEX.md) for user and contributor guides.

## Done on December 14

- Documentation of the December 13 and 14 sessions merged into `main` as PR #69 (merge commit `f4aafa7`). Its branches were deleted, local and remote.
- Four-step experiment for 65536 is on `main`: [note](../docs/performance/FOUR_STEP_65536_EXPERIMENT_DEC2026.md) and [evidence](../docs/performance/data/2026-12-13-four-step-65536/).
- Leaf-stride probe by size, with evidence on `main` under `docs/performance/data/2026-12-14-stride-probe-by-size/`. The stride penalty does not explain the 8192 kernel (ratio 1.07×, leaves about 16% of the transform). At 16384 it is small (2.7× on leaves, about 15% of the time). It is large only at 65536 (about 13×), where the four-step attempt did not recover it. Details: [session notes, December 14](../docs/performance/SESSION_NOTES_2026-12-14.md).
- The combined Claude Code status line is merged into `C:\dev\tools` `master` as PR #1 (merge commit `7b2e4a6`). It is a user-level setting, not part of this repository.

## Done later on December 14

- Status line in this repo: the project `.claude/settings.json` `statusLine` was removed, so the global combined bar (with the OpenWolf segment) shows inside `C:\dev\fft` too. Merged into `main` directly.
- Session files no longer tracked: `.wolf/token-ledger.json` and `.wolf/cron-state.json` (runtime state, now ignored).
- Validation numbers updated from a `mvn clean verify` run on 14 December: 755 unit tests (754 passed, 1 skipped), 8 integration tests passed, line coverage 92.6%, branch 83.5%. The 10 December report keeps its record and gets a dated note.
- Performance experiments closed (test-scope records, `src/main` unchanged): radix-4 (slower at most sizes), buffers passed down instead of `ThreadLocal` per node (no gain), A/A noise floor about 4%. Numbers are in the commit messages of `exp/radix4-8192`, `exp/threadlocal-workspace` and `exp/measurement-aa`.
- Priorities by use case: audio and music 1024–4096 (demos use 4096 at 44.1 kHz), finance 128–1024, 16384 and above mostly specialised.

## Done in the December 13 session

- The JMH launchers work on Windows: `run-jmh-benchmarks.bat` uses `%MVN%`, and `run-jmh-benchmarks.sh` converts the classpath with `cygpath` on Git Bash. Merged as PR #68 (squash `cec136f`). The PR had only Vercel checks; the Java CI did not run on it.
- `scripts/compare_jmh.py` compares JMH JSON files case by case.
- Profiling of sizes 16384 and 65536 with JFR and a two-fork repeat. The 65536 gap to `FFTBase` (1.60×) is reproduced. The 16384 ratio of 2.17× from December was not reproduced (3.66× here).
- Four-step decomposition for 65536 tested: correct (error 6e-15 against `FFTBase`) but not faster than the current implementation (0.87–0.97×). Not adopted.

Full record, with who asked what and what did not work: [session notes, December 13](../docs/performance/SESSION_NOTES_2026-12-13.md).

## Open

- Benchmark warmup policy, decided 14 Dec 2026: every new measurement of optimized code uses at least 10,000 warmup iterations, as `CLAUDE.md` requires. The 10 Dec report keeps its original protocol (2 warmup, 200 ms) as a historical record and is not re-run. Any comparison that uses the old protocol must say so.
- The 8192 dedicated kernel is the largest remaining cost among the dedicated sizes. The leaf-stride, radix-4 and buffer-passing hypotheses were not supported. The next step needs a new hypothesis from a finer profile, measured with the noise floor above in mind.
- `run_tests.bat` still calls `mvn` directly and checks `where mvn`, the same PATH assumption that the JMH launcher had.
- Java CI did not run on PR #68 or PR #69. Run `mvn clean verify` before relying on the launcher changes.

## Tooling

- Launch JMH from the repository root with `.\run-jmh-benchmarks.bat` on Windows, or `./run-jmh-benchmarks.sh` elsewhere.
- Compare results with `python scripts/compare_jmh.py BASELINE.json NEW.json --filter "..."`.
- Maven is at `C:\dev\tools\apache-maven-3.9.16\bin\mvn.cmd` on this machine.
