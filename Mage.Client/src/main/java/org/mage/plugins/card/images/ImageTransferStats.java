package org.mage.plugins.card.images;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Images: thread-safe progress and outcome counters for batch image transfers
 * <p>
 * Tracks:
 * - processed, saved, converted, replaced, skipped, missingSource, and failed counts
 * - first captured error message for concise summary diagnostics
 *
 * @author JayDi85
 */
public final class ImageTransferStats {

    private final AtomicInteger processed = new AtomicInteger();
    private final AtomicInteger saved = new AtomicInteger();
    private final AtomicInteger converted = new AtomicInteger();
    private final AtomicInteger replaced = new AtomicInteger();
    private final AtomicInteger skipped = new AtomicInteger();
    private final AtomicInteger missingSource = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
    private final AtomicReference<String> sampleError = new AtomicReference<>();

    public int incrementProcessed() {
        return processed.incrementAndGet();
    }

    public void recordSaved(boolean wasConverted, boolean replacedOldFormat) {
        saved.incrementAndGet();
        if (wasConverted) {
            converted.incrementAndGet();
        }
        if (replacedOldFormat) {
            replaced.incrementAndGet();
        }
    }

    public void recordSkipped() {
        skipped.incrementAndGet();
    }

    public void recordMissingSource() {
        missingSource.incrementAndGet();
    }

    public void recordFailed(String errorMessage) {
        failed.incrementAndGet();
        if (errorMessage != null && !errorMessage.isEmpty()) {
            sampleError.compareAndSet(null, errorMessage);
        }
    }

    public int getProcessedCount() {
        return processed.get();
    }

    public int getSavedCount() {
        return saved.get();
    }

    public int getConvertedCount() {
        return converted.get();
    }

    public int getReplacedCount() {
        return replaced.get();
    }

    public int getSkippedCount() {
        return skipped.get();
    }

    public int getMissingSourceCount() {
        return missingSource.get();
    }

    public int getFailedCount() {
        return failed.get();
    }

    public String getSampleError() {
        return sampleError.get();
    }

    @Override
    public String toString() {
        return "ImageTransferStats{processed=" + processed.get()
                + ", saved=" + saved.get()
                + ", converted=" + converted.get()
                + ", replaced=" + replaced.get()
                + ", skipped=" + skipped.get()
                + ", missingSource=" + missingSource.get()
                + ", failed=" + failed.get() + '}';
    }
}
