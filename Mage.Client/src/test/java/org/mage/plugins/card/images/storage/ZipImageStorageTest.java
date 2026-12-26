package org.mage.plugins.card.images.storage;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;

import java.awt.Color;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Images: unit tests for ZipImageStorage
 * <p>
 * Covers:
 * - fast ZipFile central-directory indexing and ZipEntry.STORED commits
 * - staged read-your-writes before flushSet() and TOK.zip token storage
 * - format replacement and empty-archive cleanup on delete (no Java 8 0-entry ZipException)
 * - corrupt .webp and zero-byte entry fallback to valid .jpg
 * - case-insensitive .zip names and entry extensions
 * - scanSummary() reporting and corrupted-entry recovery during flush
 * - concurrent reads during writes and archive flushes with zero errors
 *
 * @author JayDi85
 */
public class ZipImageStorageTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-zip-storage-test");
    }

    @After
    public void tearDown() throws Exception {
        FolderImageStorageTest.deleteRecursively(tempDir);
    }

    @Test
    public void test_WriteStageFlushAndRead_UsesStoredZipEntriesAndTokensArchive() throws Exception {
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.GREEN);
        byte[] webpBytes = FolderImageStorageTest.VALID_WEBP_BYTES;

        CardDownloadData card = new CardDownloadData("Lightning Bolt", "SLD", "10", true, 0);
        CardDownloadData conCard = new CardDownloadData("Plains", "CON", "145*", true, 0);
        CardDownloadData token = new CardDownloadData("Beast", "M21", "0", false, 2);
        token.setToken(true);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            Assert.assertEquals(ImageStorageType.ZIP, storage.getType());
            Assert.assertFalse(storage.supportsIncrementalWrites());
            Assert.assertTrue(storage.requiresBatchFlush());

            storage.write(card, webpBytes, ImageFormat.WEBP);
            storage.write(conCard, jpgBytes, ImageFormat.JPG);
            storage.write(token, webpBytes, ImageFormat.WEBP);

            // Immediate read-your-writes BEFORE flushSet (served from staging)
            Assert.assertTrue(storage.exists(card));
            Assert.assertEquals(ImageFormat.WEBP, storage.findExistingFormat(card));
            Assert.assertArrayEquals(webpBytes, storage.readBytes(card));
            Assert.assertTrue(storage.exists(token));
            Assert.assertFalse("Archive must not exist until flushed", Files.exists(tempDir.resolve("SLD.zip")));

            // Flush single set first
            storage.flushSet("SLD");
            Assert.assertTrue(Files.exists(tempDir.resolve("SLD.zip")));
            Assert.assertFalse(Files.exists(tempDir.resolve("TOK.zip")));

            // Flush remaining sets
            storage.flush();
            Assert.assertTrue(Files.exists(tempDir.resolve("COX.zip")));
            Assert.assertTrue(Files.exists(tempDir.resolve("TOK.zip")));
        }

        // Verify all entries are stored uncompressed (ZipEntry.STORED) and staging cleaned up
        assertAllEntriesStored(tempDir.resolve("SLD.zip"), Collections.singletonList("SLD/Lightning Bolt.10.full.webp"));
        assertAllEntriesStored(tempDir.resolve("COX.zip"), Collections.singletonList("COX/Plains.145star.full.jpg"));
        assertAllEntriesStored(tempDir.resolve("TOK.zip"), Collections.singletonList("M21/Beast 2.full.webp"));
        assertNoTempFiles(tempDir);

        // Fresh storage instance reads committed archives directly via ZipFile index
        try (ZipImageStorage reopened = new ZipImageStorage(tempDir)) {
            Assert.assertEquals(new LinkedHashSet<>(Arrays.asList("COX", "SLD", "TOK")), reopened.listContainerKeys());
            Assert.assertTrue(reopened.exists(card));
            Assert.assertTrue(reopened.exists(conCard));
            Assert.assertTrue(reopened.exists(token));
            Assert.assertArrayEquals(webpBytes, reopened.readBytes(card));
            Assert.assertArrayEquals(jpgBytes, reopened.readBytes(conCard));
            Assert.assertArrayEquals(webpBytes, reopened.readBytes(token));

            ImageStorage.LoadedImage loaded = reopened.readImage(card);
            Assert.assertNotNull(loaded);
            Assert.assertEquals(ImageFormat.WEBP, loaded.getFormat());
            Assert.assertEquals(8, loaded.getImage().getWidth());
        }
    }

    @Test
    public void test_ReplaceOtherFormatAndDelete_CleansUpEmptyArchive() throws Exception {
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.BLUE);
        byte[] webpBytes = FolderImageStorageTest.VALID_WEBP_BYTES;

        CardDownloadData card1 = new CardDownloadData("Card One", "SLD", "1", false, 0);
        CardDownloadData card2 = new CardDownloadData("Card Two", "SLD", "2", false, 0);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            storage.write(card1, jpgBytes, ImageFormat.JPG);
            storage.write(card2, jpgBytes, ImageFormat.JPG);
            storage.flush();

            // Replace card1 JPG with WEBP -> old JPG must disappear on flush while card2 stays intact
            storage.write(card1, webpBytes, ImageFormat.WEBP);
            Assert.assertEquals(ImageFormat.WEBP, storage.findExistingFormat(card1));
            Assert.assertNull(storage.readBytes(card1, ImageFormat.JPG));
            storage.flushSet("SLD");

            assertAllEntriesStored(tempDir.resolve("SLD.zip"),
                    Arrays.asList("SLD/Card One.full.webp", "SLD/Card Two.full.jpg"));

            // Delete card1 and card2 -> flushing an empty archive deletes SLD.zip cleanly (no 0-entry ZipException)
            Assert.assertTrue(storage.delete(card1, ImageFormat.WEBP));
            Assert.assertFalse(storage.exists(card1));
            Assert.assertTrue(storage.exists(card2));
            Assert.assertTrue(storage.delete(card2));
            Assert.assertFalse(storage.exists(card2));

            storage.flushSet("SLD");
            Assert.assertFalse("Empty archive must be deleted after removing all entries",
                    Files.exists(tempDir.resolve("SLD.zip")));
        }
        assertNoTempFiles(tempDir);
    }

    @Test
    public void test_CorruptWebpAndZeroByteEntry_FallsBackToValidJpg() throws Exception {
        byte[] validJpg = FolderImageStorageTest.createSolidImageBytes("jpg", Color.GREEN);
        Path zipPath = tempDir.resolve("SLD.zip");

        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            writeRawZipEntry(zos, "SLD/Counterspell.full.webp", "<html>404</html>".getBytes(StandardCharsets.UTF_8));
            writeRawZipEntry(zos, "SLD/Counterspell.full.jpg", validJpg);
            writeRawZipEntry(zos, "SLD/Brainstorm.full.webp", new byte[0]);
            writeRawZipEntry(zos, "SLD/Brainstorm.full.jpg", validJpg);
            writeRawZipEntry(zos, "SLD/Dark Ritual.full.webp", new byte[0]);
        }

        CardDownloadData corruptWebp = new CardDownloadData("Counterspell", "SLD", "1", false, 0);
        CardDownloadData zeroWebp = new CardDownloadData("Brainstorm", "SLD", "2", false, 0);
        CardDownloadData zeroOnly = new CardDownloadData("Dark Ritual", "SLD", "3", false, 0);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            // Corrupt WEBP falls back to valid JPG
            ImageStorage.LoadedImage loaded = storage.readImage(corruptWebp);
            Assert.assertNotNull("Must fall back from corrupt WEBP to valid JPG inside ZIP", loaded);
            Assert.assertEquals(ImageFormat.JPG, loaded.getFormat());
            Assert.assertTrue(loaded.getResolvedPath().endsWith("Counterspell.full.jpg"));

            // Zero-byte WEBP is ignored in favor of valid JPG
            Assert.assertTrue(storage.exists(zeroWebp));
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(zeroWebp));

            // Zero-byte WEBP alone counts as missing
            Assert.assertFalse(storage.exists(zeroOnly));
            Assert.assertNull(storage.readImage(zeroOnly));

            // Deleting only WEBP duplicate leaves valid JPG intact
            Assert.assertTrue(storage.delete(corruptWebp, ImageFormat.WEBP));
            storage.flushSet("SLD");
            Assert.assertEquals(Collections.singletonList(ImageFormat.JPG), storage.findAllExistingFormats(corruptWebp));
            Assert.assertNotNull(storage.readImage(corruptWebp));
        }
    }

    @Test
    public void test_CaseInsensitiveZipNameAndEntryExtensions() throws Exception {
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.RED);
        Path lowerZip = tempDir.resolve("sld.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(lowerZip))) {
            writeRawZipEntry(zos, "sld/Lightning Bolt.full.JPG", jpgBytes);
            writeRawZipEntry(zos, "SLD/Counterspell.full.jpeg", jpgBytes);
        }

        CardDownloadData bolt = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        CardDownloadData cs = new CardDownloadData("Counterspell", "SLD", "2", false, 0);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            Assert.assertTrue(storage.exists(bolt));
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(bolt));
            Assert.assertNotNull(storage.readImage(bolt));

            Assert.assertTrue(storage.exists(cs));
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(cs));
            Assert.assertTrue(storage.resolveExistingPath(cs).endsWith("Counterspell.full.jpeg"));

            // Overwriting with WEBP replaces uppercase .JPG inside the existing sld.zip without duplicate archives
            storage.write(bolt, FolderImageStorageTest.VALID_WEBP_BYTES, ImageFormat.WEBP);
            storage.flushSet("SLD");

            Assert.assertEquals(ImageFormat.WEBP, storage.findExistingFormat(bolt));
            Assert.assertEquals(Collections.singletonList(ImageFormat.WEBP), storage.findAllExistingFormats(bolt));
            Assert.assertTrue(storage.exists(cs));
        }
    }

    @Test
    public void test_ScanSummary_CountsImagesZeroByteDuplicatesBrokenArchivesAndMixed() throws Exception {
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.BLUE);
        byte[] pngBytes = FolderImageStorageTest.createSolidImageBytes("png", Color.YELLOW);

        // Good ZIP with 1 WEBP, 1 duplicate (WEBP + JPG), 1 PNG, 1 zero-byte entry
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(tempDir.resolve("SLD.zip")))) {
            writeRawZipEntry(zos, "SLD/Card A.full.webp", FolderImageStorageTest.VALID_WEBP_BYTES);
            writeRawZipEntry(zos, "SLD/Card B.full.webp", FolderImageStorageTest.VALID_WEBP_BYTES);
            writeRawZipEntry(zos, "SLD/Card B.full.jpg", jpgBytes);
            writeRawZipEntry(zos, "SLD/Card C.full.png", pngBytes);
            writeRawZipEntry(zos, "SLD/Zero.full.webp", new byte[0]);
        }

        // Corrupted ZIP
        Files.write(tempDir.resolve("BROKEN.zip"), "not a real zip file".getBytes(StandardCharsets.UTF_8));
        // Ignored .thumb.zip and utility dir
        Files.write(tempDir.resolve("SLD.thumb.zip"), "ignored".getBytes(StandardCharsets.UTF_8));
        Files.createDirectories(tempDir.resolve("downloading"));
        // Mixed container: one sibling set folder
        Files.createDirectories(tempDir.resolve("M21"));

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            ImageStorageScanResult scan = storage.scanSummary();
            Assert.assertTrue(scan.isRootExists());
            Assert.assertEquals(ImageStorageType.ZIP, scan.getStorageType());
            Assert.assertEquals(1, scan.getSetFoldersCount()); // M21
            Assert.assertEquals(2, scan.getSetZipArchivesCount()); // SLD.zip + BROKEN.zip
            Assert.assertTrue(scan.hasMixedContainers());
            Assert.assertTrue(scan.hasProblems());
            Assert.assertEquals(4, scan.getTotalImageFiles());
            Assert.assertEquals(2, scan.getWebpCount());
            Assert.assertEquals(1, scan.getJpgCount());
            Assert.assertEquals(1, scan.getPngCount());
            Assert.assertEquals(1, scan.getZeroByteEntriesCount());
            Assert.assertEquals(1, scan.getDuplicateFormatCardsCount());
            Assert.assertEquals(1, scan.getBrokenArchivesCount());
            Assert.assertTrue(scan.getSampleZeroBytePath().endsWith("Zero.full.webp"));
            Assert.assertTrue(scan.getSampleDuplicatePath().contains("Card B.full."));
            Assert.assertTrue(scan.getSampleBrokenArchivePath().endsWith("BROKEN.zip"));
        }
    }

    @Test
    public void test_CorruptedExistingEntrySkippedSafelyDuringFlush() throws Exception {
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.GREEN);
        Path zipPath = tempDir.resolve("TS1.zip");

        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            writeRawZipEntry(zos, "TS1/Good Old.full.jpg", jpgBytes);
            writeRawZipEntry(zos, "TS1/Damaged Old.full.jpg", jpgBytes);
        }
        // Corrupt only the local header of Damaged Old while leaving the Central Directory readable
        damageZipEntryLocalHeader(zipPath, "TS1/Damaged Old.full.jpg");

        CardDownloadData goodOld = new CardDownloadData("Good Old", "TS1", "1", false, 0);
        CardDownloadData damagedOld = new CardDownloadData("Damaged Old", "TS1", "2", false, 0);
        CardDownloadData freshNew = new CardDownloadData("Fresh New", "TS1", "3", false, 0);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            storage.write(freshNew, FolderImageStorageTest.VALID_WEBP_BYTES, ImageFormat.WEBP);
            storage.flushSet("TS1");

            Assert.assertTrue(storage.exists(goodOld));
            Assert.assertNotNull(storage.readImage(goodOld));
            Assert.assertTrue(storage.exists(freshNew));
            Assert.assertNotNull(storage.readImage(freshNew));
            Assert.assertFalse("Corrupted entry must be skipped cleanly during rebuild", storage.exists(damagedOld));
        }
        assertNoTempFiles(tempDir);
    }

    @Test
    public void test_ConcurrentReadsDuringWritesAndFlushes_ZeroErrors() throws Exception {
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.CYAN);
        byte[] webpBytes = FolderImageStorageTest.VALID_WEBP_BYTES;

        CardDownloadData existingCard = new CardDownloadData("Existing Card", "TS1", "0", false, 0);
        CardDownloadData missingCard = new CardDownloadData("Missing Card", "TS1", "999", false, 0);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            storage.write(existingCard, jpgBytes, ImageFormat.JPG);
            storage.flushSet("TS1");

            AtomicBoolean stop = new AtomicBoolean(false);
            List<Throwable> readerErrors = Collections.synchronizedList(new ArrayList<>());
            List<Thread> readers = new ArrayList<>();
            for (int r = 0; r < 4; r++) {
                Thread t = new Thread(() -> {
                    while (!stop.get()) {
                        try {
                            byte[] existing = storage.readBytes(existingCard);
                            if (existing == null || existing.length != jpgBytes.length) {
                                throw new AssertionError("Existing card read failed during concurrent flush");
                            }
                            if (storage.exists(missingCard)) {
                                throw new AssertionError("Missing card unexpectedly existed");
                            }
                            CardDownloadData rolling = new CardDownloadData("Card 5", "TS1", "5", false, 0);
                            if (storage.exists(rolling)) {
                                byte[] rollingBytes = storage.readBytes(rolling);
                                if (rollingBytes == null || rollingBytes.length == 0) {
                                    throw new AssertionError("Rolling card existed but returned empty bytes");
                                }
                            }
                        } catch (Throwable e) {
                            readerErrors.add(e);
                            return;
                        }
                    }
                }, "zip-storage-reader-" + r);
                t.start();
                readers.add(t);
            }

            try {
                for (int batch = 0; batch < 5; batch++) {
                    for (int i = 0; i < 10; i++) {
                        int idx = batch * 10 + i;
                        CardDownloadData c = new CardDownloadData("Card " + idx, "TS1", String.valueOf(idx), false, 0);
                        storage.write(c, (idx % 2 == 0) ? webpBytes : jpgBytes, (idx % 2 == 0) ? ImageFormat.WEBP : ImageFormat.JPG);
                    }
                    storage.flushSet("TS1");
                }
            } finally {
                stop.set(true);
                for (Thread t : readers) {
                    t.join(5000);
                }
            }

            Assert.assertTrue("Concurrent readers must see zero errors: " + readerErrors, readerErrors.isEmpty());
            for (int i = 0; i < 50; i++) {
                CardDownloadData c = new CardDownloadData("Card " + i, "TS1", String.valueOf(i), false, 0);
                Assert.assertTrue("Missing card " + i, storage.exists(c));
            }
        }
        assertNoTempFiles(tempDir);
    }

    @Test
    public void test_ConcurrentFormatSwapReads_NeverReturnNullBetweenJpgAndWebp() throws Exception {
        // User scenario: while a player renders a card in a game, a background re-download replaces
        // that same card's format (.jpg <-> .webp) inside the active ZIP archive. Readers must never
        // observe a transient null between WEBP and JPG format probes.
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.ORANGE);
        byte[] webpBytes = FolderImageStorageTest.VALID_WEBP_BYTES;
        CardDownloadData hotCard = new CardDownloadData("Hot Swap Card", "TS1", "1", false, 0);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            storage.write(hotCard, jpgBytes, ImageFormat.JPG);
            storage.flushSet("TS1");

            AtomicBoolean stop = new AtomicBoolean(false);
            List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());
            List<Thread> readers = new ArrayList<>();
            for (int r = 0; r < 4; r++) {
                Thread t = new Thread(() -> {
                    while (!stop.get() && errors.isEmpty()) {
                        try {
                            ImageStorage.LoadedImage loaded = storage.readImage(hotCard);
                            if (loaded == null || loaded.getImage() == null || loaded.getImage().getWidth() <= 0) {
                                throw new AssertionError("readImage returned null during concurrent .jpg <-> .webp swap");
                            }
                            byte[] raw = storage.readBytes(hotCard);
                            if (raw == null || raw.length == 0) {
                                throw new AssertionError("readBytes returned null during concurrent .jpg <-> .webp swap");
                            }
                            if (storage.resolveExistingPath(hotCard) == null) {
                                throw new AssertionError("resolveExistingPath returned null during concurrent .jpg <-> .webp swap");
                            }
                        } catch (Throwable e) {
                            errors.add(e);
                            return;
                        }
                    }
                }, "zip-format-swap-reader-" + r);
                t.start();
                readers.add(t);
            }

            try {
                for (int i = 0; i < 60 && errors.isEmpty(); i++) {
                    if (i % 2 == 0) {
                        storage.write(hotCard, webpBytes, ImageFormat.WEBP);
                    } else {
                        storage.write(hotCard, jpgBytes, ImageFormat.JPG);
                    }
                    if (i % 10 == 9) {
                        storage.flushSet("TS1");
                    }
                }
                storage.flushSet("TS1");
            } finally {
                stop.set(true);
                for (Thread t : readers) {
                    t.join(5000);
                }
            }

            Assert.assertTrue("Concurrent format-swap readers must see zero null gaps: " + errors, errors.isEmpty());
            Assert.assertNotNull(storage.readImage(hotCard));
        }
        assertNoTempFiles(tempDir);
    }

    @Test
    public void test_LockedExistingArchiveDuringFlush_PreservesOldCardsAndDiscardsPendingCleanly() throws Exception {
        // User scenario: while downloading new cards for a set, the user has that set's .zip archive open/locked
        // in another program (e.g. 7-Zip or Windows Explorer). Saving must fail cleanly without mistaking the
        // locked archive for a corrupt one, must keep all existing cards intact, and after discarding failed
        // pending writes the user can close the external program and download again without restarting XMage.
        byte[] jpgBytes = FolderImageStorageTest.createSolidImageBytes("jpg", Color.BLUE);
        byte[] webpBytes = FolderImageStorageTest.VALID_WEBP_BYTES;

        CardDownloadData existingCard = new CardDownloadData("Existing Card", "TS1", "1", false, 0);
        CardDownloadData newCard = new CardDownloadData("New Card", "TS1", "2", false, 0);

        try (ZipImageStorage storage = new ZipImageStorage(tempDir)) {
            storage.write(existingCard, jpgBytes, ImageFormat.JPG);
            storage.flushSet("TS1");

            Path zipPath = tempDir.resolve("TS1.zip");
            Assert.assertTrue(Files.isRegularFile(zipPath));

            // Stage a new card while the user holds TS1.zip locked/unreadable in another program
            storage.write(newCard, webpBytes, ImageFormat.WEBP);
            Path stagingEntry;
            try (java.util.stream.Stream<Path> s = Files.list(tempDir.resolve("downloading"))) {
                stagingEntry = s.findFirst().orElse(null);
            }
            Assert.assertNotNull("Active staging directory must exist while writes are pending", stagingEntry);
            Assert.assertTrue("Active staging dir must be recognized so cleanup never deletes live staging files",
                    storage.isActiveStagingPath(stagingEntry));

            boolean locked = zipPath.toFile().setReadable(false, false);
            org.junit.Assume.assumeTrue("OS/user must enforce unreadable file permissions for lock simulation",
                    locked && !Files.isReadable(zipPath));
            try {
                // Flush must fail instead of treating the locked archive as corrupt and wiping Existing Card
                try {
                    storage.flushSet("TS1");
                    Assert.fail("flushSet must fail when existing archive is locked/unreadable");
                } catch (IOException expected) {
                    Assert.assertTrue("Error should hint archive may be open in another program: " + expected.getMessage(),
                            expected.getMessage().contains("another program"));
                }

                // Summary scan must NOT report a locked healthy archive as broken
                ImageStorageScanResult scan = storage.scanSummary();
                Assert.assertEquals("Locked archive must not be misclassified as broken", 0, scan.getBrokenArchivesCount());

                // Discard uncommitted staging after final flush failure (same recovery DownloadPicturesService performs)
                storage.discardPendingSet("TS1");
            } finally {
                Assert.assertTrue(zipPath.toFile().setReadable(true, false));
            }

            // User closes external viewer: original archive and Existing Card must still be 100% intact
            Assert.assertTrue("Existing card must remain intact inside TS1.zip", storage.exists(existingCard));
            Assert.assertArrayEquals(jpgBytes, storage.readBytes(existingCard));
            Assert.assertFalse("Discarded new card must report as missing until re-downloaded", storage.exists(newCard));

            // Next download after unlocking must succeed cleanly without restarting XMage
            storage.write(newCard, webpBytes, ImageFormat.WEBP);
            storage.flushSet("TS1");
            Assert.assertTrue(storage.exists(existingCard));
            Assert.assertTrue(storage.exists(newCard));
            Assert.assertArrayEquals(webpBytes, storage.readBytes(newCard));
        }
        assertNoTempFiles(tempDir);
    }

    @Test
    public void test_TransientFileLockOnMove_RetriesAndSucceedsWhenExternalProgramReleasesFile() throws Exception {
        // User scenario: Windows Explorer preview or antivirus briefly locks a destination folder/file for ~100 ms
        // right when XMage replaces an image or archive. Bounded retry backoff lets the save succeed seamlessly.
        Path srcDir = Files.createDirectories(tempDir.resolve("src"));
        Path dstDir = Files.createDirectories(tempDir.resolve("dst"));
        Path source = srcDir.resolve("temp.tmp");
        Path target = dstDir.resolve("TS1.zip");
        byte[] payload = "updated-archive-bytes".getBytes(StandardCharsets.UTF_8);
        Files.write(source, payload);

        boolean locked = dstDir.toFile().setWritable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce read-only directory permissions for lock simulation",
                locked && !Files.isWritable(dstDir));

        CountDownLatch unlocked = new CountDownLatch(1);
        Thread releaser = new Thread(() -> {
            try {
                Thread.sleep(90);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } finally {
                dstDir.toFile().setWritable(true, false);
                unlocked.countDown();
            }
        }, "test-lock-releaser");
        releaser.start();
        try {
            ImageStorage.moveReplacingWithRetry(source, target);
            Assert.assertTrue(unlocked.await(5, TimeUnit.SECONDS));
            Assert.assertTrue("Target file must exist after retry succeeded", Files.isRegularFile(target));
            Assert.assertArrayEquals(payload, Files.readAllBytes(target));
        } finally {
            dstDir.toFile().setWritable(true, false);
            releaser.join(5000);
        }
    }

    private static void writeRawZipEntry(ZipOutputStream zos, String name, byte[] bytes) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(bytes);
        zos.closeEntry();
    }

    private static void assertAllEntriesStored(Path zipPath, List<String> expectedEntries) throws IOException {
        List<String> actual = new ArrayList<>();
        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                Assert.assertEquals("Entry must use ZipEntry.STORED: " + entry.getName(),
                        ZipEntry.STORED, entry.getMethod());
                actual.add(entry.getName());
            }
        }
        Collections.sort(actual);
        List<String> expectedSorted = new ArrayList<>(expectedEntries);
        Collections.sort(expectedSorted);
        Assert.assertEquals(expectedSorted, actual);
    }

    private static void assertNoTempFiles(Path dir) throws IOException {
        List<Path> leftover = new ArrayList<>();
        Files.walk(dir)
                .filter(p -> p.getFileName().toString().endsWith(".tmp"))
                .forEach(leftover::add);
        Assert.assertTrue("Leftover temp files found: " + leftover, leftover.isEmpty());
    }

    private static void damageZipEntryLocalHeader(Path zipPath, String entryName) throws IOException {
        byte[] all = Files.readAllBytes(zipPath);
        byte[] name = entryName.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < all.length - 30 - name.length; i++) {
            if (all[i] == 0x50 && all[i + 1] == 0x4b && all[i + 2] == 3 && all[i + 3] == 4
                    && Arrays.equals(Arrays.copyOfRange(all, i + 30, i + 30 + name.length), name)) {
                try (FileChannel channel = FileChannel.open(zipPath, StandardOpenOption.WRITE)) {
                    channel.position(i).write(ByteBuffer.wrap(new byte[4]));
                }
                return;
            }
        }
        throw new IOException("ZIP local header not found for: " + entryName);
    }
}
