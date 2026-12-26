package org.mage.plugins.card.dl.sources;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.storage.FolderImageStorage;
import org.mage.plugins.card.images.storage.ZipImageStorage;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;

/**
 * Images: unit tests for StorageImageSource and CardImageSource capability flags
 * <p>
 * Covers:
 * - capability flags across Scryfall (big/normal/small), Wizards, GrabBag, and StorageImageSource
 * - direct byte reads and set/token discovery from FolderImageStorage and ZipImageStorage
 *
 * @author JayDi85
 */
public class StorageImageSourceTest {

    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRiQAAABXRUJQVlA4TBcAAAAvB8ABAA9wCpQLcd/Dd/5jCfMf0f+ABwA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-storage-source-test");
    }

    @After
    public void tearDown() throws Exception {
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
    public void test_SourceCapabilityFlags() {
        Assert.assertTrue(ScryfallImageSource.getInstance().isOnlineSingleCardFetchSupported());
        Assert.assertTrue(ScryfallImageSourceNormal.getInstance().isOnlineSingleCardFetchSupported());
        Assert.assertTrue(ScryfallImageSourceSmall.getInstance().isOnlineSingleCardFetchSupported());
        Assert.assertFalse(ScryfallImageSource.getInstance().isLocalStorageSource());

        Assert.assertFalse(WizardCardsImageSource.instance.isOnlineSingleCardFetchSupported());
        Assert.assertFalse(WizardCardsImageSource.instance.isLocalStorageSource());

        Assert.assertFalse(GrabbagImageSource.instance.isOnlineSingleCardFetchSupported());
        Assert.assertFalse(GrabbagImageSource.instance.isLocalStorageSource());
    }

    @Test
    public void test_StorageImageSource_ReadsCardsAndTokensFromFolderAndZip() throws Exception {
        byte[] jpgBytes = createSolidJpg(Color.GREEN);
        CardDownloadData card = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        CardDownloadData missing = new CardDownloadData("Missing Card", "SLD", "2", false, 0);
        CardDownloadData token = new CardDownloadData("Beast", "M21", "0", false, 0);
        token.setToken(true);

        // 1. FolderImageStorage source
        Path folderRoot = tempDir.resolve("folder-src");
        try (FolderImageStorage folderStorage = new FolderImageStorage(folderRoot)) {
            folderStorage.write(card, VALID_WEBP, ImageFormat.WEBP);
            folderStorage.write(token, jpgBytes, ImageFormat.JPG);

            StorageImageSource source = new StorageImageSource(folderStorage);
            Assert.assertTrue(source.isLocalStorageSource());
            Assert.assertFalse(source.isOnlineSingleCardFetchSupported());
            Assert.assertTrue(source.isCardSource());
            Assert.assertTrue(source.isTokenSource());
            Assert.assertNull(source.generateCardUrl(card));
            Assert.assertNull(source.generateTokenUrl(token));
            Assert.assertTrue(source.prepareDownloadList(null, Collections.singletonList(card)));

            Assert.assertTrue(source.hasImage(card));
            Assert.assertFalse(source.hasImage(missing));
            Assert.assertTrue(source.hasImage(token));
            Assert.assertArrayEquals(VALID_WEBP, source.readDirectImageBytes(card));
            Assert.assertArrayEquals(jpgBytes, source.readDirectImageBytes(token));
            Assert.assertNull(source.readDirectImageBytes(missing));
            Assert.assertEquals(Collections.singletonList("SLD"), source.getSupportedSets());
            Assert.assertTrue(source.isCardImageProvided("SLD", "Lightning Bolt"));
            Assert.assertFalse(source.isCardImageProvided("UNKNOWN", "Lightning Bolt"));
            Assert.assertTrue(source.isTokenImageProvided("M21", "Beast", 0));
        }

        // 2. ZipImageStorage source
        Path zipRoot = tempDir.resolve("zip-src");
        try (ZipImageStorage zipStorage = new ZipImageStorage(zipRoot)) {
            zipStorage.write(card, jpgBytes, ImageFormat.JPG);
            zipStorage.flush();

            StorageImageSource source = new StorageImageSource(zipStorage);
            Assert.assertTrue(source.hasImage(card));
            Assert.assertArrayEquals(jpgBytes, source.readDirectImageBytes(card));
            Assert.assertEquals(Collections.singletonList("SLD"), source.getSupportedSets());
            Assert.assertFalse(source.isTokenImageProvided("M21", "Beast", 0));
        }
    }

    private static byte[] createSolidJpg(Color color) throws IOException {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setColor(color);
            g2.fillRect(0, 0, 8, 8);
        } finally {
            g2.dispose();
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, "jpg", baos));
        return baos.toByteArray();
    }
}
