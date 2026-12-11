package com.fft.demo;

import com.fft.core.FFTResult;
import com.fft.utils.FFTUtils;
import com.fft.utils.PitchDetectionUtils;
import com.fft.utils.AudioConstants;
import com.fft.utils.AudioAlgorithmConstants;
import com.fft.utils.FrequencyUtils;
import com.fft.utils.AudioProcessingUtils;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sound.sampled.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Real-time song recognition from microphone input using FFT-based pitch detection
 * and Parsons code matching.
 *
 * <p>This demo combines microphone capture (like PitchDetectionDemo) with song
 * database matching (like SongRecognitionDemo) to recognize melodies as you
 * whistle, hum, or sing them!</p>
 *
 * <h2>Features:</h2>
 * <ul>
 * <li><b>Live Microphone Input:</b> Captures audio from your microphone in real-time</li>
 * <li><b>Spectral Pitch Detection:</b> FFT-based analysis cross-checked with YIN</li>
 * <li><b>Progressive Matching:</b> Shows possible songs as you sing/whistle</li>
 * <li><b>Confidence Scoring:</b> Real-time confidence levels for each match</li>
 * <li><b>20+ Song Database:</b> International classics + Italian favorites (Bella Ciao, O Sole Mio, Volare, etc.)</li>
 * <li><b>Partial Matching:</b> Scores prefixes, variations and other melody fragments</li>
 * </ul>
 *
 * <h2>How to Use:</h2>
 * <pre>
 * 1. Run: mvn exec:java -Dexec.mainClass="com.fft.demo.RealTimeSongRecognitionDemo"
 * 2. Whistle, hum, or sing a melody into your microphone
 * 3. Watch as it progressively identifies the song
 * 4. Press Ctrl+C to stop
 * </pre>
 *
 * <h2>Algorithm:</h2>
 * <pre>
 * 1. Capture audio from microphone (44.1 kHz)
 * 2. Detect pitch using spectral FFT method
 * 3. Generate Parsons code (*UDUDRR...)
 * 4. Match incrementally against song database
 * 5. Display top 3 matches with confidence scores
 * 6. Update as more notes are detected
 * </pre>
 *
 * @author Claude Sonnet 4.5
 * @since 2.0.0
 */
public class RealTimeSongRecognitionDemo {

    private static final Logger logger = LoggerFactory.getLogger(RealTimeSongRecognitionDemo.class);

    // Audio configuration (audio format parameters)
    private static final int SAMPLE_SIZE_IN_BITS = 16;
    private static final int CHANNELS = 1;
    private static final boolean SIGNED = true;
    private static final boolean BIG_ENDIAN = false;

    // Pitch detection parameters
    private static final double MAGNITUDE_THRESHOLD = 0.01;
    private static final int SMOOTHING_WINDOW = 5;
    // Voiced frames a stable pitch must hold before a REPEAT note is emitted:
    // FFT_SIZE frames at 44.1kHz is ~93ms, so 2 frames ~ 190ms of hold.
    private static final int STABLE_FRAMES_PER_REPEAT_NOTE = 2;

    // Song recognition parameters
    private static final int MIN_NOTES_FOR_RECOGNITION = 3;
    private static final int UPDATE_EVERY_N_NOTES = 2;
    private static final double MIN_CONFIDENCE_TO_DISPLAY = 0.30;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final Queue<Double> recentPitches = new ArrayDeque<>();
    private final List<DetectedNote> detectedNotes = new ArrayList<>();
    private final Map<String, MelodyEntry> melodyDatabase;
    private double lastStablePitch = 0.0;
    private int stablePitchFrames = 0;
    private int noteCount = 0;
    private String lastParsonsCode = "";

    /**
     * Creates the demo and loads the packaged and embedded song catalogue.
     */
    public RealTimeSongRecognitionDemo() {
        this.melodyDatabase = createMelodyDatabase();
    }

    /**
     * Starts microphone-based song recognition.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        logger.info("=== Real-Time Song Recognition from Microphone ===");
        logger.info("Whistle, hum, or sing a melody...\n");

        RealTimeSongRecognitionDemo demo = new RealTimeSongRecognitionDemo();
        demo.startRecognition();
    }

    /**
     * Starts real-time song recognition from microphone.
     */
    public void startRecognition() {
        AudioFormat format = new AudioFormat(
            (float) AudioConstants.SAMPLE_RATE,
            SAMPLE_SIZE_IN_BITS,
            CHANNELS,
            SIGNED,
            BIG_ENDIAN
        );

        TargetDataLine microphone = null;

        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

            if (!AudioSystem.isLineSupported(info)) {
                logger.error("Microphone not supported on this system");
                return;
            }

            microphone = (TargetDataLine) AudioSystem.getLine(info);
            microphone.open(format);
            microphone.start();

            logger.info("Microphone started. Listening...");
            logger.info("(Press Ctrl+C to stop)\n");

            running.set(true);

            // Add shutdown hook
            final TargetDataLine finalMicrophone = microphone;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                running.set(false);
                if (finalMicrophone != null && finalMicrophone.isOpen()) {
                    finalMicrophone.stop();
                    finalMicrophone.close();
                }
                logger.info("\nRecognition stopped.");
            }));

            processAudioStream(microphone);

        } catch (LineUnavailableException e) {
            logger.error("Could not open microphone: {}", e.getMessage());
        } finally {
            if (microphone != null && microphone.isOpen()) {
                microphone.stop();
                microphone.close();
            }
        }
    }

    /**
     * Processes audio stream from microphone.
     */
    private void processAudioStream(TargetDataLine microphone) {
        byte[] buffer = new byte[AudioConstants.FFT_SIZE * 2]; // 16-bit samples
        noteCount = 0;
        lastParsonsCode = "";
        detectedNotes.clear();

        while (running.get()) {
            // Fill the entire frame before analyzing (as in PitchDetectionDemo):
            // TargetDataLine.read may return fewer bytes than requested, and a
            // partially-filled frame would distort the analysis window.
            int bytesRead = 0;
            while (bytesRead < buffer.length && running.get()) {
                int read = microphone.read(buffer, bytesRead, buffer.length - bytesRead);
                if (read <= 0) {
                    break;
                }
                bytesRead += read;
            }
            if (bytesRead < buffer.length) {
                continue;
            }

            // Convert bytes to doubles (full frame)
            double[] samples = new double[AudioConstants.FFT_SIZE];
            for (int i = 0; i < samples.length; i++) {
                int sample = ((buffer[i * 2 + 1] << 8) | (buffer[i * 2] & 0xFF));
                samples[i] = sample / 32768.0; // Normalize to [-1, 1]
            }

            // Apply Hamming window
            AudioProcessingUtils.applyHammingWindow(samples);

            // Check voicing (is there sound?)
            boolean isVoiced = PitchDetectionUtils.checkVoicing(samples);

            if (isVoiced) {
                // Detect pitch using hybrid method (spectral + YIN validation)
                PitchDetectionUtils.PitchResult result =
                    PitchDetectionUtils.detectPitchHybrid(samples, AudioConstants.SAMPLE_RATE);

                if (result.isVoiced && result.frequency >= AudioAlgorithmConstants.MIN_FREQUENCY &&
                    result.frequency <= AudioAlgorithmConstants.MAX_FREQUENCY) {

                    // Add to smoothing queue
                    recentPitches.add(result.frequency);
                    if (recentPitches.size() > SMOOTHING_WINDOW) {
                        recentPitches.poll();
                    }

                    // Calculate median pitch for stability
                    double medianPitch = calculateMedian(new ArrayList<>(recentPitches));

                    if (isSignificantPitchChange(medianPitch, lastStablePitch)) {
                        // Pitch moved: emit a new (U/D) note and restart the hold counter.
                        emitNote(medianPitch);
                        stablePitchFrames = 0;
                    } else {
                        // Pitch held: after enough stable frames emit a REPEAT note.
                        // Without this, consecutive emitted notes always differ by
                        // more than the change threshold, so the 'R' branch of
                        // generateParsonsCode could never fire and repeat-heavy
                        // melodies in the database were unmatchable.
                        stablePitchFrames++;
                        if (stablePitchFrames >= STABLE_FRAMES_PER_REPEAT_NOTE) {
                            emitNote(medianPitch);
                            stablePitchFrames = 0;
                        }
                    }
                }
            } else {
                // Silence detected - reset pitch tracking
                if (!recentPitches.isEmpty()) {
                    recentPitches.clear();
                    lastStablePitch = 0.0;
                }
                stablePitchFrames = 0;
            }
        }
    }

    /**
     * Recognizes song from Parsons code and displays results.
     */
    private void recognizeAndDisplay(String parsonsCode, int noteCount) {
        logger.info("\n--- After {} notes: Parsons code = {} ---", noteCount, parsonsCode);

        List<RecognitionResult> matches = recognizeSong(parsonsCode);

        if (matches.isEmpty()) {
            logger.info("No matches found yet. Keep singing...\n");
            return;
        }

        logger.info("Top matches:");
        int rank = 1;
        for (RecognitionResult match : matches) {
            if (match.confidence >= MIN_CONFIDENCE_TO_DISPLAY) {
                String confidenceBar = createConfidenceBar(match.confidence);
                logger.info("  {}. {} - {}% {}",
                    rank++, match.songTitle,
                    String.format(java.util.Locale.ROOT, "%.0f", match.confidence * 100),
                    confidenceBar);
            }
        }
        logger.info("");
    }

    /**
     * Creates a visual confidence bar.
     */
    private String createConfidenceBar(double confidence) {
        int barLength = (int)(confidence * 20);
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < 20; i++) {
            bar.append(i < barLength ? "=" : " ");
        }
        bar.append("]");
        return bar.toString();
    }

    /**
     * Recognizes song from Parsons code.
     */
    private List<RecognitionResult> recognizeSong(String parsonsCode) {
        List<RecognitionResult> results = new ArrayList<>();

        for (Map.Entry<String, MelodyEntry> entry : melodyDatabase.entrySet()) {
            String songTitle = entry.getKey();
            MelodyEntry melody = entry.getValue();

            // Calculate confidence based on matching
            double confidence = calculateMatchConfidence(parsonsCode, melody);

            if (confidence > 0) {
                results.add(new RecognitionResult(songTitle, confidence, parsonsCode));
            }
        }

        // Sort by confidence (highest first)
        results.sort((a, b) -> Double.compare(b.confidence, a.confidence));

        // Return top 3
        return results.subList(0, Math.min(3, results.size()));
    }

    /**
     * Calculates match confidence between input and database melody.
     */
    private double calculateMatchConfidence(String input, MelodyEntry melody) {
        // Exact match
        if (melody.parsonsCode.equals(input)) {
            return 1.0;
        }

        // Partial match at start
        if (melody.parsonsCode.startsWith(input)) {
            double lengthRatio = (double) input.length() / melody.parsonsCode.length();
            return 0.7 + (lengthRatio * 0.3); // 70-100% confidence
        }

        // Check variations
        for (String variation : melody.variations) {
            if (variation.equals(input)) {
                return 0.85;
            }
            if (variation.startsWith(input)) {
                double lengthRatio = (double) input.length() / variation.length();
                return 0.6 + (lengthRatio * 0.25); // 60-85% confidence
            }
        }

        // Substring match (melody fragment)
        if (melody.parsonsCode.contains(input) && input.length() >= 4) {
            return 0.5;
        }

        // Fuzzy match (allow some errors)
        double similarity = calculateSimilarity(input, melody.parsonsCode);
        if (similarity > 0.6) {
            return similarity * 0.7; // Max 70% for fuzzy match
        }

        return 0.0;
    }

    /**
     * Calculates string similarity (Levenshtein-based).
     */
    private double calculateSimilarity(String s1, String s2) {
        int maxLen = Math.max(s1.length(), s2.length());
        if (maxLen == 0) return 1.0;

        int distance = ParsonsCodeUtils.calculateEditDistance(s1, s2);
        return 1.0 - ((double) distance / maxLen);
    }

    /**
     * Emits a detected (or repeated) note and triggers recognition on cadence.
     */
    private void emitNote(double pitch) {
        String noteName = FrequencyUtils.frequencyToNoteName(pitch);
        detectedNotes.add(new DetectedNote(pitch, noteName, System.currentTimeMillis()));
        lastStablePitch = pitch;
        noteCount++;

        logger.info("Note detected: {} ({} Hz)", noteName,
            String.format(java.util.Locale.ROOT, "%.1f", pitch));

        // Try recognition every N notes
        if (noteCount >= MIN_NOTES_FOR_RECOGNITION &&
            noteCount % UPDATE_EVERY_N_NOTES == 0) {

            String parsonsCode = generateParsonsCode(detectedNotes);

            if (!parsonsCode.equals(lastParsonsCode)) {
                lastParsonsCode = parsonsCode;
                recognizeAndDisplay(parsonsCode, noteCount);
            }
        }
    }

    /**
     * Generates Parsons code from detected notes.
     */
    private String generateParsonsCode(List<DetectedNote> notes) {
        if (notes.isEmpty()) {
            return "";
        }

        StringBuilder code = new StringBuilder("*");

        for (int i = 1; i < notes.size(); i++) {
            double currentFreq = notes.get(i).frequency;
            double prevFreq = notes.get(i - 1).frequency;

            double ratio = currentFreq / prevFreq;

            if (ratio > 1.03) { // Up (>3% increase)
                code.append("U");
            } else if (ratio < 0.97) { // Down (>3% decrease)
                code.append("D");
            } else { // Repeat (within 3%)
                code.append("R");
            }
        }

        return code.toString();
    }

    /**
     * Checks if pitch change is significant enough to be a new note.
     */
    private boolean isSignificantPitchChange(double newPitch, double oldPitch) {
        if (oldPitch == 0.0) return true;

        double ratio = newPitch / oldPitch;
        // Semitone is ~1.0595, so use 1.04 as threshold (about 70 cents)
        return ratio > 1.04 || ratio < 0.96;
    }

    /**
     * Calculates median of a list of doubles.
     */
    private double calculateMedian(List<Double> values) {
        return AudioProcessingUtils.calculateMedian(values);
    }

    /**
     * Creates the melody database with famous songs.
     * Tries to load from JSON file first, then falls back to embedded database.
     */
    private Map<String, MelodyEntry> createMelodyDatabase() {
        // Try to load from JSON first
        Map<String, MelodyEntry> database = loadFromJSON();

        // If JSON loading failed or returned empty, use embedded database
        if (database.isEmpty()) {
            logger.info("Using embedded song database");
            database = createEmbeddedDatabase();
        } else {
            // Merge with embedded database (JSON takes priority for duplicates)
            Map<String, MelodyEntry> embedded = createEmbeddedDatabase();
            for (Map.Entry<String, MelodyEntry> entry : embedded.entrySet()) {
                database.putIfAbsent(entry.getKey(), entry.getValue());
            }
            logger.info("Total songs in database: {}", database.size());
        }

        return database;
    }

    /**
     * Creates the embedded melody database with classic and Italian songs.
     * This serves as a fallback when JSON database is not available.
     */
    private Map<String, MelodyEntry> createEmbeddedDatabase() {
        Map<String, MelodyEntry> database = new HashMap<>();

        // Twinkle, Twinkle, Little Star
        database.put("Twinkle, Twinkle, Little Star",
            new MelodyEntry("*RRUURRDRRDDRR",
                Arrays.asList("*RRUUR", "*RUURRDRR", "*RRUURRDR", "*RRUURRD", "*RUURRDRRD")));

        // Mary Had a Little Lamb
        database.put("Mary Had a Little Lamb",
            new MelodyEntry("*DRRRRDDDRRU",
                Arrays.asList("*DRRRR", "*DDDRRU", "*DRRRRDDD", "*DRRRRD", "*RRRDDDRRU")));

        // Happy Birthday
        database.put("Happy Birthday",
            new MelodyEntry("*RRUURURURU",
                Arrays.asList("*RRURU", "*RURURU", "*RRURURU", "*RRUURUR", "*RURURURU")));

        // Ode to Joy (Beethoven)
        database.put("Ode to Joy",
            new MelodyEntry("*RRURUDRDRUDRU",
                Arrays.asList("*RRURU", "*RURDR", "*RRURUDRD", "*RURUDRU")));

        // Amazing Grace
        database.put("Amazing Grace",
            new MelodyEntry("*URDURDRDUR",
                Arrays.asList("*URDU", "*RDURD", "*URDURD", "*DURDRDUR")));

        // Silent Night
        database.put("Silent Night",
            new MelodyEntry("*RDURDURDRU",
                Arrays.asList("*RDUR", "*DURDR", "*RDURDU", "*DURDRU")));

        // Jingle Bells
        database.put("Jingle Bells",
            new MelodyEntry("*RRRUURURURU",
                Arrays.asList("*RRRU", "*RURURU", "*RRRUURU", "*RUURURURU")));

        // London Bridge
        database.put("London Bridge",
            new MelodyEntry("*RDRRURDRUR",
                Arrays.asList("*RDRR", "*RURDR", "*RDRRUR", "*DRRUDRUR")));

        // Row, Row, Row Your Boat
        database.put("Row, Row, Row Your Boat",
            new MelodyEntry("*RRURURDRUR",
                Arrays.asList("*RRUR", "*URURDR", "*RURURD", "*RURURDR")));

        // Frère Jacques
        database.put("Frère Jacques",
            new MelodyEntry("*URUURURDRUR",
                Arrays.asList("*URUR", "*RURUR", "*URUURU", "*URUURURDR")));

        // ============== ITALIAN MELODIES ==============

        // Bella Ciao (resistenza italiana)
        database.put("Bella Ciao",
            new MelodyEntry("*UUUURDDDDD",
                Arrays.asList("*UUUU", "*UURDD", "*UUUURD", "*UURDDD", "*UURDDDD")));

        // O Sole Mio (canzone napoletana classica)
        database.put("O Sole Mio",
            new MelodyEntry("*UUUUUDDDRR",
                Arrays.asList("*UUUU", "*UUUUD", "*UUUUUDD", "*UUUDDD", "*UUUDDDR")));

        // Funiculì Funiculà (canzone napoletana)
        database.put("Funiculì Funiculà",
            new MelodyEntry("*RUUUUDDDD",
                Arrays.asList("*RUUU", "*UUUUD", "*RUUUUD", "*RUUUUDD", "*UUUDDDD")));

        // Va' Pensiero (Nabucco - Verdi)
        database.put("Va' Pensiero",
            new MelodyEntry("*UURURDDDDD",
                Arrays.asList("*UURU", "*URURD", "*UURURD", "*UURURDDD", "*RURDDDDD")));

        // La Donna è Mobile (Rigoletto - Verdi)
        database.put("La Donna è Mobile",
            new MelodyEntry("*UUUUDDDDDD",
                Arrays.asList("*UUUU", "*UUUUD", "*UUUUDD", "*UUUUDDD", "*UUDDDDDD")));

        // Volare (Nel blu dipinto di blu - Domenico Modugno)
        database.put("Volare",
            new MelodyEntry("*UUUURDDDDD",
                Arrays.asList("*UUUU", "*UURDD", "*UUUURD", "*UUURDD", "*UUURDDD")));

        // Santa Lucia (canzone napoletana)
        database.put("Santa Lucia",
            new MelodyEntry("*RDURURURDR",
                Arrays.asList("*RDUR", "*DURUR", "*RDURUR", "*RURURD", "*URURDR")));

        return database;
    }

    // Data classes
    private static class DetectedNote {
        final double frequency;
        final String noteName;
        final long timestamp;

        DetectedNote(double frequency, String noteName, long timestamp) {
            this.frequency = frequency;
            this.noteName = noteName;
            this.timestamp = timestamp;
        }
    }

    private static class MelodyEntry {
        final String parsonsCode;
        final List<String> variations;

        MelodyEntry(String parsonsCode, List<String> variations) {
            this.parsonsCode = parsonsCode;
            this.variations = variations;
        }
    }

    private static class RecognitionResult {
        final String songTitle;
        final double confidence;
        final String matchedCode;

        RecognitionResult(String songTitle, double confidence, String matchedCode) {
            this.songTitle = songTitle;
            this.confidence = confidence;
            this.matchedCode = matchedCode;
        }
    }

    // JSON database schema classes
    private static class SongDatabase {
        @SerializedName("version")
        String version;

        @SerializedName("description")
        String description;

        @SerializedName("lastUpdated")
        String lastUpdated;

        @SerializedName("songs")
        List<SongEntry> songs;
    }

    private static class SongEntry {
        @SerializedName("title")
        String title;

        @SerializedName("artist")
        String artist;

        @SerializedName("year")
        int year;

        @SerializedName("genre")
        String genre;

        @SerializedName("country")
        String country;

        @SerializedName("parsonsCode")
        String parsonsCode;

        @SerializedName("variations")
        List<String> variations;

        @SerializedName("tags")
        List<String> tags;
    }

    /**
     * Loads melody database from JSON file.
     * Falls back to embedded database if loading fails.
     */
    private Map<String, MelodyEntry> loadFromJSON() {
        Map<String, MelodyEntry> database = new HashMap<>();

        try {
            // Try to load from classpath resource
            InputStream is = getClass().getResourceAsStream("/songs/songs.json");

            if (is != null) {
                try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    Gson gson = new Gson();
                    SongDatabase songDb = gson.fromJson(reader, SongDatabase.class);

                    if (songDb != null && songDb.songs != null) {
                        logger.info("Loading song database version {} ({})",
                            songDb.version, songDb.lastUpdated);

                        for (SongEntry song : songDb.songs) {
                            String displayName = song.title + " - " + song.artist;
                            database.put(displayName,
                                new MelodyEntry(song.parsonsCode, song.variations));
                        }

                        logger.info("Loaded {} songs from JSON database", database.size());
                    }
                }
            } else {
                logger.warn("songs.json not found in classpath, using embedded database");
            }
        } catch (Exception e) {
            logger.error("Error loading JSON database: {}", e.getMessage());
            logger.info("Falling back to embedded database");
        }

        return database;
    }
}
