# Session notes: decisions and leaf-stride probe by size (December 14, 2026)

Continues [the December 13 notes](SESSION_NOTES_2026-12-13.md). Covers what was decided after that session, the commit of the documentation, and the stride probe for sizes 8192, 16384 and 65536. Numbers come from `docs/performance/data/2026-12-14-stride-probe-by-size/results.txt` or from the commands quoted in the text.

## 1. Requests and decisions, in order

| # | Message (translated from Italian) | What happened |
|---|---|---|
| 1 | "Let's take stock, and decide what to do" | The state was listed and seven decisions were proposed: documentation commit, PRs for the two open branches, status line in the project, warmup policy, 8192 kernel, `run_tests.bat`, and a local `mvn clean verify`. |
| 2 | "What would you suggest to maximise value?" | Recommended order: (1) commit the documentation; (2) stride probe for 8192 and 16384, which costs little and touches no repo file; (3) fix `run_tests.bat`; (4) keep the report warmup protocol and document the deviation. PRs last. The assistant said the local `mvn clean verify` was lower value than it had first suggested, because PR #68 changed only scripts and a Python file, not `src/`. |
| 3 | "ok" | Approved the first two steps of that order. |

## 2. Documentation commit (succeeded, after one block)

- On the evening of December 13 the commit was blocked by the automatic classifier. Nothing was committed then.
- On December 14, after the "ok", the commit was made on a new branch `docs/session-notes-2026-12-13`, starting from `docs/four-step-65536-experiment` so that the index links to the four-step note resolve.
- Commit `29294a6`: five files (the December 13 notes, `DOCUMENTATION_INDEX.md`, `.wolf/STATUS.md`, `.wolf/cerebrum.md`, `.wolf/buglog.json`). Pushed to `origin`.
- `.wolf/buglog.json` was rebuilt from the committed version, adding only entries 036–040. The first attempt had reformatted the whole file, which made the diff 1334 lines. Reverted to a 97-line addition before committing.

## 3. Stride probe by size (succeeded as a test; answered the question)

Question: does the strided access of the 8-point leaves explain the cost of the dedicated 8192 and 16384 transforms, as it does for 65536?

Method: one JVM per size. Leaf stride is N/8, as used by the recursion. Strided and contiguous leaf sweeps, and the full transform timed without copying the result.

| Size | Strided leaves | Contiguous leaves | Ratio | Leaf share of full transform |
|---:|---:|---:|---:|---:|
| 8192 | 37.6 µs | 35.3 µs | 1.07× | 15.9% |
| 16384 | 75.2 µs | 27.6 µs | 2.7× | 15.0% |
| 65536 | 1413 µs | 109 µs | 13× | 39% (69% in an earlier run) |

Reading:
- **8192: hypothesis not supported.** No meaningful stride penalty; the leaves are about 16% of the transform. A better leaf layout cannot give much.
- **16384: small effect.** The penalty is real but the leaves are only about 15% of the time, so removing it would gain roughly 10% at most.
- **65536: penalty large.** Consistent with the earlier profile, but the four-step attempt on December 13 did not recover it.

## 4. Mistakes made in the probe (corrected before the numbers above)

- **Three sizes in one JVM gave inconsistent totals** (for 16384, 814 µs against 290 µs from JMH). Fixed by running one JVM per size.
- **A `getRealParts()` call inside the timed region** copied a result array and inflated the totals. Replaced by `size()`.
- **Absolute times for 8192 and 16384 are still above the JMH figures** (about 210–235 µs against 132 µs for 8192). This probe is not JMH; only the ratios and shares are used above.
- **The 65536 leaf share varied between runs** (39% and 69%). Treat it as a range.

## 4a. What was not done

- The probe evidence in `docs/performance/data/2026-12-14-stride-probe-by-size/` (sources and `results.txt`) is not committed.
- No pull request was opened for `docs/four-step-65536-experiment`, `docs/session-notes-2026-12-13` or `feat/statusline-combined`.
- `run_tests.bat` still calls `mvn` directly.
- The warmup policy is still undecided.
- `mvn clean verify` was not run on `main` after PR #68.
- The project `.claude/settings.json` status line was not changed.

## 5. Working-tree state at the end of the session

- Modified by the OpenWolf daemon, not committed on purpose: `.wolf/cron-state.json`, `.wolf/memory.md`, `.wolf/token-ledger.json`.
- Untracked, not committed: `docs/performance/data/2026-12-14-stride-probe-by-size/`.

## 6. Next steps, in the order proposed

1. Decide whether the probe evidence is committed, and to which branch.
2. Fix `run_tests.bat` on its own branch (`%MVN%`, as in the JMH launcher).
3. Decide the warmup policy. Keep the report protocol and document the deviation, or run a longer test.
4. Open PRs only when a review is wanted; merge only on explicit confirmation.

> Status at the end of the day: items 1–3 above are done (see section 7). Item 4 changed: the user asked for direct merges to `main` without PRs.

## 7. Later on December 14: outcomes, decisions and mistakes

The requests are paraphrased from the Italian conversation. Commit and merge hashes are on `main` unless marked.

### 7.1 Status line visible inside the project (succeeded)

| Request | What happened |
|---|---|
| "The status line shows up only when Claude is launched from outside this project" | Cause: the project `.claude/settings.json` had its own `statusLine` (OpenWolf segment only), which overrides the global one. That segment prints only when OpenWolf has queued activity. |
| "Do it, following your recommendations" | Removed the project `statusLine` (4 lines). The global `statusline-combined.sh` already renders the OpenWolf segment. Tested the script by hand with sample JSON. |
| User, after the change: the bar now shows something | Confirmed working. |
| "Commit this, I like it" / "push the branch" | Branch `chore/statusline-project-override`, commit `006b1f0`, pushed. No PR (see 7.4). |
| Merged with the next request | Merge `93ae10a`. |

Caveat recorded in the memory: an OpenWolf update may write the project `statusLine` back. If the bar disappears inside the repo, check `.claude/settings.json` first.

### 7.2 Keeping runtime files out of git (succeeded, one restore needed)

| Request | What happened |
|---|---|
| "Merge everything, commit, push, and delete obsolete branches, smart sync" (asked several times) | Inventory first, then act. Only `main` remained, plus the feature branches that were pushed and merged. |
| "If it only creates noise, leave it out" | `.wolf/token-ledger.json` stopped being tracked (merge `5b44364`). |
| "Yes, take it out" | `.wolf/cron-state.json` stopped being tracked (merge `1da06cc`). |
| "Maybe better not to commit them and push them every time" | `.wolf/buglog.json` and `.wolf/memory.md` stopped being tracked (merge `2cd4af7`). Both are listed in the root `.gitignore`. |

Mistake: a merge that deletes a tracked file also deletes it from the working tree. Both `token-ledger.json` and `cron-state.json` disappeared from disk. They were restored from history or from a backup copy, as ignored files. Check for this before any merge that untracks a file.

### 7.3 Test-tree and tooling cleanup

- `C:\dev\tools`: ignored the local Maven install `apache-maven-3.9.16/` and `mvn.bat` (merge `18fb7c2`). The first commit failed because that repo had no git identity. The retry used the identity of the user, set in that repo's local config only.
- `run_tests.bat` (merge `529b071`): it called `where mvn` and bare `mvn`, which fails on this machine. Now it uses `MVN` from the environment, then the project's Maven, then `mvn` on PATH, like `run-jmh-benchmarks.bat`. Only the detection block was run in isolation; the full script was not run, because it runs all tests and benchmarks and ends with `pause`.

### 7.4 Documentation and numbers (succeeded)

- `mvn clean verify` on 14 December: 755 unit tests (754 passed, 1 skipped), 8 integration tests passed, JaCoCo on library code: line 92.6%, branch 83.5%, instruction 94.7%. The gates are 90% line and 80% branch.
- `CLAUDE.md` now states the measured branch figure. The 10 December report keeps its record and has a dated paragraph. Commit `164407d`, on `main` through a short branch, no PR. The `pom.xml` comment that mentions 82.4% is a historical note and was left as it is.
- The JMH tables of 10 December were not re-run.
- The link checker (`check-documentation-links.py`) found no broken links.

### 7.5 Performance work (closed, no gain found)

Full register with numbers: [Performance experiments, December 2026](EXPERIMENTS_DEC2026.md).

- Radix-4 decimation: a first prototype was 0.70× because of allocations and generic loops, not the algorithm. The fixed version was 1.01× once, so the first result was a single run. Replicated over all sizes, it is slower at most sizes. The +3% at 2048 that appeared in one series did not reproduce in the next, and that result is withdrawn.
- Buffers passed down instead of a `ThreadLocal` per node: the JFR profile suggested 13–16%, but removing the lookups gave no measurable gain.
- A/A test: the harness has a noise floor of about 4%, so the effects tested here are at or below it.
- The warm-up policy was decided: 10,000 warm-up calls for new measurements of optimized code (`ad4d245`, recorded in STATUS).
- The experiment branches were merged into `main` as test-scope records (`a7f6d21`, `8da4c92`, `5e2e1c4`). `mvn clean test` before that push: 766 tests, 0 failures, 1 skip. The count rose from 755 because the experiment tests are now in the suite. The branches were then deleted, after checking each one was contained in `main`.

### 7.6 Use cases for the priority of sizes

- The repo's own demos use 4096 at 44100 Hz.
- Public sources, of mixed quality, suggest speech at about 256–512 samples at 16 kHz, music frames of 4096 with a hop of 512, finance windows of 128–1024, and 16384 and above mostly in specialised hardware.
- Priority recorded: 1024–4096 first, then 8192.

### 7.7 What did not work, in one list

- The first radix-4 prototype (0.70×) and the first single-run results at 8192 (later revised).
- The +3% at 2048 (not reproduced).
- The `ThreadLocal` hypothesis (no gain).
- Commit to the tools repo, first attempt (no git identity). Nothing was lost: the branch was empty and was deleted.
- A merge that deleted tracked files from disk (restored).
- `gh` is not installed on this machine, so PR listing with `gh pr list` failed.

### 7.8 Who decided what

- The user chose direct merges to `main` without PRs, and asked to keep logs and runtime state out of commits.
- The user approved the warm-up policy of 10,000 warm-up calls for new measurements, and the experiment priorities.
- The assistant chose the experiment methods (A/B interleaved, A/A reference, replication), and withdrew its own 2048 claim when it failed to reproduce.

### 7.9 Open items

- GitHub Actions: the local record (buglog entry 025) says the workflows were disabled manually on GitHub. Not checked in this session. Re-enabling them is an action for the repository owner.
- The status line has not been checked in a fresh session started from inside `C:\dev\fft` since the change, beyond the user's own confirmation.
- Experiment code (`Radix4Generic`, `WorkspaceRadix2`, `CandidateBench`, `AaNoiseBench`, `Radix4Prototype8192`) is in `src/test` on `main`. Removing it is a separate decision.
