package org.mage.plugins.card.images.wizard.plans;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Images: plan task that deletes stray temporary and outdated files (*.tmp, *.thumb.zip)
 * <p>
 * Safety rules:
 * - never deletes downloading/scryfall_bulk_cards.jsonl (needed for downloads and future online card loading)
 * - never deletes downloading/last-download.log or active ImageStorage staging files
 *
 * @author JayDi85
 */
public final class CleanTempFilesPlanTask implements ImagePlanTask {

    public static final String TASK_ID = "clean-temp-files";
    private static final Logger LOGGER = Logger.getLogger(CleanTempFilesPlanTask.class);

    private final Path targetRootOverride;
    private final int estimatedFileCount;
    private final long estimatedBytesToFree;

    public CleanTempFilesPlanTask() {
        this(null, 0, 0L);
    }

    public CleanTempFilesPlanTask(Path targetRootOverride, int estimatedFileCount, long estimatedBytesToFree) {
        this.targetRootOverride = targetRootOverride != null ? targetRootOverride.toAbsolutePath().normalize() : null;
        this.estimatedFileCount = Math.max(0, estimatedFileCount);
        this.estimatedBytesToFree = Math.max(0L, estimatedBytesToFree);
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Clean temporary and outdated files";
    }

    @Override
    public String getSummaryLine() {
        if (estimatedFileCount > 0) {
            return "Delete " + estimatedFileCount + " temporary/outdated file(s) (*.tmp, *.thumb.zip, frees ~"
                    + ImageCollectionUtilityFiles.formatBytes(estimatedBytesToFree) + ")";
        }
        return "Delete stray temporary (*.tmp) and outdated (*.thumb.zip) files";
    }

    @Override
    public long estimateDiskDeltaBytes() {
        return -estimatedBytesToFree;
    }

    @Override
    public String validate(ImagePlanContext context) {
        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        return ImageCollectionPathGuard.validateSafeForCleanup(root);
    }

    @Override
    public ImagePlanTaskResult execute(ImagePlanContext context) {
        long start = System.currentTimeMillis();
        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        if (!Files.isDirectory(root)) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.SKIPPED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .detailMessage("Images directory does not exist: " + root)
                    .build();
        }
        String guardErr = ImageCollectionPathGuard.validateSafeForCleanup(root);
        if (guardErr != null) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError(guardErr)
                    .detailMessage(guardErr)
                    .build();
        }

        Path downloadLogPath = root.resolve(CardImageUtils.DOWNLOADING_FOLDER).resolve(DownloadLog.LOG_FILE_NAME);
        Path bulkFilePath = ImageCollectionUtilityFiles.getScryfallBulkStaticFile(root);
        ImageStorage activeStorage = ImageStorageManager.getActiveStorage();

        List<Path> candidates = new ArrayList<>();
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (context.isCancelled()) {
                        return FileVisitResult.TERMINATE;
                    }
                    if (file.equals(downloadLogPath) || file.equals(bulkFilePath)) {
                        return FileVisitResult.CONTINUE;
                    }
                    if (activeStorage.isActiveStagingPath(file)) {
                        return FileVisitResult.CONTINUE;
                    }
                    String lowerName = file.getFileName().toString().toLowerCase(Locale.ENGLISH);
                    if (lowerName.endsWith(".tmp") || lowerName.endsWith(".thumb.zip")) {
                        candidates.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError("Can't scan folder for temp files: " + e.getMessage())
                    .build();
        }

        if (context.isCancelled()) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .build();
        }

        int deleted = 0;
        int errors = 0;
        long freedBytes = 0L;
        String samplePath = null;
        String sampleError = null;
        int total = candidates.size();

        for (int i = 0; i < total; i++) {
            if (context.isCancelled()) {
                return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                        .processedCount(i)
                        .changedCount(deleted)
                        .errorCount(errors)
                        .bytesDelta(-freedBytes)
                        .samplePath(samplePath)
                        .sampleError(sampleError)
                        .elapsedMillis(System.currentTimeMillis() - start)
                        .build();
            }
            Path file = candidates.get(i);
            context.reportProgress(i + 1, total, file.getFileName().toString());
            try {
                long size = Files.isRegularFile(file) ? Files.size(file) : 0L;
                if (Files.deleteIfExists(file)) {
                    deleted++;
                    freedBytes += size;
                    if (samplePath == null) {
                        samplePath = file.toString();
                    }
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = file + " - " + e.getMessage();
                }
                LOGGER.warn("Images cleanup: couldn't delete temp file " + file + " - " + e.getMessage());
            }
        }

        return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.SUCCESS)
                .processedCount(total)
                .changedCount(deleted)
                .errorCount(errors)
                .bytesDelta(-freedBytes)
                .samplePath(samplePath)
                .sampleError(sampleError)
                .elapsedMillis(System.currentTimeMillis() - start)
                .detailMessage("Deleted " + deleted + " temp/outdated file(s), freed "
                        + ImageCollectionUtilityFiles.formatBytes(freedBytes))
                .build();
    }
}
