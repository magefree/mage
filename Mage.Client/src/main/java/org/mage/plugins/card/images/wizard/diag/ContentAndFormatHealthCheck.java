package org.mage.plugins.card.images.wizard.diag;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.CleanDuplicatesPlanTask;
import org.mage.plugins.card.images.wizard.plans.DeleteBrokenFilesPlanTask;
import org.mage.plugins.card.images.wizard.plans.FixWrongExtensionPlanTask;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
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
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Images: deep health check detecting mismatched image extensions and unreadable/corrupt image content
 * <p>
 * Runs only in DEEP_MAGIC or DEEP_FULL_DECODE mode:
 * - DEEP_MAGIC: reads only image header bytes (fast) to catch real JPEG/PNG saved under .webp or HTML error stubs
 * - DEEP_FULL_DECODE: decodes every image via ImageFormat.decode to catch truncated or damaged streams
 * <p>
 * Emits up to three findings:
 * - FixWrongExtensionPlanTask for valid images with wrong extension (renamed locally, zero network traffic)
 * - DeleteBrokenFilesPlanTask for truly corrupt/unreadable payloads (with Download Images handoff hint)
 * - non-destructive WARNING for locked/inaccessible files or archives (never queued for deletion)
 *
 * @author JayDi85
 */
public final class ContentAndFormatHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID_WRONG_EXTENSION = "content-wrong-extension";
    public static final String CHECK_ID_CORRUPT_CONTENT = "content-corrupt-image";
    public static final String CHECK_ID_UNREADABLE = "content-unreadable-locked";
    private static final Logger LOGGER = Logger.getLogger(ContentAndFormatHealthCheck.class);
    private static final int HEADER_READ_BYTES = 32;
    private static final int STREAM_BUFFER_SIZE = 32 * 1024;

    @Override
    public String getId() {
        return "content-and-format";
    }

    @Override
    public String getCategory() {
        return "Image Content & Format";
    }

    @Override
    public boolean isDeepCheck() {
        return true;
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        if (mode == null || !mode.isDeep()) {
            return Collections.emptyList();
        }
        Path root = snapshot.getRootPath();
        if (!Files.isDirectory(root)) {
            return Collections.emptyList();
        }

        boolean fullDecode = mode.isFullDecode();
        ImageStorageType storageType = snapshot.getConfiguredStorageType();

        List<Path> mismatchedFiles = new ArrayList<>();
        List<Path> corruptFiles = new ArrayList<>();
        Map<Path, Set<String>> mismatchedZipEntries = new LinkedHashMap<>();
        Map<Path, Set<String>> corruptZipEntries = new LinkedHashMap<>();
        int mismatchedCount = 0;
        int corruptCount = 0;
        int unreadableCount = 0;
        String sampleMismatch = null;
        String sampleCorrupt = null;
        String sampleUnreadable = null;

        if (storageType == ImageStorageType.ZIP) {
            List<Path> archives = CleanDuplicatesPlanTask.collectRootZipArchives(root);
            for (Path archive : archives) {
                if (cancelCheck.getAsBoolean()) {
                    break;
                }
                try (ZipFile zf = new ZipFile(archive.toFile())) {
                    Enumeration<? extends ZipEntry> en = zf.entries();
                    while (en.hasMoreElements()) {
                        if (cancelCheck.getAsBoolean()) {
                            break;
                        }
                        ZipEntry entry = en.nextElement();
                        if (entry.isDirectory() || entry.getSize() <= 0L) {
                            continue;
                        }
                        String name = entry.getName();
                        ImageFormat declared = ImageFormat.fromExtension(name);
                        if (declared == null) {
                            continue;
                        }
                        InspectionOutcome outcome = inspectZipEntry(zf, entry, declared, fullDecode);
                        if (outcome == InspectionOutcome.CORRUPT) {
                            corruptZipEntries.computeIfAbsent(archive.toAbsolutePath().normalize(), k -> new LinkedHashSet<>()).add(name);
                            corruptCount++;
                            if (sampleCorrupt == null) {
                                sampleCorrupt = archive + "!" + name;
                            }
                        } else if (outcome == InspectionOutcome.WRONG_EXTENSION) {
                            mismatchedZipEntries.computeIfAbsent(archive.toAbsolutePath().normalize(), k -> new LinkedHashSet<>()).add(name);
                            mismatchedCount++;
                            if (sampleMismatch == null) {
                                sampleMismatch = archive + "!" + name;
                            }
                        } else if (outcome == InspectionOutcome.UNREADABLE) {
                            unreadableCount++;
                            if (sampleUnreadable == null) {
                                sampleUnreadable = archive + "!" + name;
                            }
                        }
                    }
                } catch (ZipException e) {
                    // Structurally broken archives are already handled by ZeroByteAndBrokenArchivesHealthCheck
                    LOGGER.debug("Images deep check: skipping broken archive " + archive + " - " + e.getMessage());
                } catch (IOException e) {
                    unreadableCount++;
                    if (sampleUnreadable == null) {
                        sampleUnreadable = archive.toString();
                    }
                    LOGGER.warn("Images deep check: skipping unreadable/locked archive " + archive + " - " + e.getMessage());
                }
            }
        } else {
            List<Path> dirs = CleanDuplicatesPlanTask.collectFolderImageDirs(root);
            for (Path dir : dirs) {
                if (cancelCheck.getAsBoolean()) {
                    break;
                }
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                    for (Path file : stream) {
                        if (cancelCheck.getAsBoolean()) {
                            break;
                        }
                        if (!Files.isRegularFile(file)) {
                            continue;
                        }
                        ImageFormat declared = ImageFormat.fromExtension(file.getFileName().toString());
                        if (declared == null) {
                            continue;
                        }
                        try {
                            if (Files.size(file) <= 0L) {
                                continue;
                            }
                        } catch (IOException e) {
                            unreadableCount++;
                            if (sampleUnreadable == null) {
                                sampleUnreadable = file.toString();
                            }
                            LOGGER.warn("Images deep check: can't stat file " + file + " - " + e.getMessage());
                            continue;
                        }
                        InspectionOutcome outcome = inspectFile(file, declared, fullDecode);
                        if (outcome == InspectionOutcome.CORRUPT) {
                            corruptFiles.add(file.toAbsolutePath().normalize());
                            corruptCount++;
                            if (sampleCorrupt == null) {
                                sampleCorrupt = file.toString();
                            }
                        } else if (outcome == InspectionOutcome.WRONG_EXTENSION) {
                            mismatchedFiles.add(file.toAbsolutePath().normalize());
                            mismatchedCount++;
                            if (sampleMismatch == null) {
                                sampleMismatch = file.toString();
                            }
                        } else if (outcome == InspectionOutcome.UNREADABLE) {
                            unreadableCount++;
                            if (sampleUnreadable == null) {
                                sampleUnreadable = file.toString();
                            }
                        }
                    }
                } catch (IOException e) {
                    unreadableCount++;
                    if (sampleUnreadable == null) {
                        sampleUnreadable = dir.toString();
                    }
                    LOGGER.warn("Images deep check: can't read folder " + dir + " - " + e.getMessage());
                }
            }
        }

        List<ImageHealthIssue> issues = new ArrayList<>();
        if (corruptCount > 0) {
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID_CORRUPT_CONTENT,
                            getCategory(),
                            ImageHealthSeverity.ERROR,
                            "Found " + corruptCount + " corrupt or unreadable card image(s)"
                    )
                    .details("These image files contain invalid data (such as HTML error pages or truncated downloads) "
                            + "and cannot be rendered. Removing them lets Download Images fetch fresh copies.")
                    .impactText(corruptCount + " corrupt image(s)")
                    .affectedCount(corruptCount)
                    .samplePath(sampleCorrupt)
                    .fixTask(new DeleteBrokenFilesPlanTask(root, false, corruptFiles, corruptZipEntries, corruptCount))
                    .fixSelectedByDefault(true)
                    .plannedActionText("Remove corrupt image(s)")
                    .suggestsDownloadImages(true)
                    .build());
        }

        if (mismatchedCount > 0) {
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID_WRONG_EXTENSION,
                            getCategory(),
                            ImageHealthSeverity.WARNING,
                            "Found " + mismatchedCount + " valid image(s) saved under the wrong file extension"
                    )
                    .details("Real image format does not match the filename extension (for example, JPEG bytes saved as .webp). "
                            + "XMage can rename them locally with zero re-downloads.")
                    .impactText(mismatchedCount + " mismatched file(s)")
                    .affectedCount(mismatchedCount)
                    .samplePath(sampleMismatch)
                    .fixTask(new FixWrongExtensionPlanTask(root, storageType, mismatchedFiles, mismatchedZipEntries, mismatchedCount))
                    .fixSelectedByDefault(true)
                    .plannedActionText("Rename to real format (offline)")
                    .build());
        }

        if (unreadableCount > 0) {
            issues.add(ImageHealthIssue.builder(
                            CHECK_ID_UNREADABLE,
                            getCategory(),
                            ImageHealthSeverity.WARNING,
                            "Could not read " + unreadableCount + " locked or inaccessible image file(s)/archive(s)"
                    )
                    .details("These files could not be opened for inspection (for example, opened in another program or blocked by permissions). "
                            + "XMage will NOT delete locked or unreadable files. Close external programs and re-scan.")
                    .impactText(unreadableCount + " locked item(s)")
                    .affectedCount(unreadableCount)
                    .samplePath(sampleUnreadable)
                    .plannedActionText("Close external programs and re-scan")
                    .build());
        }

        return issues;
    }

    private enum InspectionOutcome {
        OK,
        WRONG_EXTENSION,
        CORRUPT,
        UNREADABLE
    }

    private static InspectionOutcome inspectFile(Path file, ImageFormat declared, boolean fullDecode) {
        byte[] data;
        try {
            if (fullDecode) {
                data = Files.readAllBytes(file);
            } else {
                try (InputStream in = Files.newInputStream(file)) {
                    data = readHeader(in);
                }
            }
        } catch (IOException e) {
            // Never mistake an OS read lock / permission error for a corrupt image file
            LOGGER.warn("Images deep check: skipping locked/unreadable file " + file + " - " + e.getMessage());
            return InspectionOutcome.UNREADABLE;
        }
        return evaluateBytes(data, declared, fullDecode);
    }

    private static InspectionOutcome inspectZipEntry(ZipFile zf, ZipEntry entry, ImageFormat declared, boolean fullDecode) {
        byte[] data;
        try (InputStream in = zf.getInputStream(entry)) {
            data = fullDecode ? readAll(in) : readHeader(in);
        } catch (ZipException | EOFException e) {
            return InspectionOutcome.CORRUPT;
        } catch (IOException e) {
            LOGGER.warn("Images deep check: skipping unreadable ZIP entry " + entry.getName() + " - " + e.getMessage());
            return InspectionOutcome.UNREADABLE;
        }
        return evaluateBytes(data, declared, fullDecode);
    }

    private static InspectionOutcome evaluateBytes(byte[] data, ImageFormat declared, boolean fullDecode) {
        ImageFormat real = ImageFormat.detect(data);
        if (real == null) {
            return InspectionOutcome.CORRUPT;
        }
        if (fullDecode) {
            try {
                ImageFormat.decode(data);
            } catch (IOException e) {
                return InspectionOutcome.CORRUPT;
            }
        }
        return real == declared ? InspectionOutcome.OK : InspectionOutcome.WRONG_EXTENSION;
    }

    private static byte[] readHeader(InputStream in) throws IOException {
        byte[] buf = new byte[HEADER_READ_BYTES];
        int offset = 0;
        while (offset < buf.length) {
            int n = in.read(buf, offset, buf.length - offset);
            if (n == -1) {
                break;
            }
            offset += n;
        }
        if (offset == buf.length) {
            return buf;
        }
        byte[] exact = new byte[offset];
        System.arraycopy(buf, 0, exact, 0, offset);
        return exact;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(STREAM_BUFFER_SIZE);
        byte[] buf = new byte[STREAM_BUFFER_SIZE];
        int n;
        while ((n = in.read(buf)) != -1) {
            baos.write(buf, 0, n);
        }
        return baos.toByteArray();
    }
}
