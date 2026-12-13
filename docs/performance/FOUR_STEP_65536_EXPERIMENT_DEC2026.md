# Four-step prototype for size 65536 (December 13, 2026)

Result: **negative**. The prototype is correct but not faster than the current `FFTOptimized65536`, so `src/main` is unchanged.

## Question

The profile of `FFTOptimized65536` attributes about half of the transform to the 8-point leaf kernel, which reads its inputs with stride 8192. Would gathering the inputs into contiguous blocks first, in a four-step decomposition (65536 = 8 × 8192), reduce the cost?

## What was measured

| Check | Result |
|---|---|
| Leaf kernel, real strides vs contiguous data | strided 1.4–1.9 ms per sweep, contiguous 0.11–0.26 ms |
| Blocked gather of the leaf inputs | about 54 µs |
| Four-step prototype vs FFTBase, forward and inverse | max abs error 6.3e-15 (matches FFTBase convention) |
| Four-step vs current `FFTOptimized65536`, one JVM, best-of batches | 0.87–0.97× across rounds |

Sources and raw output: [`data/2026-12-13-four-step-65536/`](data/2026-12-13-four-step-65536/).

## Why it does not pay

- The strided leaf cost moves elsewhere: the extra passes (gather, leaf output, twiddles, extraction and scatter) absorb the saving.
- Eight 8192-point sub-transforms take about 1 ms in total with `FFTOptimized8192`. They set the floor of this design, so the decomposition cannot beat the current code by much.
- Earlier versions of the prototype were slower for implementation reasons (per-element `cos`/`sin`, then strided transposes); those were fixed before the numbers above.

## Caveats

- The timing harness is a single-process best-of loop, not JMH. Differences below about 5% are within noise.
- The current `FFTOptimized65536` measured 1.7–2.3 ms in this harness and 3.7 ms in the 2-fork JMH run. The absolute gap between the two methods is large, but the relative comparison is the one that matters here.

## Related

- `FFTOptimized8192` profile (JFR, 484 samples): time is spread over the recursion levels, with the 8-point leaf at 22%. No single hotspot.
- Next lever for sizes 8192 and up is the sub-transform kernel itself, which needs its own hypothesis before any code change.
