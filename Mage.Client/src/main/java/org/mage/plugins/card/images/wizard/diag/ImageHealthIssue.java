package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.wizard.plans.ImagePlanTask;

import java.util.ArrayList;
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

    private final String checkId;
    private final String category;
    private final ImageHealthSeverity severity;
    private final String summary;
    private final String details;
    private final String impactText;
    private final int affectedCount;
    private final long diskImpactBytes;
    private final String samplePath;
    private final boolean fixSelectedByDefault;
    private final List<ImagePlanTask> fixTasks;
    private final String plannedActionText;
    private final boolean suggestsDownloadImages;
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
        this.samplePath = builder.samplePath;
        this.fixTasks = Collections.unmodifiableList(new ArrayList<>(builder.fixTasks));
        this.fixSelectedByDefault = !this.fixTasks.isEmpty() && builder.fixSelectedByDefault;
        this.plannedActionText = builder.plannedActionText;
        this.suggestsDownloadImages = builder.suggestsDownloadImages;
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

    public boolean isSuggestsDownloadImages() {
        return suggestsDownloadImages;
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
        private boolean fixSelectedByDefault;
        private final List<ImagePlanTask> fixTasks = new ArrayList<>();
        private String plannedActionText = "";
        private boolean suggestsDownloadImages;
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

        public Builder suggestsDownloadImages(boolean suggestsDownloadImages) {
            this.suggestsDownloadImages = suggestsDownloadImages;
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
