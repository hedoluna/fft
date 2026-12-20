# FFT memory usage

This guide compares the library's `FFTBase` and dedicated FFT implementations using measured examples. Memory depends on transform size, input overload, implementation, JVM, warmup and concurrent workers. The figures below are observations on one machine, not limits or guarantees for an application.

## What the numbers mean

- **Allocated bytes per operation (B/op)** are objects allocated during a measured transform, including the returned `FFTResult` and its result array. This is allocation traffic, not the amount of live memory after garbage collection or the peak heap size. JMH inputs are prepared before measurement; caller-owned input arrays and subsequent getter calls are excluded.
- **Retained memory** is memory still live at the time of a particular measurement. The probe below measured the change in live `double[]` arrays after each worker's first transform, with workers still alive. It does not measure all Java objects, static tables, pre-existing arrays, peak memory or total JVM footprint.
- **Result payload** is `16 × N` bytes for N complex bins: two `double` values per bin. This excludes the array and result-object headers, input arrays, working buffers and caches. Bulk getters such as `getRealParts()` and `getMagnitudes()` allocate additional arrays.

The dedicated implementations reuse per-thread work buffers. The buffers can remain reachable while their threads and thread-local entries remain reachable, so more workers can increase retained memory even when B/op is low. `FFTBase` also uses caches; a zero retained delta in the probe is not a claim that its total retained memory is zero.

## Allocations per transform

The tables show JMH `gc.alloc.rate.norm` in **bytes per operation** for forward transforms. Inputs are prepared outside the measurement and results are consumed. These are measurements on Windows, AMD Ryzen 7 PRO 4750U and Temurin JDK 17.0.21.1; results depend on the JVM and workload. The 256-point real optimized path includes the December 20 zero-buffer optimization.

### 1 worker

| N | Base complex | Optimized complex | Base real | Optimized real |
|---:|---:|---:|---:|---:|
| 1 | 136 | — | 160 | — |
| 2 | 184 | — | 216 | — |
| 4 | 280 | — | 328 | — |
| 8 | 472 | 168 | 552 | 248 |
| 16 | 856 | 296 | 1,000 | 440 |
| 32 | 1,624 | 552 | 1,896 | 824 |
| 64 | 3,160 | 1,064 | 3,688 | 1,592 |
| 128 | 10,312 | 2,088 | 11,352 | 3,128 |
| 256 | 20,552 | 4,136 | 22,616 | 4,136 |
| 512 | 41,033 | 8,232 | 45,145 | 12,344 |
| 1,024 | 81,993 | 16,424 | 90,201 | 24,632 |
| 2,048 | 163,915 | 32,809 | 180,315 | 49,209 |
| 4,096 | 327,758 | 65,577 | 360,543 | 98,361 |
| 8,192 | 655,448 | 131,115 | 721,001 | 196,666 |
| 16,384 | 1,310,824 | 274,834 | 1,441,917 | 393,275 |
| 32,768 | 2,621,582 | 524,354 | 2,883,749 | 786,496 |
| 65,536 | 5,243,123 | 1,048,684 | 5,767,494 | 1,572,963 |
| 131,072 | 10,486,237 | — | 11,534,849 | — |

### 4 workers

| N | Base complex | Optimized complex | Base real | Optimized real |
|---:|---:|---:|---:|---:|
| 1 | 136 | — | 160 | — |
| 2 | 184 | — | 216 | — |
| 4 | 280 | — | 328 | — |
| 8 | 472 | 168 | 552 | 248 |
| 16 | 856 | 296 | 1,000 | 440 |
| 32 | 1,624 | 552 | 1,896 | 824 |
| 64 | 3,160 | 1,064 | 3,688 | 1,592 |
| 128 | 10,312 | 2,088 | 11,352 | 3,128 |
| 256 | 20,552 | 4,136 | 22,616 | 4,136 |
| 512 | 41,032 | 8,232 | 45,144 | 12,344 |
| 1,024 | 81,993 | 16,424 | 90,201 | 24,632 |
| 2,048 | 163,914 | 32,808 | 180,314 | 49,209 |
| 4,096 | 327,756 | 65,576 | 360,540 | 98,361 |
| 8,192 | 655,443 | 131,113 | 720,996 | 196,665 |
| 16,384 | 1,310,814 | 262,186 | 1,441,903 | 393,275 |
| 32,768 | 2,621,554 | 535,228 | 2,883,722 | 798,114 |
| 65,536 | 5,243,061 | 1,231,043 | 5,767,364 | 1,572,953 |
| 131,072 | 10,486,089 | — | 11,534,694 | — |

A dash means no dedicated implementation exists for that size. The generic fallback supports further positive powers of two, subject to available memory; the table cannot cover the unbounded set. At N=256 the exact optimized class reuses a zero-imaginary buffer; subclasses retain fresh-array behavior. See the [FFT-256 A/B experiment](FFT256_EXPERIMENT_2026-12-20.md) for before/after measurements.

Runs used two forks and `-prof gc`. The optimized results for N=4096–65536 use a longer warmup than other entries; [the raw archive](data/2026-12-20-fft-memory-all/README.md) contains both runs. Large optimized cases, especially at four threads, showed allocation variability despite the longer warmup: these rounded scores are observations, not exact per-call requirements or guaranteed savings. The allocation data are not peak heap or retained-memory measurements.

## Retained arrays and workers

The table shows the change in **live `double[]` bytes**, after a worker first performs a complex transform, with shared tables initialized beforehand and workers still alive. It excludes pre-existing arrays, static tables, non-array objects and peak heap. Each case was measured once in a fresh JVM, so small changes and runtime noise should not be overinterpreted.

| N | Base, 1 worker | Optimized, 1 worker | Base, 4 workers | Optimized, 4 workers |
|---:|---:|---:|---:|---:|
| 1 | 0 | — | 0 | — |
| 2 | 0 | — | 0 | — |
| 4 | 0 | — | 0 | — |
| 8 | 0 | 0 | 0 | 0 |
| 16 | 0 | 288 | 0 | 1,152 |
| 32 | 0 | 832 | 0 | 3,328 |
| 64 | 0 | 1,888 | 0 | 7,552 |
| 128 | 0 | 3,968 | 0 | 15,872 |
| 256 | 0 | 8,096 | 0 | 32,384 |
| 512 | 0 | 16,320 | 0 | 65,280 |
| 1,024 | 0 | 32,736 | 0 | 130,944 |
| 2,048 | 0 | 65,536 | 0 | 262,144 |
| 4,096 | 0 | 131,104 | 0 | 524,416 |
| 8,192 | 0 | 262,208 | 0 | 1,048,832 |
| 16,384 | 0 | 524,384 | 0 | 2,097,536 |
| 32,768 | 0 | 1,048,704 | 0 | 4,194,816 |
| 65,536 | 0 | 2,097,312 | 0 | 8,389,248 |
| 131,072 | 0 | — | 0 | — |

A zero delta is not zero total retained memory. The dedicated implementations reuse per-thread work buffers, which may remain reachable while their threads and thread-local entries remain reachable. A real application also retains inputs, results, shared caches and other objects. See the [probe and raw results](data/2026-12-20-fft-memory-all/README.md).

## Reproduce the measurements

Use the [JMH guide](../testing/JMH_BENCHMARKING_GUIDE.md) and add `-prof gc`. Compare the same input overload, size, thread count, JVM and heap settings; run multiple forks and retain the JSON. The [all-size archive](data/2026-12-20-fft-memory-all/README.md) contains the scripts, raw measurements and summary. The earlier [256-point archive](data/2026-12-20-fft-memory/README.md) is a separate longer measurement. Different JDKs and runtime conditions may change both allocation and timing.
