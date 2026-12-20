# Fast Fourier Transform (FFT) Library

[![CI Build](https://github.com/hedoluna/fft/actions/workflows/ci.yml/badge.svg)](https://github.com/hedoluna/fft/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/hedoluna/fft/branch/main/graph/badge.svg)](https://codecov.io/gh/hedoluna/fft)
[![License: Unlicense](https://img.shields.io/badge/license-Unlicense-blue.svg)](http://unlicense.org/)
[![Java Version](https://img.shields.io/badge/Java-17%2B-orange.svg)](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)
[![Maven artifact](https://img.shields.io/badge/Maven-2.1.0--SNAPSHOT-green.svg)](pom.xml)
[![Ask DeepWiki](https://deepwiki.com/badge.svg)](https://deepwiki.com/hedoluna/fft)

A Java library for real and complex FFTs with automatic implementation selection and audio analysis demos.

Based on the algorithms originally published by E. Oran Brigham "The Fast Fourier Transform" 1973, in ALGOL60 and FORTRAN.  
Originally written in the summer of 2008 during holidays in Sardinia by Orlando Selenu.  
Enhanced and refactored in 2025 with modern Java patterns, comprehensive testing, and advanced audio processing capabilities.

The library provides an immutable `FFTResult`, automatic selection for every positive power-of-two length and dedicated implementations for the powers of two from 8 through 65536. [Supported sizes and fallback behavior](USER_GUIDE.md#optimal-sizes-for-this-library)

## 🚀 Quick Start

### Maven Dependency
With JDK 17+ and Maven, build and install the snapshot locally, then add the dependency to your project's `pom.xml`. The installation is local to that Maven repository; other machines need to install the snapshot themselves or obtain it from a repository where it has been published.

```bash
git clone https://github.com/hedoluna/fft.git
cd fft
mvn clean install
```

```xml
<dependency>
    <groupId>com.fft</groupId>
    <artifactId>fast-fourier-transform</artifactId>
    <version>2.1.0-SNAPSHOT</version>
</dependency>
```

### Basic Usage (New API)

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;

// Simple FFT with automatic implementation selection
double[] signal = {1, 2, 3, 4, 5, 6, 7, 8};
FFTResult result = FFTUtils.fft(signal);

// Extract results using type-safe methods
double[] magnitudes = result.getMagnitudes();
double[] phases = result.getPhases();
double[] powerSpectrum = result.getPowerSpectrum();

// Access individual elements
double firstMagnitude = result.getMagnitudeAt(0);
double firstPhase = result.getPhaseAt(0);
```

Input length must be a positive power of two; use `FFTUtils.zeroPadToPowerOfTwo` for a nonempty input of another length. The factory selects a registered implementation for the size and falls back to `FFTBase` when needed. See the [user guide](USER_GUIDE.md#optimal-sizes-for-this-library) for checking the selection or choosing a class directly. Transforms use `1/sqrt(N)` normalization and a positive exponent for the forward transform; see the [FFT interface](src/main/java/com/fft/core/FFT.java) for the convention.

## Build and verification

With JDK 17 or later and Maven, run `mvn clean verify` for the build and quality checks.

The December 2026 report records the numerical checks, timings by size and the JMH configuration. [FFT validation and benchmarks](docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md)

A later FFT-256 experiment measures the real-input allocation reduction and compares single- and four-thread timings. [FFT-256 experiment](docs/performance/FFT256_EXPERIMENT_2026-12-20.md)

For measured allocations and retained buffers across every dedicated size, with one and four workers, see [FFT memory usage](docs/performance/FFT_MEMORY_USAGE.md).

Browse archived performance datasets by date, topic or SHA-256 in the [performance evidence catalog](docs/performance/data/CATALOG.md). The catalog also reports byte-identical duplicates across collections.

## Documentation

- Use the library, choose a transform size and migrate from the interleaved API. [User guide](USER_GUIDE.md)
- Run the pitch, chord and song recognition examples. [Audio demos](docs/demos/DEMO_DOCUMENTATION.md)
- Find contribution requirements, validation, benchmarking and historical reports. [Documentation index](DOCUMENTATION_INDEX.md)

## 📄 License

This is a public domain implementation completely free of charge.  
I only ask to cite me and send me a link to your work if you're using this.

Have fun with FFTs! They are a great source of inspiration, and when you start learning about these mathematical operators you'll find them everywhere in signal processing, audio analysis, and beyond.

---
**Orlando Selenu** (original implementation, 2008)  
**Enhanced and Refactored** (2025) - Modern Java patterns, audio processing, and comprehensive testing framework

## 🔗 Related Projects

- **Audio Analysis**: Pitch detection and song recognition demonstrate practical FFT applications
- **Music Information Retrieval**: Parsons code implementation for melody analysis
- **Signal Processing**: Foundation for digital signal processing applications
- **Educational**: Reference implementation for learning FFT algorithms

---

*For detailed implementation notes, see [REFACTORING_SUMMARY.md](REFACTORING_SUMMARY.md) and the [documentation index](DOCUMENTATION_INDEX.md).*
