package org.mage.plugins.card.images.storage;

import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Images: fast non-decoding summary of an images directory on disk
 * <p>
 * Collects:
 * - container counts (set folders and top-level .zip archives) to detect mixed collections
 * - image file counts broken down by format (webp, jpg, png) and total disk usage
 * - problem counters (zero-byte entries, duplicate-format cards, broken archives) with one sample path each
 *
 * @author JayDi85
 */
public final class ImageStorageScanResult {

    private final Path rootPath;
    private final ImageStorageType storageType;
    private final boolean rootExists;
    private final int setFoldersCount;
    private final int setZipArchivesCount;
    private final int totalImageFiles;
    private final int webpCount;
    private final int jpgCount;
    private final int pngCount;
    private final int zeroByteEntriesCount;
    private final int duplicateFormatCardsCount;
    private final int brokenArchivesCount;
    private final long totalBytes;
    private final String sampleZeroBytePath;
    private final String sampleDuplicatePath;
    private final String sampleBrokenArchivePath;
    private final List<String> duplicateFormatPaths;

    private ImageStorageScanResult(Builder builder) {
        this.rootPath = builder.rootPath;
        this.storageType = builder.storageType;
        this.rootExists = builder.rootExists;
        this.setFoldersCount = builder.setFoldersCount;
        this.setZipArchivesCount = builder.setZipArchivesCount;
        this.totalImageFiles = builder.totalImageFiles;
        this.webpCount = builder.webpCount;
        this.jpgCount = builder.jpgCount;
        this.pngCount = builder.pngCount;
        this.zeroByteEntriesCount = builder.zeroByteEntriesCount;
        this.duplicateFormatCardsCount = builder.duplicateFormatCardsCount;
        this.brokenArchivesCount = builder.brokenArchivesCount;
        this.totalBytes = builder.totalBytes;
        this.sampleZeroBytePath = builder.sampleZeroBytePath;
        this.sampleDuplicatePath = builder.sampleDuplicatePath;
        this.sampleBrokenArchivePath = builder.sampleBrokenArchivePath;
        this.duplicateFormatPaths = Collections.unmodifiableList(new ArrayList<>(builder.duplicateFormatPaths));
    }

    public Path getRootPath() {
        return rootPath;
    }

    public ImageStorageType getStorageType() {
        return storageType;
    }

    public boolean isRootExists() {
        return rootExists;
    }

    public int getSetFoldersCount() {
        return setFoldersCount;
    }

    public int getSetZipArchivesCount() {
        return setZipArchivesCount;
    }

    public int getTotalImageFiles() {
        return totalImageFiles;
    }

    public int getWebpCount() {
        return webpCount;
    }

    public int getJpgCount() {
        return jpgCount;
    }

    public int getPngCount() {
        return pngCount;
    }

    public int getZeroByteEntriesCount() {
        return zeroByteEntriesCount;
    }

    public int getDuplicateFormatCardsCount() {
        return duplicateFormatCardsCount;
    }

    public int getBrokenArchivesCount() {
        return brokenArchivesCount;
    }

    public long getTotalBytes() {
        return totalBytes;
    }

    public String getSampleZeroBytePath() {
        return sampleZeroBytePath;
    }

    public String getSampleDuplicatePath() {
        return sampleDuplicatePath;
    }

    public String getSampleBrokenArchivePath() {
        return sampleBrokenArchivePath;
    }

    public List<String> getDuplicateFormatPaths() {
        return duplicateFormatPaths;
    }

    public boolean isEmpty() {
        return totalImageFiles == 0 && setFoldersCount == 0 && setZipArchivesCount == 0;
    }

    public boolean hasMixedContainers() {
        return setFoldersCount > 0 && setZipArchivesCount > 0;
    }

    public boolean hasProblems() {
        return zeroByteEntriesCount > 0 || duplicateFormatCardsCount > 0 || brokenArchivesCount > 0;
    }

    @Override
    public String toString() {
        return "ImageStorageScanResult{"
                + "rootPath=" + rootPath
                + ", storageType=" + storageType
                + ", setFolders=" + setFoldersCount
                + ", setZips=" + setZipArchivesCount
                + ", images=" + totalImageFiles
                + " (webp=" + webpCount + ", jpg=" + jpgCount + ", png=" + pngCount + ")"
                + ", zeroByte=" + zeroByteEntriesCount
                + ", duplicates=" + duplicateFormatCardsCount
                + ", brokenArchives=" + brokenArchivesCount
                + ", totalBytes=" + totalBytes
                + '}';
    }

    public static Builder builder(Path rootPath, ImageStorageType storageType) {
        return new Builder(rootPath, storageType);
    }

    public static final class Builder {
        private final Path rootPath;
        private final ImageStorageType storageType;
        private boolean rootExists;
        private int setFoldersCount;
        private int setZipArchivesCount;
        private int totalImageFiles;
        private int webpCount;
        private int jpgCount;
        private int pngCount;
        private int zeroByteEntriesCount;
        private int duplicateFormatCardsCount;
        private int brokenArchivesCount;
        private long totalBytes;
        private String sampleZeroBytePath;
        private String sampleDuplicatePath;
        private String sampleBrokenArchivePath;
        private final List<String> duplicateFormatPaths = new ArrayList<>();

        private Builder(Path rootPath, ImageStorageType storageType) {
            this.rootPath = rootPath;
            this.storageType = storageType;
        }

        public Builder rootExists(boolean rootExists) {
            this.rootExists = rootExists;
            return this;
        }

        public Builder setFoldersCount(int count) {
            this.setFoldersCount = count;
            return this;
        }

        public Builder setZipArchivesCount(int count) {
            this.setZipArchivesCount = count;
            return this;
        }

        public Builder addImage(ImageFormat format, long bytes) {
            this.totalImageFiles++;
            if (format == ImageFormat.WEBP) {
                this.webpCount++;
            } else if (format == ImageFormat.JPG) {
                this.jpgCount++;
            } else if (format == ImageFormat.PNG) {
                this.pngCount++;
            }
            if (bytes > 0) {
                this.totalBytes += bytes;
            }
            return this;
        }

        public Builder addBytes(long bytes) {
            if (bytes > 0) {
                this.totalBytes += bytes;
            }
            return this;
        }

        public Builder addZeroByteEntry(String path) {
            this.zeroByteEntriesCount++;
            if (this.sampleZeroBytePath == null) {
                this.sampleZeroBytePath = path;
            }
            return this;
        }

        public Builder addDuplicateFormatCard(String path) {
            this.duplicateFormatCardsCount++;
            if (this.sampleDuplicatePath == null) {
                this.sampleDuplicatePath = path;
            }
            if (path != null && !path.isEmpty() && this.duplicateFormatPaths.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                this.duplicateFormatPaths.add(path);
            }
            return this;
        }

        public Builder addBrokenArchive(String path) {
            this.brokenArchivesCount++;
            if (this.sampleBrokenArchivePath == null) {
                this.sampleBrokenArchivePath = path;
            }
            return this;
        }

        public ImageStorageScanResult build() {
            return new ImageStorageScanResult(this);
        }
    }
}
