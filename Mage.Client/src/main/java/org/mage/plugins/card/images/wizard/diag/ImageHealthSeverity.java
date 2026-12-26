package org.mage.plugins.card.images.wizard.diag;

/**
 * Images: severity level of an ImageHealthIssue reported by collection diagnostics
 * <p>
 * Ordering:
 * - ERROR: blocking problem or broken files needing repair
 * - WARNING: non-blocking risk, duplicate waste, missing symbols, or suboptimal path
 * - INFO: optional advisory note (e.g. legacy plugins/images location, foreign/obsolete files);
 *   listed in Collection Diagnostics without turning the collection badge or banners yellow
 *
 * @author JayDi85
 */
public enum ImageHealthSeverity {

    ERROR("Error", 0),
    WARNING("Warn", 1),
    INFO("Info", 2);

    private final String label;
    private final int sortOrder;

    ImageHealthSeverity(String label, int sortOrder) {
        this.label = label;
        this.sortOrder = sortOrder;
    }

    public String getLabel() {
        return label;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
