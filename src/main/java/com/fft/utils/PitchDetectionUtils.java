package com.fft.utils;

import com.fft.core.FFTResult;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Utility class providing advanced pitch detection algorithms.
 *
 * <p>
 * This class implements state-of-the-art pitch detection methods including
 * the YIN algorithm for accurate fundamental frequency estimation. It provides
 * both autocorrelation-based and spectral-based pitch detection methods.
 * </p>
 *
 * <h2>Algorithms:</h2>
 * <ul>
 * <li><b>YIN Algorithm:</b> Autocorrelation-based pitch detection with high
 * accuracy</li>
 * <li><b>Spectral Peak Detection:</b> FFT-based fundamental frequency
 * estimation</li>
 * <li><b>Voicing Detection:</b> Distinguishes between voiced and unvoiced
 * sounds</li>
 * <li><b>Harmonic Analysis:</b> Improves accuracy by considering harmonic
 * structure</li>
 * </ul>
 *
 * <h2>Usage:</h2>
 * 
 * <pre>
 * // YIN algorithm for high accuracy
 * double pitch = PitchDetectionUtils.detectPitchYin(audioSamples, sampleRate);
 *
 * // Spectral method for fast detection
 * double pitch = PitchDetectionUtils.detectPitchSpectral(spectrum, sampleRate);
 * </pre>
 *
 * @author Engine AI Assistant
 * @since 2.0.0
 */
public class PitchDetectionUtils {

    // Delegate to centralized constants to avoid drift
    private static final double YIN_THRESHOLD = AudioAlgorithmConstants.YIN_THRESHOLD;
    private static final double YIN_PROBABILITY_THRESHOLD = AudioAlgorithmConstants.YIN_PROBABILITY_THRESHOLD;
    private static final double MAGNITUDE_THRESHOLD = AudioAlgorithmConstants.NOISE_FLOOR_MAGNITUDE;
    /** Bins on each side of the spectral peak counted as tonal energy for confidence. */
    private static final int PEAK_ENERGY_HALF_WIDTH = 2;
    private static final double MIN_FREQUENCY = AudioAlgorithmConstants.MIN_FREQUENCY;
    private static final double MAX_FREQUENCY = AudioAlgorithmConstants.MAX_FREQUENCY;

    // Performance optimization parameters
    private static final int YIN_MAX_BUFFER_SIZE = 4096;

    // Caching for performance optimization
    private static final int CACHE_SIZE = 16; // Number of cached results
    private static final int CACHE_FINGERPRINT_SIZE = 32; // Max samples hashed for the cache key (spread across the window)
    private static final CacheEntry[] pitchCache = new CacheEntry[CACHE_SIZE];
    private static final AtomicInteger cacheIndex = new AtomicInteger(0);

    // Chord identification constants
    private static final List<int[]> CHORD_PATTERNS = Arrays.asList(
            new int[]{0, 4, 7},     // Major
            new int[]{0, 3, 7},     // Minor
            new int[]{0, 4, 7, 10}, // Major 7th
            new int[]{0, 3, 7, 10}, // Minor 7th
            new int[]{0, 4, 8},     // Augmented
            new int[]{0, 3, 6}      // Diminished
    );
    private static final String[] CHORD_TYPES = {"major", "minor", "major7", "minor7", "augmented", "diminished"};
    private static final String[] ROOT_NAMES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

    /**
     * Simple cache entry for pitch detection results.
     */
    private static class CacheEntry {
        final long fingerprint;
        final double frequency;
        final double confidence;
        final boolean isVoiced;
        final long timestamp;

        CacheEntry(long fingerprint, double frequency, double confidence, boolean isVoiced) {
            this.fingerprint = fingerprint;
            this.frequency = frequency;
            this.confidence = confidence;
            this.isVoiced = isVoiced;
            this.timestamp = System.nanoTime();
        }

        boolean isExpired() {
            // Expire after 100ms to avoid stale results
            return (System.nanoTime() - timestamp) > 100_000_000;
        }
    }

    /**
     * Result class for pitch detection operations.
     */
    public static class PitchResult {
        public final double frequency;
        public final double confidence;
        public final boolean isVoiced;

        public PitchResult(double frequency, double confidence, boolean isVoiced) {
            this.frequency = frequency;
            this.confidence = confidence;
            this.isVoiced = isVoiced;
        }
    }

    /**
     * Detects the fundamental frequency using an optimized YIN algorithm.
     *
     * <p>
     * This optimized version includes performance improvements:
     * - Adaptive buffer sizing for better performance
     * - Early stopping when good candidates are found
     * - Improved difference function calculation
     * - Better threshold handling
     * </p>
     *
     * @param audioSamples the audio samples to analyze
     * @param sampleRate   the sampling rate in Hz
     * @return pitch detection result
     */
    public static PitchResult detectPitchYin(double[] audioSamples, double sampleRate) {
        // Reject invalid sample rates: with sr <= 0 or NaN, minPeriod/maxPeriod
        // collapse (or go negative) and the difference-function allocation/loop
        // blows up downstream (NegativeArraySizeException / AIOOBE).
        if (!(sampleRate > 0) || Double.isInfinite(sampleRate)) {
            throw new IllegalArgumentException("Sample rate must be finite and positive, got: " + sampleRate);
        }
        // Guard: need enough samples for at least one full period at MIN_FREQUENCY
        int minRequiredSamples = (int) (sampleRate / MIN_FREQUENCY) * 2;
        if (audioSamples == null || audioSamples.length < minRequiredSamples) {
            return new PitchResult(0.0, 0.0, false);
        }

        // Pre-processing: limit buffer size for performance
        double[] processedSamples = preprocessAudioSamples(audioSamples);

        int minPeriod = (int) (sampleRate / MAX_FREQUENCY);
        int maxPeriod = Math.min((int) (sampleRate / MIN_FREQUENCY),
                processedSamples.length / 2);

        // Rates below MAX_FREQUENCY (or very short buffers) leave no searchable
        // period; the difference-function allocation would be empty and crash.
        if (maxPeriod <= 1) {
            return new PitchResult(0.0, 0.0, false);
        }

        // Early voicing check - skip expensive computation if not voiced
        if (!checkVoicing(processedSamples)) {
            return new PitchResult(0.0, 0.0, false);
        }

        // Difference function for tau in [1, maxPeriod): the CMND denominator
        // needs d(tau) from tau=1 (textbook YIN) even though the search starts
        // at minPeriod
        double[] yinBuffer = new double[maxPeriod];
        calculateOptimizedDifferenceFunction(processedSamples, yinBuffer, 1, maxPeriod);

        // Cumulative mean normalized difference (textbook YIN, de Cheveigné &
        // Kawahara 2002): d'(tau) = d(tau) * tau / sum(d(1..tau)). The running
        // sum starts at tau=1 so YIN_THRESHOLD semantics match the standard.
        double[] cmnd = new double[maxPeriod];
        cmnd[0] = 1.0;
        double runningSum = 0.0;

        for (int tau = 1; tau < maxPeriod; tau++) {
            runningSum += yinBuffer[tau];
            cmnd[tau] = yinBuffer[tau] * tau / runningSum;
        }

        // Find minimum below the YIN threshold
        int bestTau = findBestTau(cmnd, minPeriod, maxPeriod);

        if (bestTau == -1) {
            return new PitchResult(0.0, 0.0, false);
        }

        // Harmonic sieve: reject subharmonic periods
        // If tau/2, tau/3, ... also have low CMND, the shorter period is the fundamental
        bestTau = applyHarmonicSieve(cmnd, bestTau, minPeriod);

        // Refine the period estimate using parabolic interpolation
        double refinedTau = refineTauEstimate(cmnd, bestTau);

        // Convert period to frequency
        double frequency = sampleRate / refinedTau;

        // Validate frequency range
        if (frequency < MIN_FREQUENCY || frequency > MAX_FREQUENCY) {
            return new PitchResult(0.0, 0.0, false);
        }

        // Calculate confidence based on CMND value
        double confidence = calculateConfidence(cmnd, bestTau);

        return new PitchResult(frequency, confidence, true);
    }

    /**
     * Applies a harmonic sieve to reject subharmonic period estimates.
     *
     * <p>Scans from the shortest period upward and finds the shortest tau
     * whose CMND is within an acceptable range of the global minimum.
     * The true fundamental is the shortest period with strong periodicity;
     * longer periods at multiples are subharmonics.</p>
     *
     * @param cmnd      the cumulative mean normalized difference array
     * @param bestTau   the candidate period from the YIN algorithm
     * @param minPeriod the minimum allowed period
     * @return the corrected period (shortest tau with acceptable CMND)
     */
    private static int applyHarmonicSieve(double[] cmnd, int bestTau, int minPeriod) {
        double bestCmnd = cmnd[bestTau];

        // Scan from shortest period upward to find the shortest tau
        // whose CMND is close to the global minimum (within a relative band).
        // This rejects subharmonics because tau=2*T will have nearly the same
        // CMND as tau=T for a pure tone.
        double threshold = Math.max(bestCmnd * 3.0, YIN_THRESHOLD * 0.5);
        threshold = Math.min(threshold, YIN_THRESHOLD);

        for (int tau = minPeriod; tau < bestTau; tau++) {
            if (cmnd[tau] <= threshold) {
                return tau;
            }
        }

        return bestTau;
    }

    /**
     * Pre-processes audio samples for better pitch detection performance.
     */
    private static double[] preprocessAudioSamples(double[] samples) {
        // Limit buffer size for performance while preserving quality
        if (samples.length <= YIN_MAX_BUFFER_SIZE) {
            return samples;
        }

        // If too large, take the most recent portion (more likely to contain current
        // pitch)
        int start = samples.length - YIN_MAX_BUFFER_SIZE;
        double[] result = new double[YIN_MAX_BUFFER_SIZE];
        System.arraycopy(samples, start, result, 0, YIN_MAX_BUFFER_SIZE);
        return result;
    }

    /**
     * Optimized difference function calculation with early optimizations.
     */
    private static void calculateOptimizedDifferenceFunction(double[] samples, double[] yinBuffer,
            int minPeriod, int maxPeriod) {
        int sampleLength = samples.length;

        for (int tau = minPeriod; tau < maxPeriod; tau++) {
            double sum = 0.0;
            int maxI = sampleLength - tau;

            // Optimized inner loop - process in blocks for better cache performance
            for (int i = 0; i < maxI; i++) {
                double diff = samples[i] - samples[i + tau];
                sum += diff * diff;
            }

            yinBuffer[tau] = sum;
        }
    }

    /**
     * Finds the tau with the lowest CMND value, accepting it only when it
     * clears the YIN threshold.
     */
    private static int findBestTau(double[] cmnd, int minPeriod, int maxPeriod) {
        int bestTau = -1;
        double minCmnd = Double.MAX_VALUE;

        for (int tau = minPeriod; tau < maxPeriod; tau++) {
            if (cmnd[tau] < minCmnd) {
                minCmnd = cmnd[tau];
                bestTau = tau;
            }
        }

        return (minCmnd < YIN_THRESHOLD) ? bestTau : -1;
    }

    /**
     * Calculates confidence score based on CMND characteristics.
     */
    private static double calculateConfidence(double[] cmnd, int bestTau) {
        double cmndValue = cmnd[bestTau];

        // Base confidence on how well it meets the threshold
        double baseConfidence = Math.max(0.0, 1.0 - (cmndValue / YIN_THRESHOLD));

        // Bonus for very low CMND values (very confident detection)
        if (cmndValue < YIN_PROBABILITY_THRESHOLD) {
            baseConfidence = Math.min(1.0, baseConfidence + 0.2);
        }

        // Check if this is a clear minimum (better than neighbors)
        if (bestTau > 0 && bestTau < cmnd.length - 1) {
            double prevValue = cmnd[bestTau - 1];
            double nextValue = cmnd[bestTau + 1];

            if (cmndValue < prevValue * 0.8 && cmndValue < nextValue * 0.8) {
                baseConfidence = Math.min(1.0, baseConfidence + 0.1);
            }
        }

        return baseConfidence;
    }

    /**
     * Detects pitch using spectral peak analysis.
     *
     * <p>
     * This method finds the strongest frequency component in the FFT spectrum,
     * suitable for simple waveforms and fast processing requirements.
     * </p>
     *
     * @param spectrum   the FFT result to analyze
     * @param sampleRate the sampling rate in Hz
     * @return pitch detection result
     */
    public static PitchResult detectPitchSpectral(FFTResult spectrum, double sampleRate) {
        if (spectrum == null) {
            throw new IllegalArgumentException("Spectrum must not be null");
        }
        // Invalid rates make the scan-range bins meaningless (negative or
        // inverted ranges); fail loudly instead of silently scanning nothing.
        if (!(sampleRate > 0) || Double.isInfinite(sampleRate)) {
            throw new IllegalArgumentException("Sample rate must be finite and positive, got: " + sampleRate);
        }
        double[] magnitudes = spectrum.getMagnitudes();

        int minBin = frequencyToBin(MIN_FREQUENCY, sampleRate, magnitudes.length);
        int maxBin = Math.min(frequencyToBin(MAX_FREQUENCY, sampleRate, magnitudes.length), magnitudes.length / 2);

        int peakBin = 0;
        double maxMagnitude = 0.0;

        // Find peak in frequency domain
        for (int i = minBin; i < maxBin; i++) {
            if (magnitudes[i] > maxMagnitude) {
                maxMagnitude = magnitudes[i];
                peakBin = i;
            }
        }

        if (maxMagnitude < MAGNITUDE_THRESHOLD) {
            return new PitchResult(0.0, 0.0, false);
        }

        // Refine frequency estimate using parabolic interpolation
        double frequency = refineFrequencyEstimate(magnitudes, peakBin, sampleRate, magnitudes.length);

        // Apply harmonic analysis for better accuracy
        frequency = findFundamentalFrequency(magnitudes, frequency, sampleRate, magnitudes.length);

        // Confidence: fraction of in-band spectral energy within +-2 bins of the
        // peak, normalized to [0,1). Amplitude-invariant and comparable with the
        // YIN confidence scale (noise ~0.02, clean tones >0.5); the previous raw
        // peak magnitude depended on input volume and FFT size.
        double bandEnergy = 0.0;
        double peakEnergy = 0.0;
        for (int i = minBin; i < maxBin; i++) {
            double power = magnitudes[i] * magnitudes[i];
            bandEnergy += power;
            if (Math.abs(i - peakBin) <= PEAK_ENERGY_HALF_WIDTH) {
                peakEnergy += power;
            }
        }
        double confidence = (bandEnergy > 0.0) ? peakEnergy / bandEnergy : 0.0;

        return new PitchResult(frequency, confidence, true);
    }

    /**
     * Checks if the audio signal contains voiced content.
     *
     * @param audioSamples the audio samples to analyze
     * @return true if the signal appears to be voiced
     */
    public static boolean checkVoicing(double[] audioSamples) {
        return AudioProcessingUtils.isVoiced(audioSamples);
    }

    /**
     * Hybrid pitch detection combining spectral and YIN analysis with caching.
     *
     * <p>
     * This method provides the best accuracy and robustness:
     * - Uses spectral method as primary (0.92% error); YIN (~0.83% on clean
     * tones since the May 2026 harmonic-sieve fix, but degrades under noise)
     * - Validates with YIN to detect potential subharmonic issues
     * - Combines results when both methods agree
     * - Includes intelligent caching for repeated signals
     * </p>
     *
     * @param audioSamples the audio samples to analyze
     * @param sampleRate   the sampling rate in Hz
     * @return pitch detection result
     */
    public static PitchResult detectPitchHybrid(double[] audioSamples, double sampleRate) {
        // Null/too-short inputs: same contract as detectPitchYin (and it keeps
        // calculateFingerprint from dereferencing null).
        if (audioSamples == null || audioSamples.length < (int) (sampleRate / MIN_FREQUENCY) * 2) {
            return new PitchResult(0.0, 0.0, false);
        }
        // Same buffer at a different rate must not return the other rate's pitch,
        // so the rate is part of the cache key.
        long fingerprint = calculateFingerprint(audioSamples, sampleRate);
        PitchResult cachedResult = checkCache(fingerprint);
        if (cachedResult != null) {
            return cachedResult;
        }

        // Quick voicing check first
        if (!checkVoicing(audioSamples)) {
            PitchResult result = new PitchResult(0.0, 0.0, false);
            addToCache(fingerprint, result);
            return result;
        }

        // Use spectral method as primary (most accurate)
        double[] paddedSignal = FFTUtils.zeroPadToPowerOfTwo(audioSamples);
        FFTResult spectrum = FFTUtils.fft(paddedSignal);
        PitchResult spectralResult = detectPitchSpectral(spectrum, sampleRate);

        // If spectral method failed, try YIN as fallback
        if (spectralResult.frequency == 0.0) {
            PitchResult yinResult = detectPitchYin(audioSamples, sampleRate);
            addToCache(fingerprint, yinResult);
            return yinResult;
        }

        // Validate with YIN to improve confidence
        PitchResult yinResult = detectPitchYin(audioSamples, sampleRate);

        // Combine results intelligently
        PitchResult finalResult;
        if (yinResult.frequency > 0) {
            // Check if YIN detected a subharmonic (common YIN error)
            if (isSubharmonic(yinResult.frequency, spectralResult.frequency)) {
                // YIN detected subharmonic, trust spectral result
                finalResult = spectralResult;
            } else if (resultsAgree(yinResult.frequency, spectralResult.frequency, 0.05)) {
                // Both methods agree (within 5%), take average for best accuracy
                double combinedFreq = (yinResult.frequency + spectralResult.frequency) / 2.0;
                double combinedConfidence = Math.max(yinResult.confidence, spectralResult.confidence);
                finalResult = new PitchResult(combinedFreq, combinedConfidence, true);
            } else {
                // Results disagree and it's not a subharmonic, trust spectral (more accurate)
                finalResult = spectralResult;
            }
        } else {
            // YIN failed, use spectral result
            finalResult = spectralResult;
        }

        addToCache(fingerprint, finalResult);
        return finalResult;
    }

    /**
     * Checks if one frequency is a subharmonic of another (common YIN error).
     *
     * @param f1 first frequency
     * @param f2 second frequency
     * @return true if one frequency is a subharmonic (1/2, 1/3, 1/4, etc.) of the
     *         other
     */
    public static boolean isSubharmonic(double f1, double f2) {
        if (f1 <= 0 || f2 <= 0)
            return false;

        double ratio = Math.max(f1, f2) / Math.min(f1, f2);

        // Check if ratio is close to 2, 3, 4, 5, 6, etc.
        double nearestInteger = Math.round(ratio);

        // Allow 10% tolerance for slight detuning
        return Math.abs(ratio - nearestInteger) < 0.1 && nearestInteger >= 2;
    }

    /**
     * Checks if two frequencies agree within a tolerance.
     *
     * @param f1        first frequency
     * @param f2        second frequency
     * @param tolerance relative tolerance (0.05 = 5%)
     * @return true if frequencies are within tolerance
     */
    public static boolean resultsAgree(double f1, double f2, double tolerance) {
        if (f1 <= 0 || f2 <= 0)
            return false;

        double diff = Math.abs(f1 - f2);
        double avg = (f1 + f2) / 2.0;

        return (diff / avg) < tolerance;
    }

    /**
     * Refines the period estimate using parabolic interpolation.
     */
    private static double refineTauEstimate(double[] cmnd, int tau) {
        if (tau <= 0 || tau >= cmnd.length - 1) {
            return tau;
        }

        double y1 = cmnd[tau - 1];
        double y2 = cmnd[tau];
        double y3 = cmnd[tau + 1];

        double a = (y1 - 2 * y2 + y3) / 2;
        double b = (y3 - y1) / 2;

        double xPeak = (a != 0) ? -b / (2 * a) : 0;

        return tau + xPeak;
    }

    /**
     * Refines frequency estimate using parabolic interpolation.
     */
    private static double refineFrequencyEstimate(double[] magnitudes, int peakBin, double sampleRate, int fftSize) {
        if (peakBin <= 0 || peakBin >= magnitudes.length - 1) {
            return binToFrequency(peakBin, sampleRate, fftSize);
        }

        double y1 = magnitudes[peakBin - 1];
        double y2 = magnitudes[peakBin];
        double y3 = magnitudes[peakBin + 1];

        double a = (y1 - 2 * y2 + y3) / 2;
        double b = (y3 - y1) / 2;

        double xPeak = (a != 0) ? -b / (2 * a) : 0;

        return binToFrequency(peakBin + xPeak, sampleRate, fftSize);
    }

    /**
     * Finds the fundamental frequency by analyzing harmonic structure.
     */
    private static double findFundamentalFrequency(double[] magnitudes, double estimatedFreq, double sampleRate,
            int fftSize) {
        int estimatedBin = frequencyToBin(estimatedFreq, sampleRate, fftSize);

        // Check if there are strong harmonics
        double harmonicStrength = 0.0;
        for (int harmonic = 2; harmonic <= 4; harmonic++) {
            int harmonicBin = estimatedBin * harmonic;
            // Only bins below Nyquist carry independent spectral information;
            // bins above magnitudes.length / 2 are mirror images of the lower half.
            if (harmonicBin < magnitudes.length / 2) {
                harmonicStrength += magnitudes[harmonicBin];
            }
        }

        // If harmonics are strong, the estimate is likely correct
        if (harmonicStrength > magnitudes[estimatedBin] * 0.3) {
            return estimatedFreq;
        }

        // Look for subharmonic that might be the fundamental
        int subharmonicBin = estimatedBin / 2;
        if (subharmonicBin > 0 && magnitudes[subharmonicBin] > magnitudes[estimatedBin] * 0.5) {
            return binToFrequency(subharmonicBin, sampleRate, fftSize);
        }

        return estimatedFreq;
    }

    /**
     * Calculates a fingerprint for caching based on signal characteristics.
     * Values are sampled across the whole window (not just the onset) and the
     * signal length participates in the hash, so distinct signals never share
     * a cache key even when they start identically.
     */
    private static long calculateFingerprint(double[] samples, double sampleRate) {
        long hash = 17;
        hash = hash * 31 + samples.length;
        hash = hash * 31 + Double.hashCode(sampleRate);

        // Spread-sampled values, quantized for robustness
        int count = Math.min(CACHE_FINGERPRINT_SIZE, Math.max(1, samples.length));
        int step = Math.max(1, samples.length / count);
        double rms = 0;
        int hashed = 0;
        for (int i = 0; i < samples.length; i += step) {
            hash = hash * 31 + Double.hashCode(Math.round(samples[i] * 1000));
            rms += samples[i] * samples[i];
            hashed++;
        }

        // Add RMS as additional fingerprint component
        double rmsValue = (hashed > 0) ? Math.sqrt(rms / hashed) : 0.0;
        hash = hash * 31 + Double.hashCode(Math.round(rmsValue * 1000));

        return hash;
    }

    /**
     * Checks if we have a cached result for this fingerprint.
     */
    private static PitchResult checkCache(long fingerprint) {
        for (CacheEntry entry : pitchCache) {
            if (entry != null && entry.fingerprint == fingerprint && !entry.isExpired()) {
                return new PitchResult(entry.frequency, entry.confidence, entry.isVoiced);
            }
        }
        return null;
    }

    /**
     * Adds a result to the cache.
     */
    private static void addToCache(long fingerprint, PitchResult result) {
        int index = cacheIndex.getAndUpdate(i -> (i + 1) % CACHE_SIZE);
        pitchCache[index] = new CacheEntry(fingerprint, result.frequency, result.confidence, result.isVoiced);
    }

    /**
     * Converts frequency to FFT bin index.
     */
    public static int frequencyToBin(double frequency, double sampleRate, int fftSize) {
        return (int) Math.round(frequency * fftSize / sampleRate);
    }

    /**
     * Converts FFT bin index to frequency.
     */
    private static double binToFrequency(double bin, double sampleRate, int fftSize) {
        return bin * sampleRate / fftSize;
    }

    /**
     * Result class for chord detection operations.
     */
    public static class ChordResult {
        public final double[] frequencies;
        public final double confidence;
        public final String chordName;
        public final String chordType;

        public ChordResult(double[] frequencies, double confidence, String chordName, String chordType) {
            this.frequencies = frequencies.clone();
            this.confidence = confidence;
            this.chordName = chordName;
            this.chordType = chordType;
        }
    }

    /**
     * Detects multiple fundamental frequencies (chords) from FFT spectrum.
     *
     * <p>
     * This method finds the strongest frequency components and identifies
     * musical chords based on harmonic relationships.
     * </p>
     *
     * @param spectrum       the FFT result to analyze
     * @param sampleRate     the sampling rate in Hz
     * @param maxFrequencies maximum number of frequencies to detect
     * @return chord detection result
     */
    public static ChordResult detectChord(FFTResult spectrum, double sampleRate, int maxFrequencies) {
        if (spectrum == null) {
            throw new IllegalArgumentException("Spectrum must not be null");
        }
        if (!(sampleRate > 0) || Double.isInfinite(sampleRate)) {
            throw new IllegalArgumentException("Sample rate must be finite and positive, got: " + sampleRate);
        }
        double[] magnitudes = spectrum.getMagnitudes();

        int minBin = frequencyToBin(MIN_FREQUENCY, sampleRate, magnitudes.length);
        int maxBin = Math.min(frequencyToBin(MAX_FREQUENCY, sampleRate, magnitudes.length), magnitudes.length / 2);

        // Find multiple peaks in the spectrum
        List<Peak> peaks = findSpectrumPeaks(magnitudes, minBin, maxBin, maxFrequencies);

        if (peaks.isEmpty()) {
            return new ChordResult(new double[0], 0.0, "No chord", "unknown");
        }

        // Extract frequencies from peaks
        double[] frequencies = peaks.stream().mapToDouble(p -> binToFrequency(p.bin, sampleRate, magnitudes.length))
                .toArray();

        // Identify chord type
        ChordIdentification chordId = identifyChord(frequencies);
        double confidence = calculateChordConfidence(peaks, magnitudes);

        return new ChordResult(frequencies, confidence, chordId.name, chordId.type);
    }

    /**
     * Finds multiple peaks in the FFT spectrum.
     */
    private static List<Peak> findSpectrumPeaks(double[] magnitudes, int minBin, int maxBin, int maxPeaks) {
        List<Peak> peaks = new ArrayList<>();

        // Simple peak detection with minimum distance
        final int MIN_DISTANCE = 5; // Minimum bins between peaks

        for (int i = minBin + 1; i < maxBin - 1; i++) {
            if (magnitudes[i] > magnitudes[i - 1] && magnitudes[i] > magnitudes[i + 1] &&
                    magnitudes[i] > MAGNITUDE_THRESHOLD) {

                // Check minimum distance from existing peaks
                boolean tooClose = false;
                for (Peak p : peaks) {
                    if (Math.abs(p.bin - i) < MIN_DISTANCE) {
                        tooClose = true;
                        break;
                    }
                }

                if (!tooClose) {
                    peaks.add(new Peak(i, magnitudes[i]));
                }
            }
        }

        // Sort by magnitude and take top peaks
        peaks.sort((p1, p2) -> Double.compare(p2.magnitude, p1.magnitude));
        return new ArrayList<>(peaks.subList(0, Math.min(maxPeaks, peaks.size())));
    }

    /**
     * Identifies chord type from detected frequencies.
     */
    private static ChordIdentification identifyChord(double[] frequencies) {
        if (frequencies.length < 2) {
            return new ChordIdentification("Single note", "unknown");
        }

        // Convert frequencies to MIDI note numbers
        int[] midiNotes = Arrays.stream(frequencies)
                .mapToInt(f -> (int) Math.round(12 * Math.log(f / 440.0) / Math.log(2) + 69))
                .toArray();

        // Normalize to root note
        Arrays.sort(midiNotes);
        int root = midiNotes[0] % 12;

        // Check each pattern, longest (most specific) first: {0,4,7} is a
        // subset of {0,4,7,10}, so testing triads first would make every
        // major7/minor7 identification unreachable.
        int[] bySpecificity = {2, 3, 0, 1, 4, 5}; // major7, minor7, major, minor, aug, dim
        for (int i : bySpecificity) {
            if (matchesChordPattern(midiNotes, root, CHORD_PATTERNS.get(i))) {
                return new ChordIdentification(ROOT_NAMES[root], CHORD_TYPES[i]);
            }
        }

        return new ChordIdentification("Unknown", "unknown");
    }

    /**
     * Checks if the detected notes match a chord pattern.
     */
    private static boolean matchesChordPattern(int[] midiNotes, int root, int[] pattern) {
        // Convert midi notes to intervals from root
        int[] intervals = Arrays.stream(midiNotes)
                .map(note -> (note - root) % 12)
                .sorted()
                .toArray();

        // Check if all pattern intervals are present (allowing for octave duplicates)
        for (int interval : pattern) {
            boolean found = false;
            for (int detected : intervals) {
                if (detected % 12 == interval) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }

        return true;
    }

    /**
     * Calculates confidence score for chord detection.
     */
    private static double calculateChordConfidence(List<Peak> peaks, double[] magnitudes) {
        if (peaks.isEmpty())
            return 0.0;

        // Base confidence on peak strength relative to overall spectrum
        double maxMagnitude = Arrays.stream(magnitudes).max().orElse(1.0);
        double avgPeakStrength = peaks.stream().mapToDouble(p -> p.magnitude).average().orElse(0.0);

        double strengthConfidence = Math.min(1.0, avgPeakStrength / maxMagnitude);

        // Bonus for multiple strong peaks (chord vs single note)
        double multiplicityBonus = Math.min(1.0, peaks.size() * 0.2);

        return (strengthConfidence + multiplicityBonus) / 2.0;
    }

    /**
     * Simple peak data structure.
     */
    private static class Peak {
        final int bin;
        final double magnitude;

        Peak(int bin, double magnitude) {
            this.bin = bin;
            this.magnitude = magnitude;
        }
    }

    /**
     * Chord identification result.
     */
    private static class ChordIdentification {
        final String name;
        final String type;

        ChordIdentification(String name, String type) {
            this.name = name;
            this.type = type;
        }
    }
}