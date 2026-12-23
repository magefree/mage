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
import java.util.ArrayList;
import java.util.List;

/**
 * Images: plan task that merges images from an external collection into the target collection
 * <p>
 * Used by:
 * - "Merge with another collection" Wizard action
 * - Fresh install: "Copy existing collection here"
 * <p>
 * Execution details:
 * - streams cards through StorageImageSource + ImageTransferService.transferBatch() with per-set flushSet()
 * - respects target formatPolicy (AUTO or JPG) and overwriteExisting flag (defaults to keeping existing target art)
 * - NEVER modifies or deletes anything from the external source collection
 * - optionally copies missing utility assets (symbols/, default/, Scryfall bulk cache) when absent in target
 *
 * @author JayDi85
 */
public final class MergeCollectionPlanTask implements ImagePlanTask {

    public static final String TASK_ID = "merge-collection";

    private final Path sourceRoot;
    private final ImageStorageType sourceType;
    private final Path targetRootOverride;
    private final ImageStorageType targetTypeOverride;
    private final ImageFormatPolicy formatPolicyOverride;
    private final boolean overwriteExisting;
    private final boolean copyUtilityFiles;
    private final long estimatedSourceBytes;

    public MergeCollectionPlanTask(Path sourceRoot,
                                ImageStorageType sourceType,
                                Path targetRootOverride,
                                ImageStorageType targetTypeOverride,
                                ImageFormatPolicy formatPolicyOverride,
                                boolean overwriteExisting,
                                boolean copyUtilityFiles,
                                long estimatedSourceBytes) {
        if (sourceRoot == null || sourceType == null) {
            throw new IllegalArgumentException("Source root and source storage type must not be null");
        }
        this.sourceRoot = sourceRoot.toAbsolutePath().normalize();
        this.sourceType = sourceType;
        this.targetRootOverride = targetRootOverride != null ? targetRootOverride.toAbsolutePath().normalize() : null;
        this.targetTypeOverride = targetTypeOverride;
        this.formatPolicyOverride = formatPolicyOverride;
        this.overwriteExisting = overwriteExisting;
        this.copyUtilityFiles = copyUtilityFiles;
        this.estimatedSourceBytes = Math.max(0L, estimatedSourceBytes);
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Merge images from another collection";
    }

    @Override
    public String getSummaryLine() {
        String conflictMode = overwriteExisting ? "overwrite existing" : "keep existing target images";
        return "Merge images from " + sourceRoot + " (" + sourceType.getCode() + ", " + conflictMode + ")";
    }

    @Override
    public long estimateRequiredFreeBytes() {
        return estimatedSourceBytes;
    }

    @Override
    public long estimateDiskDeltaBytes() {
        return estimatedSourceBytes;
    }

    @Override
    public String validate(ImagePlanContext context) {
        if (!Files.isDirectory(sourceRoot)) {
            return "Source collection folder does not exist: " + sourceRoot;
        }
        String srcGuardErr = ImageCollectionPathGuard.validateSourceCollectionPath(sourceRoot);
        if (srcGuardErr != null) {
            return srcGuardErr;
        }
        Path targetRoot = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        ImageStorageType targetType = targetTypeOverride != null ? targetTypeOverride : context.getActiveStorageType();
        if (sourceRoot.equals(targetRoot) && sourceType == targetType) {
            return "Source and target collections point to the same folder and storage type";
        }
        String dstGuardErr = ImageCollectionPathGuard.validateTargetCollectionPath(targetRoot);
        if (dstGuardErr != null) {
            return dstGuardErr;
        }
        String writeErr = CardImageUtils.checkImagesFolderWritable(targetRoot);
        if (writeErr != null) {
            return writeErr;
        }
        long usable = ImageCollectionUtilityFiles.estimateUsableSpace(targetRoot);
        if (estimatedSourceBytes > 0L && usable >= 0L && usable < estimatedSourceBytes) {
            return "Not enough free disk space to merge collection (need up to "
                    + ImageCollectionUtilityFiles.formatBytes(estimatedSourceBytes)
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

        Path targetRoot = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        ImageStorageType targetType = targetTypeOverride != null ? targetTypeOverride : context.getActiveStorageType();
        ImageFormatPolicy policy = formatPolicyOverride != null ? formatPolicyOverride : context.getActiveFormatPolicy();

        try (ImageStorage sourceStorage = context.openStorage(sourceRoot, sourceType);
             ImageStorage targetStorage = context.openStorage(targetRoot, targetType)) {
            List<CardDownloadData> toTransfer = filterPresentCards(context.getCatalog(), sourceStorage, context);
            if (context.isCancelled()) {
                return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                        .elapsedMillis(System.currentTimeMillis() - start)
                        .build();
            }

            ImageTransferService.TransferRequest req = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(sourceStorage), targetStorage, toTransfer)
                    .formatPolicy(policy)
                    .overwriteExisting(overwriteExisting)
                    .deleteFromSourceAfterSetFlush(false)
                    .threads(context.getThreads())
                    .cancelCheck(context.getCancelCheck())
                    .progressListener((done, total, containerKey) ->
                            context.reportProgress(done, total, "Merging " + containerKey + " (" + done + "/" + total + ")"))
                    .build();

            ImageTransferService.TransferResult transfer = ImageTransferService.transferBatch(req);
            targetStorage.flush();

            int utilityCopied = 0;
            if (copyUtilityFiles && !transfer.isCancelled() && !context.isCancelled()) {
                ImageCollectionUtilityFiles.UtilityTransferSummary utilSummary = ImageCollectionUtilityFiles.copyOrMoveUtilityFiles(
                        sourceRoot, targetRoot, false, context.getCancelCheck()
                );
                utilityCopied = utilSummary.getCopiedFiles();
            }

            ImagePlanTaskResult.Status status = transfer.isCancelled()
                    ? ImagePlanTaskResult.Status.CANCELLED
                    : ImagePlanTaskResult.Status.SUCCESS;

            return ImagePlanTaskResult.builder(this, status)
                    .processedCount(transfer.getProcessedCount())
                    .changedCount(transfer.getSavedCount() + utilityCopied)
                    .skippedCount(transfer.getSkippedCount())
                    .errorCount(transfer.getFailedCount())
                    .sampleError(transfer.getSampleError())
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .detailMessage("Merged " + transfer.getSavedCount() + " image(s), skipped "
                            + transfer.getSkippedCount() + ", converted " + transfer.getConvertedCount())
                    .build();
        } catch (IOException e) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError(e.getMessage())
                    .detailMessage("Merge failed: " + e.getMessage())
                    .build();
        }
    }

    static List<CardDownloadData> filterPresentCards(List<CardDownloadData> catalog,
                                                     ImageStorage sourceStorage,
                                                     ImagePlanContext context) {
        List<CardDownloadData> present = new ArrayList<>();
        for (CardDownloadData card : catalog) {
            if (context.isCancelled()) {
                break;
            }
            if (sourceStorage.exists(card)) {
                present.add(card);
            }
        }
        return present;
    }
}
