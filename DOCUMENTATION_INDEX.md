# FFT library documentation

| Task | Reference |
|---|---|
| Install the snapshot or run a first transform | [README](README.md) |
| Use the API, select a transform size or process audio | [User guide](USER_GUIDE.md) |
| Understand the transform convention and API contracts | [FFT interface](src/main/java/com/fft/core/FFT.java), [factory](src/main/java/com/fft/factory/FFTFactory.java) |
| Build, test and submit a change | [Contributing](CONTRIBUTING.md) |
| Reproduce performance measurements | [JMH guide](docs/testing/JMH_BENCHMARKING_GUIDE.md) |
| Check numerical accuracy and timings by transform size | [December 2026 verification](docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md) |
| Review FFT-256 real-input allocation and timing measurements | [FFT-256 experiment, December 20](docs/performance/FFT256_EXPERIMENT_2026-12-20.md) |
| Find the raw data, audit source, logs and URL catalogue | [December 2026 evidence archive](docs/performance/data/2026-12-10-fft-validation/README.md) |
| Search all performance evidence by path or SHA-256 and find byte-identical duplicates | [Performance data catalog](docs/performance/data/CATALOG.md) |
| Compare allocations and retained buffers for every dedicated FFT size, with one or four workers | [FFT memory usage](docs/performance/FFT_MEMORY_USAGE.md) |
| Compare CPU time and allocation at every dedicated FFT size | [Full-size benchmark results](docs/performance/data/2026-12-20-all-sizes/README.md) |
| Inspect the original large FFT memory profile | [Large FFT memory profile, December 10](docs/performance/data/2026-12-10-large-fft-memory/README.md) |
| Validate a changed FFT implementation | [Validation framework](docs/testing/VALIDATION_FRAMEWORK.md) |
| Review the December 13 benchmark, launcher and profiling session | [Session notes](docs/performance/SESSION_NOTES_2026-12-13.md) |
| See why the four-step decomposition for size 65536 was not adopted | [Four-step experiment](docs/performance/FOUR_STEP_65536_EXPERIMENT_DEC2026.md) |
| Review the December 14 decisions and the leaf-stride probe by size | [Session notes, December 14](docs/performance/SESSION_NOTES_2026-12-14.md) |
| Check which performance ideas were already tested, with numbers, before proposing a new one | [Performance experiments, December 2026](docs/performance/EXPERIMENTS_DEC2026.md) |
| Run pitch, song and chord examples | [Demo guide](docs/demos/DEMO_DOCUMENTATION.md) |
| Recognize a song from microphone input | [Song recognition how-to](docs/demos/HOWTO_SONG_RECOGNITION.md) |
| Add a song to the demo database | [Song database guide](docs/demos/SONG_DATABASE_GUIDE.md) |
| Review pitch detection accuracy and noise tolerance | [Pitch detection analysis](docs/testing/PITCH_DETECTION_ANALYSIS.md) |
| Find past designs, measurements and reviews | [Archive index](docs/archive/README.md) |
