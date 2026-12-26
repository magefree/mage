package org.mage.plugins.card.images.wizard.diag;

import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.wizard.plans.CleanTempFilesPlanTask;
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
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * Images: quick health check finding stray temporary (*.tmp) and outdated (*.thumb.zip) files
 * <p>
 * Safety rules:
 * - never flags downloading/scryfall_bulk_cards.jsonl (needed for downloads and future online card loading)
 * - never flags downloading/last-download.log or active ImageStorage staging files
 *
 * @author JayDi85
 */
public final class TempAndOutdatedFilesHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "temp-and-outdated-files";

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Temp & Outdated Files";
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

        final int[] count = {0};
        final long[] bytes = {0L};
        final String[] samplePath = {null};
        List<String> items = new ArrayList<>();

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
                        count[0]++;
                        bytes[0] += attrs.size();
                        if (samplePath[0] == null) {
                            samplePath[0] = file.toString();
                        }
                        if (items.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                            items.add(file.toString());
                        }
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

        if (count[0] == 0) {
            return Collections.emptyList();
        }
        Collections.sort(items, String.CASE_INSENSITIVE_ORDER);

        return Collections.singletonList(ImageHealthIssue.builder(
                        CHECK_ID,
                        getCategory(),
                        ImageHealthSeverity.WARNING,
                        "Found " + count[0] + " stray temporary or outdated file(s)"
                )
                .details("Leftover *.tmp and outdated *.thumb.zip files waste disk space. "
                        + "Scryfall bulk cache (scryfall_bulk_cards.jsonl) is always preserved.")
                .impactText("Frees " + ImageCollectionUtilityFiles.formatBytes(bytes[0]))
                .affectedCount(count[0])
                .diskImpactBytes(-bytes[0])
                .samplePath(items.isEmpty() ? samplePath[0] : items.get(0))
                .affectedItems(items)
                .fixTask(new CleanTempFilesPlanTask(root, count[0], bytes[0]))
                .fixSelectedByDefault(true)
                .plannedActionText("Delete temp/outdated files")
                .build());
    }
}
