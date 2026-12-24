package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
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
            List<String> containerItems = listCardContainers(snapshot.getRootPath(), true, false);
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
                    .affectedItems(containerItems)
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
            List<String> containerItems = listCardContainers(snapshot.getRootPath(), false, true);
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
                    .affectedItems(containerItems)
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
            List<String> containerItems = listCardContainers(snapshot.getRootPath(), true, true);
            ImageStorageType targetType = ImageStorageConfig.resolveRecommendedMixedStorageType(probe);
            ImageStorageType sourceType = targetType == ImageStorageType.ZIP
                    ? ImageStorageType.FOLDER
                    : ImageStorageType.ZIP;
            int sourceCount = sourceType == ImageStorageType.ZIP
                    ? probe.getSetZipArchivesCount()
                    : probe.getSetFoldersCount();
            boolean needsConfigSwitch = targetType != configured;

            String targetShortName = targetType.getShortDisplayName();
            String configuredShortName = configured.getShortDisplayName();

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
                    .affectedItems(containerItems)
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

    private static List<String> listCardContainers(Path root, boolean includeZips, boolean includeFolders) {
        if (root == null || !Files.isDirectory(root)) {
            return Collections.emptyList();
        }
        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
        List<String> zips = new ArrayList<>();
        List<String> folders = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path child : stream) {
                String name = child.getFileName().toString();
                if (includeZips && Files.isRegularFile(child)
                        && ImageStorage.isCardContainerZipFileName(name, knownKeys)
                        && getFileSizeQuietly(child) > 0L) {
                    zips.add(includeFolders ? "[ZIP] " + child : child.toString());
                } else if (includeFolders && Files.isDirectory(child)
                        && ImageStorage.isCardContainerName(name, knownKeys)
                        && isNonEmptyDirectory(child)) {
                    folders.add(includeZips ? "[Folder] " + child : child.toString());
                }
            }
        } catch (IOException ignored) {
            return Collections.emptyList();
        }
        Collections.sort(zips, String.CASE_INSENSITIVE_ORDER);
        Collections.sort(folders, String.CASE_INSENSITIVE_ORDER);
        List<String> result = new ArrayList<>(zips.size() + folders.size());
        result.addAll(zips);
        result.addAll(folders);
        return result;
    }

    private static boolean isNonEmptyDirectory(Path dir) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            return stream.iterator().hasNext();
        } catch (IOException e) {
            return false;
        }
    }

    private static long getFileSizeQuietly(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return 0L;
        }
    }
}
