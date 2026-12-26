package org.mage.plugins.card.images.wizard.plans;

import org.mage.plugins.card.dl.sources.StorageImageSource;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageTransferService;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Images: plan task that converts a collection offline between ZIP archives and set folders
 * <p>
 * Used by:
 * - Expert Wizard action: "Switch storage: ZIP <-> Folders"
 * - Diagnostics reconciliation of mixed ZIP + Folder collections
 * <p>
 * Safety guarantees:
 * - converts per set via StorageImageSource + ImageTransferService.transferBatch()
 * - deletes entries from the old storage container ONLY after target flushSet() + exists() verification
 * - removes empty set directories after Folder -> ZIP conversion while leaving any unrecognized/custom files untouched
 *
 * @author JayDi85
 */
public final class ConvertStoragePlanTask implements ImagePlanTask {

    public static final String TASK_ID = "convert-storage-type";
    private static final long MAX_PER_SET_TEMP_SPACE_BYTES = 512L * 1024L * 1024L;

    private final Path sourceRootOverride;
    private final ImageStorageType sourceType;
    private final Path targetRootOverride;
    private final ImageStorageType targetType;
    private final ImageFormatPolicy formatPolicyOverride;
    private final boolean removeSourceAfterVerify;
    private final long estimatedSourceBytes;

    public ConvertStoragePlanTask(Path sourceRootOverride,
                                  ImageStorageType sourceType,
                                  Path targetRootOverride,
                                  ImageStorageType targetType,
                                  ImageFormatPolicy formatPolicyOverride,
                                  boolean removeSourceAfterVerify,
                                  long estimatedSourceBytes) {
        if (sourceType == null || targetType == null) {
            throw new IllegalArgumentException("Source and target storage types must not be null");
        }
        this.sourceRootOverride = sourceRootOverride != null ? sourceRootOverride.toAbsolutePath().normalize() : null;
        this.sourceType = sourceType;
        this.targetRootOverride = targetRootOverride != null ? targetRootOverride.toAbsolutePath().normalize() : null;
        this.targetType = targetType;
        this.formatPolicyOverride = formatPolicyOverride;
        this.removeSourceAfterVerify = removeSourceAfterVerify;
        this.estimatedSourceBytes = Math.max(0L, estimatedSourceBytes);
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Convert storage container (" + sourceType.getCode().toUpperCase(java.util.Locale.ENGLISH)
                + " -> " + targetType.getCode().toUpperCase(java.util.Locale.ENGLISH) + ")";
    }

    @Override
    public String getSummaryLine() {
        String cleanupNote = removeSourceAfterVerify ? "and clean verified source containers" : "keeping original files";
        return "Convert collection from " + sourceType.getDisplayName() + " to " + targetType.getDisplayName()
                + " (" + cleanupNote + ")";
    }

    @Override
    public long estimateRequiredFreeBytes() {
        if (estimatedSourceBytes <= 0L) {
            return 0L;
        }
        return removeSourceAfterVerify
                ? Math.min(estimatedSourceBytes, MAX_PER_SET_TEMP_SPACE_BYTES)
                : estimatedSourceBytes;
    }

    @Override
    public long estimateDiskDeltaBytes() {
        return removeSourceAfterVerify ? 0L : estimatedSourceBytes;
    }

    @Override
    public String validate(ImagePlanContext context) {
        if (sourceType == targetType) {
            return "Target storage type must differ from source storage type";
        }
        Path sourceRoot = sourceRootOverride != null ? sourceRootOverride : context.getActiveRootPath();
        Path targetRoot = targetRootOverride != null ? targetRootOverride : sourceRoot;
        if (!Files.isDirectory(sourceRoot)) {
            return "Source collection folder does not exist: " + sourceRoot;
        }
        String srcGuardErr = ImageCollectionPathGuard.validateSourceCollectionPath(sourceRoot);
        if (srcGuardErr != null) {
            return srcGuardErr;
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
            return "Not enough free disk space for storage conversion (need "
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

        Path sourceRoot = sourceRootOverride != null ? sourceRootOverride : context.getActiveRootPath();
        Path targetRoot = targetRootOverride != null ? targetRootOverride : sourceRoot;
        ImageFormatPolicy policy = formatPolicyOverride != null ? formatPolicyOverride : context.getActiveFormatPolicy();

        try (ImageStorage sourceStorage = context.openStorage(sourceRoot, sourceType);
             ImageStorage targetStorage = context.openStorage(targetRoot, targetType)) {
            List<CardDownloadData> toConvert = MergeCollectionPlanTask.filterPresentCards(
                    context.getCatalog(), sourceStorage, context
            );
            if (context.isCancelled()) {
                return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                        .elapsedMillis(System.currentTimeMillis() - start)
                        .build();
            }

            ImageTransferService.TransferRequest req = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(sourceStorage), targetStorage, toConvert)
                    .formatPolicy(policy)
                    .overwriteExisting(false)
                    .deleteFromSourceAfterSetFlush(removeSourceAfterVerify)
                    .threads(context.getThreads())
                    .cancelCheck(context.getCancelCheck())
                    .progressListener((done, total, containerKey) ->
                            context.reportProgress(done, total, "Converting " + containerKey + " (" + done + "/" + total + ")"))
                    .build();

            ImageTransferService.TransferResult transfer = ImageTransferService.transferBatch(req);
            targetStorage.flush();
            if (removeSourceAfterVerify) {
                sourceStorage.flush();
                if (sourceType == ImageStorageType.FOLDER) {
                    cleanupEmptySetDirectories(sourceRoot);
                }
            }

            if (!sourceRoot.equals(targetRoot) && !transfer.isCancelled() && !context.isCancelled()) {
                ImageCollectionUtilityFiles.copyOrMoveUtilityFiles(
                        sourceRoot, targetRoot, removeSourceAfterVerify, context.getCancelCheck()
                );
            }

            ImagePlanTaskResult.Status status;
            String detailMessage;
            if (transfer.isCancelled()) {
                status = ImagePlanTaskResult.Status.CANCELLED;
                detailMessage = "Cancelled storage conversion (" + transfer.getSavedCount() + " image(s) converted)";
            } else if (transfer.getFailedCount() > 0) {
                // Fail when any card/archive couldn't be converted so a chained SwitchStorageConfigPlanTask does not switch prematurely
                status = ImagePlanTaskResult.Status.FAILED;
                detailMessage = "Converted " + transfer.getSavedCount() + " image(s), but " + transfer.getFailedCount()
                        + " failed (may be open in another program). Close external programs and retry.";
            } else {
                status = ImagePlanTaskResult.Status.SUCCESS;
                detailMessage = "Converted " + transfer.getSavedCount() + " image(s) from "
                        + sourceType.getCode() + " to " + targetType.getCode();
            }

            return ImagePlanTaskResult.builder(this, status)
                    .processedCount(transfer.getProcessedCount())
                    .changedCount(transfer.getSavedCount())
                    .skippedCount(transfer.getSkippedCount())
                    .errorCount(transfer.getFailedCount())
                    .sampleError(transfer.getSampleError())
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .detailMessage(detailMessage)
                    .build();
        } catch (IOException e) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError(e.getMessage())
                    .detailMessage("Storage conversion failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Remove set folders that became completely empty after verified Folder -> ZIP conversion.
     * Any folder still holding unrecognized/custom user files is left strictly untouched.
     */
    private static void cleanupEmptySetDirectories(Path root) {
        List<Path> dirs = CleanDuplicatesPlanTask.collectFolderImageDirs(root);
        // Reverse so TOK/<SET> child directories are cleaned before TOK/ itself
        java.util.Collections.reverse(dirs);
        for (Path dir : dirs) {
            try {
                Files.deleteIfExists(dir);
            } catch (IOException ignored) {
                // Non-empty directory (e.g. holds custom user files) -> intentionally preserved
            }
        }
    }
}
