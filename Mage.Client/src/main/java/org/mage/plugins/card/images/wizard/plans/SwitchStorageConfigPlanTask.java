package org.mage.plugins.card.images.wizard.plans;

import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.utils.CardImageUtils;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Images: plan task that updates active image storage settings (path, storage type, and/or format policy)
 * <p>
 * Persists changes to both Java Preferences and ~/xmage/config/images.properties via ImagePlanContext,
 * updating the active path/type/policy for any subsequent tasks in the same ImagePlan.
 *
 * @author JayDi85
 */
public final class SwitchStorageConfigPlanTask implements ImagePlanTask {

    public static final String TASK_ID = "switch-storage-config";

    private final boolean useDefaultPath;
    private final Path targetRootPath;
    private final ImageStorageType targetStorageType;
    private final ImageFormatPolicy targetFormatPolicy;
    private final String customSummary;

    public SwitchStorageConfigPlanTask(boolean useDefaultPath,
                                       Path targetRootPath,
                                       ImageStorageType targetStorageType,
                                       ImageFormatPolicy targetFormatPolicy) {
        this(useDefaultPath, targetRootPath, targetStorageType, targetFormatPolicy, null);
    }

    public SwitchStorageConfigPlanTask(boolean useDefaultPath,
                                       Path targetRootPath,
                                       ImageStorageType targetStorageType,
                                       ImageFormatPolicy targetFormatPolicy,
                                       String customSummary) {
        this.useDefaultPath = useDefaultPath;
        this.targetRootPath = targetRootPath != null
                ? targetRootPath.toAbsolutePath().normalize()
                : (useDefaultPath ? ImageStorageConfig.getDefaultImagesDir() : null);
        this.targetStorageType = targetStorageType;
        this.targetFormatPolicy = targetFormatPolicy;
        this.customSummary = customSummary;
    }

    public boolean isUseDefaultPath() {
        return useDefaultPath;
    }

    public Path getTargetRootPath() {
        return targetRootPath;
    }

    public ImageStorageType getTargetStorageType() {
        return targetStorageType;
    }

    public ImageFormatPolicy getTargetFormatPolicy() {
        return targetFormatPolicy;
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Update storage settings";
    }

    @Override
    public String getSummaryLine() {
        if (customSummary != null && !customSummary.trim().isEmpty()) {
            return customSummary;
        }
        List<String> parts = new ArrayList<>();
        if (targetRootPath != null) {
            parts.add("folder -> " + targetRootPath + (useDefaultPath ? " (default)" : ""));
        }
        if (targetStorageType != null) {
            parts.add("storage -> " + targetStorageType.getDisplayName());
        }
        if (targetFormatPolicy != null) {
            parts.add("format -> " + targetFormatPolicy.getDescription());
        }
        return parts.isEmpty()
                ? "Keep current storage settings"
                : "Update settings: " + String.join(", ", parts);
    }

    @Override
    public String validate(ImagePlanContext context) {
        if (targetRootPath != null) {
            String pathErr = ImageCollectionPathGuard.validateTargetCollectionPath(targetRootPath);
            if (pathErr != null) {
                return pathErr;
            }
            String writeErr = CardImageUtils.checkImagesFolderWritable(targetRootPath);
            if (writeErr != null) {
                return writeErr;
            }
        }
        return null;
    }

    @Override
    public ImagePlanTaskResult execute(ImagePlanContext context) {
        long start = System.currentTimeMillis();
        if (context.isCancelled()) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .build();
        }
        Path resolvedPath = targetRootPath != null ? targetRootPath : context.getActiveRootPath();
        ImageStorageType resolvedType = targetStorageType != null ? targetStorageType : context.getActiveStorageType();
        ImageFormatPolicy resolvedPolicy = targetFormatPolicy != null ? targetFormatPolicy : context.getActiveFormatPolicy();

        context.reportProgress(0, 1, "Saving image storage settings...");
        context.applyStorageSettings(useDefaultPath, resolvedPath, resolvedType, resolvedPolicy);
        context.reportProgress(1, 1, "Settings updated");

        return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.SUCCESS)
                .processedCount(1)
                .changedCount(1)
                .elapsedMillis(System.currentTimeMillis() - start)
                .samplePath(resolvedPath.toString())
                .detailMessage("Saved settings: " + resolvedPath + " (" + resolvedType.getDisplayName()
                        + ", " + resolvedPolicy.getDescription() + ")")
                .build();
    }
}
