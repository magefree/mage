package org.mage.plugins.card.images.wizard.actions;

/**
 * Images: evaluated presentation state of an ImageWizardAction card for a given ImageCollectionSnapshot
 * <p>
 * States:
 * - RECOMMENDED: clickable card highlighted with a Recommended badge
 * - WARNING: clickable card highlighted in amber with a Recommended badge (e.g. quick diagnostics found problems)
 * - ENABLED: normal clickable card
 * - DISABLED: shown grayed-out with disabledReason in Expert mode only (hidden in Normal mode)
 * - HIDDEN: omitted from Step 1 completely (e.g. expert-only cards when Expert mode is off)
 *
 * @author JayDi85
 */
public final class ImageWizardActionEvaluation {

    public enum State {
        RECOMMENDED,
        WARNING,
        ENABLED,
        DISABLED,
        HIDDEN
    }

    private final State state;
    private final String title;
    private final String subtitle;
    private final String badgeText;
    private final String disabledReason;

    private ImageWizardActionEvaluation(State state,
                                        String title,
                                        String subtitle,
                                        String badgeText,
                                        String disabledReason) {
        this.state = state;
        this.title = title == null ? "" : title;
        this.subtitle = subtitle == null ? "" : subtitle;
        this.badgeText = badgeText == null ? "" : badgeText;
        this.disabledReason = disabledReason == null ? "" : disabledReason;
    }

    public static ImageWizardActionEvaluation recommended(String title, String subtitle, String badgeText) {
        return new ImageWizardActionEvaluation(State.RECOMMENDED, title, subtitle,
                badgeText == null || badgeText.isEmpty() ? "Recommended" : badgeText, "");
    }

    public static ImageWizardActionEvaluation warning(String title, String subtitle, String badgeText) {
        return new ImageWizardActionEvaluation(State.WARNING, title, subtitle,
                badgeText == null || badgeText.isEmpty() ? "Recommended" : badgeText, "");
    }

    public static ImageWizardActionEvaluation enabled(String title, String subtitle) {
        return new ImageWizardActionEvaluation(State.ENABLED, title, subtitle, "", "");
    }

    public static ImageWizardActionEvaluation disabledOrHidden(boolean expertMode,
                                                               String title,
                                                               String subtitle,
                                                               String reason) {
        if (!expertMode) {
            return hidden();
        }
        return new ImageWizardActionEvaluation(State.DISABLED, title, subtitle, "", reason);
    }

    public static ImageWizardActionEvaluation hidden() {
        return new ImageWizardActionEvaluation(State.HIDDEN, "", "", "", "");
    }

    public State getState() {
        return state;
    }

    public boolean isVisible() {
        return state != State.HIDDEN;
    }

    public boolean isClickable() {
        return state == State.RECOMMENDED || state == State.WARNING || state == State.ENABLED;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public String getDisabledReason() {
        return disabledReason;
    }
}
