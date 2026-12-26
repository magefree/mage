package org.mage.plugins.card.images.wizard.plans;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.EOFException;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Images: plan task that locally renames valid card images stored under a mismatched extension
 * <p>
 * Example: real JPEG bytes saved as .webp by earlier builds (without re-downloading from Scryfall).
 * <p>
 * Safety rules:
 * - verifies real format via magic bytes (ImageFormat.detect) AND full decode (ImageFormat.decode) before changing anything
 * - never touches corrupt/unreadable payloads (leaves them for DeleteBrokenFilesPlanTask)
 * - rewrites each modified ZIP archive once using ZipEntry.STORED
 *
 * @author JayDi85
 */
public final class FixWrongExtensionPlanTask implements ImagePlanTask {

    public static final String TASK_ID = "fix-wrong-extensions";
    private static final Logger LOGGER = Logger.getLogger(FixWrongExtensionPlanTask.class);

    private final Path targetRootOverride;
    private final ImageStorageType storageTypeOverride;
    private final List<Path> targetFiles;
    private final Map<Path, Set<String>> targetZipEntries;
    private final int estimatedFixCount;

    /**
     * Scan the active storage container for any valid images whose extension disagrees with magic bytes.
     */
    public FixWrongExtensionPlanTask() {
        this(null, null, null, null, 0);
    }

    /**
     * Repair only specific mismatched files/ZIP entries already identified by Deep Diagnostics.
     */
    public FixWrongExtensionPlanTask(Path targetRootOverride,
                                     ImageStorageType storageTypeOverride,
                                     List<Path> targetFiles,
                                     Map<Path, Set<String>> targetZipEntries,
                                     int estimatedFixCount) {
        this.targetRootOverride = targetRootOverride != null ? targetRootOverride.toAbsolutePath().normalize() : null;
        this.storageTypeOverride = storageTypeOverride;
        this.targetFiles = targetFiles == null ? null : Collections.unmodifiableList(new ArrayList<>(targetFiles));
        if (targetZipEntries == null) {
            this.targetZipEntries = null;
        } else {
            Map<Path, Set<String>> copy = new LinkedHashMap<>();
            for (Map.Entry<Path, Set<String>> e : targetZipEntries.entrySet()) {
                if (e.getKey() != null && e.getValue() != null && !e.getValue().isEmpty()) {
                    copy.put(e.getKey().toAbsolutePath().normalize(), new LinkedHashSet<>(e.getValue()));
                }
            }
            this.targetZipEntries = Collections.unmodifiableMap(copy);
        }
        this.estimatedFixCount = Math.max(0, estimatedFixCount);
    }

    @Override
    public String getId() {
        return TASK_ID;
    }

    @Override
    public String getTitle() {
        return "Fix mismatched file extensions";
    }

    @Override
    public String getSummaryLine() {
        if (estimatedFixCount > 0) {
            return "Rename " + estimatedFixCount + " image(s) to match their real file format (offline, no re-download)";
        }
        return "Rename valid images whose file extension does not match their real image format";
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

        if (targetFiles != null || targetZipEntries != null) {
            return executeExplicitTargets(context, start);
        }
        if (storageType == ImageStorageType.ZIP) {
            return fixAllZipArchives(context, root, start);
        }
        return fixAllFolders(context, root, start);
    }

    private ImagePlanTaskResult executeExplicitTargets(ImagePlanContext context, long start) {
        int processed = 0;
        int fixed = 0;
        int skipped = 0;
        int errors = 0;
        String samplePath = null;
        String sampleError = null;

        List<Path> files = targetFiles == null ? Collections.emptyList() : targetFiles;
        Map<Path, Set<String>> zipMap = targetZipEntries == null ? Collections.emptyMap() : targetZipEntries;
        int totalWork = files.size() + zipMap.size();

        for (Path file : files) {
            if (context.isCancelled()) {
                return buildResult(ImagePlanTaskResult.Status.CANCELLED, start, processed, fixed, skipped, errors, samplePath, sampleError);
            }
            processed++;
            context.reportProgress(processed, Math.max(processed, totalWork), file.getFileName().toString());
            try {
                Path renamed = fixSingleFolderFile(file);
                if (renamed != null) {
                    fixed++;
                    if (samplePath == null) {
                        samplePath = renamed.toString();
                    }
                } else {
                    skipped++;
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = file + " - " + e.getMessage();
                }
                LOGGER.warn("Images extension fix: failed on " + file + " - " + e.getMessage());
            }
        }

        for (Map.Entry<Path, Set<String>> e : zipMap.entrySet()) {
            if (context.isCancelled()) {
                return buildResult(ImagePlanTaskResult.Status.CANCELLED, start, processed, fixed, skipped, errors, samplePath, sampleError);
            }
            processed++;
            Path archive = e.getKey();
            context.reportProgress(processed, Math.max(processed, totalWork), archive.getFileName().toString());
            try {
                int count = fixZipArchiveEntries(archive, e.getValue());
                if (count > 0) {
                    fixed += count;
                    if (samplePath == null) {
                        samplePath = archive + "!" + e.getValue().iterator().next();
                    }
                } else {
                    skipped++;
                }
            } catch (IOException ex) {
                errors++;
                if (sampleError == null) {
                    sampleError = archive + " - " + ex.getMessage();
                }
                LOGGER.warn("Images extension fix: failed on archive " + archive + " - " + ex.getMessage());
            }
        }

        return buildResult(ImagePlanTaskResult.Status.SUCCESS, start, processed, fixed, skipped, errors, samplePath, sampleError);
    }

    private ImagePlanTaskResult fixAllFolders(ImagePlanContext context, Path root, long start) {
        List<Path> dirs = CleanDuplicatesPlanTask.collectFolderImageDirs(root);
        int processed = 0;
        int fixed = 0;
        int skipped = 0;
        int errors = 0;
        String samplePath = null;
        String sampleError = null;

        for (int i = 0; i < dirs.size(); i++) {
            if (context.isCancelled()) {
                return buildResult(ImagePlanTaskResult.Status.CANCELLED, start, processed, fixed, skipped, errors, samplePath, sampleError);
            }
            Path dir = dirs.get(i);
            context.reportProgress(i + 1, dirs.size(), dir.getFileName().toString());
            List<Path> files = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path child : stream) {
                    if (Files.isRegularFile(child) && ImageFormat.fromExtension(child.getFileName().toString()) != null) {
                        files.add(child);
                    }
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = dir + " - " + e.getMessage();
                }
                continue;
            }
            for (Path file : files) {
                if (context.isCancelled()) {
                    return buildResult(ImagePlanTaskResult.Status.CANCELLED, start, processed, fixed, skipped, errors, samplePath, sampleError);
                }
                processed++;
                try {
                    Path renamed = fixSingleFolderFile(file);
                    if (renamed != null) {
                        fixed++;
                        if (samplePath == null) {
                            samplePath = renamed.toString();
                        }
                    } else {
                        skipped++;
                    }
                } catch (IOException e) {
                    errors++;
                    if (sampleError == null) {
                        sampleError = file + " - " + e.getMessage();
                    }
                    LOGGER.warn("Images extension fix: failed on " + file + " - " + e.getMessage());
                }
            }
        }

        return buildResult(ImagePlanTaskResult.Status.SUCCESS, start, processed, fixed, skipped, errors, samplePath, sampleError);
    }

    private ImagePlanTaskResult fixAllZipArchives(ImagePlanContext context, Path root, long start) {
        List<Path> archives = CleanDuplicatesPlanTask.collectRootZipArchives(root);
        int processed = 0;
        int fixed = 0;
        int skipped = 0;
        int errors = 0;
        String samplePath = null;
        String sampleError = null;

        for (int i = 0; i < archives.size(); i++) {
            if (context.isCancelled()) {
                return buildResult(ImagePlanTaskResult.Status.CANCELLED, start, processed, fixed, skipped, errors, samplePath, sampleError);
            }
            Path archive = archives.get(i);
            processed++;
            context.reportProgress(i + 1, archives.size(), archive.getFileName().toString());
            try {
                int count = fixZipArchiveEntries(archive, null);
                if (count > 0) {
                    fixed += count;
                    if (samplePath == null) {
                        samplePath = archive.toString();
                    }
                } else {
                    skipped++;
                }
            } catch (IOException e) {
                errors++;
                if (sampleError == null) {
                    sampleError = archive + " - " + e.getMessage();
                }
                LOGGER.warn("Images extension fix: failed on archive " + archive + " - " + e.getMessage());
            }
        }

        return buildResult(ImagePlanTaskResult.Status.SUCCESS, start, processed, fixed, skipped, errors, samplePath, sampleError);
    }

    /**
     * @return new Path if file was fixed/cleaned, or null if already matching or invalid/corrupt
     */
    private static Path fixSingleFolderFile(Path file) throws IOException {
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        String fileName = file.getFileName().toString();
        ImageFormat declared = ImageFormat.fromExtension(fileName);
        String base = ImageStorage.stripKnownImageExtension(fileName);
        if (declared == null || base == null) {
            return null;
        }
        byte[] bytes = Files.readAllBytes(file);
        ImageFormat real = ImageFormat.detect(bytes);
        if (real == null || real == declared) {
            return null;
        }
        // Validate full decodability before modifying disk
        try {
            ImageFormat.decode(bytes);
        } catch (IOException invalid) {
            return null;
        }

        Path target = file.getParent().resolve(base + real.getExtension());
        if (Files.isRegularFile(target)) {
            // Read target outside corrupt-check so an OS read lock aborts safely instead of overwriting target
            byte[] targetBytes = Files.readAllBytes(target);
            boolean targetValid = false;
            if (targetBytes.length > 0 && ImageFormat.detect(targetBytes) != null) {
                try {
                    ImageFormat.decode(targetBytes);
                    targetValid = true;
                } catch (IOException corruptExisting) {
                    // Existing target is genuinely corrupt -> safe to overwrite with verified image
                }
            }
            if (targetValid) {
                // Valid copy under the real extension already exists -> remove the mismatched copy
                Files.deleteIfExists(file);
                return target;
            }
        }
        ImageStorage.moveReplacingWithRetry(file, target);
        return target;
    }

    private static int fixZipArchiveEntries(Path archive, Set<String> restrictToEntries) throws IOException {
        if (!Files.isRegularFile(archive)) {
            return 0;
        }
        Set<String> toDelete = new LinkedHashSet<>();
        Map<String, byte[]> toAdd = new LinkedHashMap<>();

        try (ZipFile zf = new ZipFile(archive.toFile())) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry entry = en.nextElement();
                if (entry.isDirectory() || entry.getSize() <= 0L) {
                    continue;
                }
                String name = entry.getName();
                if (restrictToEntries != null && !restrictToEntries.contains(name)) {
                    continue;
                }
                ImageFormat declared = ImageFormat.fromExtension(name);
                String stripped = ImageStorage.stripKnownImageExtension(name);
                if (declared == null || stripped == null) {
                    continue;
                }
                byte[] bytes = ZipArchiveRewriteHelper.readZipEntryBytes(zf, entry);
                ImageFormat real = ImageFormat.detect(bytes);
                if (real == null || real == declared) {
                    continue;
                }
                try {
                    ImageFormat.decode(bytes);
                } catch (IOException invalid) {
                    continue;
                }

                String realName = stripped + real.getExtension();
                toDelete.add(name);
                ZipEntry existingTarget = zf.getEntry(realName);
                boolean keepExisting = false;
                if (existingTarget != null && !existingTarget.isDirectory() && existingTarget.getSize() > 0L) {
                    byte[] existingBytes = null;
                    try {
                        existingBytes = ZipArchiveRewriteHelper.readZipEntryBytes(zf, existingTarget);
                    } catch (ZipException | EOFException corruptEntry) {
                        // Corrupt target entry in ZIP -> safe to overwrite with verified image
                    }
                    if (existingBytes != null && existingBytes.length > 0 && ImageFormat.detect(existingBytes) != null) {
                        try {
                            ImageFormat.decode(existingBytes);
                            keepExisting = true;
                        } catch (IOException ignored) {
                            // Corrupt target image payload -> safe to overwrite
                        }
                    }
                }
                if (!keepExisting) {
                    toAdd.put(realName, bytes);
                }
            }
        }

        if (toDelete.isEmpty()) {
            return 0;
        }
        ZipArchiveRewriteHelper.rewriteZipArchive(archive, toDelete, toAdd);
        return toDelete.size();
    }

    private ImagePlanTaskResult buildResult(ImagePlanTaskResult.Status status,
                                            long start,
                                            int processed,
                                            int fixed,
                                            int skipped,
                                            int errors,
                                            String samplePath,
                                            String sampleError) {
        return ImagePlanTaskResult.builder(this, status)
                .processedCount(processed)
                .changedCount(fixed)
                .skippedCount(skipped)
                .errorCount(errors)
                .samplePath(samplePath)
                .sampleError(sampleError)
                .elapsedMillis(System.currentTimeMillis() - start)
                .detailMessage("Fixed " + fixed + " mismatched file extension(s)")
                .build();
    }
}
