package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Images: quick health check detecting mismatches between configured ZIP/Folder mode and actual files on disk
 * <p>
 * Reports:
 * - ERROR when disk unambiguously contains only ZIPs while Folders is configured (or vice versa),
 *   offering a default-selected instant settings switch without re-downloading anything
 * - WARNING when disk contains BOTH set folders and ZIP archives (MIXED), offering an optional offline
 *   conversion task (unchecked by default) to unify them into the recommended storage type (Folders by default,
 *   or ZIP only for large legacy ZIP collections with > 50 sets and >= 5x more ZIPs than folders)
 *
 * @author JayDi85
 */
public final class StorageModeMismatchHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "storage-mode-mismatch";

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Storage Mode";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        ImageStorageConfig.DiskProbeResult probe = snapshot.getDiskProbe();
        ImageStorageType configured = snapshot.getConfiguredStorageType();

        if (probe.getState() == ImageStorageConfig.DiskContainerState.ZIP_ONLY && configured == ImageStorageType.FOLDER) {
            return Collections.singletonList(ImageHealthIssue.builder(
                            CHECK_ID,
                            getCategory(),
                            ImageHealthSeverity.ERROR,
                            "Storage setting mismatch: disk has " + probe.getSetZipArchivesCount()
                                    + " ZIP archive(s), but Folders mode is active"
                    )
                    .details("Your image collection is stored in ZIP archives, so Folders mode cannot see them. "
                            + "Switching the storage setting to ZIP restores access immediately with zero downloads.")
                    .impactText(probe.getSetZipArchivesCount() + " ZIP archive(s)")
                    .affectedCount(probe.getSetZipArchivesCount())
                    .samplePath(snapshot.getRootPath().toString())
                    .fixTask(new SwitchStorageConfigPlanTask(
                            snapshot.isUseDefaultPath(),
                            snapshot.getRootPath(),
                            ImageStorageType.ZIP,
                            snapshot.getConfiguredFormatPolicy(),
                            "Switch storage mode setting from Folders to ZIP (no files moved)"
                    ))
                    .fixSelectedByDefault(true)
                    .plannedActionText("Switch storage setting to ZIP")
                    .build());
        }

        if (probe.getState() == ImageStorageConfig.DiskContainerState.FOLDER_ONLY && configured == ImageStorageType.ZIP) {
            return Collections.singletonList(ImageHealthIssue.builder(
                            CHECK_ID,
                            getCategory(),
                            ImageHealthSeverity.ERROR,
                            "Storage setting mismatch: disk has " + probe.getSetFoldersCount()
                                    + " set folder(s), but ZIP mode is active"
                    )
                    .details("Your image collection is stored in set folders, so ZIP mode cannot see them. "
                            + "Switching the storage setting to Folders restores access immediately with zero downloads.")
                    .impactText(probe.getSetFoldersCount() + " set folder(s)")
                    .affectedCount(probe.getSetFoldersCount())
                    .samplePath(snapshot.getRootPath().toString())
                    .fixTask(new SwitchStorageConfigPlanTask(
                            snapshot.isUseDefaultPath(),
                            snapshot.getRootPath(),
                            ImageStorageType.FOLDER,
                            snapshot.getConfiguredFormatPolicy(),
                            "Switch storage mode setting from ZIP to Folders (no files moved)"
                    ))
                    .fixSelectedByDefault(true)
                    .plannedActionText("Switch storage setting to Folders")
                    .build());
        }

        if (probe.getState() == ImageStorageConfig.DiskContainerState.MIXED) {
            ImageStorageType targetType = ImageStorageConfig.resolveRecommendedMixedStorageType(probe);
            ImageStorageType sourceType = targetType == ImageStorageType.ZIP
                    ? ImageStorageType.FOLDER
                    : ImageStorageType.ZIP;
            int sourceCount = sourceType == ImageStorageType.ZIP
                    ? probe.getSetZipArchivesCount()
                    : probe.getSetFoldersCount();
            boolean needsConfigSwitch = targetType != configured;

            String targetShortName = targetType == ImageStorageType.ZIP ? "ZIP" : "Folders";
            String configuredShortName = configured == ImageStorageType.ZIP ? "ZIP" : "Folders";

            String details = needsConfigSwitch
                    ? "Active mode is " + configured.getDisplayName() + ", but " + targetType.getDisplayName()
                    + " is recommended for this collection. You can merge the " + sourceCount + " "
                    + sourceType.getCode() + " container(s) offline into " + targetType.getDisplayName()
                    + " and switch active storage mode to " + targetShortName + "."
                    : "Active mode is " + configured.getDisplayName() + ", so the " + sourceCount + " "
                    + sourceType.getCode() + " container(s) are currently ignored. You can merge them offline into "
                    + targetType.getDisplayName() + ".";

            String plannedAction = needsConfigSwitch
                    ? "Merge " + sourceType.getCode() + " into " + targetType.getCode()
                    + " and switch to " + targetShortName + " (offline)"
                    : "Merge " + sourceType.getCode() + " into " + targetType.getCode() + " (offline)";

            ImageHealthIssue.Builder builder = ImageHealthIssue.builder(
                            CHECK_ID + "-mixed",
                            getCategory(),
                            ImageHealthSeverity.WARNING,
                            "Mixed storage detected: " + probe.getSetZipArchivesCount() + " ZIP archive(s) and "
                                    + probe.getSetFoldersCount() + " set folder(s)"
                    )
                    .details(details)
                    .impactText(probe.getSetZipArchivesCount() + " ZIP + " + probe.getSetFoldersCount() + " folders")
                    .affectedCount(sourceCount)
                    .samplePath(snapshot.getRootPath().toString())
                    .fixTask(new ConvertStoragePlanTask(
                            snapshot.getRootPath(),
                            sourceType,
                            snapshot.getRootPath(),
                            targetType,
                            snapshot.getConfiguredFormatPolicy(),
                            true,
                            0L
                    ))
                    .fixSelectedByDefault(false)
                    .plannedActionText(plannedAction);

            if (needsConfigSwitch) {
                builder.fixTask(new SwitchStorageConfigPlanTask(
                        snapshot.isUseDefaultPath(),
                        snapshot.getRootPath(),
                        targetType,
                        snapshot.getConfiguredFormatPolicy(),
                        "Switch storage mode setting from " + configuredShortName + " to " + targetShortName
                ));
            }

            return Collections.singletonList(builder.build());
        }

        return Collections.emptyList();
    }
}
