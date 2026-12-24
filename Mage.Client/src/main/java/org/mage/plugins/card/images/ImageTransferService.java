package org.mage.plugins.card.images;

import mage.util.ThreadUtils;
import mage.util.XmageThreadFactory;
import org.apache.log4j.Logger;
import org.mage.plugins.card.dl.sources.CardImageSource;
import org.mage.plugins.card.dl.sources.StorageImageSource;
import org.mage.plugins.card.images.storage.ImageStorage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * Images: shared transfer pipeline for downloading, migrating, and converting card images
 * <p>
 * Pipeline steps per image:
 * - read raw bytes from stream (with fast cancel check and size cap, no temp files) or local storage
 * - detect real format by magic bytes, fully validate via ImageFormat.decode, and optionally convert via ImageConverter
 * - write to target ImageStorage first, removing old format copies only after new bytes are saved
 * <p>
 * Batch transfer support:
 * - groups work by container key (set code or TOK) and calls targetStorage.flushSet() once per set
 * - supports safe move (deletes from distinct source storage only after target flushSet + exists verification)
 * - supports progress callbacks, multi-threaded execution, and clean cancellation
 *
 * @author JayDi85
 */
public final class ImageTransferService {

    private static final Logger LOGGER = Logger.getLogger(ImageTransferService.class);
    private static final int STREAM_BUFFER_SIZE = 8 * 1024;
    private static final int MAX_IMAGE_SIZE_BYTES = 32 * 1024 * 1024;

    private ImageTransferService() {
    }

    /**
     * Images: progress callback invoked during batch transfers
     */
    @FunctionalInterface
    public interface TransferProgressListener {
        void onProgress(int processedCount, int totalCount, String currentContainerKey);
    }

    /**
     * Images: single-card transfer outcome returned by readValidateAndWrite / validateConvertAndWrite
     */
    public static final class CardTransferOutcome {
        public enum Status {
            SAVED,
            CANCELLED
        }

        private final Status status;
        private final ImageFormat savedFormat;
        private final boolean converted;
        private final int savedBytes;
        private final String savedPath;
        private final List<String> replacedPaths;

        private CardTransferOutcome(Status status,
                                    ImageFormat savedFormat,
                                    boolean converted,
                                    int savedBytes,
                                    String savedPath,
                                    List<String> replacedPaths) {
            this.status = status;
            this.savedFormat = savedFormat;
            this.converted = converted;
            this.savedBytes = savedBytes;
            this.savedPath = savedPath;
            this.replacedPaths = replacedPaths == null
                    ? Collections.emptyList()
                    : Collections.unmodifiableList(replacedPaths);
        }

        public static CardTransferOutcome cancelled() {
            return new CardTransferOutcome(Status.CANCELLED, null, false, 0, null, Collections.emptyList());
        }

        public static CardTransferOutcome saved(ImageFormat savedFormat,
                                                boolean converted,
                                                int savedBytes,
                                                String savedPath,
                                                List<String> replacedPaths) {
            return new CardTransferOutcome(Status.SAVED, savedFormat, converted, savedBytes, savedPath, replacedPaths);
        }

        public Status getStatus() {
            return status;
        }

        public boolean isSaved() {
            return status == Status.SAVED;
        }

        public boolean isCancelled() {
            return status == Status.CANCELLED;
        }

        public ImageFormat getSavedFormat() {
            return savedFormat;
        }

        public boolean isConverted() {
            return converted;
        }

        public int getSavedBytes() {
            return savedBytes;
        }

        public String getSavedPath() {
            return savedPath;
        }

        public List<String> getReplacedPaths() {
            return replacedPaths;
        }
    }

    /**
     * Images: immutable configuration for a batch transfer operation
     */
    public static final class TransferRequest {
        private final CardImageSource source;
        private final ImageStorage targetStorage;
        private final List<CardDownloadData> cards;
        private final ImageFormatPolicy formatPolicy;
        private final boolean overwriteExisting;
        private final boolean deleteFromSourceAfterSetFlush;
        private final int threads;
        private final BooleanSupplier cancelCheck;
        private final TransferProgressListener progressListener;

        private TransferRequest(Builder builder) {
            this.source = builder.source;
            this.targetStorage = builder.targetStorage;
            this.cards = Collections.unmodifiableList(new ArrayList<>(builder.cards));
            this.formatPolicy = builder.formatPolicy;
            this.overwriteExisting = builder.overwriteExisting;
            this.deleteFromSourceAfterSetFlush = builder.deleteFromSourceAfterSetFlush;
            this.threads = builder.threads;
            this.cancelCheck = builder.cancelCheck;
            this.progressListener = builder.progressListener;
        }

        public CardImageSource getSource() {
            return source;
        }

        public ImageStorage getTargetStorage() {
            return targetStorage;
        }

        public List<CardDownloadData> getCards() {
            return cards;
        }

        public ImageFormatPolicy getFormatPolicy() {
            return formatPolicy;
        }

        public boolean isOverwriteExisting() {
            return overwriteExisting;
        }

        public boolean isDeleteFromSourceAfterSetFlush() {
            return deleteFromSourceAfterSetFlush;
        }

        public int getThreads() {
            return threads;
        }

        public BooleanSupplier getCancelCheck() {
            return cancelCheck;
        }

        public TransferProgressListener getProgressListener() {
            return progressListener;
        }

        public static Builder builder(CardImageSource source, ImageStorage targetStorage, List<CardDownloadData> cards) {
            return new Builder(source, targetStorage, cards);
        }

        public static final class Builder {
            private final CardImageSource source;
            private final ImageStorage targetStorage;
            private final List<CardDownloadData> cards;
            private ImageFormatPolicy formatPolicy = ImageFormatPolicy.AUTO;
            private boolean overwriteExisting = false;
            private boolean deleteFromSourceAfterSetFlush = false;
            private int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors()));
            private BooleanSupplier cancelCheck = () -> false;
            private TransferProgressListener progressListener = null;

            private Builder(CardImageSource source, ImageStorage targetStorage, List<CardDownloadData> cards) {
                if (source == null || targetStorage == null || cards == null) {
                    throw new IllegalArgumentException("Source, targetStorage, and cards must not be null");
                }
                this.source = source;
                this.targetStorage = targetStorage;
                this.cards = cards;
            }

            public Builder formatPolicy(ImageFormatPolicy formatPolicy) {
                this.formatPolicy = formatPolicy == null ? ImageFormatPolicy.AUTO : formatPolicy;
                return this;
            }

            public Builder overwriteExisting(boolean overwriteExisting) {
                this.overwriteExisting = overwriteExisting;
                return this;
            }

            public Builder deleteFromSourceAfterSetFlush(boolean deleteFromSourceAfterSetFlush) {
                this.deleteFromSourceAfterSetFlush = deleteFromSourceAfterSetFlush;
                return this;
            }

            public Builder threads(int threads) {
                this.threads = Math.max(1, threads);
                return this;
            }

            public Builder cancelCheck(BooleanSupplier cancelCheck) {
                this.cancelCheck = cancelCheck == null ? () -> false : cancelCheck;
                return this;
            }

            public Builder progressListener(TransferProgressListener progressListener) {
                this.progressListener = progressListener;
                return this;
            }

            public TransferRequest build() {
                return new TransferRequest(this);
            }
        }
    }

    /**
     * Images: summary counters and diagnostics returned by transferBatch()
     */
    public static final class TransferResult {
        private final int totalRequested;
        private final int processedCount;
        private final int savedCount;
        private final int convertedCount;
        private final int replacedCount;
        private final int skippedCount;
        private final int missingSourceCount;
        private final int failedCount;
        private final boolean cancelled;
        private final Set<String> touchedContainers;
        private final String sampleError;
        private final long elapsedMillis;

        public TransferResult(int totalRequested,
                              ImageTransferStats stats,
                              boolean cancelled,
                              Set<String> touchedContainers,
                              long elapsedMillis) {
            this.totalRequested = totalRequested;
            this.processedCount = stats.getProcessedCount();
            this.savedCount = stats.getSavedCount();
            this.convertedCount = stats.getConvertedCount();
            this.replacedCount = stats.getReplacedCount();
            this.skippedCount = stats.getSkippedCount();
            this.missingSourceCount = stats.getMissingSourceCount();
            this.failedCount = stats.getFailedCount();
            this.cancelled = cancelled;
            this.touchedContainers = Collections.unmodifiableSet(new LinkedHashSet<>(touchedContainers));
            this.sampleError = stats.getSampleError();
            this.elapsedMillis = elapsedMillis;
        }

        public int getTotalRequested() {
            return totalRequested;
        }

        public int getProcessedCount() {
            return processedCount;
        }

        public int getSavedCount() {
            return savedCount;
        }

        public int getConvertedCount() {
            return convertedCount;
        }

        public int getReplacedCount() {
            return replacedCount;
        }

        public int getSkippedCount() {
            return skippedCount;
        }

        public int getMissingSourceCount() {
            return missingSourceCount;
        }

        public int getFailedCount() {
            return failedCount;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public Set<String> getTouchedContainers() {
            return touchedContainers;
        }

        public String getSampleError() {
            return sampleError;
        }

        public long getElapsedMillis() {
            return elapsedMillis;
        }

        @Override
        public String toString() {
            return "TransferResult{total=" + totalRequested
                    + ", saved=" + savedCount
                    + ", converted=" + convertedCount
                    + ", replaced=" + replacedCount
                    + ", skipped=" + skippedCount
                    + ", missingSource=" + missingSourceCount
                    + ", failed=" + failedCount
                    + ", cancelled=" + cancelled
                    + ", containers=" + touchedContainers.size()
                    + ", elapsedMs=" + elapsedMillis + '}';
        }
    }

    /**
     * Stream image bytes into memory (checking cancelCheck per chunk without creating temp files),
     * validate/convert under formatPolicy, and write atomically into targetStorage.
     *
     * @throws IOException if stream reading fails, payload exceeds limit, or image bytes are invalid/corrupted
     */
    public static CardTransferOutcome readValidateAndWrite(CardDownloadData card,
                                                           InputStream sourceStream,
                                                           ImageStorage targetStorage,
                                                           ImageFormatPolicy formatPolicy,
                                                           BooleanSupplier cancelCheck) throws IOException {
        if (card == null || sourceStream == null || targetStorage == null) {
            throw new IllegalArgumentException("Card, sourceStream, and targetStorage must not be null");
        }
        BooleanSupplier effectiveCancel = cancelCheck == null ? () -> false : cancelCheck;

        ByteArrayOutputStream baos = new ByteArrayOutputStream(32 * 1024);
        byte[] buf = new byte[STREAM_BUFFER_SIZE];
        int totalRead = 0;
        int len;
        while ((len = sourceStream.read(buf)) != -1) {
            if (effectiveCancel.getAsBoolean()) {
                return CardTransferOutcome.cancelled();
            }
            totalRead += len;
            if (totalRead > MAX_IMAGE_SIZE_BYTES) {
                throw new IOException("Image exceeds max allowed size (" + MAX_IMAGE_SIZE_BYTES + " bytes)");
            }
            baos.write(buf, 0, len);
        }

        if (effectiveCancel.getAsBoolean()) {
            return CardTransferOutcome.cancelled();
        }

        return validateConvertAndWrite(card, baos.toByteArray(), targetStorage, formatPolicy);
    }

    /**
     * Validate raw image bytes by magic bytes + ImageIO decode, optionally convert under formatPolicy,
     * and write to targetStorage while preserving any existing file if validation fails.
     *
     * @throws IOException if rawBytes are empty, HTML/JSON, corrupted, truncated, or storage write fails
     */
    public static CardTransferOutcome validateConvertAndWrite(CardDownloadData card,
                                                              byte[] rawBytes,
                                                              ImageStorage targetStorage,
                                                              ImageFormatPolicy formatPolicy) throws IOException {
        if (card == null || targetStorage == null) {
            throw new IllegalArgumentException("Card and targetStorage must not be null");
        }
        ImageFormatPolicy effectivePolicy = formatPolicy == null ? ImageFormatPolicy.AUTO : formatPolicy;

        // 1. Validate magic bytes, decode image, and convert if required BEFORE touching targetStorage
        ImageConverter.ConvertedImage prepared = ImageConverter.prepareForStorage(rawBytes, effectivePolicy);

        // 2. Capture any other-format paths that targetStorage.write() will replace
        List<String> replacedPaths = new ArrayList<>();
        for (ImageFormat existingFormat : targetStorage.findAllExistingFormats(card)) {
            if (existingFormat != prepared.getFormat()) {
                String existingPath = targetStorage.resolveExistingPath(card, existingFormat);
                if (existingPath != null) {
                    replacedPaths.add(existingPath);
                }
            }
        }

        // 3. Write new image first; storage removes old formats only after write succeeds
        targetStorage.write(card, prepared.getData(), prepared.getFormat());
        String savedPath = targetStorage.resolveCardPath(card, prepared.getFormat());

        return CardTransferOutcome.saved(
                prepared.getFormat(),
                prepared.isConverted(),
                prepared.getData().length,
                savedPath,
                replacedPaths
        );
    }

    /**
     * Transfer a batch of cards from a local CardImageSource (e.g. StorageImageSource) to targetStorage,
     * grouped per container (set / TOK) with one flushSet() per set and optional verified move cleanup.
     */
    public static TransferResult transferBatch(TransferRequest request) throws IOException {
        if (request == null) {
            throw new IllegalArgumentException("TransferRequest must not be null");
        }
        long startMillis = System.currentTimeMillis();
        CardImageSource source = request.getSource();
        ImageStorage targetStorage = request.getTargetStorage();
        BooleanSupplier cancelCheck = request.getCancelCheck();

        // Group cards deterministically by container key so each ZIP archive is built and flushed once
        Map<String, List<CardDownloadData>> byContainer = new LinkedHashMap<>();
        int totalRequested = 0;
        for (CardDownloadData card : request.getCards()) {
            if (card == null) {
                continue;
            }
            String containerKey = ImageStorage.getContainerKey(card);
            byContainer.computeIfAbsent(containerKey, k -> new ArrayList<>()).add(card);
            totalRequested++;
        }

        ImageTransferStats stats = new ImageTransferStats();
        Set<String> touchedContainers = new LinkedHashSet<>();

        boolean canDeleteSource = request.isDeleteFromSourceAfterSetFlush()
                && source instanceof StorageImageSource
                && isDistinctStorage(((StorageImageSource) source).getSourceStorage(), targetStorage);
        ImageStorage sourceStorage = canDeleteSource ? ((StorageImageSource) source).getSourceStorage() : null;

        // Writeable transfer tasks use non-daemon threads so in-flight writes finish cleanly
        ExecutorService executor = request.getThreads() > 1
                ? Executors.newFixedThreadPool(
                        request.getThreads(),
                        new XmageThreadFactory(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_TRANSFER, false)
                )
                : null;
        try {
            final int totalCards = totalRequested;
            for (Map.Entry<String, List<CardDownloadData>> entry : byContainer.entrySet()) {
                if (cancelCheck.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                String containerKey = entry.getKey();
                List<CardDownloadData> setCards = entry.getValue();
                List<CardDownloadData> succeededInSet = Collections.synchronizedList(new ArrayList<>());
                List<CardDownloadData> verifiedTargetDuplicatesInSet = Collections.synchronizedList(new ArrayList<>());

                if (executor == null || setCards.size() <= 1) {
                    for (CardDownloadData card : setCards) {
                        if (cancelCheck.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                            break;
                        }
                        processBatchCard(request, card, containerKey, totalCards,
                                sourceStorage != null, succeededInSet, verifiedTargetDuplicatesInSet, stats);
                    }
                } else {
                    List<Future<?>> futures = new ArrayList<>(setCards.size());
                    for (CardDownloadData card : setCards) {
                        futures.add(executor.submit(() -> {
                            if (cancelCheck.getAsBoolean()) {
                                return;
                            }
                            processBatchCard(request, card, containerKey, totalCards,
                                    sourceStorage != null, succeededInSet, verifiedTargetDuplicatesInSet, stats);
                        }));
                    }
                    for (Future<?> future : futures) {
                        try {
                            future.get();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        } catch (ExecutionException e) {
                            Throwable cause = e.getCause() != null ? e.getCause() : e;
                            stats.recordFailed(cause.getMessage());
                            LOGGER.error("Images transfer worker failed in set " + containerKey + ": " + cause.getMessage(), cause);
                        }
                    }
                }

                // Flush this container once after all cards in the set finish (isolate per-set I/O errors so one locked
                // archive never aborts the remaining sets)
                boolean targetFlushOk = true;
                if (!succeededInSet.isEmpty()) {
                    try {
                        targetStorage.flushSet(containerKey);
                        touchedContainers.add(containerKey);
                    } catch (IOException e) {
                        targetFlushOk = false;
                        targetStorage.discardPendingSet(containerKey);
                        String err = "Couldn't save target set " + containerKey
                                + " (may be open in another program): " + e.getMessage();
                        stats.recordFailed(err);
                        LOGGER.warn("Images transfer: " + err);
                    }
                }

                // Safe move: delete from distinct source ONLY after target flushSet succeeded and target entry exists
                if (targetFlushOk && sourceStorage != null
                        && (!succeededInSet.isEmpty() || !verifiedTargetDuplicatesInSet.isEmpty())) {
                    List<CardDownloadData> toDeleteFromSource = new ArrayList<>(
                            succeededInSet.size() + verifiedTargetDuplicatesInSet.size());
                    toDeleteFromSource.addAll(succeededInSet);
                    toDeleteFromSource.addAll(verifiedTargetDuplicatesInSet);

                    boolean deletedAny = false;
                    for (CardDownloadData movedCard : toDeleteFromSource) {
                        if (targetStorage.exists(movedCard)) {
                            try {
                                if (sourceStorage.delete(movedCard)) {
                                    deletedAny = true;
                                }
                            } catch (IOException e) {
                                String err = "Couldn't delete source entry " + movedCard + ": " + e.getMessage();
                                stats.recordFailed(err);
                                LOGGER.warn("Images transfer: " + err);
                            }
                        }
                    }
                    if (deletedAny) {
                        try {
                            sourceStorage.flushSet(containerKey);
                        } catch (IOException e) {
                            sourceStorage.discardPendingSet(containerKey);
                            String err = "Couldn't update source set " + containerKey
                                    + " (may be open in another program): " + e.getMessage();
                            stats.recordFailed(err);
                            LOGGER.warn("Images transfer: " + err);
                        }
                    }
                }
            }
        } finally {
            if (executor != null) {
                executor.shutdown();
                try {
                    if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                        executor.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    executor.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }
        }

        long elapsed = System.currentTimeMillis() - startMillis;
        TransferResult result = new TransferResult(
                totalRequested,
                stats,
                cancelCheck.getAsBoolean() || Thread.currentThread().isInterrupted(),
                touchedContainers,
                elapsed
        );
        LOGGER.info("Images transfer finished: " + result);
        return result;
    }

    private static void processBatchCard(TransferRequest request,
                                         CardDownloadData card,
                                         String containerKey,
                                         int totalCards,
                                         boolean deletingDistinctSource,
                                         List<CardDownloadData> succeededInSet,
                                         List<CardDownloadData> verifiedTargetDuplicatesInSet,
                                         ImageTransferStats stats) {
        try {
            if (!request.isOverwriteExisting() && request.getTargetStorage().exists(card)) {
                if (!deletingDistinctSource) {
                    stats.recordSkipped();
                    return;
                }
                // When cleaning up a distinct source (e.g. mixed-mode merge), preserve an existing healthy target image
                // (never downgrade a newer target image with an older source copy), and still mark the redundant source
                // duplicate for removal. If the existing target image is corrupt, fall through and replace it cleanly.
                if (request.getTargetStorage().readImage(card) != null) {
                    stats.recordSkipped();
                    verifiedTargetDuplicatesInSet.add(card);
                    return;
                }
            }
            byte[] rawBytes = request.getSource().readDirectImageBytes(card);
            if (rawBytes == null || rawBytes.length == 0) {
                stats.recordMissingSource();
                return;
            }
            CardTransferOutcome outcome = validateConvertAndWrite(
                    card, rawBytes, request.getTargetStorage(), request.getFormatPolicy()
            );
            if (outcome.isSaved()) {
                stats.recordSaved(outcome.isConverted(), !outcome.getReplacedPaths().isEmpty());
                succeededInSet.add(card);
            }
        } catch (IOException e) {
            String err = card + " - " + e.getMessage();
            stats.recordFailed(err);
            LOGGER.warn("Images transfer failed for " + err);
        } finally {
            int done = stats.incrementProcessed();
            TransferProgressListener progressListener = request.getProgressListener();
            if (progressListener != null) {
                progressListener.onProgress(done, totalCards, containerKey);
            }
        }
    }

    private static boolean isDistinctStorage(ImageStorage a, ImageStorage b) {
        if (a == null || b == null) {
            return false;
        }
        return !a.getRootPath().equals(b.getRootPath()) || a.getType() != b.getType();
    }
}
