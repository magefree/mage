package org.mage.plugins.card.images.wizard.diag;

import mage.util.ThreadUtils;
import mage.util.XmageThreadFactory;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.CleanDuplicatesPlanTask;
import org.mage.plugins.card.images.wizard.plans.DeleteBrokenFilesPlanTask;
import org.mage.plugins.card.images.wizard.plans.FixWrongExtensionPlanTask;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Images: deep multi-threaded health check detecting mismatched extensions, truncated streams, and corrupt images
 * <p>
 * Runs only in DEEP_MAGIC or DEEP_FULL_DECODE mode:
 * - DEEP_MAGIC: fast header + structural integrity check (RIFF length for WebP, EOI FF D9 for JPG, IEND for PNG)
 *   catching HTML error stubs, mismatched extensions, and truncated downloads without full pixel decoding
 * - DEEP_FULL_DECODE: full multi-threaded ImageFormat.decode verification of every image file/ZIP entry
 * <p>
 * Support:
 * - bounded multi-threaded worker pool via XmageThreadFactory (keeps UI responsive on large collections)
 * - live throttled progress reporting (folders/archives, checked files, current set, issues found, ETA)
 * - non-destructive handling of locked/inaccessible files (WARNING only, never queued for deletion)
 *
 * @author JayDi85
 */
public final class ContentAndFormatHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID_WRONG_EXTENSION = "content-wrong-extension";
    public static final String CHECK_ID_CORRUPT_CONTENT = "content-corrupt-image";
    public static final String CHECK_ID_UNREADABLE = "content-unreadable-locked";

    private static final Logger LOGGER = Logger.getLogger(ContentAndFormatHealthCheck.class);
    private static final int HEADER_READ_BYTES = ImageFormat.STRUCTURE_HEADER_BYTES;
    private static final int TAIL_READ_BYTES = ImageFormat.STRUCTURE_TAIL_BYTES;
    private static final int STREAM_BUFFER_SIZE = 32 * 1024;
    private static final int MAX_WORKER_THREADS = 6;
    private static final long PROGRESS_THROTTLE_MS = 120L;
    private static final long ETA_MIN_ELAPSED_MS = 2000L;
    private static final int ETA_MIN_FILES = 20;

    @Override
    public String getId() {
        return "content-and-format";
    }

    @Override
    public String getCategory() {
        return "Image Content & Format";
    }

    @Override
    public boolean isDeepCheck() {
        return true;
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        return check(snapshot, mode, cancelCheck, null);
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck,
                                        DetailProgressListener progressListener) {
        if (mode == null || !mode.isDeep()) {
            return Collections.emptyList();
        }
        Path root = snapshot.getRootPath();
        if (!Files.isDirectory(root)) {
            return Collections.emptyList();
        }

        BooleanSupplier effectiveCancel = cancelCheck == null ? () -> false : cancelCheck;
        boolean fullDecode = mode.isFullDecode();
        ImageStorageType storageType = snapshot.getConfiguredStorageType();
        boolean zipMode = storageType == ImageStorageType.ZIP;

        List<Path> containers = zipMode
                ? CleanDuplicatesPlanTask.collectRootZipArchives(root)
                : CleanDuplicatesPlanTask.collectFolderImageDirs(root);
        if (containers.isEmpty()) {
            return Collections.emptyList();
        }

        int totalContainers = containers.size();
        int expectedFiles = Math.max(0, snapshot.getScanResult().getTotalImageFiles());
        String unitLabel = zipMode ? "archives" : "folders";

        ScanAccumulator accumulator = new ScanAccumulator();
        ProgressTracker progress = new ProgressTracker(
                progressListener,
                unitLabel,
                totalContainers,
                expectedFiles,
                accumulator
        );
        progress.emitIfNeeded(true);

        int workerCount = chooseWorkerCount(totalContainers);
        if (workerCount <= 1) {
            for (Path container : containers) {
                if (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                scanContainer(container, zipMode, fullDecode, effectiveCancel, accumulator, progress);
            }
        } else {
            ConcurrentLinkedQueue<Path> workQueue = new ConcurrentLinkedQueue<>(containers);
            ExecutorService executor = Executors.newFixedThreadPool(
                    workerCount,
                    new XmageThreadFactory(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_SCAN, true)
            );
            List<Future<?>> futures = new ArrayList<>(workerCount);
            try {
                for (int i = 0; i < workerCount; i++) {
                    futures.add(executor.submit(() -> {
                        Path container;
                        while (!effectiveCancel.getAsBoolean()
                                && !Thread.currentThread().isInterrupted()
                                && (container = workQueue.poll()) != null) {
                            scanContainer(container, zipMode, fullDecode, effectiveCancel, accumulator, progress);
                        }
                    }));
                }
                for (Future<?> future : futures) {
                    try {
                        future.get();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (Exception e) {
                        LOGGER.error("Images deep check: worker failed - " + e.getMessage(), e);
                    }
                }
            } finally {
                if (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    executor.shutdownNow();
                } else {
                    executor.shutdown();
                }
                try {
                    executor.awaitTermination(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    executor.shutdownNow();
                }
            }
        }

        if (!effectiveCancel.getAsBoolean()) {
            progress.emitIfNeeded(true);
        }

        return accumulator.buildIssues(root, storageType, getCategory());
    }

    static int chooseWorkerCount(int totalContainers) {
        if (totalContainers <= 1) {
            return 1;
        }
        int cores = Runtime.getRuntime().availableProcessors();
        int maxWorkers = Math.max(1, Math.min(Math.max(1, cores - 1), MAX_WORKER_THREADS));
        return Math.max(1, Math.min(maxWorkers, totalContainers));
    }

    private static void scanContainer(Path container,
                                      boolean zipMode,
                                      boolean fullDecode,
                                      BooleanSupplier cancelCheck,
                                      ScanAccumulator accumulator,
                                      ProgressTracker progress) {
        String containerName = container.getFileName() != null
                ? container.getFileName().toString()
                : container.toString();
        progress.setCurrentContainer(containerName);
        if (zipMode) {
            scanZipArchive(container, fullDecode, cancelCheck, accumulator, progress);
        } else {
            scanFolderDir(container, fullDecode, cancelCheck, accumulator, progress);
        }
        if (!cancelCheck.getAsBoolean()) {
            progress.markContainerDone();
            progress.emitIfNeeded(false);
        }
    }

    private static void scanZipArchive(Path archive,
                                       boolean fullDecode,
                                       BooleanSupplier cancelCheck,
                                       ScanAccumulator accumulator,
                                       ProgressTracker progress) {
        byte[] streamBuf = new byte[STREAM_BUFFER_SIZE];
        try (ZipFile zf = new ZipFile(archive.toFile())) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                if (cancelCheck.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                ZipEntry entry = en.nextElement();
                if (entry.isDirectory() || entry.getSize() <= 0L) {
                    continue;
                }
                String name = entry.getName();
                ImageFormat declared = ImageFormat.fromExtension(name);
                if (declared == null) {
                    continue;
                }
                InspectionOutcome outcome = inspectZipEntry(zf, entry, declared, fullDecode, streamBuf);
                accumulator.recordZipOutcome(archive, name, outcome);
                progress.markFileChecked();
            }
        } catch (ZipException e) {
            // Structurally broken archives are already handled by ZeroByteAndBrokenArchivesHealthCheck
            LOGGER.debug("Images deep check: skipping broken archive " + archive + " - " + e.getMessage());
        } catch (IOException e) {
            accumulator.recordUnreadable(archive.toString());
            LOGGER.warn("Images deep check: skipping unreadable/locked archive " + archive + " - " + e.getMessage());
        }
    }

    private static void scanFolderDir(Path dir,
                                      boolean fullDecode,
                                      BooleanSupplier cancelCheck,
                                      ScanAccumulator accumulator,
                                      ProgressTracker progress) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path file : stream) {
                if (cancelCheck.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                ImageFormat declared = ImageFormat.fromExtension(file.getFileName().toString());
                if (declared == null) {
                    continue;
                }
                try {
                    if (Files.size(file) <= 0L) {
                        continue;
                    }
                } catch (IOException e) {
                    accumulator.recordUnreadable(file.toString());
                    LOGGER.warn("Images deep check: can't stat file " + file + " - " + e.getMessage());
                    continue;
                }
                InspectionOutcome outcome = inspectFile(file, declared, fullDecode);
                accumulator.recordFolderOutcome(file, outcome);
                progress.markFileChecked();
            }
        } catch (IOException e) {
            accumulator.recordUnreadable(dir.toString());
            LOGGER.warn("Images deep check: can't read folder " + dir + " - " + e.getMessage());
        }
    }

    private enum InspectionOutcome {
        OK,
        WRONG_EXTENSION,
        CORRUPT,
        UNREADABLE
    }

    private static InspectionOutcome inspectFile(Path file, ImageFormat declared, boolean fullDecode) {
        if (fullDecode) {
            byte[] data;
            try {
                data = Files.readAllBytes(file);
            } catch (IOException e) {
                // Never mistake an OS read lock / permission error for a corrupt image file
                LOGGER.warn("Images deep check: skipping locked/unreadable file " + file + " - " + e.getMessage());
                return InspectionOutcome.UNREADABLE;
            }
            return evaluateFullBytes(data, declared);
        }

        // Fast structural check: read only header (32 B) + tail (64 B) via random-access channel
        try (SeekableByteChannel channel = Files.newByteChannel(file, StandardOpenOption.READ)) {
            long size = channel.size();
            if (size <= 0L) {
                return InspectionOutcome.CORRUPT;
            }
            if (size <= HEADER_READ_BYTES + TAIL_READ_BYTES) {
                byte[] all = readFully(channel, (int) size);
                return evaluateHeaderAndTail(all, all.length, all, all.length, all.length, declared);
            }
            byte[] header = readFully(channel, HEADER_READ_BYTES);
            channel.position(size - TAIL_READ_BYTES);
            byte[] tail = readFully(channel, TAIL_READ_BYTES);
            return evaluateHeaderAndTail(header, header.length, tail, tail.length, size, declared);
        } catch (IOException e) {
            // Never mistake an OS read lock / permission error for a corrupt image file
            LOGGER.warn("Images deep check: skipping locked/unreadable file " + file + " - " + e.getMessage());
            return InspectionOutcome.UNREADABLE;
        }
    }

    private static InspectionOutcome inspectZipEntry(ZipFile zf,
                                                     ZipEntry entry,
                                                     ImageFormat declared,
                                                     boolean fullDecode,
                                                     byte[] streamBuf) {
        if (fullDecode) {
            byte[] data;
            try (InputStream in = zf.getInputStream(entry)) {
                data = readAll(in, streamBuf);
            } catch (ZipException | EOFException e) {
                return InspectionOutcome.CORRUPT;
            } catch (IOException e) {
                LOGGER.warn("Images deep check: skipping unreadable ZIP entry " + entry.getName() + " - " + e.getMessage());
                return InspectionOutcome.UNREADABLE;
            }
            return evaluateFullBytes(data, declared);
        }

        byte[] header = new byte[HEADER_READ_BYTES];
        byte[] tail = new byte[TAIL_READ_BYTES];
        int headerLen = 0;
        int tailLen = 0;
        long totalRead = 0L;
        try (InputStream in = zf.getInputStream(entry)) {
            int n;
            while ((n = in.read(streamBuf)) != -1) {
                if (n == 0) {
                    continue;
                }
                if (headerLen < HEADER_READ_BYTES) {
                    int copyHeader = Math.min(n, HEADER_READ_BYTES - headerLen);
                    System.arraycopy(streamBuf, 0, header, headerLen, copyHeader);
                    headerLen += copyHeader;
                }
                if (n >= TAIL_READ_BYTES) {
                    System.arraycopy(streamBuf, n - TAIL_READ_BYTES, tail, 0, TAIL_READ_BYTES);
                    tailLen = TAIL_READ_BYTES;
                } else {
                    int keep = Math.min(tailLen, TAIL_READ_BYTES - n);
                    if (keep > 0) {
                        System.arraycopy(tail, tailLen - keep, tail, 0, keep);
                    }
                    System.arraycopy(streamBuf, 0, tail, keep, n);
                    tailLen = keep + n;
                }
                totalRead += n;
            }
        } catch (ZipException | EOFException e) {
            return InspectionOutcome.CORRUPT;
        } catch (IOException e) {
            LOGGER.warn("Images deep check: skipping unreadable ZIP entry " + entry.getName() + " - " + e.getMessage());
            return InspectionOutcome.UNREADABLE;
        }
        return evaluateHeaderAndTail(header, headerLen, tail, tailLen, totalRead, declared);
    }

    private static InspectionOutcome evaluateHeaderAndTail(byte[] header, int headerLen,
                                                           byte[] tail, int tailLen,
                                                           long totalLength,
                                                           ImageFormat declared) {
        ImageFormat real = ImageFormat.detect(header, headerLen);
        if (real == null) {
            return InspectionOutcome.CORRUPT;
        }
        if (!ImageFormat.hasValidStructure(header, headerLen, tail, tailLen, totalLength)) {
            return InspectionOutcome.CORRUPT;
        }
        return real == declared ? InspectionOutcome.OK : InspectionOutcome.WRONG_EXTENSION;
    }

    private static InspectionOutcome evaluateFullBytes(byte[] data, ImageFormat declared) {
        ImageFormat real = ImageFormat.detect(data);
        if (real == null) {
            return InspectionOutcome.CORRUPT;
        }
        try {
            ImageFormat.decode(data);
        } catch (IOException e) {
            return InspectionOutcome.CORRUPT;
        }
        return real == declared ? InspectionOutcome.OK : InspectionOutcome.WRONG_EXTENSION;
    }

    private static byte[] readFully(SeekableByteChannel channel, int maxBytes) throws IOException {
        byte[] buf = new byte[maxBytes];
        ByteBuffer bb = ByteBuffer.wrap(buf);
        while (bb.hasRemaining()) {
            int n = channel.read(bb);
            if (n == -1) {
                break;
            }
        }
        int total = bb.position();
        if (total == buf.length) {
            return buf;
        }
        byte[] exact = new byte[total];
        System.arraycopy(buf, 0, exact, 0, total);
        return exact;
    }

    private static byte[] readAll(InputStream in, byte[] buf) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(STREAM_BUFFER_SIZE);
        int n;
        while ((n = in.read(buf)) != -1) {
            baos.write(buf, 0, n);
        }
        return baos.toByteArray();
    }

    private static final class ScanAccumulator {
        private final List<Path> mismatchedFiles = new ArrayList<>();
        private final List<Path> corruptFiles = new ArrayList<>();
        private final Map<Path, Set<String>> mismatchedZipEntries = new LinkedHashMap<>();
        private final Map<Path, Set<String>> corruptZipEntries = new LinkedHashMap<>();
        private final AtomicInteger totalProblemCount = new AtomicInteger(0);
        private int mismatchedCount;
        private int corruptCount;
        private int unreadableCount;
        private String sampleMismatch;
        private String sampleCorrupt;
        private String sampleUnreadable;
        private final List<String> unreadableItems = new ArrayList<>();

        synchronized void recordFolderOutcome(Path file, InspectionOutcome outcome) {
            if (outcome == InspectionOutcome.OK) {
                return;
            }
            Path normalized = file.toAbsolutePath().normalize();
            if (outcome == InspectionOutcome.CORRUPT) {
                corruptFiles.add(normalized);
                corruptCount++;
                totalProblemCount.incrementAndGet();
                if (sampleCorrupt == null) {
                    sampleCorrupt = file.toString();
                }
            } else if (outcome == InspectionOutcome.WRONG_EXTENSION) {
                mismatchedFiles.add(normalized);
                mismatchedCount++;
                totalProblemCount.incrementAndGet();
                if (sampleMismatch == null) {
                    sampleMismatch = file.toString();
                }
            } else if (outcome == InspectionOutcome.UNREADABLE) {
                unreadableCount++;
                totalProblemCount.incrementAndGet();
                if (sampleUnreadable == null) {
                    sampleUnreadable = file.toString();
                }
                if (unreadableItems.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                    unreadableItems.add(file.toString());
                }
            }
        }

        synchronized void recordZipOutcome(Path archive, String entryName, InspectionOutcome outcome) {
            if (outcome == InspectionOutcome.OK) {
                return;
            }
            Path normalizedArchive = archive.toAbsolutePath().normalize();
            if (outcome == InspectionOutcome.CORRUPT) {
                corruptZipEntries.computeIfAbsent(normalizedArchive, k -> new LinkedHashSet<>()).add(entryName);
                corruptCount++;
                totalProblemCount.incrementAndGet();
                if (sampleCorrupt == null) {
                    sampleCorrupt = archive + "!" + entryName;
                }
            } else if (outcome == InspectionOutcome.WRONG_EXTENSION) {
                mismatchedZipEntries.computeIfAbsent(normalizedArchive, k -> new LinkedHashSet<>()).add(entryName);
                mismatchedCount++;
                totalProblemCount.incrementAndGet();
                if (sampleMismatch == null) {
                    sampleMismatch = archive + "!" + entryName;
                }
            } else if (outcome == InspectionOutcome.UNREADABLE) {
                unreadableCount++;
                totalProblemCount.incrementAndGet();
                String entryPath = archive + "!" + entryName;
                if (sampleUnreadable == null) {
                    sampleUnreadable = entryPath;
                }
                if (unreadableItems.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                    unreadableItems.add(entryPath);
                }
            }
        }

        synchronized void recordUnreadable(String sample) {
            unreadableCount++;
            totalProblemCount.incrementAndGet();
            if (sampleUnreadable == null) {
                sampleUnreadable = sample;
            }
            if (sample != null && !sample.isEmpty() && unreadableItems.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                unreadableItems.add(sample);
            }
        }

        int getTotalProblemCount() {
            return totalProblemCount.get();
        }

        synchronized List<ImageHealthIssue> buildIssues(Path root, ImageStorageType storageType, String category) {
            corruptFiles.sort(Comparator.comparing(Path::toString));
            mismatchedFiles.sort(Comparator.comparing(Path::toString));
            if (!corruptFiles.isEmpty()) {
                sampleCorrupt = corruptFiles.get(0).toString();
            }
            if (!mismatchedFiles.isEmpty()) {
                sampleMismatch = mismatchedFiles.get(0).toString();
            }

            List<ImageHealthIssue> issues = new ArrayList<>();
            if (corruptCount > 0) {
                List<String> corruptItems = collectDisplayItems(corruptFiles, corruptZipEntries);
                issues.add(ImageHealthIssue.builder(
                                CHECK_ID_CORRUPT_CONTENT,
                                category,
                                ImageHealthSeverity.ERROR,
                                "Found " + corruptCount + " corrupt or unreadable card image(s)"
                        )
                        .details("These image files contain invalid data (such as HTML error pages or truncated downloads) "
                                + "and cannot be rendered. Removing them lets Download Images fetch fresh copies.")
                        .impactText(corruptCount + " corrupt image(s)")
                        .affectedCount(corruptCount)
                        .samplePath(sampleCorrupt)
                        .affectedItems(corruptItems)
                        .fixTask(new DeleteBrokenFilesPlanTask(root, false, corruptFiles, corruptZipEntries, corruptCount))
                        .fixSelectedByDefault(true)
                        .plannedActionText("Remove corrupt image(s)")
                        .build());
            }

            if (mismatchedCount > 0) {
                List<String> mismatchedItems = collectDisplayItems(mismatchedFiles, mismatchedZipEntries);
                issues.add(ImageHealthIssue.builder(
                                CHECK_ID_WRONG_EXTENSION,
                                category,
                                ImageHealthSeverity.WARNING,
                                "Found " + mismatchedCount + " valid image(s) saved under the wrong file extension"
                        )
                        .details("Real image format does not match the filename extension (for example, JPEG bytes saved as .webp). "
                                + "XMage can rename them locally with zero re-downloads.")
                        .impactText(mismatchedCount + " mismatched file(s)")
                        .affectedCount(mismatchedCount)
                        .samplePath(sampleMismatch)
                        .affectedItems(mismatchedItems)
                        .fixTask(new FixWrongExtensionPlanTask(root, storageType, mismatchedFiles, mismatchedZipEntries, mismatchedCount))
                        .fixSelectedByDefault(true)
                        .plannedActionText("Rename to real format (offline)")
                        .build());
            }

            if (unreadableCount > 0) {
                Collections.sort(unreadableItems, String.CASE_INSENSITIVE_ORDER);
                issues.add(ImageHealthIssue.builder(
                                CHECK_ID_UNREADABLE,
                                category,
                                ImageHealthSeverity.WARNING,
                                "Could not read " + unreadableCount + " locked or inaccessible image file(s)/archive(s)"
                        )
                        .details("These files could not be opened for inspection (for example, opened in another program or blocked by permissions). "
                                + "XMage will NOT delete locked or unreadable files. Close external programs and re-scan.")
                        .impactText(unreadableCount + " locked item(s)")
                        .affectedCount(unreadableCount)
                        .samplePath(sampleUnreadable)
                        .affectedItems(unreadableItems)
                        .plannedActionText("Close external programs and re-scan")
                        .build());
            }

            return issues;
        }

        private static List<String> collectDisplayItems(List<Path> files, Map<Path, Set<String>> zipEntries) {
            List<String> items = new ArrayList<>();
            for (Path file : files) {
                if (items.size() >= ImageHealthIssue.MAX_RECORDED_ITEMS) {
                    break;
                }
                items.add(file.toString());
            }
            for (Map.Entry<Path, Set<String>> entry : zipEntries.entrySet()) {
                for (String entryName : entry.getValue()) {
                    if (items.size() >= ImageHealthIssue.MAX_RECORDED_ITEMS) {
                        break;
                    }
                    items.add(entry.getKey() + "!" + entryName);
                }
            }
            Collections.sort(items, String.CASE_INSENSITIVE_ORDER);
            return items;
        }
    }

    private static final class ProgressTracker {
        private final DetailProgressListener listener;
        private final String unitLabel;
        private final int totalContainers;
        private final int expectedFiles;
        private final ScanAccumulator accumulator;
        private final long startMillis = System.currentTimeMillis();
        private final AtomicInteger completedContainers = new AtomicInteger(0);
        private final AtomicInteger checkedFiles = new AtomicInteger(0);
        private final AtomicReference<String> currentContainer = new AtomicReference<>("");
        private final AtomicLong lastReportMillis = new AtomicLong(0L);

        ProgressTracker(DetailProgressListener listener,
                        String unitLabel,
                        int totalContainers,
                        int expectedFiles,
                        ScanAccumulator accumulator) {
            this.listener = listener;
            this.unitLabel = unitLabel;
            this.totalContainers = totalContainers;
            this.expectedFiles = expectedFiles;
            this.accumulator = accumulator;
        }

        void setCurrentContainer(String name) {
            if (name != null) {
                currentContainer.set(name);
            }
        }

        void markFileChecked() {
            checkedFiles.incrementAndGet();
            emitIfNeeded(false);
        }

        void markContainerDone() {
            completedContainers.incrementAndGet();
        }

        void emitIfNeeded(boolean force) {
            if (listener == null) {
                return;
            }
            long now = System.currentTimeMillis();
            if (!force) {
                long prev = lastReportMillis.get();
                if (now - prev < PROGRESS_THROTTLE_MS || !lastReportMillis.compareAndSet(prev, now)) {
                    return;
                }
            } else {
                lastReportMillis.set(now);
            }

            int doneContainers = Math.min(completedContainers.get(), totalContainers);
            int doneFiles = checkedFiles.get();
            int totalFiles = Math.max(expectedFiles, doneFiles);
            int problems = accumulator.getTotalProblemCount();
            String current = currentContainer.get();

            StringBuilder sb = new StringBuilder();
            sb.append("Checking images: ")
                    .append(formatNumber(doneContainers))
                    .append(" / ")
                    .append(formatNumber(totalContainers))
                    .append(' ')
                    .append(unitLabel);
            if (totalFiles > 0) {
                sb.append(" (")
                        .append(formatNumber(doneFiles))
                        .append(" / ")
                        .append(formatNumber(totalFiles))
                        .append(" files)");
            }
            if (problems > 0) {
                sb.append(", issues: ").append(formatNumber(problems));
            }
            if (current != null && !current.isEmpty() && doneContainers < totalContainers) {
                sb.append(" - ").append(current);
            }
            String eta = formatEta(now - startMillis, doneFiles, totalFiles);
            if (eta != null) {
                sb.append(' ').append(eta);
            }

            int progressDone = totalFiles > 0 ? doneFiles : doneContainers;
            int progressTotal = totalFiles > 0 ? totalFiles : totalContainers;
            listener.onDetailProgress(progressDone, progressTotal, sb.toString());
        }

        private static String formatNumber(int value) {
            return String.format(Locale.ENGLISH, "%,d", value);
        }

        private static String formatEta(long elapsedMs, int done, int total) {
            if (elapsedMs < ETA_MIN_ELAPSED_MS || done < ETA_MIN_FILES || total <= done) {
                return null;
            }
            long remainingMs = (elapsedMs * (long) (total - done)) / done;
            long remainingSec = Math.max(1L, (remainingMs + 500L) / 1000L);
            if (remainingSec < 60L) {
                return "(~" + remainingSec + "s left)";
            }
            long mins = remainingSec / 60L;
            long secs = remainingSec % 60L;
            return "(~" + mins + "m " + secs + "s left)";
        }
    }
}
