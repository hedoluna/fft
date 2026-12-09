package com.fft.factory;

import com.fft.core.FFT;
import com.fft.core.FFTBase;
import com.fft.core.FFTMath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Default implementation of the FFT factory.
 * 
 * <p>
 * This factory provides automatic selection of the most appropriate FFT
 * implementation
 * based on input size. It maintains a registry of implementations with
 * priority-based
 * selection when multiple implementations are available for the same size.
 * </p>
 * 
 * <h2>Implementation Selection Strategy:</h2>
 * <ol>
 * <li>Look for registered optimized implementations for the exact size</li>
 * <li>Select the implementation with the highest priority</li>
 * <li>Fall back to the generic FFTBase implementation if no optimized version
 * exists</li>
 * </ol>
 * 
 * <h2>Thread Safety:</h2>
 * <p>
 * This implementation is thread-safe and can be used concurrently from multiple
 * threads.
 * Registration operations are synchronized to ensure consistency.
 * </p>
 * 
 * @author Engine AI Assistant
 * @since 2.0.0
 * @see FFTFactory for interface details
 * @see FFTBase for fallback implementation
 */
public class DefaultFFTFactory implements FFTFactory {

    private static final Logger logger = LoggerFactory.getLogger(DefaultFFTFactory.class);

    /**
     * Implementation entry with priority support.
     */
    private static class ImplementationEntry {
        final Supplier<FFT> supplier;
        final int priority;

        ImplementationEntry(Supplier<FFT> supplier, int priority) {
            this.supplier = supplier;
            this.priority = priority;
        }
    }

    private final Map<Integer, List<ImplementationEntry>> implementations = new ConcurrentHashMap<>();
    private final Set<String> registeredKeys = ConcurrentHashMap.newKeySet();

    /**
     * Creates a new default factory with standard optimized implementations
     * registered.
     */
    public DefaultFFTFactory() {
        registerDefaultImplementations();
        registerDiscoveredImplementations();
    }

    /**
     * Registers the standard set of optimized implementations.
     * This method registers known implementations and provides fallback
     * implementations.
     */
    private void registerDefaultImplementations() {
        // Register known optimized implementations explicitly as safety net.
        // Auto-discovery may fail in JAR/security-restricted environments.
        registerImplementation(8, com.fft.optimized.FFTOptimized8.class, com.fft.optimized.FFTOptimized8::new, 50);
        registerImplementation(16, com.fft.optimized.FFTOptimized16.class, com.fft.optimized.FFTOptimized16::new, 45);

        // Register FFTBase as fallback for all power-of-two sizes up to 65536
        for (int size = 2; size <= 65536; size *= 2) {
            registerImplementation(size, FFTBase.class, FFTBase::new, 0);
        }
    }

    /**
     * Registers implementations discovered through auto-discovery.
     */
    private void registerDiscoveredImplementations() {
        try {
            FFTImplementationDiscovery.registerDiscoveredImplementations(this);
        } catch (Exception e) {
            // Log warning but don't fail initialization
            logger.warn("Failed to auto-discover FFT implementations: {}", e.getMessage(), e);
        }
    }

    @Override
    public FFT createFFT(int size) {
        if (!isPowerOfTwo(size)) {
            throw new IllegalArgumentException("Array length must be a power of 2, got: " + size);
        }

        List<ImplementationEntry> entries = implementations.get(size);
        if (entries != null && !entries.isEmpty()) {
            // Return the highest priority implementation
            ImplementationEntry best = entries.stream()
                    .max(Comparator.comparingInt(e -> e.priority))
                    .orElse(null);

            if (best != null) {
                return best.supplier.get();
            }
        }

        // Fallback to generic implementation
        return new FFTBase();
    }

    @Override
    public List<Integer> getSupportedSizes() {
        Set<Integer> sizes = new TreeSet<>(implementations.keySet());

        // Dynamically include power-of-two sizes up to 65536
        for (int size = 2; size > 0 && size <= 65536; size *= 2) {
            if (supportsSize(size)) {
                sizes.add(size);
            } else {
                break;
            }
        }

        return new ArrayList<>(sizes);
    }

    @Override
    public void registerImplementation(int size, Supplier<FFT> implementation) {
        registerImplementation(size, implementation, 10); // Default priority
    }

    @Override
    public synchronized void registerImplementation(int size, Supplier<FFT> implementation, int priority) {
        validateRegistration(size, implementation);

        // Dedupe by (size, class); resolving the class requires one instantiation
        // because a bare supplier carries no type info. Prefer the
        // registerImplementation(int, Class, Supplier, int) overload, which
        // dedupes without instantiating anything.
        String dedupKey = null;
        try {
            Class<?> clazz = implementation.get().getClass();
            if (!clazz.isAnnotationPresent(FFTImplementation.class)) {
                logger.warn("FFT implementation {} should be annotated with @FFTImplementation", clazz.getName());
            }
            dedupKey = size + "::" + clazz.getName() + "::" + priority;
        } catch (Exception e) {
            logger.warn("Could not verify FFT implementation: {}", e.getMessage());
        }

        if (dedupKey != null && !registeredKeys.add(dedupKey)) {
            logger.debug("Skipping duplicate registration for {}", dedupKey);
            return;
        }

        addEntry(size, implementation, priority);
    }

    /**
     * Registers an implementation with its class for deduplication.
     * Preferred over the supplier-only variant: no instantiation is needed
     * to build the dedup key or verify the annotation.
     *
     * @param size FFT size this implementation supports
     * @param clazz implementation class, used for dedup and annotation check
     * @param implementation supplier creating the instances
     * @param priority selection priority (highest wins)
     */
    public synchronized void registerImplementation(int size, Class<? extends FFT> clazz,
            Supplier<FFT> implementation, int priority) {
        validateRegistration(size, implementation);

        if (!clazz.isAnnotationPresent(FFTImplementation.class)) {
            logger.warn("FFT implementation {} should be annotated with @FFTImplementation", clazz.getName());
        }

        String dedupKey = size + "::" + clazz.getName() + "::" + priority;
        if (!registeredKeys.add(dedupKey)) {
            logger.debug("Skipping duplicate registration for {}", dedupKey);
            return;
        }

        addEntry(size, implementation, priority);
    }

    private static void validateRegistration(int size, Supplier<FFT> implementation) {
        if (!isPowerOfTwo(size)) {
            throw new IllegalArgumentException("Size must be a power of 2, got: " + size);
        }

        if (implementation == null) {
            throw new IllegalArgumentException("Implementation supplier cannot be null");
        }
    }

    private void addEntry(int size, Supplier<FFT> implementation, int priority) {
        implementations.computeIfAbsent(size, k -> new CopyOnWriteArrayList<>())
                .add(new ImplementationEntry(implementation, priority));

        // Sort by priority (highest first) - CopyOnWriteArrayList makes a fresh copy on sort
        implementations.get(size).sort((a, b) -> Integer.compare(b.priority, a.priority));
    }

    @Override
    public boolean supportsSize(int size) {
        return isPowerOfTwo(size);
    }

    @Override
    public String getImplementationInfo(int size) {
        if (!isPowerOfTwo(size)) {
            return "Invalid size (not power of 2)";
        }

        List<ImplementationEntry> entries = implementations.get(size);
        if (entries != null && !entries.isEmpty()) {
            ImplementationEntry best = entries.get(0); // Already sorted by priority
            FFT instance = best.supplier.get();
            return String.format("%s (priority: %d)", instance.getDescription(), best.priority);
        }

        return "FFTBase (generic fallback implementation for size " + size + ")";
    }

    @Override
    public synchronized boolean unregisterImplementations(int size) {
        registeredKeys.removeIf(k -> k.startsWith(size + "::"));
        return implementations.remove(size) != null;
    }

    @Override
    public int getImplementationCount(int size) {
        List<ImplementationEntry> entries = implementations.get(size);
        return entries != null ? entries.size() : 0;
    }

    private static boolean isPowerOfTwo(int n) {
        return FFTMath.isPowerOfTwo(n);
    }

    /**
     * Returns a detailed report of all registered implementations.
     * 
     * @return string containing implementation registry details
     */
    public String getRegistryReport() {
        StringBuilder report = new StringBuilder();
        report.append("FFT Factory Implementation Registry:\n");
        report.append("=====================================\n");

        List<Integer> sizes = getSupportedSizes();
        for (Integer size : sizes) {
            report.append(String.format("Size %d: %s%n", size, getImplementationInfo(size)));

            List<ImplementationEntry> entries = implementations.get(size);
            if (entries != null && entries.size() > 1) {
                report.append("  Alternative implementations:\n");
                for (int i = 1; i < entries.size(); i++) {
                    ImplementationEntry entry = entries.get(i);
                    FFT instance = entry.supplier.get();
                    report.append(String.format("    - %s (priority: %d)%n",
                            instance.getDescription(), entry.priority));
                }
            }
        }

        return report.toString();
    }
}
