package org.mage.plugins.card.images.wizard.diag;

/**
 * Images: severity level of an ImageHealthIssue reported by collection diagnostics
 * <p>
 * Ordering:
 * - ERROR: blocking problem or broken files needing repair
 * - WARNING: non-blocking risk, duplicate waste, missing symbols, or suboptimal path
 * - INFO: advisory recommendation (e.g. legacy plugins/images location)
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
