package org.mage.plugins.card.images.wizard.plans;

/**
 * Images: immutable execution result of a single ImagePlanTask
 * <p>
 * Carries:
 * - status (SUCCESS, SKIPPED, CANCELLED, FAILED)
 * - processed, changed, skipped, and error counts plus disk-space delta and elapsed time
 * - optional single samplePath (one example file for concise client logging) and sampleError
 * - optional suggestDownloadImages flag when broken card images were removed
 *
 * @author JayDi85
 */
public final class ImagePlanTaskResult {

    public enum Status {
        SUCCESS,
        SKIPPED,
        CANCELLED,
        FAILED
    }

    private final String taskId;
    private final String summaryLine;
    private final Status status;
    private final int processedCount;
    private final int changedCount;
    private final int skippedCount;
    private final int errorCount;
    private final long bytesDelta;
    private final long elapsedMillis;
    private final String samplePath;
    private final String detailMessage;
    private final String sampleError;
    private final boolean suggestDownloadImages;

    private ImagePlanTaskResult(Builder builder) {
        this.taskId = builder.taskId;
        this.summaryLine = builder.summaryLine;
        this.status = builder.status;
        this.processedCount = builder.processedCount;
        this.changedCount = builder.changedCount;
        this.skippedCount = builder.skippedCount;
        this.errorCount = builder.errorCount;
        this.bytesDelta = builder.bytesDelta;
        this.elapsedMillis = builder.elapsedMillis;
        this.samplePath = builder.samplePath;
        this.detailMessage = builder.detailMessage;
        this.sampleError = builder.sampleError;
        this.suggestDownloadImages = builder.suggestDownloadImages;
    }

    public String getTaskId() {
        return taskId;
    }

    public String getSummaryLine() {
        return summaryLine;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public boolean isFailed() {
        return status == Status.FAILED;
    }

    public boolean isCancelled() {
        return status == Status.CANCELLED;
    }

    public int getProcessedCount() {
        return processedCount;
    }

    public int getChangedCount() {
        return changedCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public long getBytesDelta() {
        return bytesDelta;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public String getSamplePath() {
        return samplePath;
    }

    public String getDetailMessage() {
        return detailMessage;
    }

    public String getSampleError() {
        return sampleError;
    }

    public boolean isSuggestDownloadImages() {
        return suggestDownloadImages;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(taskId).append("] status=").append(status)
                .append(", processed=").append(processedCount)
                .append(", changed=").append(changedCount)
                .append(", skipped=").append(skippedCount)
                .append(", errors=").append(errorCount)
                .append(", bytesDelta=").append(bytesDelta)
                .append(", elapsedMs=").append(elapsedMillis);
        if (samplePath != null && !samplePath.isEmpty()) {
            sb.append(", example=").append(samplePath);
        }
        if (sampleError != null && !sampleError.isEmpty()) {
            sb.append(", sampleError=").append(sampleError);
        }
        return sb.toString();
    }

    public static Builder builder(ImagePlanTask task, Status status) {
        return new Builder(task.getId(), task.getSummaryLine(), status);
    }

    public static Builder builder(String taskId, String summaryLine, Status status) {
        return new Builder(taskId, summaryLine, status);
    }

    public static final class Builder {
        private final String taskId;
        private final String summaryLine;
        private final Status status;
        private int processedCount;
        private int changedCount;
        private int skippedCount;
        private int errorCount;
        private long bytesDelta;
        private long elapsedMillis;
        private String samplePath;
        private String detailMessage;
        private String sampleError;
        private boolean suggestDownloadImages;

        private Builder(String taskId, String summaryLine, Status status) {
            this.taskId = taskId == null ? "" : taskId;
            this.summaryLine = summaryLine == null ? "" : summaryLine;
            this.status = status == null ? Status.FAILED : status;
        }

        public Builder processedCount(int processedCount) {
            this.processedCount = processedCount;
            return this;
        }

        public Builder changedCount(int changedCount) {
            this.changedCount = changedCount;
            return this;
        }

        public Builder skippedCount(int skippedCount) {
            this.skippedCount = skippedCount;
            return this;
        }

        public Builder errorCount(int errorCount) {
            this.errorCount = errorCount;
            return this;
        }

        public Builder bytesDelta(long bytesDelta) {
            this.bytesDelta = bytesDelta;
            return this;
        }

        public Builder elapsedMillis(long elapsedMillis) {
            this.elapsedMillis = Math.max(0L, elapsedMillis);
            return this;
        }

        public Builder samplePath(String samplePath) {
            if (this.samplePath == null && samplePath != null && !samplePath.isEmpty()) {
                this.samplePath = samplePath;
            }
            return this;
        }

        public Builder detailMessage(String detailMessage) {
            this.detailMessage = detailMessage;
            return this;
        }

        public Builder sampleError(String sampleError) {
            if (this.sampleError == null && sampleError != null && !sampleError.isEmpty()) {
                this.sampleError = sampleError;
            }
            return this;
        }

        public Builder suggestDownloadImages(boolean suggestDownloadImages) {
            this.suggestDownloadImages = suggestDownloadImages;
            return this;
        }

        public ImagePlanTaskResult build() {
            return new ImagePlanTaskResult(this);
        }
    }
}
