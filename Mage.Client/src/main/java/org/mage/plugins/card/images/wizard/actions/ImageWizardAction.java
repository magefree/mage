package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;

/**
 * Images: modular plugin interface for a Step 1 action card in ImagesStorageWizardDialog
 * <p>
 * Decoupled from Swing UI layout and from concrete ImagePlanTask implementations:
 * - adding a new card requires only implementing this interface and registering it in ImageWizardActionRegistry
 * - evaluate() computes dynamic visibility, badge, and disabled reason for Normal vs Expert mode
 * - buildPlan() composes reusable ImagePlanTask steps into an offline ImagePlan for Review & Start
 *
 * @author JayDi85
 */
public interface ImageWizardAction {

    String getId();

    ImageWizardSection getSection();

    int getSortOrder();

    default boolean isExpertOnly() {
        return getSection() == ImageWizardSection.EXPERT;
    }

    ImageWizardInputType getInputType();

    /**
     * Evaluate how this card should appear on Step 1 for the current image collection snapshot and mode.
     *
     * @param snapshot    current image collection snapshot
     * @param quickReport optional quick diagnostics report (may be null before quick scan finishes)
     * @param expertMode  whether the user checked Expert mode on Step 1
     */
    ImageWizardActionEvaluation evaluate(ImageCollectionSnapshot snapshot,
                                         ImageDiagnosticsReport quickReport,
                                         boolean expertMode);

    /**
     * Build the offline execution plan from the current snapshot and optional Step 2 input.
     */
    ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input);
}
