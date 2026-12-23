package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorageScanResult;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.plans.ConvertFormatPlanTask;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

/**
 * Images: Expert-only Wizard action converting non-JPG images offline to JPG for legacy compatibility
 * <p>
 * Operational safety:
 * - strictly offline (never triggers Scryfall mass JPG -> WebP re-downloads)
 * - hidden in Normal mode; shown disabled in Expert mode when no WebP/PNG images are present
 *
 * @author JayDi85
 */
public final class ConvertFormatWizardAction implements ImageWizardAction {

    public static final String ACTION_ID = "convert-format";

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
        return 20;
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
        String title = "Convert images to one format (JPG)";
        String subtitle = "Convert WebP/PNG images offline to JPG and set JPG format policy (existing JPGs kept untouched)";

        if (snapshot.isEmptyCollection()) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    true, title, subtitle, "Current image collection is empty"
            );
        }
        ImageStorageScanResult scan = snapshot.getScanResult();
        int nonJpgCount = scan.getWebpCount() + scan.getPngCount();
        if (nonJpgCount <= 0) {
            return ImageWizardActionEvaluation.disabledOrHidden(
                    true, title, subtitle, "All images in this collection are already JPG"
            );
        }

        return ImageWizardActionEvaluation.enabled(
                title,
                "Convert " + nonJpgCount + " WebP/PNG image(s) offline to JPG (existing " + scan.getJpgCount() + " JPGs untouched)"
        );
    }

    @Override
    public ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input) {
        ImageStorageScanResult scan = snapshot.getScanResult();
        int nonJpgCount = scan.getWebpCount() + scan.getPngCount();

        return ImagePlan.builder("Convert image collection to JPG")
                .description("Converts WebP/PNG images offline to JPG and switches format policy to JPG.")
                .targetPreview(snapshot.getRootPath(), snapshot.getConfiguredStorageType(), ImageFormatPolicy.JPG)
                .addTask(new ConvertFormatPlanTask(
                        snapshot.getRootPath(),
                        snapshot.getConfiguredStorageType(),
                        ImageFormatPolicy.JPG,
                        nonJpgCount
                ))
                .addTask(new SwitchStorageConfigPlanTask(
                        snapshot.isUseDefaultPath(),
                        snapshot.getRootPath(),
                        snapshot.getConfiguredStorageType(),
                        ImageFormatPolicy.JPG
                ))
                .build();
    }
}
