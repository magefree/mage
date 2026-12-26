package org.mage.plugins.card.images.wizard.plans;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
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
 * Images: plan task that removes zero-byte files, structurally broken ZIP archives, zero-byte ZIP entries,
 * and explicitly verified corrupt image files/entries from Deep Diagnostics
 * <p>
 * Safety rules:
 * - deletes a ZIP archive ONLY on ZipException (never deletes healthy archives locked by another program)
 * - skips downloading/last-download.log, downloading/scryfall_bulk_cards.jsonl, and active staging paths
 * - sets suggestDownloadImages=true whenever broken card/token images are removed so the user can re-download them
 *
 * @author JayDi85
 */
public final class DeleteBrokenFilesPlanTask implements ImagePlanTask {

    public static final String TASK_ID = "delete-broken-files";
    private static final Logger LOGGER = Logger.getLogger(DeleteBrokenFilesPlanTask.class);

    private final Path targetRootOverride;
    private final boolean scanZeroByteAndBrokenArchives;
    private final List<Path> extraCorruptFiles;
    private final Map<Path, Set<String>> extraCorruptZipEntries;
    private final int estimatedIssueCount;

    public DeleteBrokenFilesPlanTask() {
        this(null, true, Collections.emptyList(), Collections.emptyMap(), 0);
    }

    public DeleteBrokenFilesPlanTask(Path targetRootOverride,
                                     boolean scanZeroByteAndBrokenArchives,
                                     List<Path> extraCorruptFiles,
                                     Map<Path, Set<String>> extraCorruptZipEntries,
                                     int estimatedIssueCount) {
        this.targetRootOverride = targetRootOverride != null ? targetRootOverride.toAbsolutePath().normalize() : null;
        this.scanZeroByteAndBrokenArchives = scanZeroByteAndBrokenArchives;
        this.extraCorruptFiles = extraCorruptFiles == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(extraCorruptFiles));
        if (extraCorruptZipEntries == null || extraCorruptZipEntries.isEmpty()) {
            this.extraCorruptZipEntries = Collections.emptyMap();
        } else {
            Map<Path, Set<String>> copy = new LinkedHashMap<>();
            for (Map.Entry<Path, Set<String>> e : extraCorruptZipEntries.entrySet()) {
                if (e.getKey() != null && e.getValue() != null && !e.getValue().isEmpty()) {
                    copy.put(e.getKey().toAbsolutePath().normalize(), new LinkedHashSet<>(e.getValue()));
                }
            }
            this.extraCorruptZipEntries = Collections.unmodifiableMap(copy);
        }
        this.estimatedIssueCount = Math.max(0, estimatedIssueCount);
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Remove broken files and archives";
    }

    @Override
    public String getSummaryLine() {
        if (estimatedIssueCount > 0) {
            return "Remove " + estimatedIssueCount + " broken/0-byte file(s) and unreadable ZIP archive(s)";
        }
        return "Remove 0-byte image files, 0-byte ZIP entries, and corrupt ZIP archives";
    }

    @Override
    public String validate(ImagePlanContext context) {
        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
        return ImageCollectionPathGuard.validateSafeForCleanup(root);
    }

    @Override
    public ImagePlanTaskResult execute(ImagePlanContext context) {
        long start = System.currentTimeMillis();
        Path root = targetRootOverride != null ? targetRootOverride : context.getActiveRootPath();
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

        Path downloadLogPath = root.resolve(CardImageUtils.DOWNLOADING_FOLDER).resolve(DownloadLog.LOG_FILE_NAME);
        Path bulkFilePath = ImageCollectionUtilityFiles.getScryfallBulkStaticFile(root);
        ImageStorage activeStorage = ImageStorageManager.getActiveStorage();

        Set<Path> explicitFilesToDelete = new LinkedHashSet<>();
        for (Path p : extraCorruptFiles) {
            if (p != null) {
                Path norm = p.toAbsolutePath().normalize();
                if (!norm.equals(downloadLogPath) && !norm.equals(bulkFilePath) && !activeStorage.isActiveStagingPath(norm)) {
                    explicitFilesToDelete.add(norm);
                }
            }
        }
        Set<Path> zeroByteFilesToDelete = new LinkedHashSet<>();

        Map<Path, Set<String>> zipEntriesToRemove = new LinkedHashMap<>();
        for (Map.Entry<Path, Set<String>> e : extraCorruptZipEntries.entrySet()) {
            zipEntriesToRemove.computeIfAbsent(e.getKey(), k -> new LinkedHashSet<>()).addAll(e.getValue());
        }

        List<Path> archivesToCheck = new ArrayList<>();
        if (scanZeroByteAndBrokenArchives) {
            Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
            try {
                Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                        if (context.isCancelled()) {
                            return FileVisitResult.TERMINATE;
                        }
                        if (file.equals(downloadLogPath) || file.equals(bulkFilePath) || activeStorage.isActiveStagingPath(file)) {
                            return FileVisitResult.CONTINUE;
                        }
                        String lowerName = file.getFileName().toString().toLowerCase(Locale.ENGLISH);
                        if (lowerName.endsWith(".tmp") || lowerName.endsWith(".thumb.zip")) {
                            return FileVisitResult.CONTINUE;
                        }
                        if (attrs.size() == 0L) {
                            zeroByteFilesToDelete.add(file.toAbsolutePath().normalize());
                            return FileVisitResult.CONTINUE;
                        }
                        if (root.equals(file.getParent())
                                && ImageStorage.isCardContainerZipFileName(file.getFileName().toString(), knownKeys)) {
                            archivesToCheck.add(file);
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException exc) {
                        return FileVisitResult.CONTINUE;
                    }
                });
            } catch (IOException e) {
                return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.FAILED)
                        .elapsedMillis(System.currentTimeMillis() - start)
                        .errorCount(1)
                        .sampleError("Can't scan folder for broken files: " + e.getMessage())
                        .build();
            }
        }

        int processed = 0;
        int deletedCount = 0;
        int skippedCount = 0;
        int errors = 0;
        long bytesDelta = 0L;
        String samplePath = null;
        String sampleError = null;
        int totalWork = zeroByteFilesToDelete.size() + explicitFilesToDelete.size()
                + archivesToCheck.size() + zipEntriesToRemove.size();

        // 1a. Delete 0-byte files discovered during scan
        for (Path file : zeroByteFilesToDelete) {
            if (context.isCancelled()) {
                return buildCancelled(start, processed, deletedCount, skippedCount, errors, bytesDelta, samplePath, sampleError);
            }
            processed++;
            context.reportProgress(processed, Math.max(processed, totalWork), file.getFileName().toString());
            try {
                long size = Files.isRegularFile(file) ? Files.size(file) : 0L;
                if (size > 0L) {
                    // File became non-empty since scan -> do not blindly delete
                    skippedCount++;
                    continue;
                }
                if (Files.deleteIfExists(file)) {
                    deletedCount++;
                    bytesDelta -= size;
                    if (samplePath == null) {
                        samplePath = file.toString();
                    }
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = file + " - " + e.getMessage();
                }
                LOGGER.warn("Images repair: couldn't delete 0-byte file " + file + " - " + e.getMessage());
            }
        }

        // 1b. Re-verify and delete explicitly reported corrupt files (never delete locked or healthy images)
        for (Path file : explicitFilesToDelete) {
            if (context.isCancelled()) {
                return buildCancelled(start, processed, deletedCount, skippedCount, errors, bytesDelta, samplePath, sampleError);
            }
            if (zeroByteFilesToDelete.contains(file) || !Files.isRegularFile(file)) {
                continue;
            }
            processed++;
            context.reportProgress(processed, Math.max(processed, totalWork), file.getFileName().toString());
            byte[] currentBytes;
            try {
                currentBytes = Files.readAllBytes(file);
            } catch (IOException e) {
                // Locked or inaccessible right now -> NEVER delete
                errors++;
                if (sampleError == null) {
                    sampleError = file + " (may be open in another program) - " + e.getMessage();
                }
                LOGGER.warn("Images repair: skipping locked/unreadable file " + file + " - " + e.getMessage());
                continue;
            }
            if (isHealthyImageBytes(currentBytes)) {
                skippedCount++;
                LOGGER.info("Images repair: skipping valid image file that is no longer corrupt: " + file);
                continue;
            }
            try {
                long size = currentBytes.length;
                if (Files.deleteIfExists(file)) {
                    deletedCount++;
                    bytesDelta -= size;
                    if (samplePath == null) {
                        samplePath = file.toString();
                    }
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = file + " - " + e.getMessage();
                }
                LOGGER.warn("Images repair: couldn't delete broken file " + file + " - " + e.getMessage());
            }
        }

        // 2. Check root ZIP archives for structural corruption (ZipException only!) and 0-byte inner entries
        for (Path archive : archivesToCheck) {
            if (context.isCancelled()) {
                return buildCancelled(start, processed, deletedCount, skippedCount, errors, bytesDelta, samplePath, sampleError);
            }
            processed++;
            context.reportProgress(processed, Math.max(processed, totalWork), archive.getFileName().toString());
            try (ZipFile zf = new ZipFile(archive.toFile())) {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry entry = en.nextElement();
                    if (!entry.isDirectory() && entry.getSize() == 0L) {
                        zipEntriesToRemove.computeIfAbsent(archive.toAbsolutePath().normalize(), k -> new LinkedHashSet<>())
                                .add(entry.getName());
                    }
                }
            } catch (ZipException e) {
                // Structurally corrupt archive -> delete safely so download can rebuild it cleanly
                try {
                    long size = Files.isRegularFile(archive) ? Files.size(archive) : 0L;
                    if (Files.deleteIfExists(archive)) {
                        deletedCount++;
                        bytesDelta -= size;
                        zipEntriesToRemove.remove(archive.toAbsolutePath().normalize());
                        if (samplePath == null) {
                            samplePath = archive.toString();
                        }
                    }
                } catch (IOException delEx) {
                    errors++;
                    if (sampleError == null) {
                        sampleError = archive + " - " + delEx.getMessage();
                    }
                    LOGGER.warn("Images repair: couldn't delete corrupt archive " + archive + " - " + delEx.getMessage());
                }
            } catch (IOException e) {
                // Locked or inaccessible archive (e.g. open in 7-Zip on Windows) -> NEVER delete
                errors++;
                if (sampleError == null) {
                    sampleError = archive + " (may be open in another program) - " + e.getMessage();
                }
                zipEntriesToRemove.remove(archive.toAbsolutePath().normalize());
                LOGGER.warn("Images repair: skipping locked/unreadable archive " + archive + " - " + e.getMessage());
            }
        }

        // 3. Rebuild archives containing 0-byte or verified corrupt entries
        for (Map.Entry<Path, Set<String>> entry : zipEntriesToRemove.entrySet()) {
            if (context.isCancelled()) {
                return buildCancelled(start, processed, deletedCount, skippedCount, errors, bytesDelta, samplePath, sampleError);
            }
            Path archive = entry.getKey();
            Set<String> removeNames = entry.getValue();
            if (!Files.isRegularFile(archive) || removeNames.isEmpty()) {
                continue;
            }
            processed++;
            context.reportProgress(processed, Math.max(processed, totalWork), archive.getFileName().toString());
            try {
                long delta = ZipArchiveRewriteHelper.rewriteZipArchive(archive, removeNames, Collections.emptyMap());
                bytesDelta += delta;
                deletedCount += removeNames.size();
                if (samplePath == null) {
                    samplePath = archive + "!" + removeNames.iterator().next();
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = archive + " - " + e.getMessage();
                }
                LOGGER.warn("Images repair: couldn't clean broken entries in " + archive + " - " + e.getMessage());
            }
        }

        return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.SUCCESS)
                .processedCount(processed)
                .changedCount(deletedCount)
                .skippedCount(skippedCount)
                .errorCount(errors)
                .bytesDelta(bytesDelta)
                .samplePath(samplePath)
                .sampleError(sampleError)
                .suggestDownloadImages(deletedCount > 0)
                .elapsedMillis(System.currentTimeMillis() - start)
                .detailMessage("Removed " + deletedCount + " broken file(s)/entries")
                .build();
    }

    private static boolean isHealthyImageBytes(byte[] data) {
        if (data == null || data.length == 0 || ImageFormat.detect(data) == null) {
            return false;
        }
        try {
            ImageFormat.decode(data);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private ImagePlanTaskResult buildCancelled(long start,
                                               int processed,
                                               int deleted,
                                               int skipped,
                                               int errors,
                                               long bytesDelta,
                                               String samplePath,
                                               String sampleError) {
        return ImagePlanTaskResult.builder(this, ImagePlanTaskResult.Status.CANCELLED)
                .processedCount(processed)
                .changedCount(deleted)
                .skippedCount(skipped)
                .errorCount(errors)
                .bytesDelta(bytesDelta)
                .samplePath(samplePath)
                .sampleError(sampleError)
                .suggestDownloadImages(deleted > 0)
                .elapsedMillis(System.currentTimeMillis() - start)
                .build();
    }
}
