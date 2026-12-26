package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.wizard.plans.DeleteBrokenFilesPlanTask;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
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
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Images: quick health check detecting 0-byte image files, 0-byte ZIP entries, and structurally broken ZIP archives
 * <p>
 * Safety rules:
 * - distinguishes genuinely corrupt ZIP archives (ZipException -> auto-fix deletes archive) from
 *   healthy archives currently locked/open in another program (non-ZipException IOException -> advisory WARNING only)
 * - never flags downloading/last-download.log, downloading/scryfall_bulk_cards.jsonl, or active staging files
 *
 * @author JayDi85
 */
public final class ZeroByteAndBrokenArchivesHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "zero-byte-and-broken-archives";

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Broken Files & Archives";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        Path root = snapshot.getRootPath();
        if (!Files.isDirectory(root)) {
            return Collections.emptyList();
        }
        Path downloadLogPath = root.resolve(CardImageUtils.DOWNLOADING_FOLDER).resolve(DownloadLog.LOG_FILE_NAME);
        Path bulkFilePath = ImageCollectionUtilityFiles.getScryfallBulkStaticFile(root);
        ImageStorage activeStorage = ImageStorageManager.getActiveStorage();
        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();

        final int[] zeroFilesCount = {0};
        final String[] sampleBroken = {null};
        List<String> brokenItems = new ArrayList<>();
        List<Path> rootZips = new ArrayList<>();

        try {
            Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (cancelCheck.getAsBoolean()) {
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
                        zeroFilesCount[0]++;
                        if (sampleBroken[0] == null) {
                            sampleBroken[0] = file.toString();
                        }
                        if (brokenItems.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                            brokenItems.add(file + " [0-byte file]");
                        }
                        return FileVisitResult.CONTINUE;
                    }
                    if (root.equals(file.getParent())
                            && ImageStorage.isCardContainerZipFileName(file.getFileName().toString(), knownKeys)) {
                        rootZips.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
            return Collections.emptyList();
        }

        int brokenArchivesCount = 0;
        int zeroZipEntriesCount = 0;
        int lockedArchivesCount = 0;
        String sampleLocked = null;
        List<String> lockedItems = new ArrayList<>();

        for (Path archive : rootZips) {
            if (cancelCheck.getAsBoolean()) {
                break;
            }
            try (ZipFile zf = new ZipFile(archive.toFile())) {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry entry = en.nextElement();
                    if (!entry.isDirectory() && entry.getSize() == 0L) {
                        zeroZipEntriesCount++;
                        String entryPath = archive + "!" + entry.getName();
                        if (sampleBroken[0] == null) {
                            sampleBroken[0] = entryPath;
                        }
                        if (brokenItems.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                            brokenItems.add(entryPath + " [0-byte ZIP entry]");
                        }
                    }
                }
            } catch (ZipException e) {
                brokenArchivesCount++;
                if (sampleBroken[0] == null) {
                    sampleBroken[0] = archive.toString();
                }
                if (brokenItems.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                    brokenItems.add(archive + " [corrupt ZIP archive]");
                }
            } catch (IOException e) {
                lockedArchivesCount++;
                if (sampleLocked == null) {
                    sampleLocked = archive.toString();
                }
                if (lockedItems.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                    lockedItems.add(archive.toString());
                }
            }
        }

        List<ImageHealthIssue> issues = new ArrayList<>();
        int totalBroken = zeroFilesCount[0] + brokenArchivesCount + zeroZipEntriesCount;
        if (totalBroken > 0) {
            Collections.sort(brokenItems, String.CASE_INSENSITIVE_ORDER);
            List<String> parts = new ArrayList<>();
            if (zeroFilesCount[0] > 0) {
                parts.add(zeroFilesCount[0] + " empty 0-byte file(s)");
            }
            if (brokenArchivesCount > 0) {
                parts.add(brokenArchivesCount + " corrupt ZIP archive(s)");
            }
            if (zeroZipEntriesCount > 0) {
                parts.add(zeroZipEntriesCount + " empty 0-byte ZIP entry(ies)");
            }
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID,
                            getCategory(),
                            ImageHealthSeverity.ERROR,
                            "Found " + String.join(", ", parts)
                    )
                    .details("Broken or empty image files cannot render cards. Removing them lets Download Images fetch clean replacements.")
                    .impactText(totalBroken + " broken item(s)")
                    .affectedCount(totalBroken)
                    .samplePath(sampleBroken[0])
                    .affectedItems(brokenItems)
                    .fixTask(new DeleteBrokenFilesPlanTask(root, true, Collections.emptyList(), Collections.emptyMap(), totalBroken))
                    .fixSelectedByDefault(true)
                    .plannedActionText("Remove broken files/archives")
                    .build());
        }

        if (lockedArchivesCount > 0) {
            Collections.sort(lockedItems, String.CASE_INSENSITIVE_ORDER);
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID + "-locked",
                            getCategory(),
                            ImageHealthSeverity.WARNING,
                            "Could not inspect " + lockedArchivesCount + " locked/unreadable ZIP archive(s)"
                    )
                    .details("Archive may currently be open in another program (such as 7-Zip or Windows Explorer). "
                            + "XMage will NOT delete locked archives. Close external viewers and re-run diagnostics.")
                    .impactText(lockedArchivesCount + " locked archive(s)")
                    .affectedCount(lockedArchivesCount)
                    .samplePath(sampleLocked)
                    .affectedItems(lockedItems)
                    .plannedActionText("Close external programs and re-scan")
                    .build());
        }

        return issues;
    }
}
