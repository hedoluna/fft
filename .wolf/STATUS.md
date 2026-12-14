# Status — fft

Maintenance state as of December 13, 2026. Start with the [documentation index](../DOCUMENTATION_INDEX.md) for user and contributor guides.

## Done in the December 13 session

- The JMH launchers work on Windows: `run-jmh-benchmarks.bat` uses `%MVN%`, and `run-jmh-benchmarks.sh` converts the classpath with `cygpath` on Git Bash. Merged as PR #68 (squash `cec136f`). The PR had only Vercel checks; the Java CI did not run on it.
- `scripts/compare_jmh.py` compares JMH JSON files case by case.
- Profiling of sizes 16384 and 65536 with JFR and a two-fork repeat. The 65536 gap to `FFTBase` (1.60×) is reproduced. The 16384 ratio of 2.17× from December was not reproduced (3.66× here).
- Four-step decomposition for 65536 tested: correct (error 6e-15 against `FFTBase`) but not faster than the current implementation (0.87–0.97×). Not adopted. Note and evidence are on branch `docs/four-step-65536-experiment` (commit `936dee2`).

Full record, with who asked what and what did not work: [session notes](../docs/performance/SESSION_NOTES_2026-12-13.md).

## Open

- Benchmark warmup policy: the report protocol (2 warmup iterations, 200 ms) conflicts with the `CLAUDE.md` rule (10,000 warmup iterations for optimized code). The single-benchmark test on `FFT8` optimized was inconclusive. Needs a decision and a larger test.
- The 8192 dedicated kernel is the largest remaining cost among the dedicated sizes. No hypothesis is ready.
- `run_tests.bat` still calls `mvn` directly and checks `where mvn`, the same PATH assumption that the JMH launcher had.
- PR for `docs/four-step-65536-experiment` is not opened; the note is not linked from the index unless that commit lands.
- Java CI for PR #68 did not run. Run `mvn clean verify` before relying on the launcher changes.

## Repositories outside this one

- `C:\dev\tools`, branch `feat/statusline-combined`: combined Claude Code status line (commit `8618a76`). Not merged, no PR.
- The project's tracked `.claude/settings.json` still sets `statusLine` to the OpenWolf segment only. Changing it needs a commit in this repository.

## Tooling

- Launch JMH from the repository root with `.\run-jmh-benchmarks.bat` on Windows, or `./run-jmh-benchmarks.sh` elsewhere.
- Compare results with `python scripts/compare_jmh.py BASELINE.json NEW.json --filter "..."`.
- Maven is at `C:\dev\tools\apache-maven-3.9.16\bin\mvn.cmd` on this machine.
