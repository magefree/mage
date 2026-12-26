package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;

import java.util.List;

/**
 * Images: Priority #2 Wizard action launching Collection Diagnostics (collection health only, no deck check)
 * <p>
 * Presentation rules:
 * - Neutral ENABLED styling when quick scan finds no errors or warnings
 * - Highlighted amber WARNING styling with Recommended badge when quick scan finds issues
 *
 * @author JayDi85
 */
public final class DiagnosticsWizardAction implements ImageWizardAction {

    public static final String ACTION_ID = "diagnostics";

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
        return 20;
    }

    @Override
    public ImageWizardInputType getInputType() {
        return ImageWizardInputType.DIAGNOSTICS;
    }

    @Override
    public ImageWizardActionEvaluation evaluate(ImageCollectionSnapshot snapshot,
                                                ImageDiagnosticsReport quickReport,
                                                boolean expertMode) {
        String title = "Check collection for errors";
        if (quickReport != null && quickReport.hasErrorsOrWarnings()) {
            int errors = quickReport.getErrorCount();
            int warnings = quickReport.getWarningCount();
            String summary;
            if (errors > 0 && warnings > 0) {
                summary = errors + " error(s) and " + warnings + " warning(s) detected - inspect and fix offline";
            } else if (errors > 0) {
                summary = errors + " error(s) detected in your image collection - inspect and fix offline";
            } else {
                summary = warnings + " warning(s) detected in your image collection - inspect details";
            }
            return ImageWizardActionEvaluation.warning(title, summary, "Recommended");
        }

        return ImageWizardActionEvaluation.enabled(
                title,
                "Check for broken files, duplicates, path risks, storage mismatches, and missing mana symbols"
        );
    }

    @Override
    public ImagePlan buildPlan(ImageCollectionSnapshot snapshot, ImageWizardActionInput input) {
        if (input != null && input.getDiagnosticsReport() != null) {
            List<ImageHealthIssue> selected = input.getSelectedIssues();
            return input.getDiagnosticsReport().buildFixPlan(selected);
        }
        return ImagePlan.builder("Fix image collection issues")
                .targetPreview(snapshot.getRootPath(), snapshot.getConfiguredStorageType(), snapshot.getConfiguredFormatPolicy())
                .build();
    }
}
