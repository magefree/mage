package org.mage.plugins.card.images.wizard.plans;

import mage.client.util.ImageCaches;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorageType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Images: ordered offline execution plan composed of independent ImagePlanTask steps
 * <p>
 * Support:
 * - holds preview target metadata (target path, storage type, format policy) for the Review & Start screen
 * - runs pre-flight validation across all tasks before touching disk
 * - executes sequentially under ImageStorageManager.tryLockForWrite() with clean cancellation handling
 * - mirrors every task outcome (including successes, counts, elapsed time, and 1 sample file path) to client LOGGER
 *
 * @author JayDi85
 */
public final class ImagePlan {

    private static final Logger LOGGER = Logger.getLogger(ImagePlan.class);

    private final String title;
    private final String description;
    private final List<ImagePlanTask> tasks;
    private final Path targetRootPath;
    private final ImageStorageType targetStorageType;
    private final ImageFormatPolicy targetFormatPolicy;
    private final boolean suggestDownloadSymbols;

    private ImagePlan(Builder builder) {
        this.title = builder.title;
        this.description = builder.description;
        this.tasks = Collections.unmodifiableList(new ArrayList<>(builder.tasks));
        this.targetRootPath = builder.targetRootPath;
        this.targetStorageType = builder.targetStorageType;
        this.targetFormatPolicy = builder.targetFormatPolicy;
        this.suggestDownloadSymbols = builder.suggestDownloadSymbols;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public List<ImagePlanTask> getTasks() {
        return tasks;
    }

    public boolean isEmpty() {
        return tasks.isEmpty();
    }

    public Path getTargetRootPath() {
        return targetRootPath;
    }

    public ImageStorageType getTargetStorageType() {
        return targetStorageType;
    }

    public ImageFormatPolicy getTargetFormatPolicy() {
        return targetFormatPolicy;
    }

    public boolean isSuggestDownloadSymbols() {
        return suggestDownloadSymbols;
    }

    public long getTotalEstimatedRequiredFreeBytes() {
        long maxOrSum = 0L;
        for (ImagePlanTask task : tasks) {
            maxOrSum += Math.max(0L, task.estimateRequiredFreeBytes());
        }
        return maxOrSum;
    }

    public long getTotalEstimatedDiskDeltaBytes() {
        long delta = 0L;
        for (ImagePlanTask task : tasks) {
            delta += task.estimateDiskDeltaBytes();
        }
        return delta;
    }

    /**
     * Validate all tasks before execution; returns an empty list when the plan is ready to run.
     */
    public List<String> validateAll(ImagePlanContext context) {
        List<String> errors = new ArrayList<>();
        if (context == null) {
            errors.add("Execution context must not be null");
            return errors;
        }
        for (ImagePlanTask task : tasks) {
            String err = task.validate(context);
            if (err != null && !err.trim().isEmpty()) {
                errors.add(task.getTitle() + ": " + err);
            }
        }
        return errors;
    }

    /**
     * Execute all tasks sequentially under the exclusive storage write lock and mirror outcomes to client logs.
     */
    public ImagePlanExecutionResult execute(ImagePlanContext context) {
        if (context == null) {
            throw new IllegalArgumentException("ImagePlanContext must not be null");
        }
        long planStart = System.currentTimeMillis();
        String ownerLabel = "Images Wizard" + (title.isEmpty() ? "" : ": " + title);
        ImageStorageManager.WriteLockGuard lock = ImageStorageManager.tryLockForWrite(ownerLabel);
        if (lock == null) {
            String busyOwner = ImageStorageManager.getActiveWriterOwner();
            String msg = "Images storage is currently busy ("
                    + (busyOwner != null ? busyOwner : "another operation")
                    + "). Please wait until it finishes and try again.";
            LOGGER.warn("Images plan: blocked [" + title + "] - " + msg);
            return new ImagePlanExecutionResult(
                    title,
                    ImagePlanExecutionResult.Status.LOCK_BUSY,
                    Collections.emptyList(),
                    false,
                    suggestDownloadSymbols,
                    System.currentTimeMillis() - planStart,
                    msg
            );
        }

        List<ImagePlanTaskResult> results = new ArrayList<>(tasks.size());
        boolean suggestDownloadImages = false;
        boolean anyChanged = false;
        boolean anySucceeded = false;
        boolean anyFailed = false;
        boolean cancelled = false;
        String firstError = null;

        LOGGER.info("Images plan: starting '" + title + "' (" + tasks.size() + " task(s))");
        try {
            int total = tasks.size();
            for (int i = 0; i < total; i++) {
                ImagePlanTask task = tasks.get(i);
                if (context.isCancelled()) {
                    cancelled = true;
                    LOGGER.info("Images plan: cancelled before task [" + task.getId() + "]");
                    break;
                }
                context.setTaskScope(i, total);
                context.getProgressListener().onTaskStarted(i, total, task);
                LOGGER.info("Images plan: task " + (i + 1) + "/" + total
                        + " [" + task.getId() + "] starting - " + task.getSummaryLine());

                ImagePlanTaskResult taskResult;
                long taskStart = System.currentTimeMillis();
                try {
                    taskResult = task.execute(context);
                    if (taskResult == null) {
                        taskResult = ImagePlanTaskResult.builder(task, ImagePlanTaskResult.Status.FAILED)
                                .elapsedMillis(System.currentTimeMillis() - taskStart)
                                .errorCount(1)
                                .sampleError("Task returned null result")
                                .build();
                    }
                } catch (Throwable t) {
                    LOGGER.error("Images plan: task [" + task.getId() + "] threw unexpected error: " + t.getMessage(), t);
                    taskResult = ImagePlanTaskResult.builder(task, ImagePlanTaskResult.Status.FAILED)
                            .elapsedMillis(System.currentTimeMillis() - taskStart)
                            .errorCount(1)
                            .sampleError(t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName())
                            .build();
                }

                results.add(taskResult);
                context.getProgressListener().onTaskFinished(i, total, task, taskResult);

                if (taskResult.isSuggestDownloadImages()) {
                    suggestDownloadImages = true;
                }
                if (taskResult.getChangedCount() > 0) {
                    anyChanged = true;
                }

                if (taskResult.isFailed()) {
                    anyFailed = true;
                    if (firstError == null) {
                        firstError = taskResult.getSampleError() != null
                                ? taskResult.getSampleError()
                                : taskResult.getDetailMessage();
                    }
                    LOGGER.warn("Images plan: task FAILED " + taskResult);
                    break;
                } else if (taskResult.isCancelled()) {
                    cancelled = true;
                    LOGGER.info("Images plan: task CANCELLED " + taskResult);
                    break;
                } else {
                    if (taskResult.isSuccess()) {
                        anySucceeded = true;
                    }
                    if (taskResult.getErrorCount() > 0) {
                        LOGGER.warn("Images plan: task DONE with warnings " + taskResult);
                    } else {
                        LOGGER.info("Images plan: task DONE " + taskResult);
                    }
                }
            }
        } finally {
            try {
                if (anyChanged && context.isRefreshClientCaches()) {
                    ImageStorageManager.invalidateActiveIndex();
                    ImageCaches.clearAll();
                }
            } finally {
                lock.close();
            }
        }

        ImagePlanExecutionResult.Status finalStatus;
        if (cancelled) {
            finalStatus = ImagePlanExecutionResult.Status.CANCELLED;
        } else if (anyFailed) {
            finalStatus = anySucceeded
                    ? ImagePlanExecutionResult.Status.PARTIAL
                    : ImagePlanExecutionResult.Status.FAILED;
        } else {
            finalStatus = ImagePlanExecutionResult.Status.SUCCESS;
        }

        ImagePlanExecutionResult execResult = new ImagePlanExecutionResult(
                title,
                finalStatus,
                results,
                suggestDownloadImages,
                suggestDownloadSymbols,
                System.currentTimeMillis() - planStart,
                firstError
        );
        LOGGER.info("Images plan: finished " + execResult);
        return execResult;
    }

    public static Builder builder(String title) {
        return new Builder(title);
    }

    public static final class Builder {
        private final String title;
        private String description = "";
        private final List<ImagePlanTask> tasks = new ArrayList<>();
        private Path targetRootPath;
        private ImageStorageType targetStorageType;
        private ImageFormatPolicy targetFormatPolicy;
        private boolean suggestDownloadSymbols;

        private Builder(String title) {
            this.title = title == null ? "" : title;
        }

        public Builder description(String description) {
            this.description = description == null ? "" : description;
            return this;
        }

        public Builder addTask(ImagePlanTask task) {
            if (task != null) {
                this.tasks.add(task);
            }
            return this;
        }

        public Builder addTasks(List<ImagePlanTask> moreTasks) {
            if (moreTasks != null) {
                for (ImagePlanTask t : moreTasks) {
                    addTask(t);
                }
            }
            return this;
        }

        public Builder targetPreview(Path targetRootPath,
                                     ImageStorageType targetStorageType,
                                     ImageFormatPolicy targetFormatPolicy) {
            this.targetRootPath = targetRootPath;
            this.targetStorageType = targetStorageType;
            this.targetFormatPolicy = targetFormatPolicy;
            return this;
        }

        public Builder suggestDownloadSymbols(boolean suggestDownloadSymbols) {
            this.suggestDownloadSymbols = suggestDownloadSymbols;
            return this;
        }

        public ImagePlan build() {
            return new ImagePlan(this);
        }
    }
}
