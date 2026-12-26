package org.mage.plugins.card.images.storage;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Images: unit tests for FolderImageStorage, ImageStorageType, and ImageStorage fallback rules
 * <p>
 * Covers:
 * - path naming compatibility with CardImageUtils (cards, tokens, split, CON -> COX, special chars)
 * - atomic write, format replacement, and delete without leftover .tmp files
 * - corrupt .webp and zero-byte fallback to valid .jpg
 * - case-insensitive folder and extension lookup (.JPG, .jpeg, .WEBP, .PNG)
 * - fast scanSummary() mixed containers, zero-byte, and duplicate-format reporting
 *
 * @author JayDi85
 */
public class FolderImageStorageTest {

    // Real 8x8 WebP image (VP8L lossless RGB, top red / bottom blue)
    static final byte[] VALID_WEBP_BYTES = Base64.getDecoder().decode(
            "UklGRiQAAABXRUJQVlA4TBcAAAAvB8ABAA9wCpQLcd/Dd/5jCfMf0f+ABwA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-folder-storage-test");
    }

    @After
    public void tearDown() throws Exception {
        deleteRecursively(tempDir);
    }

    static byte[] createSolidImageBytes(String formatName, Color color) throws IOException {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setColor(color);
            g2.fillRect(0, 0, 8, 8);
        } finally {
            g2.dispose();
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, formatName, baos));
        return baos.toByteArray();
    }

    static void deleteRecursively(Path dir) throws IOException {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        Files.walk(dir)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                        // test cleanup
                    }
                });
    }

    @Test
    public void test_PathNamingCompatibility_CardsTokensVariousArtSplitConAndSpecialChars() throws Exception {
        try (FolderImageStorage storage = new FolderImageStorage(tempDir)) {
            Assert.assertEquals(ImageStorageType.FOLDER, storage.getType());
            Assert.assertTrue(storage.supportsIncrementalWrites());
            Assert.assertFalse(storage.requiresBatchFlush());
            Assert.assertFalse(storage.isReadOnly());

            CardDownloadData basic = new CardDownloadData("Lightning Bolt", "M11", "149", false, 0);
            Assert.assertEquals(
                    tempDir.resolve("M11").resolve("Lightning Bolt.full.webp").toString(),
                    storage.resolveCardPath(basic, ImageFormat.WEBP)
            );

            CardDownloadData split = new CardDownloadData("Fire // Ice", "APC", "128", false, 0);
            Assert.assertEquals(
                    tempDir.resolve("APC").resolve("Fire - Ice.full.jpg").toString(),
                    storage.resolveCardPath(split, ImageFormat.JPG)
            );

            CardDownloadData specialChars = new CardDownloadData("Who/What:When*Where?\"<>|", "UNH", "120", false, 0);
            Assert.assertEquals(
                    tempDir.resolve("UNH").resolve("WhoWhatWhenWhere.full.webp").toString(),
                    storage.resolveCardPath(specialChars, ImageFormat.WEBP)
            );

            CardDownloadData conVariousArt = new CardDownloadData("Plains", "con", "145*", true, 0);
            Assert.assertEquals(
                    tempDir.resolve("COX").resolve("Plains.145star.full.jpg").toString(),
                    storage.resolveCardPath(conVariousArt, ImageFormat.JPG)
            );

            CardDownloadData token = new CardDownloadData("Beast", "m21", "0", false, 2);
            token.setToken(true);
            Assert.assertEquals(
                    tempDir.resolve("TOK").resolve("M21").resolve("Beast 2.full.webp").toString(),
                    storage.resolveCardPath(token, ImageFormat.WEBP)
            );
            Assert.assertEquals("TOK", ImageStorage.getContainerKey(token));
        }
    }

    @Test
    public void test_WriteReadDelete_ReplacesOtherFormatsAtomically() throws Exception {
        byte[] jpgBytes = createSolidImageBytes("jpg", Color.GREEN);
        byte[] pngBytes = createSolidImageBytes("png", Color.BLUE);

        CardDownloadData card = new CardDownloadData("Lightning Bolt", "SLD", "10", true, 0);
        CardDownloadData token = new CardDownloadData("Treasure", "SLD", "0", false, 0);
        token.setToken(true);

        try (FolderImageStorage storage = new FolderImageStorage(tempDir)) {
            Assert.assertFalse(storage.exists(card));
            Assert.assertNull(storage.findExistingFormat(card));
            Assert.assertEquals(-1L, storage.getEntrySize(card));

            // Save JPG
            storage.write(card, jpgBytes, ImageFormat.JPG);
            Assert.assertTrue(storage.exists(card));
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(card));
            Assert.assertEquals(Collections.singletonList(ImageFormat.JPG), storage.findAllExistingFormats(card));
            Assert.assertEquals(jpgBytes.length, storage.getEntrySize(card));
            Assert.assertArrayEquals(jpgBytes, storage.readBytes(card));

            ImageStorage.LoadedImage loadedJpg = storage.readImage(card);
            Assert.assertNotNull(loadedJpg);
            Assert.assertEquals(ImageFormat.JPG, loadedJpg.getFormat());
            Assert.assertEquals(8, loadedJpg.getImage().getWidth());

            // Overwrite with WEBP: old JPG must be removed cleanly
            storage.write(card, VALID_WEBP_BYTES, ImageFormat.WEBP);
            Assert.assertEquals(ImageFormat.WEBP, storage.findExistingFormat(card));
            Assert.assertEquals(Collections.singletonList(ImageFormat.WEBP), storage.findAllExistingFormats(card));
            Assert.assertNull("Old JPG must be deleted after WEBP write", storage.readBytes(card, ImageFormat.JPG));
            Assert.assertArrayEquals(VALID_WEBP_BYTES, storage.readBytes(card));
            Assert.assertFalse(Files.exists(tempDir.resolve("SLD").resolve("Lightning Bolt.10.full.jpg")));

            // Write token as PNG
            storage.write(token, pngBytes, ImageFormat.PNG);
            Assert.assertTrue(storage.exists(token));
            Assert.assertEquals(ImageFormat.PNG, storage.findExistingFormat(token));
            Assert.assertArrayEquals(pngBytes, storage.readBytes(token));
            Assert.assertEquals(new LinkedHashSet<>(Arrays.asList("SLD", "TOK")), storage.listContainerKeys());

            // Delete specific format vs all formats
            Assert.assertFalse(storage.delete(card, ImageFormat.JPG));
            Assert.assertTrue(storage.exists(card));
            Assert.assertTrue(storage.delete(card, ImageFormat.WEBP));
            Assert.assertFalse(storage.exists(card));
            Assert.assertTrue(storage.delete(token));
            Assert.assertFalse(storage.exists(token));

            // No leftover .tmp files
            long tmpFiles = Files.walk(tempDir)
                    .filter(p -> p.getFileName().toString().endsWith(".tmp"))
                    .count();
            Assert.assertEquals(0L, tmpFiles);
        }
    }

    @Test
    public void test_CorruptWebpAndZeroByteFile_FallsBackToValidJpg() throws Exception {
        byte[] validJpg = createSolidImageBytes("jpg", Color.GREEN);
        CardDownloadData cardCorruptWebp = new CardDownloadData("Counterspell", "SLD", "1", false, 0);
        CardDownloadData cardZeroWebp = new CardDownloadData("Brainstorm", "SLD", "2", false, 0);
        CardDownloadData cardZeroOnly = new CardDownloadData("Dark Ritual", "SLD", "3", false, 0);

        Path setDir = tempDir.resolve("SLD");
        Files.createDirectories(setDir);
        // Corrupt non-zero .webp + valid .jpg
        Files.write(setDir.resolve("Counterspell.full.webp"), "<html>502 Bad Gateway</html>".getBytes(StandardCharsets.UTF_8));
        Files.write(setDir.resolve("Counterspell.full.jpg"), validJpg);
        // Zero-byte .webp + valid .jpg
        Files.write(setDir.resolve("Brainstorm.full.webp"), new byte[0]);
        Files.write(setDir.resolve("Brainstorm.full.jpg"), validJpg);
        // Zero-byte .webp alone
        Files.write(setDir.resolve("Dark Ritual.full.webp"), new byte[0]);

        try (FolderImageStorage storage = new FolderImageStorage(tempDir)) {
            // Corrupt .webp falls back cleanly to valid .jpg during readImage
            ImageStorage.LoadedImage loaded = storage.readImage(cardCorruptWebp);
            Assert.assertNotNull("Must fall back from corrupt WEBP to valid JPG", loaded);
            Assert.assertEquals(ImageFormat.JPG, loaded.getFormat());
            Assert.assertTrue(loaded.getResolvedPath().endsWith("Counterspell.full.jpg"));

            // Zero-byte .webp is skipped by exists/findExistingFormat so valid .jpg wins
            Assert.assertTrue(storage.exists(cardZeroWebp));
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(cardZeroWebp));
            ImageStorage.LoadedImage loadedZeroFallback = storage.readImage(cardZeroWebp);
            Assert.assertNotNull(loadedZeroFallback);
            Assert.assertEquals(ImageFormat.JPG, loadedZeroFallback.getFormat());

            // Zero-byte file alone is treated as missing
            Assert.assertFalse(storage.exists(cardZeroOnly));
            Assert.assertNull(storage.findExistingFormat(cardZeroOnly));
            Assert.assertNull(storage.readImage(cardZeroOnly));
        }
    }

    @Test
    public void test_CaseInsensitiveFolderAndExtensionLookup() throws Exception {
        byte[] jpgBytes = createSolidImageBytes("jpg", Color.BLUE);
        Path lowerSetDir = tempDir.resolve("sld");
        Files.createDirectories(lowerSetDir);
        Files.write(lowerSetDir.resolve("Lightning Bolt.full.JPG"), jpgBytes);
        Files.write(lowerSetDir.resolve("Counterspell.full.jpeg"), jpgBytes);

        CardDownloadData bolt = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        CardDownloadData cs = new CardDownloadData("Counterspell", "SLD", "2", false, 0);

        try (FolderImageStorage storage = new FolderImageStorage(tempDir)) {
            Assert.assertTrue(storage.exists(bolt));
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(bolt));
            Assert.assertNotNull(storage.readImage(bolt));

            Assert.assertTrue(storage.exists(cs));
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(cs));
            Assert.assertTrue(storage.resolveExistingPath(cs).endsWith("Counterspell.full.jpeg"));

            // Overwriting with WEBP removes the old uppercase .JPG variant too
            storage.write(bolt, VALID_WEBP_BYTES, ImageFormat.WEBP);
            Assert.assertEquals(ImageFormat.WEBP, storage.findExistingFormat(bolt));
            Assert.assertEquals(Collections.singletonList(ImageFormat.WEBP), storage.findAllExistingFormats(bolt));
            Assert.assertFalse(Files.exists(lowerSetDir.resolve("Lightning Bolt.full.JPG")));
        }
    }

    @Test
    public void test_ScanSummary_DetectsMixedContainersZeroByteAndDuplicates() throws Exception {
        byte[] jpgBytes = createSolidImageBytes("jpg", Color.RED);
        byte[] pngBytes = createSolidImageBytes("png", Color.YELLOW);

        // Utility folders (must NOT be counted as set folders)
        Files.createDirectories(tempDir.resolve("downloading"));
        Files.createDirectories(tempDir.resolve("symbols"));
        Files.createDirectories(tempDir.resolve("sets"));
        Files.createDirectories(tempDir.resolve("default"));
        Files.write(tempDir.resolve("downloading").resolve("last-download.log"), new byte[0]);

        // Set folder SLD with 1 WEBP, 1 duplicate (WEBP + JPG), 1 zero-byte file
        Path sld = tempDir.resolve("SLD");
        Files.createDirectories(sld);
        Files.write(sld.resolve("Card A.full.webp"), VALID_WEBP_BYTES);
        Files.write(sld.resolve("Card B.full.webp"), VALID_WEBP_BYTES);
        Files.write(sld.resolve("Card B.full.jpg"), jpgBytes);
        Files.write(sld.resolve("Broken.full.jpg"), new byte[0]);

        // Token folder TOK/M21 with 1 PNG
        Path tokM21 = tempDir.resolve("TOK").resolve("M21");
        Files.createDirectories(tokM21);
        Files.write(tokM21.resolve("Beast.full.png"), pngBytes);

        // Mixed container: one top-level set ZIP plus one ignored .thumb.zip
        Files.write(tempDir.resolve("OLD.zip"), new byte[]{1, 2, 3, 4});
        Files.write(tempDir.resolve("OLD.thumb.zip"), new byte[]{1, 2, 3, 4});

        try (FolderImageStorage storage = new FolderImageStorage(tempDir)) {
            ImageStorageScanResult scan = storage.scanSummary();
            Assert.assertTrue(scan.isRootExists());
            Assert.assertEquals(ImageStorageType.FOLDER, scan.getStorageType());
            Assert.assertEquals(2, scan.getSetFoldersCount()); // SLD + TOK
            Assert.assertEquals(1, scan.getSetZipArchivesCount()); // OLD.zip (OLD.thumb.zip ignored)
            Assert.assertTrue(scan.hasMixedContainers());
            Assert.assertTrue(scan.hasProblems());
            Assert.assertEquals(4, scan.getTotalImageFiles());
            Assert.assertEquals(2, scan.getWebpCount());
            Assert.assertEquals(1, scan.getJpgCount());
            Assert.assertEquals(1, scan.getPngCount());
            Assert.assertEquals(1, scan.getZeroByteEntriesCount());
            Assert.assertEquals(1, scan.getDuplicateFormatCardsCount());
            Assert.assertEquals(0, scan.getBrokenArchivesCount());
            Assert.assertTrue(scan.getTotalBytes() > 0);
            Assert.assertNotNull(scan.getSampleZeroBytePath());
            Assert.assertTrue(scan.getSampleZeroBytePath().endsWith("Broken.full.jpg"));
            Assert.assertNotNull(scan.getSampleDuplicatePath());
            Assert.assertTrue(scan.getSampleDuplicatePath().contains("Card B.full."));
        }
    }

    @Test
    public void test_CheckWritableAndStorageTypeParsing() throws Exception {
        try (FolderImageStorage storage = new FolderImageStorage(tempDir)) {
            Assert.assertNull("Writable temp directory must return null", storage.checkWritable());
        }

        // Negative: regular file instead of directory
        Path fileInsteadOfDir = tempDir.resolve("not-a-dir");
        Files.write(fileInsteadOfDir, new byte[]{1});
        try (FolderImageStorage unwritable = new FolderImageStorage(fileInsteadOfDir)) {
            String err = unwritable.checkWritable();
            Assert.assertNotNull(err);
            Assert.assertTrue("Unexpected error message: " + err, err.startsWith("Images folder is not writable"));
        }

        // ImageStorageType parsing
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageType.fromCode("folder"));
        Assert.assertEquals(ImageStorageType.ZIP, ImageStorageType.fromCode(" ZIP "));
        Assert.assertNull(ImageStorageType.fromCode(null));
        Assert.assertNull(ImageStorageType.fromCode(""));
        Assert.assertNull(ImageStorageType.fromCode("unknown"));
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageType.fromCode("unknown", ImageStorageType.FOLDER));
        Assert.assertEquals(ImageStorageType.ZIP, ImageStorageType.fromSaveToZipFlag(true));
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageType.fromSaveToZipFlag(false));
        Assert.assertTrue(ImageStorageType.ZIP.isZip());
        Assert.assertFalse(ImageStorageType.FOLDER.isZip());
    }

    @Test
    public void test_ConcurrentFormatSwapReads_NeverReturnNullBetweenJpgAndWebp() throws Exception {
        // User scenario: while a player renders a card in a game, a background re-download replaces
        // that same card's file (.jpg <-> .webp) in a set folder. Readers must refresh stale directory
        // indexes cleanly and never observe a transient null during format replacement.
        byte[] jpgBytes = createSolidImageBytes("jpg", Color.ORANGE);
        CardDownloadData hotCard = new CardDownloadData("Hot Swap Card", "TS1", "1", false, 0);

        try (FolderImageStorage storage = new FolderImageStorage(tempDir)) {
            storage.write(hotCard, jpgBytes, ImageFormat.JPG);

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
                        } catch (Throwable e) {
                            errors.add(e);
                            return;
                        }
                    }
                }, "folder-format-swap-reader-" + r);
                t.start();
                readers.add(t);
            }

            try {
                for (int i = 0; i < 80 && errors.isEmpty(); i++) {
                    if (i % 2 == 0) {
                        storage.write(hotCard, VALID_WEBP_BYTES, ImageFormat.WEBP);
                    } else {
                        storage.write(hotCard, jpgBytes, ImageFormat.JPG);
                    }
                }
            } finally {
                stop.set(true);
                for (Thread t : readers) {
                    t.join(5000);
                }
            }

            Assert.assertTrue("Concurrent folder format-swap readers must see zero null gaps: " + errors, errors.isEmpty());
            Assert.assertNotNull(storage.readImage(hotCard));
        }
    }
}
