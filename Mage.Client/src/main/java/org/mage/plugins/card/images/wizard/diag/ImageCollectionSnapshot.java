package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageScanResult;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Images: immutable snapshot of an image collection's disk state and active settings
 * <p>
 * Captured once and shared across all ImageHealthCheck probes, Wizard Action Cards, and header summary bars
 * so disk indexing is never repeated per check or per card.
 *
 * @author JayDi85
 */
public final class ImageCollectionSnapshot {

    private final Path rootPath;
    private final boolean useDefaultPath;
    private final ImageStorageType configuredStorageType;
    private final ImageFormatPolicy configuredFormatPolicy;
    private final ImageStorageConfig.DiskProbeResult diskProbe;
    private final ImageStorageScanResult scanResult;
    private final long usableDiskSpaceBytes;
    private final long utilityFilesBytes;
    private final String writabilityError;
    private final boolean legacyLocation;
    private final Path defaultImagesDir;

    private ImageCollectionSnapshot(Path rootPath,
                                    boolean useDefaultPath,
                                    ImageStorageType configuredStorageType,
                                    ImageFormatPolicy configuredFormatPolicy,
                                    ImageStorageConfig.DiskProbeResult diskProbe,
                                    ImageStorageScanResult scanResult,
                                    long usableDiskSpaceBytes,
                                    long utilityFilesBytes,
                                    String writabilityError,
                                    boolean legacyLocation,
                                    Path defaultImagesDir) {
        this.rootPath = rootPath;
        this.useDefaultPath = useDefaultPath;
        this.configuredStorageType = configuredStorageType;
        this.configuredFormatPolicy = configuredFormatPolicy;
        this.diskProbe = diskProbe;
        this.scanResult = scanResult;
        this.usableDiskSpaceBytes = usableDiskSpaceBytes;
        this.utilityFilesBytes = utilityFilesBytes;
        this.writabilityError = writabilityError;
        this.legacyLocation = legacyLocation;
        this.defaultImagesDir = defaultImagesDir;
    }

    /**
     * Capture a fast non-decoding snapshot for the specified image collection directory and settings.
     */
    public static ImageCollectionSnapshot capture(Path rootPath,
                                                  boolean useDefaultPath,
                                                  ImageStorageType configuredStorageType,
                                                  ImageFormatPolicy configuredFormatPolicy) {
        return capture(
                rootPath,
                useDefaultPath,
                configuredStorageType,
                configuredFormatPolicy,
                ImageStorageConfig.getDefaultImagesDir(),
                ImageStorageConfig.isLegacyImagesPath(rootPath)
        );
    }

    /**
     * Capture a snapshot with explicit defaultImagesDir and legacyLocation flags (for deterministic testing).
     */
    public static ImageCollectionSnapshot capture(Path rootPath,
                                                  boolean useDefaultPath,
                                                  ImageStorageType configuredStorageType,
                                                  ImageFormatPolicy configuredFormatPolicy,
                                                  Path defaultImagesDir,
                                                  boolean legacyLocation) {
        return captureInternal(rootPath, useDefaultPath, configuredStorageType, configuredFormatPolicy,
                defaultImagesDir, legacyLocation, true);
    }

    /**
     * Capture a strictly read-only preview snapshot of a candidate folder (never runs write-probe I/O on disk).
     */
    public static ImageCollectionSnapshot captureReadOnlyPreview(Path rootPath,
                                                                 boolean useDefaultPath,
                                                                 ImageStorageType configuredStorageType,
                                                                 ImageFormatPolicy configuredFormatPolicy,
                                                                 Path defaultImagesDir,
                                                                 boolean legacyLocation) {
        return captureInternal(rootPath, useDefaultPath, configuredStorageType, configuredFormatPolicy,
                defaultImagesDir, legacyLocation, false);
    }

    private static ImageCollectionSnapshot captureInternal(Path rootPath,
                                                           boolean useDefaultPath,
                                                           ImageStorageType configuredStorageType,
                                                           ImageFormatPolicy configuredFormatPolicy,
                                                           Path defaultImagesDir,
                                                           boolean legacyLocation,
                                                           boolean checkWritability) {
        if (rootPath == null || configuredStorageType == null) {
            throw new IllegalArgumentException("Root path and storage type must not be null");
        }
        Path normRoot = rootPath.toAbsolutePath().normalize();
        Path normDefault = defaultImagesDir != null
                ? defaultImagesDir.toAbsolutePath().normalize()
                : ImageStorageConfig.getDefaultImagesDir();
        ImageFormatPolicy policy = configuredFormatPolicy == null ? ImageFormatPolicy.AUTO : configuredFormatPolicy;

        ImageStorageConfig.DiskProbeResult probe = ImageStorageConfig.probeImagesDir(normRoot);
        ImageStorageScanResult scan;
        try (ImageStorage storage = ImageStorageManager.createStorage(normRoot, configuredStorageType)) {
            scan = storage.scanSummary();
        } catch (IOException e) {
            scan = ImageStorageScanResult.builder(normRoot, configuredStorageType)
                    .rootExists(probe.exists())
                    .setFoldersCount(probe.getSetFoldersCount())
                    .setZipArchivesCount(probe.getSetZipArchivesCount())
                    .build();
        }
        long usableSpace = ImageCollectionUtilityFiles.estimateUsableSpace(normRoot);
        long utilityBytes = ImageCollectionUtilityFiles.calculateUtilityFilesBytes(normRoot);
        String writeErr = checkWritability ? CardImageUtils.checkImagesFolderWritable(normRoot) : null;

        return new ImageCollectionSnapshot(
                normRoot,
                useDefaultPath,
                configuredStorageType,
                policy,
                probe,
                scan,
                usableSpace,
                utilityBytes,
                writeErr,
                legacyLocation,
                normDefault
        );
    }

    public Path getRootPath() {
        return rootPath;
    }

    public boolean isUseDefaultPath() {
        return useDefaultPath;
    }

    public ImageStorageType getConfiguredStorageType() {
        return configuredStorageType;
    }

    public ImageFormatPolicy getConfiguredFormatPolicy() {
        return configuredFormatPolicy;
    }

    public ImageStorageConfig.DiskProbeResult getDiskProbe() {
        return diskProbe;
    }

    public ImageStorageScanResult getScanResult() {
        return scanResult;
    }

    public long getUsableDiskSpaceBytes() {
        return usableDiskSpaceBytes;
    }

    public long getUtilityFilesBytes() {
        return utilityFilesBytes;
    }

    public long getTotalCollectionBytes() {
        return scanResult.getTotalBytes() + utilityFilesBytes;
    }

    public String getWritabilityError() {
        return writabilityError;
    }

    public boolean isWritable() {
        return writabilityError == null;
    }

    public boolean isLegacyLocation() {
        return legacyLocation;
    }

    public Path getDefaultImagesDir() {
        return defaultImagesDir;
    }

    public boolean isEmptyCollection() {
        return scanResult.getTotalImageFiles() == 0
                && diskProbe.getState() == ImageStorageConfig.DiskContainerState.EMPTY;
    }
}
