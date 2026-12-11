# FFT Demo Documentation

The demo package contains live and simulated pitch detection, chord recognition, song recognition and examples of the FFT API.

| Entry point | Input and purpose |
|---|---|
| `PitchDetectionDemo` | Microphone input for live pitch tracking |
| `SimulatedPitchDetectionDemo` | Generated signals for pitch detection |
| `SongRecognitionDemo` | Simulated melody recognition |
| `RealTimeSongRecognitionDemo` | [Recognize a song from microphone input](HOWTO_SONG_RECOGNITION.md) |
| `ChordRecognitionDemo` | Analyze generated chords and chord progressions |
| `RefactoringDemo` | Explore the FFT factory and result API |

`ParsonsCodeUtils` converts note sequences into a melodic contour for the recognition demos.

## Demo Classes

### 1. PitchDetectionDemo

**Purpose**: Real-time pitch and frequency detection from live microphone input.

**Key Features**:
- Live audio capture using Java Sound API
- FFT-based frequency analysis with optimized implementations
- Real-time pitch detection and musical note recognition
- Parsons code generation for melody analysis
- Harmonic analysis for improved pitch accuracy

**Technical Specifications**:
- Sample Rate: 44,100 Hz
- FFT Size: 4096 samples (good balance of resolution and performance)
- The detectors use frequency limits from `AudioAlgorithmConstants`.
- Overlap: 50% for better temporal resolution

**Usage**:
```bash
mvn test-compile exec:java -Dexec.mainClass="com.fft.demo.PitchDetectionDemo"
```

**Algorithm Overview**:
1. Capture audio samples from microphone
2. Apply Hamming windowing to reduce spectral leakage
3. Perform FFT using optimized implementation
4. Find peak frequency with parabolic interpolation
5. Apply harmonic analysis for fundamental frequency detection
6. Convert frequency to musical note and track pitch changes

**Output Example**:
```
Frame 10: Pitch: A4 (440.0 Hz) | Magnitude: 0.856
Frame 20: Pitch: C5 (523.3 Hz) | Magnitude: 0.742
...
Parsons Code: *URURDR
```

### 2. SimulatedPitchDetectionDemo

**Purpose**: Controlled testing of pitch detection algorithms using generated audio signals.

**Key Features**:
- Realistic signal generation with noise, harmonics, and vibrato
- Single tone and chord detection capabilities
- Melody recognition with accuracy measurement
- Noise robustness testing across different SNR levels
- Performance comparison across FFT implementations

**Test Scenarios**:
- **Single Tone Detection**: Tests accuracy across musical notes (A4, C4, E4, G4, C5)
- **Chord Detection**: Multi-frequency analysis (C Major chord: C4, E4, G4)
- **Melody Recognition**: "Twinkle, Twinkle, Little Star" with Parsons code validation
- **Noise Robustness**: Testing with SNR from ∞ to 0 dB
- **Performance Analysis**: Benchmarking across different FFT sizes

**Usage**:
```bash
mvn test-compile exec:java -Dexec.mainClass="com.fft.demo.SimulatedPitchDetectionDemo"
```

**Expected Output**:
```
Note: A4 | Expected: 440.0 Hz | Detected: 439.8 Hz (A4) | Error: 0.05%
C Major Chord - Detected frequencies:
  261.6 Hz (C4)
  329.6 Hz (E4)
  392.0 Hz (G4)
Parsons Code Accuracy: 100.0%
```

### 3. SongRecognitionDemo

**Purpose**: Advanced song recognition using FFT-based pitch detection and Parsons code matching.

**Key Features**:
- Comprehensive melody database with well-known songs
- Partial melody matching capabilities
- Noise tolerance and variation handling
- Real-time recognition simulation
- Performance analysis and benchmarking

**Recognition Process**:
1. **Pitch Detection**: Extract fundamental frequencies from audio signal
2. **Melody Segmentation**: Group frequencies into discrete notes
3. **Parsons Code Generation**: Convert pitch sequence to directional code
4. **Pattern Matching**: Compare against database of known melodies
5. **Ranking**: Score matches and return most likely candidates

**Database Contents**:
- Twinkle, Twinkle, Little Star
- Mary Had a Little Lamb
- Happy Birthday
- Ode to Joy
- Amazing Grace
- Silent Night
- Jingle Bells
- And more...

**Usage**:
```bash
mvn test-compile exec:java -Dexec.mainClass="com.fft.demo.SongRecognitionDemo"
```

**Recognition Strategies**:
- **Exact Matching**: Direct Parsons code comparison
- **Partial Matching**: Substring and overlap detection
- **Variation Tolerance**: Handles transposition and rhythmic changes

### 4. ParsonsCodeUtils

**Purpose**: Utility class providing comprehensive tools for Parsons code generation, manipulation, and analysis.

**Parsons Code Symbols**:
- `*` - Start of melody (always first symbol)
- `U` - Up (pitch increases)
- `D` - Down (pitch decreases)
- `R` - Repeat (pitch stays approximately the same)

**Key Methods**:

#### Generation Methods
```java
String generateParsonsCode(double[] frequencies)
String generateParsonsCode(double[] frequencies, double threshold)
String generateParsonsCodeWithPercentageThreshold(double[] frequencies, double percentageThreshold)
```

#### Analysis Methods
```java
double calculateSimilarity(String code1, String code2)
String findBestMatch(String queryCode, Collection<String> candidateCodes)
List<String> findMatches(String queryCode, Collection<String> candidateCodes, double threshold)
```

#### Manipulation Methods
```java
boolean isValidParsonsCode(String code)
String simplifyParsonsCode(String code)
String extractSubsequence(String code, int start, int length)
ParsonsAnalysis analyzeParsonsCode(String code)
```

#### Database Methods
```java
Map<String, String> createWellKnownMelodyDatabase()
```

**Example Usage**:
```java
double[] melody = {261.63, 261.63, 392.00, 392.00, 440.00, 440.00, 392.00};
String parsonsCode = ParsonsCodeUtils.generateParsonsCode(melody);
// Result: "*RURURD"

ParsonsAnalysis analysis = ParsonsCodeUtils.analyzeParsonsCode(parsonsCode);
System.out.println(analysis); // Shows up/down/repeat counts and complexity
```

### 5. RefactoringDemo

**Purpose**: Demonstrates the improvements and new capabilities introduced during the library refactoring.

**Demonstrated Features**:
- **New Type-Safe API**: Structured FFTResult objects vs. raw arrays
- **Factory Pattern**: Automatic implementation selection based on size
- **Optimized Implementations**: Performance improvements for specific sizes
- **Backward Compatibility**: Legacy API support
- **Rich Result Wrapper**: Easy access to magnitudes, phases, power spectrum

**Usage**:
```bash
mvn test-compile exec:java -Dexec.mainClass="com.fft.demo.RefactoringDemo"
```

**API Comparison**:
```java
// Legacy API
double[] result = FFTUtils.fftLegacy(real, imag, true);

// New API
FFTResult result = FFTUtils.fft(real, imag, true);
double magnitude = result.getMagnitudeAt(0);
double[] phases = result.getPhases();
```

## Running the demos

Run `mvn test-compile` once from the repository root. Replace the class name below with the entry point you want to run.

```bash
mvn exec:java -Dexec.mainClass=com.fft.demo.ChordRecognitionDemo
```

See the measured results separately for the [FFT kernels](../performance/FFT_VALIDATION_AND_BENCHMARKS_DEC2026.md) and [pitch detection](../testing/PITCH_DETECTION_ANALYSIS.md).

## Technical details

Microphone demos use Java Sound. The live song demo uses hybrid pitch detection, tracks stable pitches and converts the detected notes to Parsons code. The simulated demos construct their inputs in Java and can run without an audio input device.

The default factory chooses the FFT kernel by transform length. For how to interpret bins, window data or choose a size, see the [user guide](../../USER_GUIDE.md). For song matching and catalogue changes, see the [recognition how-to](HOWTO_SONG_RECOGNITION.md) and [database guide](SONG_DATABASE_GUIDE.md).
