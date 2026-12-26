package org.mage.plugins.card.images.wizard.plans;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.EOFException;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Images: plan task that removes duplicate-format copies of the same card (e.g. .webp + .jpg)
 * <p>
 * Data-safety rule:
 * - ALWAYS validates the winning image via ImageFormat.decode() BEFORE deleting any duplicate copy,
 *   so a corrupt .webp never causes a healthy fallback .jpg to be deleted
 * - prefers JPG > WEBP > PNG when format policy is JPG, otherwise WEBP > JPG > PNG
 * - rewrites each modified ZIP archive once using ZipEntry.STORED
 *
 * @author JayDi85
 */
public final class CleanDuplicatesPlanTask implements ImagePlanTask {

    public static final String TASK_ID = "clean-duplicate-formats";
    private static final Logger LOGGER = Logger.getLogger(CleanDuplicatesPlanTask.class);

    private static final List<ImageFormat> JPG_PREFERRED_ORDER = Collections.unmodifiableList(
            Arrays.asList(ImageFormat.JPG, ImageFormat.WEBP, ImageFormat.PNG)
    );

    private final Path targetRootOverride;
    private final ImageStorageType storageTypeOverride;
    private final ImageFormatPolicy formatPolicyOverride;
    private final int estimatedDuplicateCount;
    private final long estimatedBytesToFree;

    public CleanDuplicatesPlanTask() {
        this(null, null, null, 0, 0L);
    }

    public CleanDuplicatesPlanTask(Path targetRootOverride,
                                   ImageStorageType storageTypeOverride,
                                   ImageFormatPolicy formatPolicyOverride,
                                   int estimatedDuplicateCount,
                                   long estimatedBytesToFree) {
        this.targetRootOverride = targetRootOverride != null ? targetRootOverride.toAbsolutePath().normalize() : null;
        this.storageTypeOverride = storageTypeOverride;
        this.formatPolicyOverride = formatPolicyOverride;
        this.estimatedDuplicateCount = Math.max(0, estimatedDuplicateCount);
        this.estimatedBytesToFree = Math.max(0L, estimatedBytesToFree);
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Remove duplicate-format card images";
    }

    @Override
    public String getSummaryLine() {
        if (estimatedDuplicateCount > 0) {
            return "Remove " + estimatedDuplicateCount + " duplicate-format card image(s) (frees ~"
                    + ImageCollectionUtilityFiles.formatBytes(estimatedBytesToFree) + ")";
        }
        return "Remove duplicate-format card copies (keeping one verified valid image per card)";
    }

    @Override
    public long estimateDiskDeltaBytes() {
        return -estimatedBytesToFree;
    }

    @Override
    public String validate(ImagePlanContext context) {
        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        String guardErr = ImageCollectionPathGuard.validateSafeForCleanup(root);
        if (guardErr != null) {
            return guardErr;
        }
        if (Files.isDirectory(root)) {
            return CardImageUtils.checkImagesFolderWritable(root);
        }
        return null;
    }

    @Override
    public ImagePlanTaskResult execute(ImagePlanContext context) {
        long start = System.currentTimeMillis();
        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        ImageStorageType storageType = storageTypeOverride != null ? storageTypeOverride : context.getActiveStorageType();
        ImageFormatPolicy policy = formatPolicyOverride != null ? formatPolicyOverride : context.getActiveFormatPolicy();

        if (!Files.isDirectory(root)) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.SKIPPED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .detailMessage("Images directory does not exist: " + root)
                    .build();
        }
        String guardErr = ImageCollectionPathGuard.validateSafeForCleanup(root);
        if (guardErr != null) {
            return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                    .elapsedMillis(System.currentTimeMillis() - start)
                    .errorCount(1)
                    .sampleError(guardErr)
                    .detailMessage(guardErr)
                    .build();
        }

        List<ImageFormat> preferenceOrder = policy == ImageFormatPolicy.JPG
                ? JPG_PREFERRED_ORDER
                : ImageFormat.getLoadPreferenceOrder();

        if (storageType == ImageStorageType.ZIP) {
            return cleanZipDuplicates(context, root, preferenceOrder, start);
        }
        return cleanFolderDuplicates(context, root, preferenceOrder, start);
    }

    private ImagePlanTaskResult cleanFolderDuplicates(ImagePlanContext context,
                                                      Path root,
                                                      List<ImageFormat> preferenceOrder,
                                                      long start) {
        List<Path> imageDirs = collectFolderImageDirs(root);
        int processedGroups = 0;
        int removed = 0;
        int skipped = 0;
        int errors = 0;
        long freedBytes = 0L;
        String samplePath = null;
        String sampleError = null;

        for (int d = 0; d < imageDirs.size(); d++) {
            if (context.isCancelled()) {
                return buildResult(ImagePlanTaskResult.Status.CANCELLED, start, processedGroups, removed, skipped, errors,
                        -freedBytes, samplePath, sampleError, "Cancelled while cleaning duplicate folder images");
            }
            Path dir = imageDirs.get(d);
            context.reportProgress(d + 1, imageDirs.size(), dir.getFileName().toString());
            Map<String, List<Path>> byBaseLower = groupFolderImagesByBaseLower(dir);

            for (List<Path> group : byBaseLower.values()) {
                if (group.size() <= 1) {
                    continue;
                }
                processedGroups++;
                sortPathsByPreference(group, preferenceOrder);

                Path winner;
                try {
                    winner = findFirstDecodableFile(group);
                } catch (IOException readErr) {
                    // One of the files in this group is locked/unreadable -> skip entire group without deleting anything
                    errors++;
                    skipped++;
                    if (sampleError == null) {
                        sampleError = dir + " - " + readErr.getMessage();
                    }
                    LOGGER.warn("Images dedup: skipping locked/unreadable duplicate group in " + dir + " - " + readErr.getMessage());
                    continue;
                }
                if (winner == null) {
                    // Do not delete anything if none of the copies decoded cleanly (broken-files task handles corrupt files)
                    skipped++;
                    continue;
                }
                for (Path candidate : group) {
                    if (candidate.equals(winner)) {
                        continue;
                    }
                    try {
                        long size = Files.isRegularFile(candidate) ? Files.size(candidate) : 0L;
                        if (Files.deleteIfExists(candidate)) {
                            removed++;
                            freedBytes += size;
                            if (samplePath == null) {
                                samplePath = candidate.toString();
                            }
                        }
                    } catch (IOException e) {
                        errors++;
                        if (sampleError == null) {
                            sampleError = candidate + " - " + e.getMessage();
                        }
                        LOGGER.warn("Images dedup: couldn't delete duplicate file " + candidate + " - " + e.getMessage());
                    }
                }
            }
        }

        return buildResult(ImagePlanTaskResult.Status.SUCCESS, start, processedGroups, removed, skipped, errors,
                -freedBytes, samplePath, sampleError,
                "Removed " + removed + " duplicate image(s), freed " + ImageCollectionUtilityFiles.formatBytes(freedBytes));
    }

    private ImagePlanTaskResult cleanZipDuplicates(ImagePlanContext context,
                                                   Path root,
                                                   List<ImageFormat> preferenceOrder,
                                                   long start) {
        List<Path> archives = collectRootZipArchives(root);
        int processedGroups = 0;
        int removed = 0;
        int skipped = 0;
        int errors = 0;
        long bytesDelta = 0L;
        String samplePath = null;
        String sampleError = null;

        for (int a = 0; a < archives.size(); a++) {
            if (context.isCancelled()) {
                return buildResult(ImagePlanTaskResult.Status.CANCELLED, start, processedGroups, removed, skipped, errors,
                        bytesDelta, samplePath, sampleError, "Cancelled while cleaning duplicate ZIP images");
            }
            Path archive = archives.get(a);
            context.reportProgress(a + 1, archives.size(), archive.getFileName().toString());
            Set<String> losers = new LinkedHashSet<>();

            try (ZipFile zf = new ZipFile(archive.toFile())) {
                Map<String, List<ZipEntry>> byBaseLower = new LinkedHashMap<>();
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry entry = en.nextElement();
                    if (entry.isDirectory() || entry.getSize() <= 0L) {
                        continue;
                    }
                    String normalized = entry.getName().replace('\\', ZipArchiveRewriteHelper.ZIP_ENTRY_SEPARATOR);
                    String stripped = ImageStorage.stripKnownImageExtension(normalized);
                    if (stripped == null) {
                        continue;
                    }
                    byBaseLower.computeIfAbsent(stripped.toLowerCase(Locale.ENGLISH), k -> new ArrayList<>()).add(entry);
                }

                for (List<ZipEntry> group : byBaseLower.values()) {
                    if (group.size() <= 1) {
                        continue;
                    }
                    processedGroups++;
                    sortEntriesByPreference(group, preferenceOrder);

                    ZipEntry winner = findFirstDecodableZipEntry(zf, group);
                    if (winner == null) {
                        skipped++;
                        continue;
                    }
                    for (ZipEntry candidate : group) {
                        if (!candidate.getName().equals(winner.getName())) {
                            losers.add(candidate.getName());
                        }
                    }
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = archive + " - " + e.getMessage();
                }
                LOGGER.warn("Images dedup: skipping unreadable/locked archive " + archive + " - " + e.getMessage());
                continue;
            }

            if (!losers.isEmpty()) {
                try {
                    bytesDelta += ZipArchiveRewriteHelper.rewriteZipArchive(archive, losers, Collections.emptyMap());
                    removed += losers.size();
                    if (samplePath == null) {
                        samplePath = archive + "!" + losers.iterator().next();
                    }
                } catch (IOException e) {
                    errors++;
                    if (sampleError == null) {
                        sampleError = archive + " - " + e.getMessage();
                    }
                    LOGGER.warn("Images dedup: couldn't rewrite archive " + archive + " - " + e.getMessage());
                }
            }
        }

        return buildResult(ImagePlanTaskResult.Status.SUCCESS, start, processedGroups, removed, skipped, errors,
                bytesDelta, samplePath, sampleError,
                "Removed " + removed + " duplicate ZIP image(s), delta " + ImageCollectionUtilityFiles.formatBytes(bytesDelta));
    }

    private static Path findFirstDecodableFile(List<Path> candidates) throws IOException {
        for (Path p : candidates) {
            // Propagate OS read locks (AccessDeniedException / FileSystemException) instead of treating locked file as corrupt
            byte[] bytes = Files.readAllBytes(p);
            if (bytes.length > 0 && ImageFormat.detect(bytes) != null) {
                try {
                    ImageFormat.decode(bytes);
                    return p;
                } catch (IOException ignored) {
                    // Genuinely corrupt payload -> try next candidate format
                }
            }
        }
        return null;
    }

    private static ZipEntry findFirstDecodableZipEntry(ZipFile zf, List<ZipEntry> candidates) throws IOException {
        for (ZipEntry entry : candidates) {
            byte[] bytes;
            try {
                bytes = ZipArchiveRewriteHelper.readZipEntryBytes(zf, entry);
            } catch (ZipException | EOFException corruptEntry) {
                // Corrupt compressed stream / CRC in ZIP entry -> try next candidate format
                continue;
            }
            if (bytes.length > 0 && ImageFormat.detect(bytes) != null) {
                try {
                    ImageFormat.decode(bytes);
                    return entry;
                } catch (IOException ignored) {
                    // Genuinely corrupt image bytes -> try next candidate format
                }
            }
        }
        return null;
    }

    private static void sortPathsByPreference(List<Path> paths, List<ImageFormat> preferenceOrder) {
        paths.sort((a, b) -> compareByFormat(a.getFileName().toString(), b.getFileName().toString(), preferenceOrder));
    }

    private static void sortEntriesByPreference(List<ZipEntry> entries, List<ImageFormat> preferenceOrder) {
        entries.sort((a, b) -> compareByFormat(a.getName(), b.getName(), preferenceOrder));
    }

    private static int compareByFormat(String nameA, String nameB, List<ImageFormat> preferenceOrder) {
        ImageFormat fmtA = ImageFormat.fromExtension(nameA);
        ImageFormat fmtB = ImageFormat.fromExtension(nameB);
        int rankA = fmtA == null ? Integer.MAX_VALUE : preferenceOrder.indexOf(fmtA);
        int rankB = fmtB == null ? Integer.MAX_VALUE : preferenceOrder.indexOf(fmtB);
        if (rankA != rankB) {
            return Integer.compare(rankA, rankB);
        }
        boolean exactA = fmtA != null && nameA.endsWith(fmtA.getExtension());
        boolean exactB = fmtB != null && nameB.endsWith(fmtB.getExtension());
        if (exactA != exactB) {
            return exactA ? -1 : 1;
        }
        return nameA.compareToIgnoreCase(nameB);
    }

    private static Map<String, List<Path>> groupFolderImagesByBaseLower(Path dir) {
        Map<String, List<Path>> byBaseLower = new LinkedHashMap<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path child : stream) {
                if (!Files.isRegularFile(child)) {
                    continue;
                }
                String fileName = child.getFileName().toString();
                if (ImageFormat.fromExtension(fileName) == null) {
                    continue;
                }
                String stripped = ImageStorage.stripKnownImageExtension(fileName);
                if (stripped == null) {
                    continue;
                }
                try {
                    if (Files.size(child) <= 0L) {
                        continue;
                    }
                } catch (IOException ignored) {
                    continue;
                }
                byBaseLower.computeIfAbsent(stripped.toLowerCase(Locale.ENGLISH), k -> new ArrayList<>()).add(child);
            }
        } catch (IOException e) {
            LOGGER.warn("Images dedup: can't list folder " + dir + " - " + e.getMessage());
        }
        return byBaseLower;
    }

    public static List<Path> collectFolderImageDirs(Path root) {
        List<Path> dirs = new ArrayList<>();
        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path child : stream) {
                if (!Files.isDirectory(child)) {
                    continue;
                }
                String name = child.getFileName().toString();
                if (!ImageStorage.isCardContainerName(name, knownKeys)) {
                    continue;
                }
                if (ImageStorage.TOKENS_CONTAINER_KEY.equalsIgnoreCase(name)) {
                    dirs.add(child);
                    try (DirectoryStream<Path> tokStream = Files.newDirectoryStream(child)) {
                        for (Path tokSet : tokStream) {
                            if (Files.isDirectory(tokSet)) {
                                dirs.add(tokSet);
                            }
                        }
                    } catch (IOException ignored) {
                        // best-effort listing
                    }
                } else {
                    dirs.add(child);
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Images: can't list root folder " + root + " - " + e.getMessage());
        }
        Collections.sort(dirs);
        return dirs;
    }

    public static List<Path> collectRootZipArchives(Path root) {
        List<Path> archives = new ArrayList<>();
        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path child : stream) {
                if (!Files.isRegularFile(child)) {
                    continue;
                }
                if (ImageStorage.isCardContainerZipFileName(child.getFileName().toString(), knownKeys)) {
                    archives.add(child);
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Images: can't list root ZIP archives in " + root + " - " + e.getMessage());
        }
        Collections.sort(archives);
        return archives;
    }

    private ImagePlanTaskResult buildResult(ImagePlanTaskResult.Status status,
                                            long start,
                                            int processed,
                                            int removed,
                                            int skipped,
                                            int errors,
                                            long bytesDelta,
                                            String samplePath,
                                            String sampleError,
                                            String detail) {
        return ImagePlanTaskResult.builder(this, status)
                .processedCount(processed)
                .changedCount(removed)
                .skippedCount(skipped)
                .errorCount(errors)
                .bytesDelta(bytesDelta)
                .samplePath(samplePath)
                .sampleError(sampleError)
                .elapsedMillis(System.currentTimeMillis() - start)
                .detailMessage(detail)
                .build();
    }
}
