package com.fft.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fft.core.FFTResult;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FFTUtilsBatchTest {

    private static double[][] frames(int count, int size) {
        Random random = new Random(7);
        double[][] frames = new double[count][size];
        for (double[] frame : frames) {
            for (int i = 0; i < size; i++) {
                frame[i] = random.nextDouble() * 2 - 1;
            }
        }
        return frames;
    }

    @ParameterizedTest
    @CsvSource({"1,8,true", "3,4,true", "5,1024,false", "64,4096,true", "300,512,false", "2,65536,true"})
    void matchesTransformingOneFrameAtATime(int count, int size, boolean forward) {
        double[][] input = frames(count, size);
        double[][] original = frames(count, size);

        FFTResult[] results = FFTUtils.fftBatch(input, forward);

        assertEquals(count, results.length);
        for (int i = 0; i < count; i++) {
            assertArrayEquals(FFTUtils.fft(original[i], forward).getInterleavedResult(),
                    results[i].getInterleavedResult(), "frame " + i);
            assertArrayEquals(original[i], input[i], "input must not change");
        }
    }

    @Test
    void acceptsFramesOfDifferentSizes() {
        double[][] input = {frames(1, 8)[0], frames(1, 32768)[0], frames(1, 2)[0]};

        FFTResult[] results = FFTUtils.fftBatch(input, true);

        for (int i = 0; i < input.length; i++) {
            assertArrayEquals(FFTUtils.fft(input[i], true).getInterleavedResult(),
                    results[i].getInterleavedResult());
        }
    }

    @Test
    void emptyBatchGivesNoResults() {
        assertEquals(0, FFTUtils.fftBatch(new double[0][], true).length);
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> FFTUtils.fftBatch(null, true));
        assertThrows(IllegalArgumentException.class,
                () -> FFTUtils.fftBatch(new double[][] {new double[8], null}, true));
        assertThrows(IllegalArgumentException.class,
                () -> FFTUtils.fftBatch(new double[][] {new double[8], new double[6]}, true));
    }

    @Test
    void usesThreadsOnlyForMoreThanOneFrameAndEnoughSamples() {
        int threshold = FFTUtils.PARALLEL_BATCH_SAMPLES;

        assertFalse(FFTUtils.runsInParallel(1, 10L * threshold));
        assertFalse(FFTUtils.runsInParallel(2, threshold - 1L));
        assertTrue(FFTUtils.runsInParallel(2, threshold));
    }
}
