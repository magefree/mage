package org.mage.plugins.card.images.wizard.plans;

import org.mage.plugins.card.dl.sources.StorageImageSource;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormat;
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
 * Images: plan task that converts existing card images offline into one format (WebP / PNG -> JPG)
 * <p>
 * Used by:
 * - Expert Wizard action: "Convert images to one format" (for compatibility with older clients/tools)
 * <p>
 * Execution details:
 * - scans indexed storage to process ONLY cards not already in JPG format (existing JPGs are untouched)
 * - flattens alpha onto Color.BLACK and encodes at ImageConverter.DEFAULT_JPG_QUALITY (0.90f)
 * - writes the new .jpg first and deletes old .webp/.png only after verified write/flush
 *
 * @author JayDi85
 */
public final class ConvertFormatPlanTask implements ImagePlanTask {

    public static final String TASK_ID = "convert-image-format";

    private final Path targetRootOverride;
    private final ImageStorageType storageTypeOverride;
    private final ImageFormatPolicy targetFormatPolicy;
    private final int estimatedConvertibleCards;

    public ConvertFormatPlanTask(Path targetRootOverride,
                                 ImageStorageType storageTypeOverride,
                                 ImageFormatPolicy targetFormatPolicy,
                                 int estimatedConvertibleCards) {
        this.targetRootOverride = targetRootOverride != null ? targetRootOverride.toAbsolutePath().normalize() : null;
        this.storageTypeOverride = storageTypeOverride;
        this.targetFormatPolicy = targetFormatPolicy == null ? ImageFormatPolicy.JPG : targetFormatPolicy;
        this.estimatedConvertibleCards = Math.max(0, estimatedConvertibleCards);
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Convert images to " + targetFormatPolicy.getCode().toUpperCase(java.util.Locale.ENGLISH);
    }

    @Override
    public String getSummaryLine() {
        if (estimatedConvertibleCards > 0) {
            return "Convert ~" + estimatedConvertibleCards + " non-JPG image(s) offline to JPG (existing JPGs kept as-is)";
        }
        return "Convert non-JPG images offline to JPG (existing JPGs kept untouched)";
    }

    @Override
    public String validate(ImagePlanContext context) {
        if (targetFormatPolicy != ImageFormatPolicy.JPG) {
            return "Offline format conversion only supports JPG target policy (Auto keeps existing formats as-is)";
        }
        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        if (!Files.isDirectory(root)) {
            return "Images folder does not exist: " + root;
        }
        String guardErr = ImageCollectionPathGuard.validateSafeForCleanup(root);
        if (guardErr != null) {
            return guardErr;
        }
        return CardImageUtils.checkImagesFolderWritable(root);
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

        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        ImageStorageType storageType = storageTypeOverride != null ? storageTypeOverride : context.getActiveStorageType();

        try (ImageStorage storage = context.openStorage(root, storageType)) {
            List<CardDownloadData> toConvert = new ArrayList<>();
            int alreadyJpg = 0;
            for (CardDownloadData card : context.getCatalog()) {
                if (context.isCancelled()) {
                    return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                            .elapsedMillis(System.currentTimeMillis() - start)
                            .build();
                }
                ImageFormat existing = storage.findExistingFormat(card);
                if (existing == null) {
                    continue;
                }
                if (existing == ImageFormat.JPG) {
                    alreadyJpg++;
                } else {
                    toConvert.add(card);
                }
            }

            if (toConvert.isEmpty()) {
                return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.SKIPPED)
                        .skippedCount(alreadyJpg)
                        .elapsedMillis(System.currentTimeMillis() - start)
                        .detailMessage("All " + alreadyJpg + " image(s) are already in JPG format")
                        .build();
            }

            ImageTransferService.TransferRequest req = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(storage), storage, toConvert)
                    .formatPolicy(ImageFormatPolicy.JPG)
                    .overwriteExisting(true)
                    .deleteFromSourceAfterSetFlush(false)
                    .threads(context.getThreads())
                    .cancelCheck(context.getCancelCheck())
                    .progressListener((done, total, containerKey) ->
                            context.reportProgress(done, total, "Converting " + containerKey + " (" + done + "/" + total + ")"))
                    .build();

            ImageTransferService.TransferResult transfer = ImageTransferService.transferBatch(req);
            storage.flush();

            ImagePlanTaskResult.Status status = transfer.isCancelled()
                    ? ImagePlanTaskResult.Status.CANCELLED
                    : ImagePlanTaskResult.Status.SUCCESS;

            return ImagePlanTaskResult.builder(this, status)
                    .processedCount(transfer.getProcessedCount())
                    .changedCount(transfer.getConvertedCount())
                    .skippedCount(alreadyJpg + transfer.getSkippedCount())
                    .errorCount(transfer.getFailedCount())
                    .sampleError(transfer.getSampleError())
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .detailMessage("Converted " + transfer.getConvertedCount() + " image(s) to JPG (kept "
                            + alreadyJpg + " existing JPGs untouched)")
                    .build();
        } catch (IOException e) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError(e.getMessage())
                    .detailMessage("Format conversion failed: " + e.getMessage())
                    .build();
        }
    }
}
