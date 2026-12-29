# FFT Library User Guide

**Version**: 2.1.0-SNAPSHOT
**Last Updated**: December 10, 2026
**Audience**: Developers using the FFT library in their applications

---

## Table of Contents

1. [Introduction](#introduction)
2. [Installation & Setup](#installation--setup)
3. [Quick Start](#quick-start)
4. [Basic Usage](#basic-usage)
5. [Understanding FFT Results](#understanding-fft-results)
6. [Advanced Usage](#advanced-usage)
7. [Audio Processing](#audio-processing)
8. [Performance Optimization](#performance-optimization)
9. [Error Handling](#error-handling)
10. [Troubleshooting](#troubleshooting)
11. [Complete Examples](#complete-examples)
12. [Best Practices](#best-practices)
13. [FAQ](#faq)
14. [Migrating from the interleaved API](#migrating-from-the-interleaved-api)

---

## Introduction

### What is This Library?

This is a high-performance Java implementation of the Fast Fourier Transform (FFT) algorithm. The FFT is used to transform time-domain signals (like audio waveforms) into frequency-domain representations (showing which frequencies are present in the signal).

### When Should I Use This Library?

Use this library when you need to:
- **Analyze audio signals**: Detect pitch, identify frequencies, analyze harmonics
- **Process signals**: Filter, compress, or modify signals in the frequency domain
- **Detect patterns**: Recognize melodies, identify musical notes
- **Real-time analysis**: Process audio streams with low latency
- **Educational purposes**: Learn about FFT algorithms and signal processing

### Prerequisites

- **Java 17 or higher** installed on your system
- **Maven 3.6.3+** for building (if using source code)
- Basic understanding of arrays and signal processing concepts (helpful but not required)

---

## Installation & Setup

Install the local Maven snapshot using the [README quick start](README.md).

Run the installation on the machine that builds the consuming application, then add the dependency shown in the README to that application's `pom.xml`. The snapshot is installed in the local Maven repository; another machine needs its own installation or access to a repository where the artifact has been published.

Maven resolves the library's SLF4J API and Gson dependencies transitively. The library does not include an SLF4J provider at runtime: without one, SLF4J reports a warning and logging uses a no-operation provider. An application can add a compatible provider if it needs logs. If using the JAR without Maven, supply the required dependencies on the classpath as well.

### Verify Installation

Create a simple test program:

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;

public class FFTTest {
    public static void main(String[] args) {
        double[] signal = {1, 2, 3, 4, 5, 6, 7, 8};
        FFTResult result = FFTUtils.fft(signal);
        System.out.println("FFT computed successfully!");
        System.out.println("First magnitude: " + result.getMagnitudeAt(0));
    }
}
```

If this compiles and runs without errors, your installation is successful.

---

## Quick Start

### The Simplest Possible Example

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;

public class SimplestExample {
    public static void main(String[] args) {
        // 1. Create your signal (must be power of 2: 2, 4, 8, 16, 32, ...)
        double[] signal = {1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0};

        // 2. Compute FFT
        FFTResult result = FFTUtils.fft(signal);

        // 3. Get the magnitudes (how strong each frequency is)
        double[] magnitudes = result.getMagnitudes();

        // 4. Print results
        for (int i = 0; i < magnitudes.length; i++) {
            System.out.printf("Frequency bin %d: magnitude = %.2f\n",
                i, magnitudes[i]);
        }
    }
}
```

**Output:**
```
Frequency bin 0: magnitude = 12.73
Frequency bin 1: magnitude = 3.70
Frequency bin 2: magnitude = 2.00
Frequency bin 3: magnitude = 1.53
...
```

The forward and inverse transforms both use a `1/sqrt(N)` normalization. In particular, the first magnitude above is `36/sqrt(8)`, not 36. The forward transform uses a positive exponent; see [FFT conventions](src/main/java/com/fft/core/FFT.java) when comparing complex results with other libraries. Apply the inverse to both result components to reconstruct the input:

```java
FFTResult restored = FFTUtils.fft(result.getRealParts(), result.getImaginaryParts(), false);
double[] original = restored.getRealParts(); // within floating-point precision
```

---

## Basic Usage

### Step 1: Prepare Your Signal

#### Signal Requirements

1. Use a positive power-of-two length. [Size selection](#optimal-sizes-for-this-library)
2. Audio samples commonly use the range −1 to 1. The FFT also accepts values outside that range.
3. Use finite samples if you need finite FFT results. The transform validates array shape and may propagate NaN or infinity. Check finiteness before transforming when your input can contain missing or invalid values.

#### Example: Creating a Signal

```java
// Simple sine wave at 440 Hz (musical note A4)
int sampleRate = 44100; // samples per second
int size = 1024;        // power of 2
double frequency = 440; // Hz
double[] signal = new double[size];

for (int i = 0; i < size; i++) {
    double time = i / (double) sampleRate;
    signal[i] = Math.sin(2 * Math.PI * frequency * time);
}
```

#### What If My Signal Isn't a Power of 2?

Pad a nonempty signal with zeros to the next power of two. This changes the bin spacing but adds no observed samples. The helper allocates a new array even if the input length is already a power of two.

```java
import com.fft.utils.FFTUtils;

double[] mySignal = {1, 2, 3, 4, 5}; // Only 5 samples

// Automatically pad to next power of 2 (8 in this case)
double[] padded = FFTUtils.zeroPadToPowerOfTwo(mySignal);

// Or find the next power of 2 size
int nextSize = FFTUtils.nextPowerOfTwo(mySignal.length);
System.out.println("Next size: " + nextSize); // Prints: 8
```

### Step 2: Compute the FFT

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;

// Simplest way (real signal, imaginary part is zero)
FFTResult result = FFTUtils.fft(signal);

// Forward transform with explicit imaginary input
double[] real = signal;
double[] imag = new double[signal.length]; // All zeros
FFTResult result2 = FFTUtils.fft(real, imag, true);
```

### Step 3: Extract Results

```java
// Get all magnitudes at once
double[] magnitudes = result.getMagnitudes();

// Get individual magnitude
double mag0 = result.getMagnitudeAt(0);

// Get phases (angle of each frequency component)
double[] phases = result.getPhases();
double phase0 = result.getPhaseAt(0);

// Get power spectrum (magnitude squared, useful for energy analysis)
double[] power = result.getPowerSpectrum();

// Get raw complex numbers
double[] realPart = result.getRealParts();
double[] imagPart = result.getImaginaryParts();
```

### Step 4: Interpret Results

#### Frequency Bins

Each index in the result corresponds to a frequency:

```java
int binIndex = 10;  // Which frequency bin
int fftSize = 1024;
int sampleRate = 44100;

// Calculate actual frequency
double frequency = (binIndex * sampleRate) / (double) fftSize;
System.out.printf("Bin %d represents %.2f Hz\n", binIndex, frequency);
```

#### Example: Finding the Dominant Frequency

```java
public static double findDominantFrequency(FFTResult result,
                                           int sampleRate,
                                           int fftSize) {
    double[] magnitudes = result.getMagnitudes();

    // Find the bin with maximum magnitude (skip DC component at 0)
    int maxBin = 1;
    double maxMagnitude = magnitudes[1];

    for (int i = 2; i < magnitudes.length / 2; i++) { // Only first half (Nyquist)
        if (magnitudes[i] > maxMagnitude) {
            maxMagnitude = magnitudes[i];
            maxBin = i;
        }
    }

    // Convert bin to frequency
    double frequency = (maxBin * sampleRate) / (double) fftSize;
    return frequency;
}

// Usage
FFTResult result = FFTUtils.fft(signal);
double dominantFreq = findDominantFrequency(result, 44100, 1024);
System.out.printf("Dominant frequency: %.2f Hz\n", dominantFreq);
```

---

## Understanding FFT Results

### What Do the Results Mean?

After computing an FFT, you get:

1. **Magnitudes**: How strong each frequency component is
   - Higher magnitude = that frequency is more present in the signal
   - The transform is unitary. A bin magnitude depends on the transform length and any window applied, so a magnitude is not directly a sample amplitude.

2. **Phases**: The timing/offset of each frequency component
   - Range: -π to π radians (-180° to 180°)
   - Important for reconstructing the original signal

3. **Power spectrum**: The squared magnitude of each complex bin. With this unitary transform, the sum over all bins equals the input's sum of squared magnitudes, up to rounding. These values have no per-hertz scaling.

### Understanding Frequency Bins

```java
// FFT divides the frequency range into bins
int fftSize = 1024;
int sampleRate = 44100; // Hz

// One-sided bin count for real input, including DC and Nyquist
int oneSidedBins = fftSize / 2 + 1;

// Frequency spacing between bins
double freqResolution = sampleRate / (double) fftSize;
System.out.printf("Bin spacing: %.2f Hz\n", freqResolution);
// Output: Bin spacing: 43.07 Hz

// Maximum frequency (Nyquist frequency)
double maxFreq = sampleRate / 2.0;
System.out.printf("Maximum detectable frequency: %.0f Hz\n", maxFreq);
// Output: Maximum detectable frequency: 22050 Hz
```

### Why Only Use Half the Results?

For real input, bins `k` and `N-k` are complex conjugates. A one-sided magnitude display uses bins 0 through `floor(N/2)`, inclusive. DC is at 0 and, for even N, Nyquist is at `N/2`. Keep both halves for general complex input.

```java
FFTResult result = FFTUtils.fft(signal);
double[] magnitudes = result.getMagnitudes();

// Include the final bin of the one-sided display.
int lastBin = result.size() / 2;
for (int i = 0; i <= lastBin; i++) {
    double frequency = (i * sampleRate) / (double) fftSize;
    System.out.printf("%.2f Hz: magnitude = %.4f\n",
        frequency, magnitudes[i]);
}
```

### DC Component (Bin 0)

- **Bin 0** represents the DC component (0 Hz)
- For real input, its real part equals the signal mean multiplied by √N because the transform is unitary.
- Often not interesting for audio analysis

### Special Considerations

```java
// Recover the signed mean of the real input from the DC bin.
double dc = result.getRealAt(0) / Math.sqrt(fftSize);

// For audio, usually focus on bins 1 to Nyquist
int minBin = 1;
int maxBin = fftSize / 2;

// Human hearing: ~20 Hz to 20,000 Hz
int minAudioBin = (int) Math.ceil(20 * fftSize / (double) sampleRate);
int maxAudioBin = (int) Math.floor(20000 * fftSize / (double) sampleRate);
```

---

## Advanced Usage

### Using the Factory Pattern

For maximum performance, use the factory to get optimized implementations:

```java
import com.fft.factory.DefaultFFTFactory;
import com.fft.core.FFT;
import com.fft.core.FFTResult;

// Create factory
DefaultFFTFactory factory = new DefaultFFTFactory();

// Get implementation for specific size
int size = 1024;
FFT fftImpl = factory.createFFT(size);

// Reuse implementation for multiple transforms
double[] signal1 = new double[size];
double[] signal2 = new double[size];
// ... fill signals ...

FFTResult result1 = fftImpl.transform(signal1, new double[size], true);
FFTResult result2 = fftImpl.transform(signal2, new double[size], true);
```

### Reusing Implementations for Performance

```java
public class FFTProcessor {
    private final FFT fft;
    private final double[] imagBuffer;

    public FFTProcessor(int fftSize) {
        DefaultFFTFactory factory = new DefaultFFTFactory();
        this.fft = factory.createFFT(fftSize);
        this.imagBuffer = new double[fftSize]; // Reuse buffer
    }

    public FFTResult process(double[] realSignal) {
        // Clear imaginary buffer (or reuse if appropriate)
        Arrays.fill(imagBuffer, 0.0);

        // Transform
        return fft.transform(realSignal, imagBuffer, true);
    }
}

// Usage
FFTProcessor processor = new FFTProcessor(1024);

// Process many signals efficiently
for (double[] signal : audioBuffers) {
    FFTResult result = processor.process(signal);
    // ... analyze result ...
}
```

### Transforming Many Frames at Once

`FFTUtils.fftBatch` transforms an array of real-valued frames, for example the
windows of a recording. The results equal those of `FFTUtils.fft` on each frame,
in the same order.

```java
double[][] frames = new double[256][1024];   // fill with your windows
FFTResult[] spectra = FFTUtils.fftBatch(frames, true);
```

From 16384 samples in the batch it uses the common fork/join pool; smaller
batches run on the calling thread. On a Ryzen 7 PRO 4750U with JDK 17, JMH
measured about 1.9 to 4 times the speed of a plain loop from 65536 samples up,
less near the threshold and no gain below it. Measure on your own machine.

### Working with Complex Signals

Most audio signals are real-valued, but sometimes you need complex FFT:

```java
// Complex signal with real and imaginary parts
double[] real = {1.0, 2.0, 3.0, 4.0};
double[] imag = {0.5, 1.0, 1.5, 2.0};

// Forward FFT
FFTResult forward = FFTUtils.fft(real, imag, true);

// Get results
double[] freqReal = forward.getRealParts();
double[] freqImag = forward.getImaginaryParts();

// Inverse FFT to get back original signal
FFTResult inverse = FFTUtils.fft(freqReal, freqImag, false);

// Verify (should match original within numerical precision)
double[] recoveredReal = inverse.getRealParts();
double[] recoveredImag = inverse.getImaginaryParts();
```

### Inverse FFT

Both directions scale by `1 / sqrt(N)`. The forward transform uses a positive exponent and the inverse uses a negative exponent. To filter real input and reconstruct a real signal, apply the same gain to each conjugate pair. The example uses the smaller of the two mirrored bin indices to find the absolute frequency.

```java
FFTResult forward = FFTUtils.fft(signal);
double[] real = forward.getRealParts();
double[] imaginary = forward.getImaginaryParts();
int n = forward.size();

for (int k = 0; k < n; k++) {
    double frequencyHz = Math.min(k, n - k) * sampleRate / (double) n;
    if (frequencyHz < 100.0 || frequencyHz > 1000.0) {
        real[k] = 0.0;
        imaginary[k] = 0.0;
    }
}

FFTResult inverse = FFTUtils.fft(real, imaginary, false);
double[] filteredSignal = inverse.getRealParts();
```

### Windowing Functions

A Hamming window reduces leakage for many spectrum analyses at the cost of a wider main lobe. The helper modifies its input, so copy the samples if another calculation needs the unwindowed values.

```java
double[] windowed = signal.clone();
com.fft.utils.AudioProcessingUtils.applyHammingWindow(windowed);
FFTResult result = FFTUtils.fft(windowed);
```

### Overlapping Windows for Continuous Analysis

For a 1024-sample transform with 50% overlap, consume 512 new samples per update. The first call supplies the complete window. Each subsequent call keeps the newest half of the previous window and replaces the other half. Window a copy to preserve the original samples for the next update.

```java
import com.fft.core.FFT;
import com.fft.core.FFTResult;
import com.fft.factory.DefaultFFTFactory;
import com.fft.utils.AudioProcessingUtils;

public class ContinuousFFTAnalyzer {
    private static final int SIZE = 1024;
    private static final int HOP = SIZE / 2;

    private final FFT fft = new DefaultFFTFactory().createFFT(SIZE);
    private final double[] buffer = new double[SIZE];
    private boolean initialized;

    public FFTResult process(double[] samples) {
        int expectedCount = initialized ? HOP : SIZE;
        if (samples.length != expectedCount) {
            throw new IllegalArgumentException("Expected " + expectedCount + " samples");
        }
        if (initialized) {
            System.arraycopy(buffer, HOP, buffer, 0, HOP);
        }
        System.arraycopy(samples, 0, buffer, SIZE - expectedCount, expectedCount);
        initialized = true;

        double[] windowed = buffer.clone();
        AudioProcessingUtils.applyHammingWindow(windowed);
        return fft.transform(windowed);
    }
}
```

---

## Audio Processing

### Capturing Audio from Microphone

This example requests signed 16-bit, little-endian mono PCM and reads a complete block before decoding it. Pass a positive power-of-two sample count when the result goes straight into an FFT. The audio device must support the requested format.

```java
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

public class AudioCapture {
    public static double[] captureAudio(int sampleRate, int samples)
            throws LineUnavailableException {
        if (sampleRate <= 0 || samples <= 0) {
            throw new IllegalArgumentException("Expected a positive sample rate and sample count");
        }

        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        byte[] buffer = new byte[Math.multiplyExact(samples, format.getFrameSize())];

        try (TargetDataLine microphone = AudioSystem.getTargetDataLine(format)) {
            microphone.open(format);
            microphone.start();
            int bytesRead = microphone.read(buffer, 0, buffer.length);
            if (bytesRead != buffer.length) {
                throw new IllegalStateException("Audio capture ended before the buffer was full");
            }
        }

        double[] audio = new double[samples];
        for (int i = 0; i < samples; i++) {
            int sample = (buffer[2 * i + 1] << 8) | (buffer[2 * i] & 0xFF);
            audio[i] = sample / 32768.0;
        }
        return audio;
    }
}
```

From code that handles `LineUnavailableException`, call `FFTUtils.fft(AudioCapture.captureAudio(44100, 1024))` to analyze one block.

### Pitch Detection (Simple Method)

```java
public class SimplePitchDetector {
    public static double detectPitch(double[] audio, int sampleRate) {
        // Apply window
        double[] windowed = audio.clone();
        com.fft.utils.AudioProcessingUtils.applyHammingWindow(windowed);

        // Compute FFT
        FFTResult result = FFTUtils.fft(windowed);
        double[] magnitudes = result.getMagnitudes();

        // Find peak in typical voice range (80-400 Hz)
        int fftSize = audio.length;
        int minBin = (int) Math.ceil(80.0 * fftSize / sampleRate);
        int maxBin = (int) Math.floor(400.0 * fftSize / sampleRate);

        int peakBin = minBin;
        double peakMag = magnitudes[minBin];

        for (int i = minBin + 1; i <= maxBin; i++) {
            if (magnitudes[i] > peakMag) {
                peakMag = magnitudes[i];
                peakBin = i;
            }
        }

        // Convert to frequency with parabolic interpolation
        double peak = parabolicInterpolation(magnitudes, peakBin);
        return (peak * sampleRate) / fftSize;
    }

    private static double parabolicInterpolation(double[] mags, int index) {
        if (index <= 0 || index >= mags.length - 1) {
            return index;
        }

        double alpha = mags[index - 1];
        double beta = mags[index];
        double gamma = mags[index + 1];

        double offset = 0.5 * (alpha - gamma) / (alpha - 2*beta + gamma);
        return index + offset;
    }
}
```

### Advanced Pitch Detection (Using Library Utilities)

```java
import com.fft.utils.PitchDetectionUtils;
import com.fft.utils.PitchDetectionUtils.PitchResult;
import com.fft.utils.FrequencyUtils;

// Recommended: Hybrid method (spectral + YIN validation)
double[] audio = captureAudio();
PitchResult result = PitchDetectionUtils.detectPitchHybrid(
    audio,
    44100.0  // sample rate
);

if (result.isVoiced) {
    System.out.printf("Pitch: %.2f Hz (confidence: %.2f)\n",
        result.frequency, result.confidence);

    // Convert to musical note
    String note = FrequencyUtils.frequencyToNoteName(result.frequency);
    System.out.println("Musical note: " + note);
} else {
    System.out.println("No pitch detected (silence or noise)");
}
```

### Converting Frequency to Musical Note

`FrequencyUtils` uses equal temperament with A4 at 440 Hz. A positive cents offset is sharp relative to the chosen note.

```java
import com.fft.utils.FrequencyUtils;

double frequency = 442.0;
int nearestNote = FrequencyUtils.frequencyToMidiNote(frequency);
double reference = FrequencyUtils.midiNoteToFrequency(nearestNote);
String noteName = FrequencyUtils.midiNoteToNoteName(nearestNote);
double cents = FrequencyUtils.frequencyDifferenceInCents(reference, frequency);
System.out.printf("%s (%+.1f cents)%n", noteName, cents);
```

---

## Performance Optimization

### Choose the Right FFT Size

```java
// Trade-offs:
// - A longer observed window separates closer tones and adds latency
// - A shorter window can update faster, with wider bins

// For pitch detection: 2048 or 4096 is typical
int pitchFFT = 2048;

// For spectral analysis: 4096 or 8192
int spectrumFFT = 4096;

// For real-time audio: 512 to 2048
int realtimeFFT = 1024;

// Bin spacing:
double resolution = sampleRate / (double) fftSize;
System.out.printf("At FFT size %d: %.2f Hz bin spacing\n",
    fftSize, resolution);
```

### Optimal Sizes for This Library

| Input length | Default implementation |
|---|---|
| 8 through 65536, powers of two | `FFTOptimizedN` when discovered; otherwise `FFTBase` (8 and 16 are explicitly registered) |
| 1, 2, 4 and powers of two above 65536 | `FFTBase`, subject to available memory |
| Other lengths | Pad with `FFTUtils.zeroPadToPowerOfTwo(...)` before transforming |

The factory selects the highest-priority registered implementation for the requested size. Automatic discovery can depend on the class loader and packaging environment; the generic implementation remains the fallback. Inspect the selection in your application with `FFTUtils.getImplementationInfo(n)` or `new DefaultFFTFactory().createFFT(n).getClass().getName()`. `DefaultFFTFactory.getSupportedSizes()` enumerates powers of two from 2 through 65536 plus registered sizes; use `supportsSize(n)` to check a specific length. The dedicated implementations use an unrolled FFT at N=8 and a radix-2 decomposition at larger sizes.

To select an implementation directly:

```java
import com.fft.core.FFT;
import com.fft.core.FFTResult;
import com.fft.optimized.FFTOptimized8;

double[] samples = {1, 2, 3, 4, 5, 6, 7, 8};
FFT fft = new FFTOptimized8();
FFTResult result = fft.transform(samples); // exactly eight samples
```

See the per-size results for measured speed and numerical error. [FFT validation and benchmarks](docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md)

For a real-valued 256-sample transform, the exact `FFTOptimized256` implementation reuses its zero-imaginary input buffer; it still allocates the returned result. Subclasses retain the original fresh-array behavior. The [December 20 experiment](docs/performance/FFT256_EXPERIMENT_2026-12-20.md) reports allocation and timing measurements, including their limitations.

### Reuse Objects

```java
// BAD: Creates new factory and implementation each time
public FFTResult processBad(double[] signal) {
    return FFTUtils.fft(signal); // Convenient but creates objects
}

// GOOD: Reuse factory and implementation
public class EfficientProcessor {
    private final FFT fftImpl;
    private final double[] imagBuffer;

    public EfficientProcessor(int size) {
        DefaultFFTFactory factory = new DefaultFFTFactory();
        this.fftImpl = factory.createFFT(size);
        this.imagBuffer = new double[size];
    }

    public FFTResult process(double[] signal) {
        Arrays.fill(imagBuffer, 0.0);
        return fftImpl.transform(signal, imagBuffer, true);
    }
}
```

### Batch Processing

```java
public class BatchFFT {
    public static List<FFTResult> processBatch(List<double[]> signals) {
        int size = signals.get(0).length;

        // Create implementation once
        DefaultFFTFactory factory = new DefaultFFTFactory();
        FFT fftImpl = factory.createFFT(size);
        double[] imagBuffer = new double[size];

        List<FFTResult> results = new ArrayList<>();
        for (double[] signal : signals) {
            Arrays.fill(imagBuffer, 0.0);
            results.add(fftImpl.transform(signal, imagBuffer, true));
        }

        return results;
    }
}
```

---

## Error Handling

### Common Errors and Solutions

#### 1. IllegalArgumentException: Size not power of 2

```java
// WRONG
double[] signal = new double[1000]; // Not power of 2!

// RIGHT
double[] signal = new double[1024]; // Power of 2

// OR: Use zero-padding
double[] wrongSize = new double[1000];
double[] padded = FFTUtils.zeroPadToPowerOfTwo(wrongSize);
FFTResult result = FFTUtils.fft(padded);
```

#### 2. IllegalArgumentException: Null input

```java
// WRONG
double[] signal = null;
FFTResult result = FFTUtils.fft(signal); // Throws IllegalArgumentException

// RIGHT
if (signal != null && signal.length > 0) {
    FFTResult result = FFTUtils.fft(signal);
} else {
    System.err.println("Invalid signal");
}
```

#### 3. IndexOutOfBoundsException

```java
// WRONG
FFTResult result = FFTUtils.fft(signal);
double mag = result.getMagnitudeAt(result.size() + 10); // Out of bounds!

// RIGHT
int index = 10;
if (index >= 0 && index < result.size()) {
    double mag = result.getMagnitudeAt(index);
} else {
    System.err.println("Index out of range");
}
```

### Robust Error Handling Example

```java
public class RobustFFT {
    public static FFTResult safeFFT(double[] signal) {
        // Validate input
        if (signal == null) {
            throw new IllegalArgumentException("Signal cannot be null");
        }

        if (signal.length == 0) {
            throw new IllegalArgumentException("Signal cannot be empty");
        }

        // Check for NaN or Infinity
        for (int i = 0; i < signal.length; i++) {
            if (Double.isNaN(signal[i]) || Double.isInfinite(signal[i])) {
                throw new IllegalArgumentException(
                    "Signal contains NaN or Infinity at index " + i);
            }
        }

        // Pad to power of 2 if needed
        if (!isPowerOfTwo(signal.length)) {
            signal = FFTUtils.zeroPadToPowerOfTwo(signal);
        }

        // Compute FFT
        try {
            return FFTUtils.fft(signal);
        } catch (Exception e) {
            throw new RuntimeException("FFT computation failed", e);
        }
    }

    private static boolean isPowerOfTwo(int n) {
        return n > 0 && (n & (n - 1)) == 0;
    }
}
```

---

## Troubleshooting

### Problem: FFT Results Look Wrong

**Symptoms**: Magnitudes are all similar, no clear peaks, unexpected values

**Solutions**:

1. **Check if signal is constant**:
```java
double[] signal = ...; // Your signal
boolean allSame = true;
for (int i = 1; i < signal.length; i++) {
    if (signal[i] != signal[0]) {
        allSame = false;
        break;
    }
}
if (allSame) {
    System.out.println("Signal is constant - FFT will be trivial");
}
```

2. **Apply windowing**:
```java
double[] windowed = signal.clone();
com.fft.utils.AudioProcessingUtils.applyHammingWindow(windowed);
FFTResult result = FFTUtils.fft(windowed);
```

3. **Check signal amplitude**:
```java
double max = Arrays.stream(signal).max().orElse(0);
double min = Arrays.stream(signal).min().orElse(0);
System.out.printf("Signal range: [%.3f, %.3f]\n", min, max);

// Normalize if needed
if (max > 1.0 || min < -1.0) {
    double scale = Math.max(Math.abs(max), Math.abs(min));
    for (int i = 0; i < signal.length; i++) {
        signal[i] /= scale;
    }
}
```

### Problem: Pitch Detection Not Working

**Symptoms**: Wrong frequency detected, no frequency detected

**Solutions**:

1. **Check signal level**:
```java
// Calculate RMS
double rms = 0;
for (double sample : signal) {
    rms += sample * sample;
}
rms = Math.sqrt(rms / signal.length);

if (rms < 0.01) {
    System.out.println("Signal too quiet - increase volume or gain");
}
```

2. **Check frequency range**:
```java
// Make sure you're looking in the right frequency range
int minFreq = 80;  // Hz
int maxFreq = 1000; // Hz
int minBin = (int) Math.ceil(minFreq * fftSize / (double) sampleRate);
int maxBin = (int) Math.floor(maxFreq * fftSize / (double) sampleRate);

// Search only in this range
```

3. **Increase FFT size**:
```java
// Collect more samples to distinguish nearby tones
int fftSize = 4096; // Instead of 1024
```

### Problem: Performance is Slow

Check the [selected implementation](#optimal-sizes-for-this-library) and [reuse it](#reusing-implementations-for-performance) when processing consecutive windows of the same size. Prefer per-bin getters when you need only a few values. Choose the shortest observation window that meets your analysis needs, then measure the complete processing path with your input and update rate. For FFT-only measurements, see the [JMH guide](docs/testing/JMH_BENCHMARKING_GUIDE.md).

---

## Complete Examples

### Example 1: Simple Frequency Analyzer

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;

public class FrequencyAnalyzer {
    public static void main(String[] args) {
        // Generate test signal: 440 Hz sine wave
        int sampleRate = 44100;
        int fftSize = 2048;
        double frequency = 440.0;

        double[] signal = new double[fftSize];
        for (int i = 0; i < fftSize; i++) {
            double time = i / (double) sampleRate;
            signal[i] = Math.sin(2 * Math.PI * frequency * time);
        }

        // Compute FFT
        FFTResult result = FFTUtils.fft(signal);

        // Find dominant frequency
        double[] magnitudes = result.getMagnitudes();
        int peakBin = 0;
        double peakMag = 0;

        for (int i = 1; i < magnitudes.length / 2; i++) {
            if (magnitudes[i] > peakMag) {
                peakMag = magnitudes[i];
                peakBin = i;
            }
        }

        double detectedFreq = (peakBin * sampleRate) / (double) fftSize;
        System.out.printf("Input frequency: %.1f Hz\n", frequency);
        System.out.printf("Detected frequency: %.1f Hz\n", detectedFreq);
        System.out.printf("Error: %.2f%%\n",
            Math.abs(detectedFreq - frequency) / frequency * 100);
    }
}
```

### Example 2: Real-Time Spectrum Analyzer

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;
import javax.sound.sampled.*;

public class SpectrumAnalyzer {
    private static final int SAMPLE_RATE = 44100;
    private static final int FFT_SIZE = 2048;
    private static final int DISPLAY_BINS = 20;

    public static void main(String[] args) throws Exception {
        // Setup audio capture
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        TargetDataLine microphone = (TargetDataLine) AudioSystem.getLine(info);
        microphone.open(format);
        microphone.start();

        byte[] buffer = new byte[FFT_SIZE * 2];
        double[] signal = new double[FFT_SIZE];

        System.out.println("Spectrum Analyzer - Press Ctrl+C to stop");

        while (true) {
            // Capture audio
            microphone.read(buffer, 0, buffer.length);

            // Convert to doubles
            for (int i = 0; i < FFT_SIZE; i++) {
                int sample = (buffer[2*i + 1] << 8) | (buffer[2*i] & 0xFF);
                signal[i] = sample / 32768.0;
            }

            // Compute FFT
            FFTResult result = FFTUtils.fft(signal);
            double[] magnitudes = result.getMagnitudes();

            // Display spectrum as ASCII bars
            System.out.print("\r");
            for (int i = 0; i < DISPLAY_BINS; i++) {
                int bin = i * (FFT_SIZE / 2) / DISPLAY_BINS;
                double magnitude = magnitudes[bin];
                int bars = (int) (magnitude * 50); // Scale for display
                bars = Math.min(bars, 50); // Cap at 50

                System.out.print("|");
                for (int j = 0; j < bars; j++) {
                    System.out.print("=");
                }
                for (int j = bars; j < 50; j++) {
                    System.out.print(" ");
                }
            }

            Thread.sleep(100); // Update 10 times per second
        }
    }
}
```

### Example 3: Audio File Analysis

This example accepts 16-bit signed, little-endian mono PCM files and analyzes complete 4096-sample windows.

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;
import javax.sound.sampled.*;
import java.io.File;

public class AudioFileAnalyzer {
    public static void analyzeAudioFile(String filename) throws Exception {
        int fftSize = 4096;
        byte[] buffer = new byte[fftSize * 2];
        double[] signal = new double[fftSize];
        double[] avgSpectrum = new double[fftSize / 2];
        int framesAnalyzed = 0;
        float sampleRate;

        try (AudioInputStream audioStream = AudioSystem.getAudioInputStream(new File(filename))) {
            AudioFormat format = audioStream.getFormat();
            if (!AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding())
                    || format.getSampleSizeInBits() != 16
                    || format.getChannels() != 1
                    || format.getFrameSize() != 2
                    || format.isBigEndian()) {
                throw new IllegalArgumentException("Expected 16-bit signed, little-endian mono PCM");
            }
            sampleRate = format.getSampleRate();

            while (audioStream.readNBytes(buffer, 0, buffer.length) == buffer.length) {
                for (int i = 0; i < fftSize; i++) {
                    int sample = (buffer[2*i + 1] << 8) | (buffer[2*i] & 0xFF);
                    signal[i] = sample / 32768.0;
                }
                com.fft.utils.AudioProcessingUtils.applyHammingWindow(signal);
                FFTResult result = FFTUtils.fft(signal);
                for (int i = 0; i < avgSpectrum.length; i++) {
                    avgSpectrum[i] += result.getMagnitudeAt(i);
                }
                framesAnalyzed++;
            }
        }

        if (framesAnalyzed == 0) {
            System.out.println("No complete analysis window");
            return;
        }

        // Calculate average
        for (int i = 0; i < avgSpectrum.length; i++) {
            avgSpectrum[i] /= framesAnalyzed;
        }

        // Find dominant frequencies
        System.out.println("\nTop 5 frequencies:");
        for (int rank = 0; rank < 5; rank++) {
            int maxBin = 0;
            double maxMag = 0;

            for (int i = 1; i < avgSpectrum.length; i++) {
                if (avgSpectrum[i] > maxMag) {
                    maxMag = avgSpectrum[i];
                    maxBin = i;
                }
            }

            double frequency = (maxBin * sampleRate) / (double) fftSize;
            System.out.printf("%d. %.2f Hz (magnitude: %.4f)\n",
                rank + 1, frequency, maxMag);

            avgSpectrum[maxBin] = 0; // Remove for next iteration
        }

    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("Usage: AudioFileAnalyzer <audio_file.wav>");
            return;
        }

        analyzeAudioFile(args[0]);
    }
}
```

### Example 4: Guitar Tuner

```java
import com.fft.utils.FFTUtils;
import com.fft.core.FFTResult;
import javax.sound.sampled.*;

public class GuitarTuner {
    private static final int SAMPLE_RATE = 44100;
    private static final int FFT_SIZE = 4096;

    // Standard guitar tuning frequencies (E2, A2, D3, G3, B3, E4)
    private static final double[] STANDARD_TUNING = {
        82.41, 110.00, 146.83, 196.00, 246.94, 329.63
    };
    private static final String[] STRING_NAMES = {
        "E2 (6th)", "A2 (5th)", "D3 (4th)", "G3 (3rd)", "B3 (2nd)", "E4 (1st)"
    };

    public static void main(String[] args) throws Exception {
        // Setup audio
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        TargetDataLine microphone = (TargetDataLine) AudioSystem.getLine(info);
        microphone.open(format);
        microphone.start();

        System.out.println("Guitar Tuner - Play a string");
        System.out.println("Press Ctrl+C to quit\n");

        byte[] buffer = new byte[FFT_SIZE * 2];
        double[] signal = new double[FFT_SIZE];

        while (true) {
            // Capture audio
            microphone.read(buffer, 0, buffer.length);

            // Convert to doubles
            for (int i = 0; i < FFT_SIZE; i++) {
                int sample = (buffer[2*i + 1] << 8) | (buffer[2*i] & 0xFF);
                signal[i] = sample / 32768.0;
            }

            // Check if signal is loud enough
            double rms = 0;
            for (double s : signal) rms += s * s;
            rms = Math.sqrt(rms / signal.length);

            if (rms < 0.01) {
                System.out.print("\rWaiting for sound...              ");
                Thread.sleep(100);
                continue;
            }

            // Apply window and compute FFT
            double[] windowed = applyHammingWindow(signal);
            FFTResult result = FFTUtils.fft(windowed);

            // Detect pitch
            double frequency = detectPitch(result, SAMPLE_RATE, FFT_SIZE);

            if (frequency < 70 || frequency > 400) {
                System.out.print("\rOut of guitar range...             ");
                Thread.sleep(100);
                continue;
            }

            // Find closest string
            int closestString = 0;
            double minDiff = Math.abs(frequency - STANDARD_TUNING[0]);

            for (int i = 1; i < STANDARD_TUNING.length; i++) {
                double diff = Math.abs(frequency - STANDARD_TUNING[i]);
                if (diff < minDiff) {
                    minDiff = diff;
                    closestString = i;
                }
            }

            double target = STANDARD_TUNING[closestString];
            double cents = 1200 * Math.log(frequency / target) / Math.log(2);

            // Display tuning info
            System.out.printf("\r%s: %.2f Hz ",
                STRING_NAMES[closestString], frequency);

            if (Math.abs(cents) < 5) {
                System.out.print("✓ IN TUNE ✓");
            } else if (cents > 0) {
                System.out.printf("↑ %.1f cents SHARP", cents);
            } else {
                System.out.printf("↓ %.1f cents FLAT", -cents);
            }

            System.out.print("          ");
            Thread.sleep(100);
        }
    }

    private static double[] applyHammingWindow(double[] signal) {
        int n = signal.length;
        double[] windowed = new double[n];
        for (int i = 0; i < n; i++) {
            double window = 0.54 - 0.46 * Math.cos(2 * Math.PI * i / (n - 1));
            windowed[i] = signal[i] * window;
        }
        return windowed;
    }

    private static double detectPitch(FFTResult result, int sampleRate, int fftSize) {
        double[] mags = result.getMagnitudes();

        // Search in guitar frequency range (70-400 Hz)
        int minBin = (int) Math.ceil(70.0 * fftSize / sampleRate);
        int maxBin = (int) Math.floor(400.0 * fftSize / sampleRate);

        int peakBin = minBin;
        double peakMag = mags[minBin];

        for (int i = minBin + 1; i <= maxBin; i++) {
            if (mags[i] > peakMag) {
                peakMag = mags[i];
                peakBin = i;
            }
        }

        // Parabolic interpolation for better accuracy
        if (peakBin > 0 && peakBin < mags.length - 1) {
            double alpha = mags[peakBin - 1];
            double beta = mags[peakBin];
            double gamma = mags[peakBin + 1];
            double offset = 0.5 * (alpha - gamma) / (alpha - 2*beta + gamma);
            peakBin += offset;
        }

        return (peakBin * sampleRate) / (double) fftSize;
    }
}
```

---

## Best Practices

### 1. Always Validate Input

```java
public FFTResult robustFFT(double[] signal) {
    if (signal == null || signal.length == 0) {
        throw new IllegalArgumentException("Invalid signal");
    }

    // Pad if necessary
    if (!isPowerOfTwo(signal.length)) {
        signal = FFTUtils.zeroPadToPowerOfTwo(signal);
    }

    return FFTUtils.fft(signal);
}
```

### 2. Choose a window for the analysis

See [windowing functions](#windowing-functions) for when to apply a window and how to preserve the raw input.

### 3. Reuse Implementations

```java
// Good for repeated FFT operations
private final FFT fftImpl;

public MyProcessor(int size) {
    DefaultFFTFactory factory = new DefaultFFTFactory();
    this.fftImpl = factory.createFFT(size);
}
```

### 4. Choose Appropriate FFT Size

```java
// Frequency resolution vs speed trade-off
int fftSize = 2048; // Good balance for most audio

// Need better frequency resolution?
int highResFFT = 8192;

// Need faster processing?
int fastFFT = 512;
```

### 5. Use one-sided display for real input

See [frequency bins](#why-only-use-half-the-results) for the inclusive DC and Nyquist endpoints and the treatment of complex input.

### 6. Handle Silence Gracefully

```java
// Check RMS before processing
double rms = 0;
for (double s : signal) rms += s * s;
rms = Math.sqrt(rms / signal.length);

if (rms < 0.001) {
    return; // Too quiet, skip processing
}
```

### 7. Normalize Audio Signals

```java
// Keep signals in [-1, 1] range
public static void normalizeInPlace(double[] signal) {
    double max = 0;
    for (double s : signal) {
        max = Math.max(max, Math.abs(s));
    }
    if (max > 0) {
        for (int i = 0; i < signal.length; i++) {
            signal[i] /= max;
        }
    }
}
```

---

## FAQ

### Q: What sizes does the FFT support?

See the factory's [size selection and fallback behavior](#optimal-sizes-for-this-library).

### Q: How do I convert FFT bin index to frequency?

**A:** Use this formula:
```java
double frequency = (binIndex * sampleRate) / (double) fftSize;
```

### Q: Why are there only useful results in the first half?

**A:** For real-valued signals, the FFT produces symmetric results. The second half is the complex conjugate of the corresponding bins in the first half. For a one-sided magnitude spectrum use bins 0 to `fftSize/2`.

### Q: How do I improve frequency resolution?

Bin spacing is sample rate divided by FFT size. Collect more samples to improve the ability to separate nearby tones. Zero-padding alone only samples the same spectrum more finely.
- FFT 1024: 43 Hz spacing at 44100 Hz sample rate
- FFT 4096: 10.8 Hz spacing at 44100 Hz sample rate
- FFT 8192: 5.4 Hz spacing at 44100 Hz sample rate

### Q: What is windowing and why do I need it?

**A:** Windowing reduces "spectral leakage" - artifacts that occur because FFT assumes the signal repeats periodically. A Hamming or Hann window can reduce leakage for spectral analysis. The window changes the measured amplitude and can broaden peaks.

### Q: How accurate is pitch detection?

See the measured results for pure tones and noise. [Pitch detection analysis](docs/testing/PITCH_DETECTION_ANALYSIS.md)

### Q: Can I use this for real-time audio?

At 44.1 kHz, a 4096-sample window spans about 93 ms. Measure the complete processing path against the time between successive windows. The [benchmark report](docs/performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md) gives transform-only timings for the measured machine.

### Q: What's the difference between magnitude and power spectrum?

**A:**
- **Magnitude**: Square root of (real² + imaginary²) - amplitude of frequency component
- **Power**: Magnitude squared - energy at that frequency
- Use magnitude for most applications, power for energy analysis

### Q: How do I filter specific frequencies?

See the [inverse FFT example](#inverse-fft) for a band-pass filter that preserves the symmetry of a real signal.

### Q: What does "forward" and "inverse" mean?

**A:**
- **Forward FFT** (true): Time domain → Frequency domain
- **Inverse FFT** (false): Frequency domain → Time domain
- Use forward to analyze signals, inverse to reconstruct signals

### Q: How much memory does the FFT use?

Each result stores two doubles per bin, or `16 × N` bytes of array payload. The total also includes input arrays, work buffers, cached tables, array overhead and copies returned by bulk getters. For individual bins, use methods such as `getMagnitudeAt(k)`.

Allocation per transform and memory retained by worker threads are different measurements. The [FFT memory guide](docs/performance/FFT_MEMORY_USAGE.md) gives measured `FFTBase` and optimized values for each dedicated size, real and complex inputs, and one or four workers.

### Q: Can I process stereo audio?

**A:** Process each channel separately:
```java
double[] leftChannel = extractLeftChannel(stereoAudio);
double[] rightChannel = extractRightChannel(stereoAudio);

FFTResult leftFFT = FFTUtils.fft(leftChannel);
FFTResult rightFFT = FFTUtils.fft(rightChannel);
```

Or convert to mono:
```java
double[] mono = new double[stereoAudio.length / 2];
for (int i = 0; i < mono.length; i++) {
    mono[i] = (stereoAudio[2*i] + stereoAudio[2*i+1]) / 2.0;
}
```

### Q: What if I get NaN or Infinity in results?

**A:** Check your input signal:
```java
for (int i = 0; i < signal.length; i++) {
    if (Double.isNaN(signal[i]) || Double.isInfinite(signal[i])) {
        System.err.println("Invalid value at index " + i);
        signal[i] = 0; // Or handle appropriately
    }
}
```

### Q: How do I save FFT results for later?

**A:** FFTResult is immutable and can be stored:
```java
List<FFTResult> history = new ArrayList<>();
history.add(result); // Safe to store

// Extract data if you need to serialize
double[] magnitudes = result.getMagnitudes();
saveToFile(magnitudes);
```

---

## Migrating from the interleaved API

`FFTUtils.fftLegacy(real, imaginary, forward)` returns alternating real and imaginary values. `FFTUtils.fft(real, imaginary, forward)` returns an `FFTResult`. Use `getRealAt(k)`, `getImaginaryAt(k)` and `getMagnitudeAt(k)` to read individual bins, or `getInterleavedResult()` to pass an array to existing code.

## Additional Resources

See the [documentation index](DOCUMENTATION_INDEX.md) for demo commands, pitch detection measurements, testing and benchmarking. The [FFT interface](src/main/java/com/fft/core/FFT.java) documents normalization and sign conventions.
