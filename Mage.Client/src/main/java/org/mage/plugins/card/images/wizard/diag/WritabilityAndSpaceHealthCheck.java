package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: quick health check verifying folder write permissions and available disk space
 * <p>
 * Reports:
 * - ERROR when the image collection directory is not writable (e.g. Program Files or read-only volume)
 * - ERROR when usable disk space is critically low (< 200 MB)
 * - WARNING when usable disk space is low (< 1 GB)
 *
 * @author JayDi85
 */
public final class WritabilityAndSpaceHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "writability-and-space";
    public static final long CRITICAL_FREE_SPACE_BYTES = 200L * 1024L * 1024L;
    public static final long LOW_FREE_SPACE_BYTES = 1024L * 1024L * 1024L;

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Permissions & Disk Space";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        List<ImageHealthIssue> issues = new ArrayList<>();

        if (!snapshot.isWritable()) {
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID,
                            getCategory(),
                            ImageHealthSeverity.ERROR,
                            "Image collection folder is not writable"
                    )
                    .details(snapshot.getWritabilityError()
                            + " Move the image collection to a writable user folder using the Wizard.")
                    .impactText("Downloads cannot save")
                    .affectedCount(1)
                    .samplePath(snapshot.getRootPath().toString())
                    .plannedActionText("Move collection to another folder")
                    .build());
        }

        long usable = snapshot.getUsableDiskSpaceBytes();
        if (usable >= 0L) {
            if (usable < CRITICAL_FREE_SPACE_BYTES) {
                issues.add(ImageHealthIssue.builder(
                                CHECK_ID + "-space",
                                getCategory(),
                                ImageHealthSeverity.ERROR,
                                "Critically low free disk space (" + ImageCollectionUtilityFiles.formatBytes(usable) + ")"
                        )
                        .details("Less than " + ImageCollectionUtilityFiles.formatBytes(CRITICAL_FREE_SPACE_BYTES)
                                + " free on the image collection drive. Saving ZIP archives or downloading images may fail.")
                        .impactText(ImageCollectionUtilityFiles.formatBytes(usable) + " free")
                        .affectedCount(1)
                        .samplePath(snapshot.getRootPath().toString())
                        .plannedActionText("Move collection to a drive with more space")
                        .build());
            } else if (usable < LOW_FREE_SPACE_BYTES) {
                issues.add(ImageHealthIssue.builder(
                                CHECK_ID + "-space",
                                getCategory(),
                                ImageHealthSeverity.WARNING,
                                "Low free disk space (" + ImageCollectionUtilityFiles.formatBytes(usable) + ")"
                        )
                        .details("Less than " + ImageCollectionUtilityFiles.formatBytes(LOW_FREE_SPACE_BYTES)
                                + " free on the image collection drive. Large ZIP rebuilds and downloads need extra space.")
                        .impactText(ImageCollectionUtilityFiles.formatBytes(usable) + " free")
                        .affectedCount(1)
                        .samplePath(snapshot.getRootPath().toString())
                        .plannedActionText("Free space or move collection")
                        .build());
            }
        }

        return issues;
    }
}
