package org.mage.plugins.card.images.wizard.plans;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Images: aggregate immutable result returned after executing an ImagePlan
 * <p>
 * Summarizes:
 * - overall plan status (SUCCESS, PARTIAL, CANCELLED, FAILED, LOCK_BUSY)
 * - per-task ImagePlanTaskResult list and aggregated counters
 * - handoff hints for the completion screen (suggestDownloadImages, suggestDownloadSymbols)
 *
 * @author JayDi85
 */
public final class ImagePlanExecutionResult {

    public enum Status {
        SUCCESS,
        PARTIAL,
        CANCELLED,
        FAILED,
        LOCK_BUSY
    }

    private final String planTitle;
    private final Status status;
    private final List<ImagePlanTaskResult> taskResults;
    private final boolean suggestDownloadImages;
    private final boolean suggestDownloadSymbols;
    private final long elapsedMillis;
    private final String errorMessage;

    public ImagePlanExecutionResult(String planTitle,
                                    Status status,
                                    List<ImagePlanTaskResult> taskResults,
                                    boolean suggestDownloadImages,
                                    boolean suggestDownloadSymbols,
                                    long elapsedMillis,
                                    String errorMessage) {
        this.planTitle = planTitle == null ? "" : planTitle;
        this.status = status == null ? Status.FAILED : status;
        this.taskResults = taskResults == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(taskResults));
        this.suggestDownloadImages = suggestDownloadImages;
        this.suggestDownloadSymbols = suggestDownloadSymbols;
        this.elapsedMillis = Math.max(0L, elapsedMillis);
        this.errorMessage = errorMessage;
    }

    public String getPlanTitle() {
        return planTitle;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public List<ImagePlanTaskResult> getTaskResults() {
        return taskResults;
    }

    public boolean isSuggestDownloadImages() {
        return suggestDownloadImages;
    }

    public boolean isSuggestDownloadSymbols() {
        return suggestDownloadSymbols;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public int getTotalProcessedCount() {
        int sum = 0;
        for (ImagePlanTaskResult r : taskResults) {
            sum += r.getProcessedCount();
        }
        return sum;
    }

    public int getTotalChangedCount() {
        int sum = 0;
        for (ImagePlanTaskResult r : taskResults) {
            sum += r.getChangedCount();
        }
        return sum;
    }

    public int getTotalSkippedCount() {
        int sum = 0;
        for (ImagePlanTaskResult r : taskResults) {
            sum += r.getSkippedCount();
        }
        return sum;
    }

    public int getTotalErrorCount() {
        int sum = 0;
        for (ImagePlanTaskResult r : taskResults) {
            sum += r.getErrorCount();
        }
        return sum;
    }

    public long getTotalBytesDelta() {
        long sum = 0L;
        for (ImagePlanTaskResult r : taskResults) {
            sum += r.getBytesDelta();
        }
        return sum;
    }

    @Override
    public String toString() {
        return "ImagePlanExecutionResult{plan=" + planTitle
                + ", status=" + status
                + ", tasks=" + taskResults.size()
                + ", changed=" + getTotalChangedCount()
                + ", skipped=" + getTotalSkippedCount()
                + ", errors=" + getTotalErrorCount()
                + ", bytesDelta=" + getTotalBytesDelta()
                + ", elapsedMs=" + elapsedMillis + '}';
    }
}
