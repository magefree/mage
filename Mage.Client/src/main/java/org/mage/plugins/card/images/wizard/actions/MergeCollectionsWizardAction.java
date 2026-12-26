package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.MergeCollectionPlanTask;

import java.nio.file.Path;

/**
 * Images: Collection Wizard action merging another XMage image collection into the current folder
 * <p>
 * Adapts presentation automatically:
 * - On an empty fresh install folder: shown as "Copy existing collection here" (also copies missing symbols/defaults)
 * - On an existing collection: shown as "Merge with another collection" (adds missing images without modifying source)
 *
 * @author JayDi85
 */
public final class MergeCollectionsWizardAction implements ImageWizardAction {

    public static final String ACTION_ID = "merge-collections";

    @Override
    public String getId() {
        return ACTION_ID;
    }

    @Override
    public ImageWizardSection getSection() {
        return ImageWizardSection.COLLECTION;
    }

    @Override
    public int getSortOrder() {
        return 20;
    }

    @Override
    public ImageWizardInputType getInputType() {
        return ImageWizardInputType.PICK_SOURCE_FOLDER;
    }

    @Override
    public ImageWizardActionEvaluation evaluate(ImageCollectionSnapshot snapshot,
                                                ImageDiagnosticsReport quickReport,
                                                boolean expertMode) {
        if (snapshot.isEmptyCollection()) {
            return ImageWizardActionEvaluation.enabled(
                    "Copy existing collection here",
                    "Import card images and symbols from another XMage folder or drive into this collection"
            );
        }
        return ImageWizardActionEvaluation.enabled(
                "Merge with another collection",
                "Add missing card images from another XMage folder without deleting or changing the source folder"
        );
    }

    @Override
    public ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input) {
        ImageWizardActionInput effective = input == null ? ImageWizardActionInput.EMPTY : input;
        Path sourceDir = effective.getSelectedFolder();
        if (sourceDir == null) {
            throw new IllegalArgumentException("Source collection folder must be selected");
        }
        ImageStorageType detectedSourceType = resolveSourceStorageType(
                sourceDir, effective.getStorageTypeOverride(), snapshot.getConfiguredStorageType()
        );
        long estimatedBytes = ImageCollectionUtilityFiles.calculateDirectoryBytes(sourceDir);
        boolean copyUtility = snapshot.isEmptyCollection();
        String title = copyUtility ? "Copy existing image collection here" : "Merge image collections";

        return ImagePlan.builder(title)
                .description("Offline merge from " + sourceDir + " (" + detectedSourceType.getDisplayName() + ") into "
                        + snapshot.getRootPath() + ".")
                .targetPreview(snapshot.getRootPath(), snapshot.getConfiguredStorageType(), snapshot.getConfiguredFormatPolicy())
                .addTask(new MergeCollectionPlanTask(
                        sourceDir,
                        detectedSourceType,
                        snapshot.getRootPath(),
                        snapshot.getConfiguredStorageType(),
                        snapshot.getConfiguredFormatPolicy(),
                        effective.isOverwriteExisting(),
                        copyUtility,
                        estimatedBytes
                ))
                .build();
    }

    public static ImageStorageType resolveSourceStorageType(Path sourceDir,
                                                            ImageStorageType explicitOverride,
                                                            ImageStorageType fallbackType) {
        if (explicitOverride != null) {
            return explicitOverride;
        }
        ImageStorageConfig.DiskProbeResult probe = ImageStorageConfig.probeImagesDir(sourceDir);
        if (probe.getState() == ImageStorageConfig.DiskContainerState.ZIP_ONLY) {
            return ImageStorageType.ZIP;
        }
        if (probe.getState() == ImageStorageConfig.DiskContainerState.FOLDER_ONLY) {
            return ImageStorageType.FOLDER;
        }
        if (probe.getState() == ImageStorageConfig.DiskContainerState.MIXED) {
            return ImageStorageConfig.resolveRecommendedMixedStorageType(probe);
        }
        return fallbackType != null ? fallbackType : ImageStorageType.FOLDER;
    }
}
