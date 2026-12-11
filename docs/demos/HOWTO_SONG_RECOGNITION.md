# 🎵 How to Use Real-Time Song Recognition

## Quick Start

**1. Run the demo from the repository root.**
```bash
mvn test-compile exec:java -Dexec.mainClass="com.fft.demo.RealTimeSongRecognitionDemo"
```

**2. Whistle or hum a melody** into your microphone

**3. Watch it recognize the song!**

## Example Output

```
=== Real-Time Song Recognition from Microphone ===
Whistle, hum, or sing a melody...

Microphone started. Listening...
(Press Ctrl+C to stop)

Note detected: C4 (261.6 Hz)
Note detected: C4 (261.6 Hz)
Note detected: G4 (392.0 Hz)

--- After 3 notes: Parsons code = *RU ---
No matches found yet. Keep singing...

Note detected: G4 (392.0 Hz)
Note detected: A4 (440.0 Hz)

--- After 5 notes: Parsons code = *RRUUR ---
Top matches:
  1. Twinkle, Twinkle, Little Star - 75% [===============     ]
  2. Happy Birthday - 45% [=========           ]

Note detected: A4 (440.0 Hz)
Note detected: G4 (392.0 Hz)

--- After 7 notes: Parsons code = *RRUURRDR ---
Top matches:
  1. Twinkle, Twinkle, Little Star - 89% [==================  ]
  2. Mary Had a Little Lamb - 52% [==========          ]
```

## Supported songs

The live demo loads the [song database resource](../../src/main/resources/songs/songs.json) and also includes built-in melodies. To expand the catalog, follow the [song database guide](SONG_DATABASE_GUIDE.md).

## Tips for Best Results

### 1. **Sing/Whistle Clearly**
- Use a consistent pitch for each note
- Hold each note for at least 0.5 seconds
- Leave small gaps between notes

### 2. **Microphone Setup**
- Position microphone 10-20 cm from your mouth
- Reduce background noise
- Adjust microphone sensitivity if needed

### 3. What to sing

Start with a recognizable phrase from a song in the catalogue. The first matching pass can run at four detected notes. Subsequent passes run at every second detected note when the contour changes. Continue the phrase if several candidates share its opening.

## How It Works

```
Microphone → Audio Samples → FFT Analysis → Pitch Detection → Note Detection
                ↓
         Parsons Code (*UDUDRR...) → Database Matching → Song Recognition
```

### Algorithm Details

1. **Audio Capture**: 44.1 kHz, 16-bit mono audio from microphone
2. **Pitch Detection**: Hybrid detector with spectral estimation and a YIN cross-check
3. **Note Tracking**: Detects pitch changes with median filtering
4. **Parsons Code**: Converts pitch sequence to U/D/R (Up/Down/Repeat)
5. **Matching**: Compares against database using fuzzy matching
6. **Confidence**: Based on exact match, partial match, and similarity

### Parsons Code Example

```
Twinkle, Twinkle, Little Star:
C C G G A A G  →  *RURURD
```

## Troubleshooting

### "Microphone not supported on this system"
- Check that you have a working microphone connected
- Verify microphone permissions in your OS settings
- Try a different audio input device

### "No matches found yet"
- Sing more notes (the first matching pass can run at four detected notes)
- Sing more clearly with distinct pitches
- Try a song from the supported list

### Low Confidence Scores
- Sing more of the melody (10+ notes recommended)
- Maintain consistent tempo and pitch
- Reduce background noise
- Try whistling instead of humming (clearer pitch)

### Wrong Song Detected
- Some songs have similar beginnings - keep singing!
- The more notes you provide, the more accurate the match
- Check if you're singing the correct starting note

## Technical specifications

The demo requests 44.1 kHz, signed 16-bit mono PCM. A 4096-sample window spans about 93 ms. Pitch limits are 75–2500 Hz in the shared settings. End-to-end recognition also depends on how quickly the note tracker emits stable notes.

An exact catalogue contour scores 100%. Prefixes, variations, substrings and fuzzy matches use separate scoring rules. The display suppresses scores below 30%. Treat these scores as ranking signals for the detected contour. [Live demo source](../../src/main/java/com/fft/demo/RealTimeSongRecognitionDemo.java) · [Pitch test results](../testing/PITCH_DETECTION_ANALYSIS.md)

## Exit

Press **Ctrl+C** to stop the recognition.

## Next Steps

- Try all the songs in the database
- See if you can stump it with variations
- Check out other demos: `PitchDetectionDemo`, `ChordRecognitionDemo`

---

**Have fun recognizing melodies!** 🎵
