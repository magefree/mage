package org.mage.plugins.card.images.wizard.plans;

/**
 * Images: independent executable unit composed inside an ImagePlan
 * <p>
 * Decoupled from Swing UI and Wizard action cards so both Action Cards and Diagnostics health checks
 * can assemble plans from reusable tasks without modifying GUI code.
 * <p>
 * Contract:
 * - provides a stable ID, short title, and one-line summary for the Review & Start screen
 * - estimates required target free space and net disk-space delta upfront
 * - validates preconditions cleanly before execution starts
 * - executes offline against ImagePlanContext and returns an immutable ImagePlanTaskResult
 *
 * @author JayDi85
 */
public interface ImagePlanTask {

    String getId();

    String getTitle();

    String getSummaryLine();

    /**
     * Estimated free disk space required on the target volume before running this task (bytes, >= 0).
     */
    default long estimateRequiredFreeBytes() {
        return 0L;
    }

    /**
     * Estimated net disk usage change in bytes (negative means freeing space).
     */
    default long estimateDiskDeltaBytes() {
        return 0L;
    }

    /**
     * Pre-flight validation before execution starts.
     *
     * @return null if valid, or a clear user-facing error message blocking execution
     */
    default String validate(ImagePlanContext context) {
        return null;
    }

    /**
     * Execute this task offline under the plan's exclusive storage write lock.
     */
    ImagePlanTaskResult execute(ImagePlanContext context);
}
