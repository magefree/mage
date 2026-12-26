package org.mage.plugins.card.images.wizard.plans;

import org.apache.log4j.Logger;
import org.mage.plugins.card.dl.sources.ScryfallImageSource;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: helper for preserving non-card image collection assets and checking disk space during migrations
 * <p>
 * Preserved assets when moving or copying a collection:
 * - symbols/ (mana and set SVG/PNG icons)
 * - sets/ (set symbol assets if present)
 * - default/ (default cardback and fallback art)
 * - face/ (face/avatar art if present)
 * - downloading/scryfall_bulk_cards.jsonl (reused by downloads and future online card loading; never deleted)
 * <p>
 * Excluded transient files:
 * - downloading/last-download.log, *.tmp, .zip-stage-*, and *.jsonl.gz temp archives
 *
 * @author JayDi85
 */
public final class ImageCollectionUtilityFiles {

    private static final Logger LOGGER = Logger.getLogger(ImageCollectionUtilityFiles.class);

    public static final List<String> PRESERVED_UTILITY_DIRS = Collections.unmodifiableList(Arrays.asList(
            "symbols",
            "sets",
            "default",
            "face"
    ));

    private ImageCollectionUtilityFiles() {
    }

    /**
     * Images: summary counters returned by copyOrMoveUtilityFiles()
     */
    public static final class UtilityTransferSummary {
        private final int copiedFiles;
        private final long copiedBytes;
        private final int failedFiles;
        private final String sampleError;

        public UtilityTransferSummary(int copiedFiles, long copiedBytes, int failedFiles, String sampleError) {
            this.copiedFiles = copiedFiles;
            this.copiedBytes = copiedBytes;
            this.failedFiles = failedFiles;
            this.sampleError = sampleError;
        }

        public int getCopiedFiles() {
            return copiedFiles;
        }

        public long getCopiedBytes() {
            return copiedBytes;
        }

        public int getFailedFiles() {
            return failedFiles;
        }

        public String getSampleError() {
            return sampleError;
        }
    }

    /**
     * Return total byte size of preserved utility directories plus downloading/scryfall_bulk_cards.jsonl.
     */
    public static long calculateUtilityFilesBytes(Path rootDir) {
        if (rootDir == null || !Files.isDirectory(rootDir)) {
            return 0L;
        }
        long total = 0L;
        for (String dirName : PRESERVED_UTILITY_DIRS) {
            Path sub = rootDir.resolve(dirName);
            if (Files.isDirectory(sub)) {
                total += calculateDirectoryBytes(sub);
            }
        }
        Path bulkFile = getScryfallBulkStaticFile(rootDir);
        if (Files.isRegularFile(bulkFile)) {
            try {
                total += Files.size(bulkFile);
            } catch (IOException ignored) {
                // best-effort size estimate
            }
        }
        return total;
    }

    /**
     * Return total byte size of all regular files under a directory (best-effort).
     */
    public static long calculateDirectoryBytes(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
            return 0L;
        }
        final long[] total = {0L};
        try {
            Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    total[0] += attrs.size();
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
            // best-effort size estimate
        }
        return total[0];
    }

    /**
     * Copy or move preserved utility assets (symbols/, sets/, default/, face/, and downloading/scryfall_bulk_cards.jsonl)
     * from sourceRoot to targetRoot without touching transient download logs or temp files.
     */
    public static UtilityTransferSummary copyOrMoveUtilityFiles(Path sourceRoot,
                                                                Path targetRoot,
                                                                boolean move,
                                                                BooleanSupplier cancelCheck) throws IOException {
        if (sourceRoot == null || targetRoot == null) {
            return new UtilityTransferSummary(0, 0L, 0, null);
        }
        Path srcNorm = sourceRoot.toAbsolutePath().normalize();
        Path dstNorm = targetRoot.toAbsolutePath().normalize();
        if (srcNorm.equals(dstNorm) || !Files.isDirectory(srcNorm)) {
            return new UtilityTransferSummary(0, 0L, 0, null);
        }

        BooleanSupplier effectiveCancel = cancelCheck == null ? () -> false : cancelCheck;
        final int[] copied = {0};
        final long[] bytes = {0L};
        final int[] failed = {0};
        final String[] sampleErr = {null};

        for (String dirName : PRESERVED_UTILITY_DIRS) {
            if (effectiveCancel.getAsBoolean()) {
                break;
            }
            Path srcSub = srcNorm.resolve(dirName);
            if (!Files.isDirectory(srcSub)) {
                continue;
            }
            Path dstSub = dstNorm.resolve(dirName);
            copyOrMoveDirectory(srcSub, dstSub, move, effectiveCancel, copied, bytes, failed, sampleErr);
        }

        // Preserve downloading/scryfall_bulk_cards.jsonl (skipping logs, .tmp, and .jsonl.gz)
        if (!effectiveCancel.getAsBoolean()) {
            Path srcBulk = getScryfallBulkStaticFile(srcNorm);
            if (Files.isRegularFile(srcBulk)) {
                Path dstBulk = getScryfallBulkStaticFile(dstNorm);
                try {
                    long size = Files.size(srcBulk);
                    copyOrMoveSingleFile(srcBulk, dstBulk, move);
                    copied[0]++;
                    bytes[0] += size;
                } catch (IOException e) {
                    failed[0]++;
                    if (sampleErr[0] == null) {
                        sampleErr[0] = srcBulk + " - " + e.getMessage();
                    }
                    LOGGER.warn("Images: couldn't transfer Scryfall bulk cache " + srcBulk + " - " + e.getMessage());
                }
            }
        }

        return new UtilityTransferSummary(copied[0], bytes[0], failed[0], sampleErr[0]);
    }

    public static Path getScryfallBulkStaticFile(Path imagesRoot) {
        return imagesRoot.resolve(CardImageUtils.DOWNLOADING_FOLDER).resolve(ScryfallImageSource.BULK_STATIC_FILE_NAME);
    }

    /**
     * Check whether two paths reside on the same filesystem volume (same FileStore).
     */
    public static boolean isSameFileStore(Path a, Path b) {
        Path existingA = findNearestExistingPath(a);
        Path existingB = findNearestExistingPath(b);
        if (existingA == null || existingB == null) {
            return false;
        }
        try {
            FileStore storeA = Files.getFileStore(existingA);
            FileStore storeB = Files.getFileStore(existingB);
            return storeA != null && storeA.equals(storeB);
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Estimate usable disk space (bytes) on the volume containing targetPath, or -1 if unavailable.
     */
    public static long estimateUsableSpace(Path targetPath) {
        Path existing = findNearestExistingPath(targetPath);
        if (existing == null) {
            return -1L;
        }
        try {
            return Files.getFileStore(existing).getUsableSpace();
        } catch (IOException e) {
            return -1L;
        }
    }

    /**
     * Format byte count in compact human-readable units (B, KB, MB, GB) using fixed English locale.
     */
    public static String formatBytes(long bytes) {
        long abs = Math.abs(bytes);
        String sign = bytes < 0 ? "-" : "";
        if (abs < 1024L) {
            return sign + abs + " B";
        }
        double kb = abs / 1024.0;
        if (kb < 1024.0) {
            return String.format(java.util.Locale.ENGLISH, "%s%.1f KB", sign, kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024.0) {
            return String.format(java.util.Locale.ENGLISH, "%s%.1f MB", sign, mb);
        }
        double gb = mb / 1024.0;
        return String.format(java.util.Locale.ENGLISH, "%s%.2f GB", sign, gb);
    }

    private static Path findNearestExistingPath(Path path) {
        if (path == null) {
            return null;
        }
        Path current = path.toAbsolutePath().normalize();
        while (current != null && !Files.exists(current)) {
            current = current.getParent();
        }
        return current;
    }

    private static void copyOrMoveDirectory(Path srcDir,
                                            Path dstDir,
                                            boolean move,
                                            BooleanSupplier cancelCheck,
                                            int[] copied,
                                            long[] bytes,
                                            int[] failed,
                                            String[] sampleErr) throws IOException {
        Files.walkFileTree(srcDir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (cancelCheck.getAsBoolean()) {
                    return FileVisitResult.TERMINATE;
                }
                Path rel = srcDir.relativize(dir);
                Files.createDirectories(dstDir.resolve(rel));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (cancelCheck.getAsBoolean()) {
                    return FileVisitResult.TERMINATE;
                }
                Path rel = srcDir.relativize(file);
                Path dstFile = dstDir.resolve(rel);
                try {
                    copyOrMoveSingleFile(file, dstFile, move);
                    copied[0]++;
                    bytes[0] += attrs.size();
                } catch (IOException e) {
                    failed[0]++;
                    if (sampleErr[0] == null) {
                        sampleErr[0] = file + " - " + e.getMessage();
                    }
                    LOGGER.warn("Images: couldn't transfer utility file " + file + " - " + e.getMessage());
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) {
                if (move && !cancelCheck.getAsBoolean()) {
                    try {
                        Files.deleteIfExists(dir);
                    } catch (IOException ignored) {
                        // non-empty if a file failed to move; keep intact
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static void copyOrMoveSingleFile(Path srcFile, Path dstFile, boolean move) throws IOException {
        Path parent = dstFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (move && isSameFileStore(srcFile, dstFile)) {
            ImageStorage.moveReplacingWithRetry(srcFile, dstFile);
            return;
        }
        Path tmp = Files.createTempFile(parent, ".xmage-copy-", ".tmp");
        try {
            Files.copy(srcFile, tmp, StandardCopyOption.REPLACE_EXISTING);
            ImageStorage.moveReplacingWithRetry(tmp, dstFile);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
                // best-effort cleanup
            }
            throw e;
        }
        if (move && Files.isRegularFile(dstFile)) {
            Files.deleteIfExists(srcFile);
        }
    }
}
