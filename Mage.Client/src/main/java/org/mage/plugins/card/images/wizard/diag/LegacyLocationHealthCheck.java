package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.images.wizard.plans.MoveOrCopyCollectionPlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;
import org.mage.plugins.card.utils.CardImageUtils;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: quick health check detecting an image collection still stored in legacy plugins/images
 * <p>
 * Emits an advisory INFO item (unchecked by default) when the collection is pinned to the legacy client folder
 * and the default user folder (~/xmage/images) is writable, ASCII-safe, and has sufficient free disk space.
 *
 * @author JayDi85
 */
public final class LegacyLocationHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "legacy-location";

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Legacy Location";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        if (!snapshot.isLegacyLocation() || snapshot.isEmptyCollection()) {
            return Collections.emptyList();
        }
        Path defaultDir = snapshot.getDefaultImagesDir();
        if (defaultDir.equals(snapshot.getRootPath())) {
            return Collections.emptyList();
        }
        // Do not recommend moving into ~/xmage/images if the user home path itself contains non-ASCII chars
        if (StoragePathSafetyHealthCheck.hasNonAscii(defaultDir)) {
            return Collections.emptyList();
        }

        String writeErr = CardImageUtils.checkImagesFolderWritable(defaultDir);
        long totalBytes = snapshot.getTotalCollectionBytes();
        MoveOrCopyCollectionPlanTask moveTask = new MoveOrCopyCollectionPlanTask(
                snapshot.getRootPath(),
                defaultDir,
                snapshot.getConfiguredStorageType(),
                true,
                totalBytes
        );
        long required = moveTask.estimateRequiredFreeBytes();
        long usable = ImageCollectionUtilityFiles.estimateUsableSpace(defaultDir);
        boolean canMove = writeErr == null && (usable < 0L || usable >= required);

        ImageHealthIssue.Builder builder = ImageHealthIssue.builder(
                        CHECK_ID,
                        getCategory(),
                        ImageHealthSeverity.INFO,
                        "Image collection is still inside legacy plugins/images folder"
                )
                .details("Moving the image collection to " + defaultDir
                        + " keeps card images outside the XMage installation folder across updates.")
                .impactText(ImageCollectionUtilityFiles.formatBytes(totalBytes))
                .affectedCount(snapshot.getScanResult().getTotalImageFiles())
                .samplePath(snapshot.getRootPath().toString())
                .fixSelectedByDefault(false);

        if (canMove) {
            builder.fixTask(moveTask)
                    .fixTask(new SwitchStorageConfigPlanTask(
                            true,
                            defaultDir,
                            snapshot.getConfiguredStorageType(),
                            snapshot.getConfiguredFormatPolicy()
                    ))
                    .plannedActionText("Move collection to " + defaultDir);
        } else {
            builder.plannedActionText("Manual: free space or pick another folder");
        }

        return Collections.singletonList(builder.build());
    }
}
