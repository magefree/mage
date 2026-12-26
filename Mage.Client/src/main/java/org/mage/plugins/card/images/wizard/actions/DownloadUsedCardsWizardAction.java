package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.UsedMissingImagesTracker;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;

import java.util.function.IntSupplier;

/**
 * Images: Priority Wizard action handing off directly to Download Images for missing recently used cards/tokens
 * <p>
 * Presentation rules:
 * - HIDDEN when no missing used card/token images have been encountered in the current session
 * - Highlighted amber WARNING card with 'N miss' badge when one or more used card/token images are missing
 *
 * @author JayDi85
 */
public final class DownloadUsedCardsWizardAction implements ImageWizardAction {

    public static final String ACTION_ID = "download-used-cards";

    private final IntSupplier missingCountSupplier;

    public DownloadUsedCardsWizardAction() {
        this(UsedMissingImagesTracker::getMissingCount);
    }

    public DownloadUsedCardsWizardAction(IntSupplier missingCountSupplier) {
        this.missingCountSupplier = missingCountSupplier != null ? missingCountSupplier : UsedMissingImagesTracker::getMissingCount;
    }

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
        return 15;
    }

    @Override
    public ImageWizardInputType getInputType() {
        return ImageWizardInputType.OPEN_DOWNLOAD_USED_CARDS;
    }

    @Override
    public ImageWizardActionEvaluation evaluate(ImageCollectionSnapshot snapshot,
                                                ImageDiagnosticsReport quickReport,
                                                boolean expertMode) {
        int missing = Math.max(0, missingCountSupplier.getAsInt());
        if (missing == 0) {
            return ImageWizardActionEvaluation.hidden();
        }
        return ImageWizardActionEvaluation.warning(
                "Download used cards (" + missing + " miss)",
                missing + " recently used card/token image(s) are missing - open Download Images for only these images",
                missing + " miss"
        );
    }

    @Override
    public ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input) {
        // Direct handoff to DownloadPicturesService.startDownloadForUsedCards() handled by ImagesStorageWizardDialog
        return ImagePlan.builder("Download used cards")
                .targetPreview(snapshot.getRootPath(), snapshot.getConfiguredStorageType(), snapshot.getConfiguredFormatPolicy())
                .build();
    }
}
