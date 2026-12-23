package org.mage.plugins.card.images.wizard.actions;

/**
 * Images: visual section grouping for Step 1 action cards in ImagesStorageWizardDialog
 * <p>
 * Ordering:
 * - PRIORITY: top recommended / health actions (Move legacy collection, Check for errors)
 * - COLLECTION: everyday collection management (Move/Copy, Merge / Import existing)
 * - EXPERT: advanced offline container and format conversions (visible only in Expert mode)
 *
 * @author JayDi85
 */
public enum ImageWizardSection {

    PRIORITY("Recommended & Health", 0),
    COLLECTION("Collection Tasks", 1),
    EXPERT("Expert Tasks", 2);

    private final String title;
    private final int sortOrder;

    ImageWizardSection(String title, int sortOrder) {
        this.title = title;
        this.sortOrder = sortOrder;
    }

    public String getTitle() {
        return title;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
