package org.mage.plugins.card.images.wizard.actions;

/**
 * Images: optional intermediate Step 2 input screen required by an ImageWizardAction before Review & Start
 * <p>
 * Types:
 * - NONE: action transitions straight to Final Review & Start screen
 * - DIAGNOSTICS: opens the Collection Diagnostics JTable screen
 * - PICK_TARGET_FOLDER: asks user for target folder and Move vs Copy choice
 * - PICK_SOURCE_FOLDER: asks user for external collection folder and conflict policy
 *
 * @author JayDi85
 */
public enum ImageWizardInputType {
    NONE,
    DIAGNOSTICS,
    PICK_TARGET_FOLDER,
    PICK_SOURCE_FOLDER
}
