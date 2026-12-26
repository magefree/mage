package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.wizard.plans.ImagePlanTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Images: immutable finding emitted by an ImageHealthCheck for the Diagnostics table and client log
 * <p>
 * Maps directly to the Diagnostics JTable columns:
 * - Fix (hasFix / fixSelectedByDefault)
 * - Severity (ERROR / WARNING / INFO)
 * - Category & Details
 * - Impact (affectedCount, diskImpactBytes, impactText)
 * - Planned Local Task (fixTasks -> fed directly into ImagePlan on the Review & Start screen)
 *
 * @author JayDi85
 */
public final class ImageHealthIssue {

    public static final int MAX_RECORDED_ITEMS = 5000;

    private final String checkId;
    private final String category;
    private final ImageHealthSeverity severity;
    private final String summary;
    private final String details;
    private final String impactText;
    private final int affectedCount;
    private final long diskImpactBytes;
    private final String samplePath;
    private final List<String> affectedItems;
    private final boolean fixSelectedByDefault;
    private final List<ImagePlanTask> fixTasks;
    private final String plannedActionText;
    private final boolean suggestsDownloadSymbols;

    private ImageHealthIssue(Builder builder) {
        this.checkId = builder.checkId;
        this.category = builder.category;
        this.severity = builder.severity;
        this.summary = builder.summary;
        this.details = builder.details;
        this.impactText = builder.impactText;
        this.affectedCount = builder.affectedCount;
        this.diskImpactBytes = builder.diskImpactBytes;
        this.affectedItems = Collections.unmodifiableList(new ArrayList<>(builder.affectedItems));
        this.samplePath = builder.samplePath != null
                ? builder.samplePath
                : (this.affectedItems.isEmpty() ? null : this.affectedItems.get(0));
        this.fixTasks = Collections.unmodifiableList(new ArrayList<>(builder.fixTasks));
        this.fixSelectedByDefault = !this.fixTasks.isEmpty() && builder.fixSelectedByDefault;
        this.plannedActionText = builder.plannedActionText;
        this.suggestsDownloadSymbols = builder.suggestsDownloadSymbols;
    }

    public String getCheckId() {
        return checkId;
    }

    public String getCategory() {
        return category;
    }

    public ImageHealthSeverity getSeverity() {
        return severity;
    }

    public String getSummary() {
        return summary;
    }

    public String getDetails() {
        return details;
    }

    public String getImpactText() {
        return impactText;
    }

    public int getAffectedCount() {
        return affectedCount;
    }

    public long getDiskImpactBytes() {
        return diskImpactBytes;
    }

    public String getSamplePath() {
        return samplePath;
    }

    public List<String> getAffectedItems() {
        return affectedItems;
    }

    /**
     * Build complete multi-line report text (summary, details, planned action, and full list of affected files/items)
     * for display in the Diagnostics details memo window.
     */
    public String buildFullReportText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Category: ").append(category).append('\n');
        sb.append("Severity: ").append(severity.getLabel()).append('\n');
        sb.append("Summary: ").append(summary).append('\n');
        if (impactText != null && !impactText.isEmpty()) {
            sb.append("Impact: ").append(impactText).append('\n');
        }
        String planned = getPlannedActionText();
        if (planned != null && !planned.isEmpty()) {
            sb.append("Planned task: ").append(planned).append('\n');
        }
        if (details != null && !details.isEmpty()) {
            sb.append("\nDetails:\n").append(details).append('\n');
        }
        if (!affectedItems.isEmpty()) {
            int total = Math.max(affectedCount, affectedItems.size());
            sb.append("\nAffected files / items (").append(total).append("):\n");
            for (String item : affectedItems) {
                sb.append(item).append('\n');
            }
            if (total > affectedItems.size()) {
                sb.append("... and ").append(total - affectedItems.size())
                        .append(" more item(s) not shown (showing first ")
                        .append(affectedItems.size()).append(" of ").append(total).append(").\n");
            }
        } else if (samplePath != null && !samplePath.isEmpty()) {
            sb.append("\nPath:\n").append(samplePath).append('\n');
        }
        return sb.toString();
    }

    public boolean hasFix() {
        return !fixTasks.isEmpty();
    }

    public boolean isFixSelectedByDefault() {
        return fixSelectedByDefault;
    }

    public List<ImagePlanTask> getFixTasks() {
        return fixTasks;
    }

    public String getPlannedActionText() {
        if (plannedActionText != null && !plannedActionText.isEmpty()) {
            return plannedActionText;
        }
        if (fixTasks.isEmpty()) {
            return "Manual action / advisory";
        }
        return fixTasks.get(0).getTitle();
    }

    public boolean isSuggestsDownloadSymbols() {
        return suggestsDownloadSymbols;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(severity.getLabel()).append("] ")
                .append(category).append(": ").append(summary);
        if (affectedCount > 0) {
            sb.append(" (count=").append(affectedCount).append(")");
        }
        if (samplePath != null && !samplePath.isEmpty()) {
            sb.append(" [example: ").append(samplePath).append("]");
        }
        return sb.toString();
    }

    public static Builder builder(String checkId, String category, ImageHealthSeverity severity, String summary) {
        return new Builder(checkId, category, severity, summary);
    }

    public static final class Builder {
        private final String checkId;
        private final String category;
        private final ImageHealthSeverity severity;
        private final String summary;
        private String details = "";
        private String impactText = "";
        private int affectedCount;
        private long diskImpactBytes;
        private String samplePath;
        private final List<String> affectedItems = new ArrayList<>();
        private boolean fixSelectedByDefault;
        private final List<ImagePlanTask> fixTasks = new ArrayList<>();
        private String plannedActionText = "";
        private boolean suggestsDownloadSymbols;

        private Builder(String checkId, String category, ImageHealthSeverity severity, String summary) {
            this.checkId = checkId == null ? "" : checkId;
            this.category = category == null ? "" : category;
            this.severity = severity == null ? ImageHealthSeverity.INFO : severity;
            this.summary = summary == null ? "" : summary;
        }

        public Builder details(String details) {
            this.details = details == null ? "" : details;
            return this;
        }

        public Builder impactText(String impactText) {
            this.impactText = impactText == null ? "" : impactText;
            return this;
        }

        public Builder affectedCount(int affectedCount) {
            this.affectedCount = Math.max(0, affectedCount);
            return this;
        }

        public Builder diskImpactBytes(long diskImpactBytes) {
            this.diskImpactBytes = diskImpactBytes;
            return this;
        }

        public Builder samplePath(String samplePath) {
            if (this.samplePath == null && samplePath != null && !samplePath.isEmpty()) {
                this.samplePath = samplePath;
            }
            return this;
        }

        public Builder addAffectedItem(String item) {
            if (item != null && !item.isEmpty()) {
                if (this.samplePath == null) {
                    this.samplePath = item;
                }
                if (this.affectedItems.size() < MAX_RECORDED_ITEMS) {
                    this.affectedItems.add(item);
                }
            }
            return this;
        }

        public Builder affectedItems(Collection<String> items) {
            if (items != null) {
                for (String item : items) {
                    addAffectedItem(item);
                }
            }
            return this;
        }

        public Builder fixTask(ImagePlanTask task) {
            if (task != null) {
                this.fixTasks.add(task);
            }
            return this;
        }

        public Builder fixTasks(List<ImagePlanTask> tasks) {
            if (tasks != null) {
                for (ImagePlanTask t : tasks) {
                    fixTask(t);
                }
            }
            return this;
        }

        public Builder fixSelectedByDefault(boolean fixSelectedByDefault) {
            this.fixSelectedByDefault = fixSelectedByDefault;
            return this;
        }

        public Builder plannedActionText(String plannedActionText) {
            this.plannedActionText = plannedActionText == null ? "" : plannedActionText;
            return this;
        }

        public Builder suggestsDownloadSymbols(boolean suggestsDownloadSymbols) {
            this.suggestsDownloadSymbols = suggestsDownloadSymbols;
            return this;
        }

        public ImageHealthIssue build() {
            return new ImageHealthIssue(this);
        }
    }
}
