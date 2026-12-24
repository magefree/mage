package org.mage.plugins.card.images.wizard.diag;

import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: modular runner executing registered ImageHealthCheck probes and mirroring summaries to client logs
 * <p>
 * Support:
 * - runs quick checks (< 1-2 s) or deep checks depending on ImageDiagnosticsMode
 * - supports clean cancellation and optional progress callback for UI dialogs
 * - mirrors summary counts and each detected issue category (plus at most 1 example file path) to client LOGGER
 *
 * @author JayDi85
 */
public final class ImageDiagnosticsRunner {

    private static final Logger LOGGER = Logger.getLogger(ImageDiagnosticsRunner.class);

    /**
     * Images: optional progress callback invoked as each health check runs
     */
    @FunctionalInterface
    public interface DiagnosticsProgressListener {
        void onCheckProgress(int completedChecks, int totalChecks, String currentCategory);

        default void onDetailProgress(int completedChecks, int totalChecks, String currentCategory,
                                      int doneItems, int totalItems, String detailText) {
            onCheckProgress(completedChecks, totalChecks, currentCategory);
        }
    }

    private final List<ImageHealthCheck> checks;

    public ImageDiagnosticsRunner() {
        this(createDefaultChecks());
    }

    public ImageDiagnosticsRunner(List<ImageHealthCheck> checks) {
        this.checks = checks == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(checks));
    }

    /**
     * Default ordered registry of collection health checks.
     */
    public static List<ImageHealthCheck> createDefaultChecks() {
        return Collections.unmodifiableList(Arrays.asList(
                new WritabilityAndSpaceHealthCheck(),
                new StoragePathSafetyHealthCheck(),
                new LegacyLocationHealthCheck(),
                new StorageModeMismatchHealthCheck(),
                new TempAndOutdatedFilesHealthCheck(),
                new ForeignAndObsoleteFilesHealthCheck(),
                new ZeroByteAndBrokenArchivesHealthCheck(),
                new DuplicateFormatImagesHealthCheck(),
                new SymbolsHealthCheck(),
                new ContentAndFormatHealthCheck()
        ));
    }

    public List<ImageHealthCheck> getChecks() {
        return checks;
    }

    public ImageDiagnosticsReport run(ImageCollectionSnapshot snapshot, ImageDiagnosticsMode mode) {
        return run(snapshot, mode, () -> false, null);
    }

    public ImageDiagnosticsReport run(ImageCollectionSnapshot snapshot,
                                      ImageDiagnosticsMode mode,
                                      BooleanSupplier cancelCheck,
                                      DiagnosticsProgressListener progressListener) {
        if (snapshot == null) {
            throw new IllegalArgumentException("ImageCollectionSnapshot must not be null");
        }
        ImageDiagnosticsMode effectiveMode = mode == null ? ImageDiagnosticsMode.QUICK : mode;
        BooleanSupplier effectiveCancel = cancelCheck == null ? () -> false : cancelCheck;

        List<ImageHealthCheck> activeChecks = new ArrayList<>();
        for (ImageHealthCheck check : checks) {
            if (!check.isDeepCheck() || effectiveMode.isDeep()) {
                activeChecks.add(check);
            }
        }

        long start = System.currentTimeMillis();
        List<ImageHealthIssue> foundIssues = new ArrayList<>();
        boolean cancelled = false;

        LOGGER.info("Images diagnostics: starting " + effectiveMode.name() + " scan on "
                + snapshot.getRootPath() + " (" + snapshot.getConfiguredStorageType().getCode()
                + ", " + activeChecks.size() + " check(s))");

        int total = activeChecks.size();
        for (int i = 0; i < total; i++) {
            if (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                cancelled = true;
                break;
            }
            ImageHealthCheck check = activeChecks.get(i);
            final int checkIndex = i;
            final String category = check.getCategory();
            if (progressListener != null) {
                progressListener.onCheckProgress(checkIndex, total, category);
            }
            ImageHealthCheck.DetailProgressListener detailListener = progressListener == null
                    ? null
                    : (doneItems, totalItems, detailText) -> progressListener.onDetailProgress(
                            checkIndex, total, category, doneItems, totalItems, detailText);
            try {
                List<ImageHealthIssue> checkIssues = check.check(snapshot, effectiveMode, effectiveCancel, detailListener);
                if (checkIssues != null && !checkIssues.isEmpty()) {
                    foundIssues.addAll(checkIssues);
                }
            } catch (Throwable t) {
                LOGGER.error("Images diagnostics: check [" + check.getId() + "] failed: " + t.getMessage(), t);
            }
            if (progressListener != null) {
                progressListener.onCheckProgress(checkIndex + 1, total, category);
            }
        }

        if (!cancelled && (effectiveCancel.getAsBoolean() || Thread.currentThread().isInterrupted())) {
            cancelled = true;
        }

        long elapsed = System.currentTimeMillis() - start;
        ImageDiagnosticsReport report = new ImageDiagnosticsReport(snapshot, effectiveMode, foundIssues, cancelled, elapsed);
        logReportSummary(report);
        return report;
    }

    private static void logReportSummary(ImageDiagnosticsReport report) {
        if (report.isCancelled()) {
            LOGGER.info("Images diagnostics: cancelled after " + report.getElapsedMillis() + " ms ("
                    + report.getIssues().size() + " partial issue(s))");
            return;
        }
        if (report.getIssues().isEmpty()) {
            LOGGER.info("Images diagnostics: image collection is healthy ("
                    + report.getSnapshot().getScanResult().getTotalImageFiles() + " images, "
                    + report.getElapsedMillis() + " ms)");
            return;
        }
        LOGGER.info("Images diagnostics: finished in " + report.getElapsedMillis() + " ms - "
                + report.getErrorCount() + " error(s), "
                + report.getWarningCount() + " warning(s), "
                + report.getInfoCount() + " info item(s)");
        for (ImageHealthIssue issue : report.getIssues()) {
            if (issue.getSeverity() == ImageHealthSeverity.INFO) {
                LOGGER.info("Images diagnostics: " + issue);
            } else {
                LOGGER.warn("Images diagnostics: " + issue);
            }
        }
    }
}
