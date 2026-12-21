# Performance experiments, December 2026: register

Register of every performance hypothesis tested in December 2026, with the method, the result and where the code or evidence is. Read this before proposing an optimization, so that a tested idea is not repeated without a reason.

Experiments E1–E6 below were test-scope prototypes and did not change `src/main`. The later FFT-256 real-input optimization is described separately in [the December 20 report](FFT256_EXPERIMENT_2026-12-20.md).

## Method rules that came out of the work

- **Measure A against B, interleaved.** Alternate the two implementations in each round, and report the ratio A/B (above 1 means B is faster).
- **Warm-up.** 10,000 warm-up calls per implementation, as `CLAUDE.md` requires for optimized code. The in-process harness is not JMH; it is good for screening, not for final numbers.
- **Noise floor.** A/A test (same implementation against itself, three repeats, sizes 1024–8192): best ratios 0.973–1.018, median ratios 0.960–1.016. Effects below about 4% cannot be resolved with one run.
- **Replicate across runs.** A result that appears in one series must appear again in a second series before it is believed. The +3% at 2048 appeared in one series and did not reproduce in the next (see E4).
- **Check correctness before timing.** Each prototype is tested against `FFTBase` (forward and inverse) and against the factory's implementation before any timing.
- **Profile sampling is indicative.** JFR gave 261 samples for 2048 and 848 for 4096. The per-function shares are rough, and attribution after inlining can be wrong (E5).

## Register

| ID | Hypothesis | Method | Result | Where |
|---|---|---|---|---|
| E1 | Four-step decomposition of 65536 avoids the strided 8-point leaves | Prototype, correctness vs `FFTBase`, best-of-batches | Correct (error 6e-15) but 0.87–0.97× of the current code. Not adopted. | `FOUR_STEP_65536_EXPERIMENT_DEC2026.md`; branch `docs/four-step-65536-experiment`, commit `936dee2` (Dec 13) |
| E2 | Strided leaf access explains the cost of 8192 and 16384, as it does for 65536 | Probe, one JVM per size, strided vs contiguous leaves | 8192: ratio 1.07×, leaves about 16% of the transform, not supported. 16384: 2.7× on leaves, about 15% of the time, so at most about 10% gain. 65536: 13× on leaves, large but not recovered by E1. | [Session notes, Dec 14](SESSION_NOTES_2026-12-14.md), evidence `data/2026-12-14-stride-probe-by-size/` (sources not committed) |
| E3 | Radix-4 decimation over four 2048-point sub-transforms, for 8192 | `exp/radix4-8192`, commit `d523411` | First version 0.70× (per-k allocations and generic 4×4 loops, an implementation artifact). Fixed version 1.01× best, 1.00× median, one run. | branch `exp/radix4-8192` (merged into `main` as a record) |
| E4 | Radix-4 for every size from 32 to 65536 | `Radix4Generic`, `CandidateBench`; A/B, then replicated | Single run 0.96–1.04. Replicated, three repeats (commit `228fe3e`): 2048 +3–4%, 8192 −1.5%. Six repeats at 1024–8192 (commit `50a20a7`): 2048 +3% in 6 of 6, 8192 −3% in 6 of 6. **All sizes, three repeats (commit `e3b58d9`)**: 2048 median 0.987 (the +3% did not reproduce), 128 +1.7%, 65536 +2.2%, 8192 median 0.912, most other sizes slower. | branch `exp/measurement-aa`, merged as a record |
| E5 | Two `ThreadLocal.get()` calls per recursion node cost 13–16% (JFR); pass the buffers down instead | `WorkspaceRadix2` (one workspace per call), tests and A/B | Single run 0.946–1.052 across 1024–16384. Replicated, three repeats: 0.977–1.042, no consistent effect. Removing the lookups does not recover the time the profile attributed to them. | `exp/threadlocal-workspace`, commit `dcef50e`, merged as a record |
| E6 | (Method) noise floor of the harness | A/A, same implementation against itself | Best 0.973–1.018, median 0.960–1.016 (1024–8192, three repeats) | commit `228fe3e` on `exp/measurement-aa` |
| E7 | Reuse the zero-imaginary buffer for exact FFT-256 instances | JMH alternating baseline/candidate, real and complex, one and four threads | Real input: 6200 → 4136 B/op on the tested JVM. Timing improved in these runs, with substantial noise in the complex control. Subclasses retain fresh arrays. | [FFT-256 experiment](FFT256_EXPERIMENT_2026-12-20.md), including data and limitations |
| E8 | Roll out exact-class `ZERO_IMAGINARY` (E7) to all 14 dedicated sizes (`8`–`65536`) | Full JMH `-prof gc` run (`size=8..65536`, 1 thread, 2 forks, 4+5×400 ms) vs `2026-12-20-all-sizes` baseline | Allocation reduced deterministically by **32.3%–33.3%** across all newly updated sizes (exact parity with complex input; e.g. 65536: 1,572,982 → 1,048,752 B/op, −524 KB/op). Latency comparison in that session was inconclusive due to host load/throttling. | Commit `0381389`; `FFTOptimizedRealOverloadTest` |

### Profile used for E5 (not committed)

JFR, profile setting, 10,000 warm-up calls, 30 s of run, driver kept in the session scratch folder.

- N=2048: 261 samples. `ThreadLocalMap.getEntry` 41 (16%). Combine loops of levels 16 and 1024 about 18–21% each. Leaf kernel `FFTOptimized8` about 11%.
- N=4096: 848 samples. `ThreadLocalMap.getEntry` 113 (13%). Combine loops of levels 16 and 1024 about 16–22%. Leaf kernel `FFTOptimized8` about 14%.

The profile shows the time spread over the recursion levels, with no single hot spot. The `ThreadLocal` share did not translate into a gain (E5).

## Open questions, not tested

- A profile per level with hardware counters, to check whether the combine passes are memory-bound. Not done; it would need a different tool than JFR.
- JMH confirmation of any effect of about 3% or less. Not done; the in-process harness cannot resolve that reliably.
- The warm-up policy for JMH runs. `CLAUDE.md` says 10,000 warm-up iterations. The 10 December report used 2 iterations of 200 ms; it is kept as a historical record (see [STATUS](../../.wolf/STATUS.md)).

## Use cases that set the priority

Sources are mixed in quality. Used only to rank the sizes.

- Repo demos: `AudioConstants.FFT_SIZE = 4096` at 44100 Hz, in the pitch and song-recognition demos (`src/main/java/com/fft/utils/AudioConstants.java`).
- Speech: about 20 ms windows, roughly 256–512 samples at 16 kHz ([CCRMA, Smith](https://ccrma.stanford.edu/%7Ejos/sasp/Spectrogram_Speech.html)).
- Music information retrieval: a 4096-sample frame with a 512-sample hop for chroma ([MIR report](https://jwang44.github.io/assets/605_report.pdf)).
- Finance: windows of 128–1024 in trading tools ([MESA Spectrum, MQL5](https://mql5.com/54vr5)).
- 16384 and above: mainly specialised hardware, with no software source found.

Priority for further work: 1024–4096 first, then 8192. Sizes of 16384 and above are secondary.

## What to do before proposing a new optimization

1. Check this register for the same idea.
2. Write the hypothesis as a number that would change the decision (for example, "more than 5% at 4096 in three repeats").
3. Test it with A/B interleaved and an A/A reference in the same session.
4. Replicate in a second series before believing a result.
