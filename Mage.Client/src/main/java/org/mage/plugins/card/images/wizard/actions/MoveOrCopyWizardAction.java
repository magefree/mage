package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.MoveOrCopyCollectionPlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

import java.nio.file.Path;

/**
 * Images: Collection Wizard action moving or copying the active image collection to another folder
 * <p>
 * Preserves all card/token images, custom user files, mana symbols, default cardback, and Scryfall bulk cache.
 * Hidden in Normal mode when the current collection is empty (shown disabled in Expert mode).
 *
 * @author JayDi85
 */
public final class MoveOrCopyWizardAction implements ImageWizardAction {

    public static final String ACTION_ID = "move-or-copy";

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
        return 10;
    }

    @Override
    public ImageWizardInputType getInputType() {
        return ImageWizardInputType.PICK_TARGET_FOLDER;
    }

    @Override
    public ImageWizardActionEvaluation evaluate(ImageCollectionSnapshot snapshot,
                                                ImageDiagnosticsReport quickReport,
                                                boolean expertMode) {
        String title = "Move / Copy to another folder";
        String subtitle = "Move or back up your image collection (including symbols and bulk cache) to another drive or folder";
        if (snapshot.isEmptyCollection()) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    expertMode, title, subtitle, "Current image collection is empty"
            );
        }
        return ImageWizardActionEvaluation.enabled(title, subtitle);
    }

    @Override
    public ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input) {
        ImageWizardActionInput effective = input == null ? ImageWizardActionInput.EMPTY : input;
        Path targetDir = effective.getSelectedFolder();
        if (targetDir == null) {
            throw new IllegalArgumentException("Target folder must be selected");
        }
        boolean move = effective.isMoveMode();
        boolean switchActive = move || effective.isSwitchActiveToTarget();
        boolean isDefault = targetDir.equals(snapshot.getDefaultImagesDir());

        ImagePlan.Builder builder = ImagePlan.builder(move ? "Move image collection" : "Copy image collection")
                .description((move ? "Moves" : "Copies") + " the active image collection to " + targetDir + ".")
                .targetPreview(
                        switchActive ? targetDir : snapshot.getRootPath(),
                        snapshot.getConfiguredStorageType(),
                        snapshot.getConfiguredFormatPolicy()
                )
                .addTask(new MoveOrCopyCollectionPlanTask(
                        snapshot.getRootPath(),
                        targetDir,
                        snapshot.getConfiguredStorageType(),
                        move,
                        snapshot.getTotalCollectionBytes()
                ));

        if (switchActive) {
            builder.addTask(new SwitchStorageConfigPlanTask(
                    isDefault,
                    targetDir,
                    snapshot.getConfiguredStorageType(),
                    snapshot.getConfiguredFormatPolicy()
            ));
        }
        return builder.build();
    }
}
