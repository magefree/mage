package org.mage.plugins.card.images.wizard.plans;

/**
 * Images: progress callback invoked while executing an ImagePlan
 * <p>
 * Notifies UI or callers on:
 * - each task start
 * - per-item progress within a task
 * - each task completion with its immutable ImagePlanTaskResult
 *
 * @author JayDi85
 */
public interface ImagePlanProgressListener {

    ImagePlanProgressListener NOOP = new ImagePlanProgressListener() {
        @Override
        public void onTaskStarted(int taskIndex, int totalTasks, ImagePlanTask task) {
            // no-op
        }

        @Override
        public void onTaskProgress(int taskIndex, int totalTasks, int currentItem, int totalItems, String detail) {
            // no-op
        }

        @Override
        public void onTaskFinished(int taskIndex, int totalTasks, ImagePlanTask task, ImagePlanTaskResult result) {
            // no-op
        }
    };

    void onTaskStarted(int taskIndex, int totalTasks, ImagePlanTask task);

    void onTaskProgress(int taskIndex, int totalTasks, int currentItem, int totalItems, String detail);

    void onTaskFinished(int taskIndex, int totalTasks, ImagePlanTask task, ImagePlanTaskResult result);
}
