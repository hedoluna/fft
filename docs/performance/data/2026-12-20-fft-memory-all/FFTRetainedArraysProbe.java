import com.fft.core.FFT;
import com.fft.core.FFTBase;
import com.fft.factory.DefaultFFTFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** Measures live double-array deltas while FFT workers remain alive but idle. */
class FFTRetainedArraysProbe {
    private static final Pattern DOUBLE_ARRAY_ROW =
            Pattern.compile("(?m)^\\h*\\d+:\\h+(\\d+)\\h+(\\d+)\\h+\\[D(?:\\h+[^\\r\\n]*)?$");
    private static volatile double resultSink;

    public static void main(String[] args) throws Exception {
        String implementation = args[0];
        int size = Integer.parseInt(args[1]);
        int workerCount = Integer.parseInt(args[2]);
        FFT fft = switch (implementation) {
            case "base" -> new FFTBase();
            case "optimized" -> new DefaultFFTFactory().createFFT(size);
            default -> throw new IllegalArgumentException("Expected base or optimized");
        };
        double[] real = new double[size];
        double[] imaginary = new double[size];
        int sampleBin = size > 1 ? 1 : 0;
        real[sampleBin] = 1.0;

        // Initialize shared tables in a separate thread. Its thread-local buffers
        // are eligible for collection before either measurement.
        var initializer = Executors.newSingleThreadExecutor();
        try {
            initializer.submit(() -> resultSink = fft.transform(real, imaginary, true).getRealAt(sampleBin)).get();
        } finally {
            initializer.shutdown();
            if (!initializer.awaitTermination(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("FFT initializer did not stop");
            }
        }

        var workers = Executors.newFixedThreadPool(workerCount);
        var ready = new CountDownLatch(workerCount);
        var start = new CountDownLatch(1);
        var analyzed = new CountDownLatch(workerCount);
        var release = new CountDownLatch(1);
        List<Future<?>> tasks = new ArrayList<>();
        long[] before;
        long[] after;
        try {
            for (int i = 0; i < workerCount; i++) {
                tasks.add(workers.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        resultSink = fft.transform(real, imaginary, true).getRealAt(sampleBin);
                    } finally {
                        analyzed.countDown();
                    }
                    release.await();
                    return null;
                }));
            }
            await(ready);
            before = doubleArrayHistogram();
            start.countDown();
            await(analyzed);
            after = doubleArrayHistogram();
            release.countDown();
            for (Future<?> task : tasks) {
                task.get(30, TimeUnit.SECONDS);
            }
        } finally {
            workers.shutdownNow();
        }

        System.out.printf("%s,%d,%d,%d,%d,%d,%d,%d,%d%n", implementation, size, workerCount,
                before[0], before[1], after[0], after[1], after[0] - before[0], after[1] - before[1]);
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        if (!latch.await(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("FFT workers did not reach the measurement barrier");
        }
    }

    private static long[] doubleArrayHistogram() throws Exception {
        Path jcmd = Path.of(System.getProperty("java.home"), "bin", "jcmd");
        if (!Files.isExecutable(jcmd)) {
            jcmd = jcmd.resolveSibling("jcmd.exe");
        }
        Process process = new ProcessBuilder(jcmd.toString(),
                Long.toString(ProcessHandle.current().pid()), "GC.class_histogram")
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        var row = DOUBLE_ARRAY_ROW.matcher(output);
        if (process.waitFor() != 0 || !row.find()) {
            throw new IllegalStateException("No live double-array histogram row:\n" + output);
        }
        return new long[]{Long.parseLong(row.group(1)), Long.parseLong(row.group(2))};
    }
}
