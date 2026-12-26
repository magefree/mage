package org.mage.plugins.card.images.wizard.plans;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

/**
 * Images: plan task that moves or copies a card images collection to another folder without re-encoding
 * <p>
 * Used by:
 * - Priority #1 Wizard action: Move legacy plugins/images collection to ~/xmage/images
 * - Move / Copy collection to another folder
 * <p>
 * Safety guarantees:
 * - validates writability, rejects overlapping/nested source and target paths, and checks target free disk space
 * - preserves 100% of container contents (including custom/unrecognized user art files) plus utility assets
 *   (symbols/, sets/, default/, face/, and downloading/scryfall_bulk_cards.jsonl)
 * - uses instant atomic move on the same volume when moving into a fresh slot, or verified copy -> delete across volumes
 *
 * @author JayDi85
 */
public final class MoveOrCopyCollectionPlanTask implements ImagePlanTask {

    public static final String TASK_ID_MOVE = "move-collection";
    public static final String TASK_ID_COPY = "copy-collection";
    private static final Logger LOGGER = Logger.getLogger(MoveOrCopyCollectionPlanTask.class);
    private static final long SAME_VOLUME_MIN_HEADROOM_BYTES = 16L * 1024L * 1024L;
    private static final long CROSS_VOLUME_SAFETY_MARGIN_BYTES = 64L * 1024L * 1024L;

    private final Path sourceRoot;
    private final Path targetRoot;
    private final ImageStorageType storageType;
    private final boolean move;
    private final long estimatedCollectionBytes;

    public MoveOrCopyCollectionPlanTask(Path sourceRoot,
                                     Path targetRoot,
                                     ImageStorageType storageType,
                                     boolean move,
                                     long estimatedCollectionBytes) {
        if (sourceRoot == null || targetRoot == null || storageType == null) {
            throw new IllegalArgumentException("Source root, target root, and storage type must not be null");
        }
        this.sourceRoot = sourceRoot.toAbsolutePath().normalize();
        this.targetRoot = targetRoot.toAbsolutePath().normalize();
        this.storageType = storageType;
        this.move = move;
        this.estimatedCollectionBytes = Math.max(0L, estimatedCollectionBytes);
    }

    public Path getSourceRoot() {
        return sourceRoot;
    }

    public Path getTargetRoot() {
        return targetRoot;
    }

    public ImageStorageType getStorageType() {
        return storageType;
    }

    public boolean isMove() {
        return move;
    }

    public long getEstimatedCollectionBytes() {
        return estimatedCollectionBytes;
    }

    @Override
    public String getId() {
        return move ? TASK_ID_MOVE : TASK_ID_COPY;
    }

    @Override
    public String getTitle() {
        return move ? "Move collection to new folder" : "Copy collection to new folder";
    }

    @Override
    public String getSummaryLine() {
        String verb = move ? "Move" : "Copy";
        String sizePart = estimatedCollectionBytes > 0
                ? " (~" + ImageCollectionUtilityFiles.formatBytes(estimatedCollectionBytes) + ")"
                : "";
        return verb + " " + storageType.getDisplayName() + " collection" + sizePart
                + " + symbols & Scryfall cache -> " + targetRoot;
    }

    @Override
    public long estimateRequiredFreeBytes() {
        if (estimatedCollectionBytes <= 0L) {
            return 0L;
        }
        if (move && ImageCollectionUtilityFiles.isSameFileStore(sourceRoot, targetRoot)) {
            return Math.min(estimatedCollectionBytes, SAME_VOLUME_MIN_HEADROOM_BYTES);
        }
        long margin = estimatedCollectionBytes > 100L * 1024L * 1024L
                ? CROSS_VOLUME_SAFETY_MARGIN_BYTES
                : estimatedCollectionBytes / 20L;
        return estimatedCollectionBytes + margin;
    }

    @Override
    public long estimateDiskDeltaBytes() {
        return move ? 0L : estimatedCollectionBytes;
    }

    @Override
    public String validate(ImagePlanContext context) {
        if (!Files.isDirectory(sourceRoot)) {
            return "Source images folder does not exist: " + sourceRoot;
        }
        String srcGuardErr = ImageCollectionPathGuard.validateSourceCollectionPath(sourceRoot);
        if (srcGuardErr != null) {
            return srcGuardErr;
        }
        if (sourceRoot.equals(targetRoot)) {
            return "Target folder must be different from the current images folder";
        }
        if (targetRoot.startsWith(sourceRoot) || sourceRoot.startsWith(targetRoot)) {
            return "Target folder cannot be inside (or contain) the current images folder";
        }
        String dstGuardErr = ImageCollectionPathGuard.validateTargetCollectionPath(targetRoot);
        if (dstGuardErr != null) {
            return dstGuardErr;
        }
        String writeErr = CardImageUtils.checkImagesFolderWritable(targetRoot);
        if (writeErr != null) {
            return writeErr;
        }
        long required = estimateRequiredFreeBytes();
        long usable = ImageCollectionUtilityFiles.estimateUsableSpace(targetRoot);
        if (required > 0L && usable >= 0L && usable < required) {
            return "Not enough free disk space on target drive (need "
                    + ImageCollectionUtilityFiles.formatBytes(required)
                    + ", available " + ImageCollectionUtilityFiles.formatBytes(usable) + ")";
        }
        return null;
    }

    @Override
    public ImagePlanTaskResult execute(ImagePlanContext context) {
        long start = System.currentTimeMillis();
        String validationError = validate(context);
        if (validationError != null) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError(validationError)
                    .detailMessage(validationError)
                    .build();
        }

        try {
            Files.createDirectories(targetRoot);
        } catch (IOException e) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError("Can't create target folder " + targetRoot + " - " + e.getMessage())
                    .build();
        }

        boolean sameVolume = ImageCollectionUtilityFiles.isSameFileStore(sourceRoot, targetRoot);
        int processed = 0;
        int transferred = 0;
        int errors = 0;
        long bytesCopied = 0L;
        String samplePath = null;
        String sampleError = null;

        if (storageType == ImageStorageType.ZIP) {
            List<Path> archives = new ArrayList<>();
            for (Path candidate : CleanDuplicatesPlanTask.collectRootZipArchives(sourceRoot)) {
                if (ImageCollectionPathGuard.isLikelySetZipFileName(candidate.getFileName().toString())) {
                    archives.add(candidate);
                }
            }
            int total = archives.size() + 1;
            for (int i = 0; i < archives.size(); i++) {
                if (context.isCancelled()) {
                    return buildCancelled(start, processed, transferred, errors, bytesCopied, samplePath, sampleError);
                }
                Path srcZip = archives.get(i);
                Path dstZip = targetRoot.resolve(srcZip.getFileName());
                processed++;
                context.reportProgress(i + 1, total, srcZip.getFileName().toString());
                try {
                    long size = Files.size(srcZip);
                    ImageCollectionUtilityFiles.copyOrMoveSingleFile(srcZip, dstZip, move);
                    transferred++;
                    bytesCopied += size;
                    if (samplePath == null) {
                        samplePath = dstZip.toString();
                    }
                } catch (IOException e) {
                    errors++;
                    if (sampleError == null) {
                        sampleError = srcZip + " - " + e.getMessage();
                    }
                    LOGGER.warn("Images transfer: couldn't " + (move ? "move" : "copy")
                            + " archive " + srcZip + " - " + e.getMessage());
                }
            }
        } else {
            List<Path> setDirs = collectTopLevelSetDirs(sourceRoot);
            int total = setDirs.size() + 1;
            for (int i = 0; i < setDirs.size(); i++) {
                if (context.isCancelled()) {
                    return buildCancelled(start, processed, transferred, errors, bytesCopied, samplePath, sampleError);
                }
                Path srcDir = setDirs.get(i);
                Path dstDir = targetRoot.resolve(srcDir.getFileName());
                processed++;
                context.reportProgress(i + 1, total, srcDir.getFileName().toString());
                try {
                    if (move && sameVolume && !Files.exists(dstDir)) {
                        long size = ImageCollectionUtilityFiles.calculateDirectoryBytes(srcDir);
                        ImageStorage.moveReplacingWithRetry(srcDir, dstDir);
                        transferred++;
                        bytesCopied += size;
                        if (samplePath == null) {
                            samplePath = dstDir.toString();
                        }
                    } else {
                        int[] fileCount = {0};
                        long[] dirBytes = {0L};
                        int[] dirErrors = {0};
                        String[] dirSampleErr = {null};
                        transferFolderTree(srcDir, dstDir, move, context, fileCount, dirBytes, dirErrors, dirSampleErr);
                        transferred += fileCount[0];
                        bytesCopied += dirBytes[0];
                        errors += dirErrors[0];
                        if (samplePath == null && fileCount[0] > 0) {
                            samplePath = dstDir.toString();
                        }
                        if (sampleError == null && dirSampleErr[0] != null) {
                            sampleError = dirSampleErr[0];
                        }
                    }
                } catch (IOException e) {
                    errors++;
                    if (sampleError == null) {
                        sampleError = srcDir + " - " + e.getMessage();
                    }
                    LOGGER.warn("Images transfer: couldn't " + (move ? "move" : "copy")
                            + " set folder " + srcDir + " - " + e.getMessage());
                }
            }
        }

        if (context.isCancelled()) {
            return buildCancelled(start, processed, transferred, errors, bytesCopied, samplePath, sampleError);
        }

        // Preserve symbols/, sets/, default/, face/, and downloading/scryfall_bulk_cards.jsonl
        context.reportProgress(processed + 1, processed + 1, "Transferring symbols and Scryfall bulk cache...");
        try {
            ImageCollectionUtilityFiles.UtilityTransferSummary utilSummary = ImageCollectionUtilityFiles.copyOrMoveUtilityFiles(
                    sourceRoot, targetRoot, move, context.getCancelCheck()
            );
            transferred += utilSummary.getCopiedFiles();
            bytesCopied += utilSummary.getCopiedBytes();
            errors += utilSummary.getFailedFiles();
            if (sampleError == null && utilSummary.getSampleError() != null) {
                sampleError = utilSummary.getSampleError();
            }
        } catch (IOException e) {
            errors++;
            if (sampleError == null) {
                sampleError = "utility files - " + e.getMessage();
            }
            LOGGER.warn("Images transfer: couldn't transfer utility files - " + e.getMessage());
        }

        if (context.isCancelled()) {
            return buildCancelled(start, processed, transferred, errors, bytesCopied, samplePath, sampleError);
        }

        // Any transfer error fails this task so a chained SwitchStorageConfigPlanTask does NOT switch away prematurely
        ImagePlanTaskResult.Status status = errors > 0
                ? ImagePlanTaskResult.Status.FAILED
                : ImagePlanTaskResult.Status.SUCCESS;
        String detailMessage = errors > 0
                ? (move ? "Moved " : "Copied ") + transferred + " item(s), but " + errors
                + " item(s) failed (may be open in another program). Close external programs and retry."
                : (move ? "Moved " : "Copied ") + transferred + " item(s) ("
                + ImageCollectionUtilityFiles.formatBytes(bytesCopied) + ") to " + targetRoot;

        return ImagePlanTaskResult.builder(this, status)
                .processedCount(processed)
                .changedCount(transferred)
                .errorCount(errors)
                .bytesDelta(move ? 0L : bytesCopied)
                .samplePath(samplePath)
                .sampleError(sampleError)
                .elapsedMillis(System.currentTimeMillis() - start)
                .detailMessage(detailMessage)
                .build();
    }

    private static List<Path> collectTopLevelSetDirs(Path root) {
        List<Path> dirs = new ArrayList<>();
        try (java.nio.file.DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path child : stream) {
                if (ImageCollectionPathGuard.isRecognizedCollectionSetDir(child)) {
                    dirs.add(child);
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Images transfer: can't list set folders in " + root + " - " + e.getMessage());
        }
        java.util.Collections.sort(dirs);
        return dirs;
    }

    private static void transferFolderTree(Path srcDir,
                                           Path dstDir,
                                           boolean move,
                                           ImagePlanContext context,
                                           int[] fileCount,
                                           long[] bytesCount,
                                           int[] errorsCount,
                                           String[] sampleError) throws IOException {
        Files.walkFileTree(srcDir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (context.isCancelled()) {
                    return FileVisitResult.TERMINATE;
                }
                Files.createDirectories(dstDir.resolve(srcDir.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (context.isCancelled()) {
                    return FileVisitResult.TERMINATE;
                }
                Path dstFile = dstDir.resolve(srcDir.relativize(file));
                try {
                    ImageCollectionUtilityFiles.copyOrMoveSingleFile(file, dstFile, move);
                    fileCount[0]++;
                    bytesCount[0] += attrs.size();
                } catch (IOException e) {
                    errorsCount[0]++;
                    if (sampleError[0] == null) {
                        sampleError[0] = file + " - " + e.getMessage();
                    }
                    LOGGER.warn("Images transfer: couldn't transfer file " + file + " - " + e.getMessage());
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) {
                if (move && !context.isCancelled()) {
                    try {
                        Files.deleteIfExists(dir);
                    } catch (IOException ignored) {
                        // keep non-empty dir if any file failed
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private ImagePlanTaskResult buildCancelled(long start,
                                               int processed,
                                               int transferred,
                                               int errors,
                                               long bytesCopied,
                                               String samplePath,
                                               String sampleError) {
        return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                .processedCount(processed)
                .changedCount(transferred)
                .errorCount(errors)
                .bytesDelta(move ? 0L : bytesCopied)
                .samplePath(samplePath)
                .sampleError(sampleError)
                .elapsedMillis(System.currentTimeMillis() - start)
                .build();
    }
}
