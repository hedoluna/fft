# Fast Fourier Transform (FFT) Library

[![CI Build](https://github.com/hedoluna/fft/actions/workflows/ci.yml/badge.svg)](https://github.com/hedoluna/fft/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/hedoluna/fft/branch/main/graph/badge.svg)](https://codecov.io/gh/hedoluna/fft)
[![License: Unlicense](https://img.shields.io/badge/license-Unlicense-blue.svg)](http://unlicense.org/)
[![Java Version](https://img.shields.io/badge/Java-17%2B-orange.svg)](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)
[![Maven Central](https://img.shields.io/badge/Maven-2.1.0--SNAPSHOT-green.svg)](pom.xml)
[![Ask DeepWiki](https://deepwiki.com/badge.svg)](https://deepwiki.com/hedoluna/fft)

A Java FFT library with a reference implementation, factory-based selection, size-specific optimized implementations for FFT-8 and FFT-16, and audio analysis demos built on top of the FFT primitives.

Based on the algorithms originally published by E. Oran Brigham "The Fast Fourier Transform" 1973, in ALGOL60 and FORTRAN.  
Originally written in the summer of 2008 during holidays in Sardinia by Orlando Selenu.  
Enhanced and refactored in 2025 with modern Java patterns, comprehensive testing, and advanced audio processing capabilities.

## ✨ Key Features

- **🚀 Performance-Oriented Core**: `FFTOptimized8` through `FFTOptimized65536` (every power of two, radix-2 decomposition chain, each built on the previous size) are auto-selected; sizes 2/4 and above 65536 use `FFTBase`
- **🏭 Factory Pattern**: Automatic implementation selection via `DefaultFFTFactory`
- **⚡ Core Optimizations**: cached twiddle factors, cached bit-reversal tables, and efficient array copying in `FFTBase`
- **🎯 Type Safety**: Modern API with immutable result objects and rich data extraction
- **🧪 Comprehensive Testing**: large JUnit suite covering correctness, factory behavior, demos, performance checks, and regression scenarios
- **🎵 Audio Processing**: Real-time pitch detection (0.92% error), song recognition using Parsons code, chord detection
- **📦 Minimal Dependencies**: Core depends only on the SLF4J API (logging); audio demos use `javax.sound` from the JDK
- **🔧 Maven Build**: Modern build system with JaCoCo coverage gate at `verify` (≥90% line, ≥80% branch on library code)
- **🆓 Public Domain**: Completely free for any use, commercial or academic

## 📦 Package Structure

```
com.fft.core/         # Core FFT interfaces, algorithm, and performance caches
├── FFT.java                  # Main FFT interface
├── FFTBase.java              # Generic reference implementation / fallback for unspecialized sizes
├── FFTResult.java            # Immutable result wrapper
├── FFTMath.java              # Shared math helpers
├── TwiddleFactorCache.java   # Precomputed cos/sin tables
└── BitReversalCache.java     # Cached bit-reversal tables

com.fft.factory/      # Implementation selection and factory pattern
├── FFTFactory.java   # Factory interface
├── DefaultFFTFactory.java # Default implementation with auto-discovery
└── FFTImplementationDiscovery.java # Auto-registration system

com.fft.optimized/    # Size-specific optimized implementations
├── FFTOptimized8.java        # 8-point FFT with complete loop unrolling
├── FFTOptimized16.java       # 16-point FFT built on FFT-8 blocks
├── FFTOptimized32.java       # 32-point FFT, radix-2 split on FFT-16 blocks
├── FFTOptimized64.java       # 64-point FFT, radix-2 split on FFT-32 blocks
├── FFTOptimized128.java      # 128-point FFT, radix-2 split on FFT-64 blocks
├── FFTOptimized256.java      # 256-point FFT, radix-2 split on FFT-128 blocks
├── FFTOptimized512.java      # 512-point FFT, radix-2 split on FFT-256 blocks
├── FFTOptimized1024.java     # 1024-point FFT, radix-2 split on FFT-512 blocks
├── FFTOptimized2048.java     # 2048-point FFT, radix-2 split on FFT-1024 blocks
├── FFTOptimized4096.java     # 4096-point FFT, radix-2 split on FFT-2048 blocks
├── FFTOptimized8192.java     # 8192-point FFT, radix-2 split on FFT-4096 blocks
├── FFTOptimized16384.java    # 16384-point FFT, radix-2 split on FFT-8192 blocks
├── FFTOptimized32768.java    # 32768-point FFT, radix-2 split on FFT-16384 blocks
├── FFTOptimized65536.java    # 65536-point FFT, radix-2 split on FFT-32768 blocks
├── OptimizedFFTFramework.java # Historical/deprecated optimization scaffold
└── OptimizedFFTUtils.java    # Shared optimized helpers

com.fft.utils/        # Utility classes and helpers
├── FFTUtils.java     # Convenience methods and legacy API
└── PitchDetectionUtils.java # Advanced pitch detection algorithms

com.fft.demo/         # Advanced demonstration applications
├── PitchDetectionDemo.java     # Real-time pitch detection
├── RealTimeSongRecognitionDemo.java # Live whistle/hum song recognition
├── SongRecognitionDemo.java    # Melody recognition using Parsons code
├── ChordRecognitionDemo.java   # Multi-pitch chord detection
├── SimulatedPitchDetectionDemo.java # Performance validation
├── ParsonsCodeUtils.java       # Music information retrieval utilities
└── RefactoringDemo.java        # Migration examples
```

## 🚀 Quick Start

### Maven Dependency
Add to your `pom.xml`:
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

### Advanced Usage

```java
import com.fft.factory.DefaultFFTFactory;
import com.fft.core.FFT;

// Factory-based implementation selection
DefaultFFTFactory factory = new DefaultFFTFactory();
FFT implementation = factory.createFFT(1024);
FFTResult result = implementation.transform(realPart, imagPart, true);

// Direct optimized implementation usage
FFTOptimized8 fft8 = new FFTOptimized8();
FFTResult result8 = fft8.transform(realData, imagData, true);
```

### Utility Methods

```java
import com.fft.utils.FFTUtils;

// Create a custom factory and inspect registry details
FFTFactory factory = FFTUtils.createFactory();
System.out.println(factory.getRegistryReport());

// Query which implementation would handle a given size
String info = FFTUtils.getImplementationInfo(1024);

// Zero pad to the next power of two
double[] padded = FFTUtils.zeroPadToPowerOfTwo(rawSignal);
int nextSize = FFTUtils.nextPowerOfTwo(300); // 512
```

### Legacy API (Backward Compatibility)

```java
// Legacy API still works (deprecated but maintained)
double[] result = FFTUtils.fft(realPart, imagPart, true);
double[] magnitudes = FFTUtils.getMagnitudes(result);
```

## 🎵 Audio Processing Capabilities

### 🎯 Advanced Pitch Detection (Updated May 2026)

**UPDATE**: The library uses the **spectral FFT-based method as primary** (0.92% error). The October 2025 finding that YIN had 40.6% error from subharmonic locking has been **fixed** with a harmonic sieve and the textbook-CMND correction — YIN now measures ~0.9% on clean tones. Spectral stays primary because it is far more robust to noise. See [docs/testing/PITCH_DETECTION_ANALYSIS.md](docs/testing/PITCH_DETECTION_ANALYSIS.md) for complete details and re-measured evidence.

The library features state-of-the-art pitch detection using a hybrid approach:

- **Spectral Method (Primary)**: FFT-based peak detection with **0.92% error**
  - Parabolic interpolation for sub-bin accuracy
  - Harmonic analysis for fundamental frequency extraction
  - Faster than YIN (O(N log N) vs O(N²))
- **YIN Algorithm (Validation)**: Autocorrelation-based with a harmonic sieve
  - Comparable to spectral on clean tones since the harmonic-sieve fix (no longer locks onto subharmonics)
  - Used as a cross-check; degrades under heavy noise
- **Hybrid Approach**: Combines both methods for best accuracy
  - Results averaged when both agree (within 5%)
  - Subharmonic cross-check prevents octave errors
- **Voicing Detection**: RMS-based sound/silence discrimination
- **Median Filtering**: Reduces pitch jitter for stable detection

```java
import com.fft.utils.PitchDetectionUtils;
import com.fft.demo.PitchDetectionDemo;

// Recommended: Hybrid pitch detection (spectral + YIN validation)
double[] audioBuffer = captureAudio();
PitchDetectionUtils.PitchResult result = PitchDetectionUtils.detectPitchHybrid(audioBuffer, 44100.0);
if (result.isVoiced) {
    System.out.printf("Detected: %.2f Hz (confidence: %.2f)\n",
        result.frequency, result.confidence);
}

// Real-time pitch detection from microphone
PitchDetectionDemo demo = new PitchDetectionDemo();
demo.runDemo(); // Spectral method (primary) + YIN cross-check, 0.92% error
```

### Song Recognition

```java
import com.fft.demo.SongRecognitionDemo;
import com.fft.demo.ParsonsCodeUtils;

// Initialize song recognition system
SongRecognitionDemo recognizer = new SongRecognitionDemo();

// Recognize melody from audio
double[] melodyAudio = recordMelody();
RecognitionResult result = recognizer.recognizeMelody(melodyAudio);
System.out.println("Best match: " + result.getSongTitle() + 
    " (confidence: " + result.getConfidence() + ")");

// Generate Parsons code for melody analysis
String parsonsCode = ParsonsCodeUtils.generateParsonsCode(frequencies);
System.out.println("Parsons code: " + parsonsCode); // e.g., "*UDUDRDU"
```

## 📊 Performance Characteristics

### Current Implementation Snapshot

| Size | Implementation selected by factory | Notes |
|------|------------------------------------|-------|
| 8 | `FFTOptimized8` | Specialized implementation with complete loop unrolling |
| 16 | `FFTOptimized16` | Radix-2 split built on two `FFTOptimized8` blocks |
| 32 | `FFTOptimized32` | Radix-2 split built on two `FFTOptimized16` blocks |
| 64 | `FFTOptimized64` | Radix-2 split built on two `FFTOptimized32` blocks |
| 128 | `FFTOptimized128` | Radix-2 split built on two `FFTOptimized64` blocks |
| 256 | `FFTOptimized256` | Radix-2 split built on two `FFTOptimized128` blocks |
| 512 | `FFTOptimized512` | Radix-2 split built on two `FFTOptimized256` blocks |
| 1024 | `FFTOptimized1024` | Radix-2 split built on two `FFTOptimized512` blocks |
| 2048 | `FFTOptimized2048` | Radix-2 split built on two `FFTOptimized1024` blocks |
| 4096 | `FFTOptimized4096` | Radix-2 split built on two `FFTOptimized2048` blocks |
| 8192 | `FFTOptimized8192` | Radix-2 split built on two `FFTOptimized4096` blocks |
| 16384 | `FFTOptimized16384` | Radix-2 split built on two `FFTOptimized8192` blocks |
| 32768 | `FFTOptimized32768` | Radix-2 split built on two `FFTOptimized16384` blocks |
| 65536 | `FFTOptimized65536` | Radix-2 split built on two `FFTOptimized32768` blocks |
| other power-of-two sizes | `FFTBase` | Uses cached twiddle factors and cached bit-reversal tables |
| non power-of-two sizes | not supported directly | Use `FFTUtils.zeroPadToPowerOfTwo(...)` first |

The repository contains historical benchmark reports under `docs/performance/`, but the current codebase should be understood as:
- specialized optimized implementations for FFT sizes 8 and 16
- one general-purpose `FFTBase` implementation for the remaining supported sizes
- performance-sensitive caches integrated into the base implementation

**Performance Breakdown (from [docs/performance/PROFILING_RESULTS.md](docs/performance/PROFILING_RESULTS.md)):**
```
Size 256 (before twiddle cache):
- Twiddle factors: 56.1% of time
- Butterfly operations: 4.2%
- Bit-reversal: 3.2%

Size 256 (with twiddle cache):
- Twiddle factors: ~17% of time (3.2x faster!)
- Overall improvement: 30-50% faster execution
```

### Optimization Notes

The current optimization strategy is conservative:
- specialize the small FFT-8 and FFT-16 cases where unrolling/block reuse is manageable
- keep the larger-size implementation centralized in `FFTBase`
- rely on shared caches and validation tests instead of duplicating many size-specific classes

### Audio Processing Performance
- **Real-time Capability**: 44.1 kHz sampling rate supported
- **Pitch Detection Speed**: ~3,700 spectral detections/second on 4096-sample buffers (measured Dec 2026; YIN cross-check ~600/second)
- **Song Recognition**: 60-80% accuracy for partial melody sequences with improved pitch detection
- **Noise Robustness**: Maintains accuracy down to 6dB SNR with voicing detection
- **Pitch Accuracy**: 0.92% error across musical range (80Hz-2000Hz) with the spectral method

## 🔬 Algorithm Details

### Core Algorithm Features
- **Cooley-Tukey FFT**: Classic divide-and-conquer algorithm with O(n log n) complexity
- **Decimation-in-frequency** approach for efficient computation
- **Bit-reversal permutation** for optimal memory access patterns
- **In-place computation** minimizing memory allocation
- **Parseval energy conservation** ensuring mathematical accuracy

### Optimization Techniques
1. **Complete Loop Unrolling**: Eliminates loop overhead for small sizes (demonstrated in FFTOptimized8)
2. **Precomputed Trigonometry**: Hardcoded sine/cosine values avoid runtime calculations
3. **Factory Pattern**: Zero-overhead automatic implementation selection
4. **Immutable Results**: Thread-safe result objects with efficient data access
5. **Cached Twiddle & Bit-Reversal Tables**: Precomputed in `FFTBase` to avoid repeated trig/index work

### Audio Processing Algorithms
1. **Spectral Pitch Detection (primary)**: FFT peak detection with parabolic interpolation (0.92% error)
2. **YIN Algorithm (validation)**: Autocorrelation-based with a harmonic sieve; used to flag subharmonic/octave disagreements
3. **Voicing Detection**: RMS-based sound/silence discrimination
4. **Median Filtering**: Pitch stability enhancement through temporal smoothing
5. **Windowing Functions**: Hamming window implementation for spectral leakage reduction
6. **Peak Detection**: Parabolic interpolation for sub-bin frequency accuracy
7. **Harmonic Analysis**: Fundamental frequency detection from overtone series
8. **Parsons Code**: Complete music information retrieval methodology
9. **Noise Filtering**: Configurable thresholds for robust detection

## 🧪 Testing and Quality

### Test Coverage
- **662 Tests (1 skipped)**: Comprehensive coverage of all functionality (the skipped test is an environment-dependent performance check)
- **Property-Based Testing**: Mathematical properties (Parseval's theorem, energy conservation)
- **Performance Regression Testing**: Automated detection of performance degradation
- **Audio Processing Tests**: Pitch detection accuracy and song recognition validation
- **JaCoCo Integration**: enforced at `verify` — ≥90% line, ≥80% branch coverage on library code (demo package excluded from the gate)

### Quality Gates
- **SpotBugs Analysis**: Static code analysis for bug detection
- **Maven Build**: Automated quality checks and dependency management
- **Comprehensive Documentation**: JavaDoc with examples and performance notes

## 🏗️ Build and Development

### Building from Source
```bash
git clone <repository-url>
cd fast-fourier-transform
mvn clean compile test
```

**Status**: Build succeeds with 752 tests (1 skipped, an environment-dependent performance check). Core functionality is operational with working auto-discovery and factory pattern.

### Running Demos
```bash
# Real-time pitch detection demo
mvn exec:java -Dexec.mainClass="com.fft.demo.PitchDetectionDemo"

# Song recognition demo  
mvn exec:java -Dexec.mainClass="com.fft.demo.SongRecognitionDemo"

# Performance benchmarks
mvn test -Dtest="FFTPerformanceBenchmarkTest"
```

### Code Coverage
```bash
mvn clean test jacoco:report
# Open target/site/jacoco/index.html
```

## 📚 Documentation

Additional details about the demos and testing process are available in the
project documentation:

- [docs/demos/DEMO_DOCUMENTATION.md](docs/demos/DEMO_DOCUMENTATION.md) - comprehensive demo guide
- [docs/demos/DEMO_TESTING_SUMMARY.md](docs/demos/DEMO_TESTING_SUMMARY.md) - summary of demo testing
- [docs/demos/FFT_Library.md](docs/demos/FFT_Library.md) - historical library overview

## Current Status

- Core FFT support is provided by `FFTBase` for power-of-two sizes without a dedicated specialization.
- `FFTOptimized8` through `FFTOptimized65536` (every power of two from 8 to 65536) are the active dedicated optimized implementations currently present.
- Factory auto-discovery is active and currently finds both optimized implementations.
- Audio demos and utilities for pitch, melody, and chord analysis are included.
- Current local verification: `622` tests passed, `0` failures, `0` errors, `8` skipped via `mvn test`.
- **Production Ready**: Enterprise-grade reliability with comprehensive error handling

### 🔄 Future Optimization Opportunities

**Next Steps for True Algorithmic Gains:**
1. **FFT16 Radix-4 DIT**: Use 2 stages instead of 4 (simpler verification, target 1.8-2.0x)
2. **FFT32 Composite**: Leverage 4×FFT8 blocks (reuse proven code, target 2.0-2.5x)
3. **FFT64 Radix-8**: Only 2 stages needed (simpler than 6-stage radix-2, target 2.0-2.5x)
4. **Verification Framework**: Stage-by-stage validation against FFTBase

**Long-term Enhancements:**
- **Template-based code generation** for consistent optimization patterns
- **SIMD vectorization** using Java Vector API (JDK 16+)
- **Split-radix algorithms** for 25% fewer operations
- **Streaming FFT support** for real-time applications

## 📖 Migration Guide

### From Legacy API to Modern API

```java
// OLD (deprecated but still works)
double[] result = FFTUtils.fft(real, imag, true);
double magnitude = Math.sqrt(result[2*i]*result[2*i] + result[2*i+1]*result[2*i+1]);

// NEW (recommended)
FFTResult result = FFTUtils.fft(real, imag, true);
double magnitude = result.getMagnitudeAt(i);
```

### Migration Benefits
- **Type Safety**: Compile-time error detection
- **Performance**: Automatic implementation selection
- **Maintainability**: Cleaner, more readable code
- **Future-Proof**: Foundation for additional features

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
