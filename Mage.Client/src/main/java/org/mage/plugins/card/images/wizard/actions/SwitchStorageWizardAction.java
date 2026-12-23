package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

/**
 * Images: Expert-only Wizard action converting an image collection offline between ZIP archives and set folders
 * <p>
 * Hidden in Normal mode; shown in Expert mode with dynamic direction (Folders -> ZIP or ZIP -> Folders).
 *
 * @author JayDi85
 */
public final class SwitchStorageWizardAction implements ImageWizardAction {

    public static final String ACTION_ID = "switch-storage";

    @Override
    public String getId() {
        return ACTION_ID;
    }

    @Override
    public ImageWizardSection getSection() {
        return ImageWizardSection.EXPERT;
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
        if (!expertMode) {
            return ImageWizardActionEvaluation.hidden();
        }
        ImageStorageType current = snapshot.getConfiguredStorageType();
        ImageStorageType target = current == ImageStorageType.ZIP ? ImageStorageType.FOLDER : ImageStorageType.ZIP;
        String title = current == ImageStorageType.ZIP
                ? "Switch storage: ZIP -> Folders"
                : "Switch storage: Folders -> ZIP";
        String subtitle = current == ImageStorageType.ZIP
                ? "Unpack per-set ZIP archives into individual set folders offline"
                : "Pack per-set image folders into compact per-set ZIP archives offline";

        if (snapshot.isEmptyCollection()) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    true, title, subtitle, "Current image collection is empty"
            );
        }
        return ImageWizardActionEvaluation.enabled(title, subtitle);
    }

    @Override
    public ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input) {
        ImageWizardActionInput effective = input == null ? ImageWizardActionInput.EMPTY : input;
        ImageStorageType current = snapshot.getConfiguredStorageType();
        ImageStorageType target = effective.getStorageTypeOverride() != null && effective.getStorageTypeOverride() != current
                ? effective.getStorageTypeOverride()
                : (current == ImageStorageType.ZIP ? ImageStorageType.FOLDER : ImageStorageType.ZIP);

        return ImagePlan.builder("Switch storage mode (" + current.getCode() + " -> " + target.getCode() + ")")
                .description("Converts your existing image collection offline from " + current.getDisplayName()
                        + " to " + target.getDisplayName() + ".")
                .targetPreview(snapshot.getRootPath(), target, snapshot.getConfiguredFormatPolicy())
                .addTask(new ConvertStoragePlanTask(
                        snapshot.getRootPath(),
                        current,
                        snapshot.getRootPath(),
                        target,
                        snapshot.getConfiguredFormatPolicy(),
                        effective.isRemoveSourceAfterVerify(),
                        snapshot.getScanResult().getTotalBytes()
                ))
                .addTask(new SwitchStorageConfigPlanTask(
                        snapshot.isUseDefaultPath(),
                        snapshot.getRootPath(),
                        target,
                        snapshot.getConfiguredFormatPolicy()
                ))
                .build();
    }
}
