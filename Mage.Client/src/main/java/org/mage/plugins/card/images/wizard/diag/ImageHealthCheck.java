package org.mage.plugins.card.images.wizard.diag;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: modular plugin interface for a single image collection health check
 * <p>
 * Registering a new ImageHealthCheck in ImageDiagnosticsRunner automatically adds it to:
 * - the Diagnostics JTable and fix-plan builder
 * - client log summaries (count + 1 sample file path per detected category)
 * - quick health status indicators on Step 1 and DownloadImagesDialog
 *
 * @author JayDi85
 */
public interface ImageHealthCheck {

    /**
     * Images: optional fine-grained progress callback emitted by long-running health checks
     */
    @FunctionalInterface
    interface DetailProgressListener {
        void onDetailProgress(int doneItems, int totalItems, String detailText);
    }

    String getId();

    String getCategory();

    /**
     * True for slower content-inspection checks that run only in DEEP_MAGIC or DEEP_FULL_DECODE mode.
     */
    default boolean isDeepCheck() {
        return false;
    }

    /**
     * Inspect the collection snapshot (and disk when needed) and emit zero or more issues.
     */
    List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                 ImageDiagnosticsMode mode,
                                 BooleanSupplier cancelCheck);

    /**
     * Inspect the collection snapshot with an optional detailed progress callback for long-running checks.
     */
    default List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                         ImageDiagnosticsMode mode,
                                         BooleanSupplier cancelCheck,
                                         DetailProgressListener progressListener) {
        return check(snapshot, mode, cancelCheck);
    }
}
