# FFT library documentation

## Getting started & API

| Task | Reference |
|---|---|
| Install the snapshot or run a first transform | [README](README.md) |
| Use the API, select a transform size or process audio | [User guide](USER_GUIDE.md) |
| Understand the transform convention and API contracts | [FFT interface](src/main/java/com/fft/core/FFT.java), [factory](src/main/java/com/fft/factory/FFTFactory.java) |
| Build, test and submit a change | [Contributing](CONTRIBUTING.md) |

## Performance & evidence

| Task | Reference |
|---|---|
| Check tested performance ideas and outcomes (incl. `ZERO_IMAGINARY` rollout E7/E8) | [Performance experiments, December 2026](docs/performance/EXPERIMENTS_DEC2026.md) |
| Reproduce performance measurements | [JMH guide](docs/testing/JMH_BENCHMARKING_GUIDE.md) |
| Check numerical accuracy and timings by transform size | [December 2026 verification](docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md) |
| Compare allocations and retained buffers across all dedicated sizes | [FFT memory usage](docs/performance/FFT_MEMORY_USAGE.md) |
| Browse all raw datasets, logs, SHA-256 hashes and duplicates | [Performance data catalog](docs/performance/data/CATALOG.md) |

## Testing & quality

| Task | Reference |
|---|---|
| Validate a changed FFT implementation | [Validation framework](docs/testing/VALIDATION_FRAMEWORK.md) |
| Review pitch detection accuracy and noise tolerance | [Pitch detection analysis](docs/testing/PITCH_DETECTION_ANALYSIS.md) |

## Demos

| Task | Reference |
|---|---|
| Run pitch, song and chord examples | [Demo guide](docs/demos/DEMO_DOCUMENTATION.md) |
| Recognize a song from microphone input | [Song recognition how-to](docs/demos/HOWTO_SONG_RECOGNITION.md) |
| Add a song to the demo database | [Song database guide](docs/demos/SONG_DATABASE_GUIDE.md) |

## Archive

| Task | Reference |
|---|---|
| Find past designs, measurements, session notes and reviews | [Archive index](docs/archive/README.md) |
