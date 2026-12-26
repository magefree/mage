package org.mage.plugins.card.images;

import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.client.util.ImageCaches;
import mage.constants.CardType;
import mage.constants.Rarity;
import mage.view.CardView;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.sources.DirectLinksForDownload;
import org.mage.plugins.card.images.storage.FolderImageStorage;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.storage.ZipImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Images: integration tests for ImageStorageManager, ImageCache, and CardImageUtils read migration
 * <p>
 * Covers:
 * - active ImageStorage caching and automatic switch on root path or folder/zip change
 * - exclusive WriteLockGuard coordination across concurrent threads
 * - ImageCache corrupt .webp fallback to valid .jpg in both folder and ZIP modes
 * - ImageCache case-insensitive extension loading (.JPG / .jpeg) in both folder and ZIP modes
 * - CardImageUtils.findMissingImagePathForCardView, findOtherFormatImagePaths, and FACE .jpg fallback
 *
 * @author JayDi85
 */
public class ImageStorageManagerTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-storage-manager-test");
        ImageStorageManager.clearActiveConfigOverrideForTests();
        ImageCaches.clearAll();
    }

    @After
    public void tearDown() throws Exception {
        ImageStorageManager.clearActiveConfigOverrideForTests();
        ImageCaches.clearAll();
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                            // test cleanup
                        }
                    });
        }
    }

    @Test
    public void test_CreateStorageAndActiveStorageSwitching() throws Exception {
        Path dir1 = tempDir.resolve("dir1");
        Path dir2 = tempDir.resolve("dir2");

        try (ImageStorage folder = ImageStorageManager.createStorage(dir1, ImageStorageType.FOLDER);
             ImageStorage zip = ImageStorageManager.createStorage(dir1, ImageStorageType.ZIP)) {
            Assert.assertTrue(folder instanceof FolderImageStorage);
            Assert.assertTrue(zip instanceof ZipImageStorage);
        }

        ImageStorageManager.setActiveConfigOverrideForTests(dir1, ImageStorageType.FOLDER);
        ImageStorage first = ImageStorageManager.getActiveStorage();
        ImageStorage same = ImageStorageManager.getActiveStorage();
        Assert.assertSame("Identical config must reuse active storage instance", first, same);
        Assert.assertEquals(ImageStorageType.FOLDER, first.getType());

        // Changing storage type switches active instance automatically
        ImageStorageManager.setActiveConfigOverrideForTests(dir1, ImageStorageType.ZIP);
        ImageStorage switchedType = ImageStorageManager.getActiveStorage();
        Assert.assertNotSame(first, switchedType);
        Assert.assertEquals(ImageStorageType.ZIP, switchedType.getType());

        // Changing root path switches active instance automatically
        ImageStorageManager.setActiveConfigOverrideForTests(dir2, ImageStorageType.ZIP);
        ImageStorage switchedDir = ImageStorageManager.getActiveStorage();
        Assert.assertNotSame(switchedType, switchedDir);
        Assert.assertEquals(dir2.toAbsolutePath().normalize(), switchedDir.getRootPath());
    }

    @Test
    public void test_WriteLockGuard_ExclusiveBetweenThreadsAndAutoReleases() throws Exception {
        Assert.assertFalse(ImageStorageManager.isWriteLocked());
        Assert.assertNull(ImageStorageManager.getActiveWriterOwner());

        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch allowRelease = new CountDownLatch(1);
        AtomicReference<Throwable> workerError = new AtomicReference<>();

        Thread holder = new Thread(() -> {
            try (ImageStorageManager.WriteLockGuard guard = ImageStorageManager.tryLockForWrite("Images Download")) {
                Assert.assertNotNull(guard);
                Assert.assertEquals("Images Download", guard.getOwnerName());
                locked.countDown();
                Assert.assertTrue(allowRelease.await(5, TimeUnit.SECONDS));
            } catch (Throwable e) {
                workerError.set(e);
            }
        }, "test-write-lock-holder");
        holder.start();

        Assert.assertTrue(locked.await(5, TimeUnit.SECONDS));
        Assert.assertTrue(ImageStorageManager.isWriteLocked());
        Assert.assertEquals("Images Download", ImageStorageManager.getActiveWriterOwner());

        // Another thread cannot acquire while held
        Assert.assertNull("Concurrent write lock must fail fast when busy",
                ImageStorageManager.tryLockForWrite("Storage Migration"));

        allowRelease.countDown();
        holder.join(5000);
        Assert.assertNull(workerError.get());
        Assert.assertFalse(ImageStorageManager.isWriteLocked());
        Assert.assertNull(ImageStorageManager.getActiveWriterOwner());

        // Now another writer can acquire and release cleanly
        AtomicBoolean acquiredAfter = new AtomicBoolean(false);
        try (ImageStorageManager.WriteLockGuard second = ImageStorageManager.tryLockForWrite("Storage Migration", 1, TimeUnit.SECONDS)) {
            Assert.assertNotNull(second);
            Assert.assertEquals("Storage Migration", ImageStorageManager.getActiveWriterOwner());
            acquiredAfter.set(true);
        }
        Assert.assertTrue(acquiredAfter.get());
        Assert.assertFalse(ImageStorageManager.isWriteLocked());
    }

    @Test
    public void test_ImageCache_CorruptWebpFallsBackToValidJpg_FolderAndZip() throws Exception {
        byte[] validJpg = createSolidJpg(Color.GREEN);
        byte[] corruptWebp = "<html><body>502 Bad Gateway</body></html>".getBytes(StandardCharsets.UTF_8);

        // 1. Folder mode: corrupt .webp + valid .jpg + default cardback for missing token
        Path folderRoot = tempDir.resolve("folder-mode");
        Path sldDir = folderRoot.resolve("SLD");
        Files.createDirectories(sldDir);
        Files.write(sldDir.resolve("Counterspell.full.webp"), corruptWebp);
        Files.write(sldDir.resolve("Counterspell.full.jpg"), validJpg);
        Path defaultDir = folderRoot.resolve("default");
        Files.createDirectories(defaultDir);
        Files.write(defaultDir.resolve(DirectLinksForDownload.cardbackFilename), validJpg);

        ImageStorageManager.setActiveConfigOverrideForTests(folderRoot, ImageStorageType.FOLDER);
        ImageCaches.clearAll();

        CardView counterspell = new CardView(new DummyCard("Counterspell", "SLD", "1"));
        ImageCacheData folderLoaded = ImageCache.getCardImageOriginal(counterspell);
        Assert.assertNotNull("Folder mode must fall back from corrupt WEBP to valid JPG", folderLoaded.getImage());
        Assert.assertTrue(folderLoaded.getPath().endsWith("Counterspell.full.jpg"));

        CardView missingCard = new CardView(new DummyCard("Missing Card", "SLD", "2"));
        Assert.assertNull(ImageCache.getCardImageOriginal(missingCard).getImage());

        CardView missingToken = new CardView(new DummyCard("Missing Token", "SLD", "0"));
        ImageCacheData tokenFallback = ImageCache.getCardImageOriginal(missingToken);
        Assert.assertNotNull("Missing token must fall back to default cardback", tokenFallback.getImage());
        Assert.assertTrue(tokenFallback.getPath().endsWith(DirectLinksForDownload.cardbackFilename));

        // 2. ZIP mode: corrupt .webp + valid .jpg inside SLD.zip
        Path zipRoot = tempDir.resolve("zip-mode");
        Files.createDirectories(zipRoot);
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipRoot.resolve("SLD.zip")))) {
            writeRawZipEntry(zos, "SLD/Counterspell.full.webp", corruptWebp);
            writeRawZipEntry(zos, "SLD/Counterspell.full.jpg", validJpg);
        }

        ImageStorageManager.setActiveConfigOverrideForTests(zipRoot, ImageStorageType.ZIP);
        ImageCaches.clearAll();

        ImageCacheData zipLoaded = ImageCache.getCardImageOriginal(counterspell);
        Assert.assertNotNull("ZIP mode must fall back from corrupt WEBP to valid JPG", zipLoaded.getImage());
        Assert.assertTrue(zipLoaded.getPath().endsWith("Counterspell.full.jpg"));
    }

    @Test
    public void test_ImageCache_CaseInsensitiveUppercaseExtension_FolderAndZip() throws Exception {
        byte[] validJpg = createSolidJpg(Color.BLUE);
        CardView bolt = new CardView(new DummyCard("Lightning Bolt", "SLD", "10"));

        // Folder mode with uppercase .JPG
        Path folderRoot = tempDir.resolve("case-folder");
        Files.createDirectories(folderRoot.resolve("SLD"));
        Files.write(folderRoot.resolve("SLD").resolve("Lightning Bolt.full.JPG"), validJpg);

        ImageStorageManager.setActiveConfigOverrideForTests(folderRoot, ImageStorageType.FOLDER);
        ImageCaches.clearAll();
        ImageCacheData folderLoaded = ImageCache.getCardImageOriginal(bolt);
        Assert.assertNotNull("Folder mode must load uppercase .JPG", folderLoaded.getImage());
        Assert.assertTrue(folderLoaded.getPath().endsWith("Lightning Bolt.full.JPG"));

        // ZIP mode with .jpeg extension
        Path zipRoot = tempDir.resolve("case-zip");
        Files.createDirectories(zipRoot);
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipRoot.resolve("SLD.zip")))) {
            writeRawZipEntry(zos, "SLD/Lightning Bolt.full.jpeg", validJpg);
        }

        ImageStorageManager.setActiveConfigOverrideForTests(zipRoot, ImageStorageType.ZIP);
        ImageCaches.clearAll();
        ImageCacheData zipLoaded = ImageCache.getCardImageOriginal(bolt);
        Assert.assertNotNull("ZIP mode must load .jpeg entry", zipLoaded.getImage());
        Assert.assertTrue(zipLoaded.getPath().endsWith("Lightning Bolt.full.jpeg"));
    }

    @Test
    public void test_CardImageUtils_MissingImageTooltipOtherFormatsAndFaceFallback() throws Exception {
        byte[] validJpg = createSolidJpg(Color.RED);
        Path root = tempDir.resolve("utils-root");
        Files.createDirectories(root.resolve("SLD"));
        Files.write(root.resolve("SLD").resolve("Present Card.full.jpg"), validJpg);

        // Legacy FACE/*.jpg must be detected instead of blindly returning .webp
        Path faceDir = root.resolve("FACE").resolve("SLD");
        Files.createDirectories(faceDir);
        Path existingFaceJpg = faceDir.resolve("Hero.jpg");
        Files.write(existingFaceJpg, validJpg);

        ImageStorageManager.setActiveConfigOverrideForTests(root, ImageStorageType.FOLDER);

        CardView present = new CardView(new DummyCard("Present Card", "SLD", "1"));
        CardView absent = new CardView(new DummyCard("Absent Card", "SLD", "2"));
        Assert.assertNull("Existing card must return null from findMissingImagePathForCardView",
                CardImageUtils.findMissingImagePathForCardView(present));
        String missingPath = CardImageUtils.findMissingImagePathForCardView(absent);
        Assert.assertNotNull(missingPath);
        Assert.assertTrue(missingPath.endsWith("Absent Card.full.webp"));

        Assert.assertEquals(existingFaceJpg.toString(), CardImageUtils.generateFaceImagePath("Hero", "SLD"));
        Assert.assertTrue(CardImageUtils.generateFaceImagePath("Missing Hero", "SLD").endsWith("Missing Hero.webp"));

        // findOtherFormatImagePaths handles webp/jpg/jpeg/png case-insensitively
        String base = "SET" + File.separator + "Card.full";
        List<String> othersFromWebp = CardImageUtils.findOtherFormatImagePaths(base + ".webp");
        Assert.assertEquals(Arrays.asList(base + ".jpg", base + ".png"), othersFromWebp);
        List<String> othersFromUpperJpg = CardImageUtils.findOtherFormatImagePaths(base + ".JPG");
        Assert.assertEquals(Arrays.asList(base + ".webp", base + ".png"), othersFromUpperJpg);
        Assert.assertTrue(CardImageUtils.findOtherFormatImagePaths("SET" + File.separator + "readme.txt").isEmpty());
    }

    private static byte[] createSolidJpg(Color color) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setColor(color);
            g2.fillRect(0, 0, 16, 16);
        } finally {
            g2.dispose();
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, "jpg", baos));
        return baos.toByteArray();
    }

    private static void writeRawZipEntry(ZipOutputStream zos, String name, byte[] bytes) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(bytes);
        zos.closeEntry();
    }

    private static final class DummyCard extends CardImpl {
        DummyCard(String name, String setCode, String cardNumber) {
            super(UUID.randomUUID(), new CardSetInfo(name, setCode, cardNumber, Rarity.COMMON),
                    new CardType[]{CardType.CREATURE}, "{1}");
        }

        private DummyCard(DummyCard card) {
            super(card);
        }

        @Override
        public DummyCard copy() {
            return new DummyCard(this);
        }
    }
}
