---
paths:
  - "src/main/java/com/fft/demo/**"
  - "src/main/java/com/fft/utils/PitchDetectionUtils.java"
  - "src/test/java/com/fft/analysis/**"
---

# Audio processing and pitch detection

**Critical:** the spectral method is the primary detector. YIN is a validation pass, and it is less robust to noise.

- The spectral method in `PitchDetectionUtils` is the reference implementation.
- The hybrid detector uses the spectral estimate first, then cross-checks with YIN.
- Keep YIN's harmonic sieve (`applyHarmonicSieve`). It rejects subharmonic periods.
- Voicing detection prevents false positives from background noise.
- Parsons code generation needs stable pitch tracking.
- Run `PitchDetectionAccuracyTest` (`src/test/java/com/fft/analysis/`, 4 scenarios, 10 frequencies) after any change to pitch detection.
- Canonical accuracy figures: `docs/testing/PITCH_DETECTION_ANALYSIS.md`. Do not quote figures from elsewhere.
- Use sample rate 44100 Hz and check that the buffer size matches.

## Demos

Run with `mvn exec:java` (this works for demos; it does not work for JMH benchmarks):

```bash
mvn exec:java -Dexec.mainClass="com.fft.demo.RealTimeSongRecognitionDemo"   # microphone: whistle or hum
mvn exec:java -Dexec.mainClass="com.fft.demo.PitchDetectionDemo"            # real-time pitch, spectral + YIN
mvn exec:java -Dexec.mainClass="com.fft.demo.SongRecognitionDemo"           # simulated, Parsons code
mvn exec:java -Dexec.mainClass="com.fft.demo.ChordRecognitionDemo"          # major/minor/7th detection
mvn exec:java -Dexec.mainClass="com.fft.demo.SimulatedPitchDetectionDemo"   # no microphone needed
mvn exec:java -Dexec.mainClass="com.fft.demo.RefactoringDemo"              # factory and optimized implementations
```

Microphone demos may need system audio permissions. Details: `docs/demos/DEMO_DOCUMENTATION.md`.
