package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.ImagePlanTask;
import org.mage.plugins.card.images.wizard.plans.MoveOrCopyCollectionPlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Images: immutable diagnostics report summarizing all findings from ImageDiagnosticsRunner
 * <p>
 * Provides:
 * - severity counts (errors, warnings, info) and quick-health flags for UI badges
 * - symbols-missing flag for handoff reminder ("Download Images -> Download mana symbols")
 * - buildFixPlan(selectedIssues) converting user-checked table rows into an executable offline ImagePlan
 *
 * @author JayDi85
 */
public final class ImageDiagnosticsReport {

    private final ImageCollectionSnapshot snapshot;
    private final ImageDiagnosticsMode mode;
    private final List<ImageHealthIssue> issues;
    private final boolean cancelled;
    private final long elapsedMillis;

    public ImageDiagnosticsReport(ImageCollectionSnapshot snapshot,
                                  ImageDiagnosticsMode mode,
                                  List<ImageHealthIssue> issues,
                                  boolean cancelled,
                                  long elapsedMillis) {
        this.snapshot = snapshot;
        this.mode = mode == null ? ImageDiagnosticsMode.QUICK : mode;
        List<ImageHealthIssue> sorted = issues == null ? new ArrayList<>() : new ArrayList<>(issues);
        sorted.sort((a, b) -> Integer.compare(a.getSeverity().getSortOrder(), b.getSeverity().getSortOrder()));
        this.issues = Collections.unmodifiableList(sorted);
        this.cancelled = cancelled;
        this.elapsedMillis = Math.max(0L, elapsedMillis);
    }

    public ImageCollectionSnapshot getSnapshot() {
        return snapshot;
    }

    public ImageDiagnosticsMode getMode() {
        return mode;
    }

    public List<ImageHealthIssue> getIssues() {
        return issues;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public int getErrorCount() {
        return countBySeverity(ImageHealthSeverity.ERROR);
    }

    public int getWarningCount() {
        return countBySeverity(ImageHealthSeverity.WARNING);
    }

    public int getInfoCount() {
        return countBySeverity(ImageHealthSeverity.INFO);
    }

    public boolean hasErrorsOrWarnings() {
        return getErrorCount() > 0 || getWarningCount() > 0;
    }

    public boolean isHealthy() {
        return !hasErrorsOrWarnings();
    }

    public boolean isSymbolsMissing() {
        for (ImageHealthIssue issue : issues) {
            if (issue.isSuggestsDownloadSymbols()) {
                return true;
            }
        }
        return false;
    }

    public List<ImageHealthIssue> getDefaultSelectedFixIssues() {
        List<ImageHealthIssue> selected = new ArrayList<>();
        for (ImageHealthIssue issue : issues) {
            if (issue.hasFix() && issue.isFixSelectedByDefault()) {
                selected.add(issue);
            }
        }
        return selected;
    }

    /**
     * Build a single offline ImagePlan from the user-checked rows in the Diagnostics table.
     */
    public ImagePlan buildFixPlan(List<ImageHealthIssue> selectedIssues) {
        Path targetPath = snapshot.getRootPath();
        ImageStorageType initialType = snapshot.getConfiguredStorageType();
        ImageStorageType targetType = initialType;
        ImageFormatPolicy targetPolicy = snapshot.getConfiguredFormatPolicy();

        List<ImagePlanTask> tasks = new ArrayList<>();
        if (selectedIssues != null) {
            for (ImageHealthIssue issue : selectedIssues) {
                if (issue == null || !issue.hasFix()) {
                    continue;
                }
                for (ImagePlanTask task : issue.getFixTasks()) {
                    ImagePlanTask effectiveTask = task;
                    if (task instanceof MoveOrCopyCollectionPlanTask) {
                        MoveOrCopyCollectionPlanTask moveTask = (MoveOrCopyCollectionPlanTask) task;
                        if (moveTask.getStorageType() != targetType) {
                            effectiveTask = new MoveOrCopyCollectionPlanTask(
                                    moveTask.getSourceRoot(),
                                    moveTask.getTargetRoot(),
                                    targetType,
                                    moveTask.isMove(),
                                    moveTask.getEstimatedCollectionBytes()
                            );
                        }
                    } else if (task instanceof SwitchStorageConfigPlanTask) {
                        SwitchStorageConfigPlanTask sw = (SwitchStorageConfigPlanTask) task;
                        if (sw.getTargetStorageType() == initialType && targetType != initialType) {
                            sw = new SwitchStorageConfigPlanTask(
                                    sw.isUseDefaultPath(),
                                    sw.getTargetRootPath(),
                                    targetType,
                                    sw.getTargetFormatPolicy()
                            );
                            effectiveTask = sw;
                        }
                        if (sw.getTargetRootPath() != null) {
                            targetPath = sw.getTargetRootPath();
                        }
                        if (sw.getTargetStorageType() != null) {
                            targetType = sw.getTargetStorageType();
                        }
                        if (sw.getTargetFormatPolicy() != null) {
                            targetPolicy = sw.getTargetFormatPolicy();
                        }
                    }
                    tasks.add(effectiveTask);
                }
            }
        }

        return ImagePlan.builder("Fix image collection issues")
                .description("Local offline repairs selected from Collection Diagnostics (" + mode.name() + ")")
                .targetPreview(targetPath, targetType, targetPolicy)
                .suggestDownloadSymbols(isSymbolsMissing())
                .addTasks(tasks)
                .build();
    }

    private int countBySeverity(ImageHealthSeverity severity) {
        int count = 0;
        for (ImageHealthIssue issue : issues) {
            if (issue.getSeverity() == severity) {
                count++;
            }
        }
        return count;
    }
}
