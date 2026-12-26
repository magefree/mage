package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.storage.ImageStorageScanResult;
import org.mage.plugins.card.images.wizard.plans.CleanDuplicatesPlanTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: quick health check detecting cards stored in multiple image formats (e.g. .webp + .jpg)
 * <p>
 * Uses the already-captured ImageStorageScanResult so zero extra disk scanning is required.
 * Emits a default-selected CleanDuplicatesPlanTask that validates the kept image via ImageFormat.decode
 * before deleting any redundant format copy.
 *
 * @author JayDi85
 */
public final class DuplicateFormatImagesHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "duplicate-format-images";

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Duplicate Formats";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        ImageStorageScanResult scan = snapshot.getScanResult();
        int dupCount = scan.getDuplicateFormatCardsCount();
        if (dupCount <= 0) {
            return Collections.emptyList();
        }

        List<String> duplicateItems = new ArrayList<>(scan.getDuplicateFormatPaths());
        Collections.sort(duplicateItems, String.CASE_INSENSITIVE_ORDER);

        return Collections.singletonList(ImageHealthIssue.builder(
                        CHECK_ID,
                        getCategory(),
                        ImageHealthSeverity.WARNING,
                        "Found " + dupCount + " card(s) with duplicate image formats (e.g. .webp + .jpg)"
                )
                .details("Keeping one verified valid format per card frees disk space and avoids format shadowing. "
                        + "Each kept image is decoded before removing its duplicate.")
                .impactText(dupCount + " duplicate card(s)")
                .affectedCount(dupCount)
                .samplePath(duplicateItems.isEmpty() ? scan.getSampleDuplicatePath() : duplicateItems.get(0))
                .affectedItems(duplicateItems)
                .fixTask(new CleanDuplicatesPlanTask(
                        snapshot.getRootPath(),
                        snapshot.getConfiguredStorageType(),
                        snapshot.getConfiguredFormatPolicy(),
                        dupCount,
                        0L
                ))
                .fixSelectedByDefault(true)
                .plannedActionText("Keep one verified format per card")
                .build());
    }
}
