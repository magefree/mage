package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Images: central modular registry of Step 1 Wizard action cards
 * <p>
 * Adding a new card to ImagesStorageWizardDialog only requires implementing ImageWizardAction
 * and adding it to createDefaultActions() - zero Swing layout edits needed.
 *
 * @author JayDi85
 */
public final class ImageWizardActionRegistry {

    /**
     * Images: pair of an ImageWizardAction and its evaluated presentation for Step 1 rendering
     */
    public static final class EvaluatedAction {
        private final ImageWizardAction action;
        private final ImageWizardActionEvaluation evaluation;

        public EvaluatedAction(ImageWizardAction action, ImageWizardActionEvaluation evaluation) {
            this.action = action;
            this.evaluation = evaluation;
        }

        public ImageWizardAction getAction() {
            return action;
        }

        public ImageWizardActionEvaluation getEvaluation() {
            return evaluation;
        }
    }

    private final List<ImageWizardAction> actions;

    public ImageWizardActionRegistry() {
        this(createDefaultActions());
    }

    public ImageWizardActionRegistry(List<ImageWizardAction> actions) {
        List<ImageWizardAction> copy = actions == null ? new ArrayList<>() : new ArrayList<>(actions);
        copy.sort(Comparator.comparingInt((ImageWizardAction a) -> a.getSection().getSortOrder())
                .thenComparingInt(ImageWizardAction::getSortOrder));
        this.actions = Collections.unmodifiableList(copy);
    }

    public static List<ImageWizardAction> createDefaultActions() {
        return Collections.unmodifiableList(Arrays.asList(
                new MoveToDefaultWizardAction(),
                new DownloadUsedCardsWizardAction(),
                new DiagnosticsWizardAction(),
                new MoveOrCopyWizardAction(),
                new MergeCollectionsWizardAction(),
                new SwitchStorageWizardAction(),
                new ConvertFormatWizardAction()
        ));
    }

    public List<ImageWizardAction> getActions() {
        return actions;
    }

    public ImageWizardAction findById(String actionId) {
        if (actionId == null) {
            return null;
        }
        for (ImageWizardAction action : actions) {
            if (actionId.equals(action.getId())) {
                return action;
            }
        }
        return null;
    }

    /**
     * Evaluate all registered actions and group visible cards by ImageWizardSection in display order.
     */
    public Map<ImageWizardSection, List<EvaluatedAction>> evaluateVisibleBySection(ImageCollectionSnapshot snapshot,
                                                                                   ImageDiagnosticsReport quickReport,
                                                                                   boolean expertMode) {
        Map<ImageWizardSection, List<EvaluatedAction>> grouped = new LinkedHashMap<>();
        for (ImageWizardAction action : actions) {
            ImageWizardActionEvaluation eval = action.evaluate(snapshot, quickReport, expertMode);
            if (eval != null && eval.isVisible()) {
                grouped.computeIfAbsent(action.getSection(), k -> new ArrayList<>())
                        .add(new EvaluatedAction(action, eval));
            }
        }
        return grouped;
    }
}
