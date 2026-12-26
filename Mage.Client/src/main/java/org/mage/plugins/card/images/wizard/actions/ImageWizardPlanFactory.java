package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.plans.ConvertFormatPlanTask;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.MoveOrCopyCollectionPlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

import java.nio.file.Path;

/**
 * Images: factory building offline ImagePlans for top-bar [Change folder...] and Expert [Configure manually >] flows
 * <p>
 * Keeps plan assembly decoupled from Swing UI components:
 * - buildSwitchFolderPlan(): picks an existing folder, runs fast disk detection, and transitions straight to Review & Start
 * - buildManualConfigPlan(): composes exact task chains from Expert custom Target settings on the Final Screen
 *
 * @author JayDi85
 */
public final class ImageWizardPlanFactory {

    /**
     * Images: file transfer mode selected when changing folders in Expert manual configuration
     */
    public enum PathChangeMode {
        USE_EXISTING_AT_TARGET,
        MOVE_CURRENT_TO_TARGET,
        COPY_CURRENT_TO_TARGET
    }

    private ImageWizardPlanFactory() {
    }

    /**
     * Build a direct plan for the top-bar [Change folder...] button: scans chosenDir fast (< 1 s),
     * auto-selects ZIP or Folders when disk is unambiguous, and switches active settings on Apply.
     */
    public static ImagePlan buildSwitchFolderPlan(ImageCollectionSnapshot currentSnapshot, Path chosenDir) {
        if (currentSnapshot == null || chosenDir == null) {
            throw new IllegalArgumentException("Current snapshot and chosen folder must not be null");
        }
        Path normChosen = chosenDir.toAbsolutePath().normalize();
        ImageStorageConfig.DiskProbeResult probe = ImageStorageConfig.probeImagesDir(normChosen);
        ImageStorageType detectedType;
        String diskSummary;
        if (probe.getState() == ImageStorageConfig.DiskContainerState.ZIP_ONLY) {
            detectedType = ImageStorageType.ZIP;
            diskSummary = probe.getSetZipArchivesCount() + " ZIP archive(s) detected";
        } else if (probe.getState() == ImageStorageConfig.DiskContainerState.FOLDER_ONLY) {
            detectedType = ImageStorageType.FOLDER;
            diskSummary = probe.getSetFoldersCount() + " set folder(s) detected";
        } else if (probe.getState() == ImageStorageConfig.DiskContainerState.MIXED) {
            detectedType = ImageStorageConfig.resolveRecommendedMixedStorageType(probe);
            diskSummary = "mixed (" + probe.getSetZipArchivesCount() + " ZIPs, " + probe.getSetFoldersCount() + " folders)";
        } else {
            detectedType = currentSnapshot.getConfiguredStorageType();
            diskSummary = "empty folder";
        }

        boolean isDefault = normChosen.equals(currentSnapshot.getDefaultImagesDir());
        boolean samePathAndMode = normChosen.equals(currentSnapshot.getRootPath())
                && detectedType == currentSnapshot.getConfiguredStorageType();
        if (samePathAndMode) {
            return ImagePlan.builder("Switch active image collection folder")
                    .description("Selected folder is already your active image collection (" + diskSummary + ").")
                    .targetPreview(normChosen, detectedType, currentSnapshot.getConfiguredFormatPolicy())
                    .build();
        }
        SwitchStorageConfigPlanTask switchTask = new SwitchStorageConfigPlanTask(
                isDefault,
                normChosen,
                detectedType,
                currentSnapshot.getConfiguredFormatPolicy(),
                "Use image collection at " + normChosen + " (" + detectedType.getDisplayName() + ", " + diskSummary + ")"
        );

        return ImagePlan.builder("Switch active image collection folder")
                .description("Switches XMage to use the image collection in " + normChosen + " (" + diskSummary + "). No files are moved or deleted.")
                .targetPreview(normChosen, detectedType, currentSnapshot.getConfiguredFormatPolicy())
                .addTask(switchTask)
                .build();
    }

    /**
     * Build a custom offline plan for Expert [Configure manually >] / [x] Edit settings on the Final Screen.
     */
    public static ImagePlan buildManualConfigPlan(ImageCollectionSnapshot currentSnapshot,
                                                  Path targetRootPath,
                                                  ImageStorageType targetStorageType,
                                                  ImageFormatPolicy targetFormatPolicy,
                                                  PathChangeMode pathChangeMode,
                                                  boolean convertExistingImages) {
        if (currentSnapshot == null || targetRootPath == null || targetStorageType == null) {
            throw new IllegalArgumentException("Snapshot, target path, and target storage type must not be null");
        }
        Path srcRoot = currentSnapshot.getRootPath();
        Path dstRoot = targetRootPath.toAbsolutePath().normalize();
        ImageStorageType srcType = currentSnapshot.getConfiguredStorageType();
        ImageFormatPolicy dstPolicy = targetFormatPolicy == null ? ImageFormatPolicy.AUTO : targetFormatPolicy;
        PathChangeMode effectivePathMode = pathChangeMode == null ? PathChangeMode.USE_EXISTING_AT_TARGET : pathChangeMode;

        boolean pathChanged = !srcRoot.equals(dstRoot);
        boolean typeChanged = srcType != targetStorageType;
        boolean policyChanged = currentSnapshot.getConfiguredFormatPolicy() != dstPolicy;
        boolean isDefault = dstRoot.equals(currentSnapshot.getDefaultImagesDir());

        ImagePlan.Builder builder = ImagePlan.builder("Apply custom image collection configuration")
                .description("Applies Expert manual image collection configuration offline.")
                .targetPreview(dstRoot, targetStorageType, dstPolicy);

        boolean workingOnMovedData = false;
        if (pathChanged && !currentSnapshot.isEmptyCollection()
                && (effectivePathMode == PathChangeMode.MOVE_CURRENT_TO_TARGET
                || effectivePathMode == PathChangeMode.COPY_CURRENT_TO_TARGET)) {
            boolean move = effectivePathMode == PathChangeMode.MOVE_CURRENT_TO_TARGET;
            if (typeChanged) {
                // Convert directly from srcRoot(srcType) -> dstRoot(targetStorageType) in one pass
                builder.addTask(new ConvertStoragePlanTask(
                        srcRoot,
                        srcType,
                        dstRoot,
                        targetStorageType,
                        convertExistingImages ? dstPolicy : ImageFormatPolicy.AUTO,
                        move,
                        currentSnapshot.getScanResult().getTotalBytes()
                ));
                workingOnMovedData = true;
            } else {
                builder.addTask(new MoveOrCopyCollectionPlanTask(
                        srcRoot,
                        dstRoot,
                        srcType,
                        move,
                        currentSnapshot.getTotalCollectionBytes()
                ));
                workingOnMovedData = true;
            }
        } else if (typeChanged && convertExistingImages && !currentSnapshot.isEmptyCollection() && !pathChanged) {
            builder.addTask(new ConvertStoragePlanTask(
                    dstRoot,
                    srcType,
                    dstRoot,
                    targetStorageType,
                    dstPolicy,
                    true,
                    currentSnapshot.getScanResult().getTotalBytes()
            ));
            workingOnMovedData = true;
        }

        // Offline WebP/PNG -> JPG conversion if requested and not already handled by ConvertStoragePlanTask above
        if (convertExistingImages && dstPolicy == ImageFormatPolicy.JPG && !(typeChanged && workingOnMovedData)) {
            int nonJpg = currentSnapshot.getScanResult().getWebpCount() + currentSnapshot.getScanResult().getPngCount();
            if (!pathChanged || workingOnMovedData) {
                if (nonJpg > 0) {
                    builder.addTask(new ConvertFormatPlanTask(dstRoot, targetStorageType, ImageFormatPolicy.JPG, nonJpg));
                }
            }
        }

        if (pathChanged || typeChanged || policyChanged) {
            builder.addTask(new SwitchStorageConfigPlanTask(isDefault, dstRoot, targetStorageType, dstPolicy));
        }

        return builder.build();
    }
}
