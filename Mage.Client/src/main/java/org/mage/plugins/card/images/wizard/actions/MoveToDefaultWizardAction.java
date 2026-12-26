package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.StoragePathSafetyHealthCheck;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.MoveOrCopyCollectionPlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;
import org.mage.plugins.card.utils.CardImageUtils;

import java.nio.file.Path;

/**
 * Images: Priority #1 Wizard action moving an existing legacy plugins/images collection to ~/xmage/images
 * <p>
 * Visibility rules:
 * - Normal mode: shown as RECOMMENDED only when currently pinned to legacy plugins/images AND all pre-checks
 *   (non-empty, ASCII-safe target, writable, enough free space) pass; otherwise hidden completely
 * - Expert mode: always shown; when ineligible, displayed grayed-out with the exact blocking reason
 *
 * @author JayDi85
 */
public final class MoveToDefaultWizardAction implements ImageWizardAction {

    public static final String ACTION_ID = "move-to-default";

    @Override
    public String getId() {
        return ACTION_ID;
    }

    @Override
    public ImageWizardSection getSection() {
        return ImageWizardSection.PRIORITY;
    }

    @Override
    public int getSortOrder() {
        return 10;
    }

    @Override
    public ImageWizardInputType getInputType() {
        return ImageWizardInputType.NONE;
    }

    @Override
    public ImageWizardActionEvaluation evaluate(ImageCollectionSnapshot snapshot,
                                                ImageDiagnosticsReport quickReport,
                                                boolean expertMode) {
        Path defaultDir = snapshot.getDefaultImagesDir();
        String title = "Move to default user folder";
        String subtitle = "Move your image collection out of XMage's install folder to " + defaultDir;

        if (!snapshot.isLegacyLocation() || defaultDir.equals(snapshot.getRootPath())) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    expertMode, title, subtitle, "Already outside legacy plugins/images folder"
            );
        }
        if (snapshot.isEmptyCollection()) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    expertMode, title, subtitle, "Current image collection is empty"
            );
        }
        if (StoragePathSafetyHealthCheck.hasNonAscii(defaultDir)) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    expertMode, title, subtitle, "Default user path contains non-ASCII characters; use Move to another folder"
            );
        }
        String writeErr = CardImageUtils.checkImagesFolderWritable(defaultDir);
        if (writeErr != null) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    expertMode, title, subtitle, "Default user folder is not writable"
            );
        }
        MoveOrCopyCollectionPlanTask probeTask = createMoveTask(snapshot);
        long required = probeTask.estimateRequiredFreeBytes();
        long usable = ImageCollectionUtilityFiles.estimateUsableSpace(defaultDir);
        if (required > 0L && usable >= 0L && usable < required) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    expertMode,
                    title,
                    subtitle,
                    "Not enough free space (need " + ImageCollectionUtilityFiles.formatBytes(required)
                            + ", available " + ImageCollectionUtilityFiles.formatBytes(usable) + ")"
            );
        }

        String readySubtitle = "Move " + ImageCollectionUtilityFiles.formatBytes(snapshot.getTotalCollectionBytes())
                + " to " + defaultDir + " so XMage updates never touch your card images";
        return ImageWizardActionEvaluation.recommended(title, readySubtitle, "Recommended");
    }

    @Override
    public ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input) {
        Path defaultDir = snapshot.getDefaultImagesDir();
        MoveOrCopyCollectionPlanTask moveTask = createMoveTask(snapshot);
        SwitchStorageConfigPlanTask switchTask = new SwitchStorageConfigPlanTask(
                true,
                defaultDir,
                snapshot.getConfiguredStorageType(),
                snapshot.getConfiguredFormatPolicy()
        );
        return ImagePlan.builder("Move image collection to default user folder")
                .description("Moves your legacy plugins/images collection to " + defaultDir + " and updates XMage settings.")
                .targetPreview(defaultDir, snapshot.getConfiguredStorageType(), snapshot.getConfiguredFormatPolicy())
                .addTask(moveTask)
                .addTask(switchTask)
                .build();
    }

    private static MoveOrCopyCollectionPlanTask createMoveTask(ImageCollectionSnapshot snapshot) {
        return new MoveOrCopyCollectionPlanTask(
                snapshot.getRootPath(),
                snapshot.getDefaultImagesDir(),
                snapshot.getConfiguredStorageType(),
                true,
                snapshot.getTotalCollectionBytes()
        );
    }
}
