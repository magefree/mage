package org.mage.plugins.card.images;

import mage.util.ThreadUtils;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.sources.StorageImageSource;
import org.mage.plugins.card.images.storage.FolderImageStorage;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ZipImageStorage;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Images: unit tests for ImageTransferService single-card and batch pipelines
 * <p>
 * Covers:
 * - real magic-byte format detection on save (ignores source extension, preserves JPG/PNG/WebP)
 * - rejection of HTML/corrupt payloads without destroying an existing valid .jpg
 * - stream cancellation mid-read without touching storage or creating temp files
 * - offline batch transfers: Folder -> ZIP, ZIP -> Folder, WebP -> JPG conversion, and in-place conversion
 * - safe Move semantics (deletes source entries only after target flushSet succeeds)
 *
 * @author JayDi85
 */
public class ImageTransferServiceTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-transfer-service-test");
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
    public void test_ReadValidateAndWrite_SavesRealFormatAndPreservesOldJpgOnCorruptPayload() throws Exception {
        byte[] validJpg = ImageFormatTest.createJpgBytes(16, 16);
        byte[] validWebp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);
        byte[] validPng = ImageFormatTest.createPngBytes(16, 16, true);
        byte[] htmlError = "<html><body>502 Bad Gateway</body></html>".getBytes(StandardCharsets.UTF_8);

        CardDownloadData card = new CardDownloadData("Face Down", "XMAGE", "1", true, 0);
        card.setToken(true);
        CardDownloadData pngCard = new CardDownloadData("Custom Card", "SWS", "1", false, 0);

        try (FolderImageStorage storage = new FolderImageStorage(tempDir.resolve("target"))) {
            // 1. Save real JPG under AUTO policy
            ImageTransferService.CardTransferOutcome savedJpg = ImageTransferService.readValidateAndWrite(
                    card, new ByteArrayInputStream(validJpg), storage, ImageFormatPolicy.AUTO, () -> false
            );
            Assert.assertTrue(savedJpg.isSaved());
            Assert.assertEquals(ImageFormat.JPG, savedJpg.getSavedFormat());
            Assert.assertFalse(savedJpg.isConverted());
            Assert.assertTrue(savedJpg.getReplacedPaths().isEmpty());
            Assert.assertEquals(ImageFormat.JPG, storage.findExistingFormat(card));

            // 2. Corrupt HTTP 200 HTML response must throw IOException AND preserve the existing valid JPG
            try {
                ImageTransferService.readValidateAndWrite(
                        card, new ByteArrayInputStream(htmlError), storage, ImageFormatPolicy.AUTO, () -> false
                );
                Assert.fail("Corrupt HTML payload must be rejected");
            } catch (IOException expected) {
                // expected
            }
            Assert.assertEquals("Existing valid JPG must remain intact", ImageFormat.JPG, storage.findExistingFormat(card));
            Assert.assertArrayEquals(validJpg, storage.readBytes(card));

            // 3. Valid WebP replaces old JPG and reports replacedPaths
            ImageTransferService.CardTransferOutcome replaced = ImageTransferService.readValidateAndWrite(
                    card, new ByteArrayInputStream(validWebp), storage, ImageFormatPolicy.AUTO, () -> false
            );
            Assert.assertTrue(replaced.isSaved());
            Assert.assertEquals(ImageFormat.WEBP, replaced.getSavedFormat());
            Assert.assertEquals(1, replaced.getReplacedPaths().size());
            Assert.assertTrue(replaced.getReplacedPaths().get(0).endsWith(".jpg"));
            Assert.assertEquals(Collections.singletonList(ImageFormat.WEBP), storage.findAllExistingFormats(card));

            // 4. Real PNG saves as .png under AUTO
            ImageTransferService.CardTransferOutcome savedPng = ImageTransferService.readValidateAndWrite(
                    pngCard, new ByteArrayInputStream(validPng), storage, ImageFormatPolicy.AUTO, () -> false
            );
            Assert.assertEquals(ImageFormat.PNG, savedPng.getSavedFormat());
            Assert.assertEquals(ImageFormat.PNG, storage.findExistingFormat(pngCard));
        }
    }

    @Test
    public void test_ReadValidateAndWrite_CancelledMidStreamLeavesStorageUntouched() throws Exception {
        byte[] validWebp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);
        CardDownloadData card = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        AtomicBoolean cancelled = new AtomicBoolean(true);

        try (FolderImageStorage storage = new FolderImageStorage(tempDir.resolve("cancel-target"))) {
            ImageTransferService.CardTransferOutcome outcome = ImageTransferService.readValidateAndWrite(
                    card, new ByteArrayInputStream(validWebp), storage, ImageFormatPolicy.AUTO, cancelled::get
            );
            Assert.assertTrue(outcome.isCancelled());
            Assert.assertFalse(storage.exists(card));
        }
    }

    @Test
    public void test_TransferBatch_FolderToZipMoveAndZipToFolderConvertToJpg() throws Exception {
        byte[] alphaWebp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8X_LOSSY_ALPHA_B64);
        byte[] validJpg = ImageFormatTest.createJpgBytes(16, 16);

        CardDownloadData card1 = new CardDownloadData("Card One", "SLD", "1", false, 0);
        CardDownloadData card2 = new CardDownloadData("Card Two", "M21", "2", false, 0);
        CardDownloadData token = new CardDownloadData("Beast", "M21", "0", false, 0);
        token.setToken(true);
        CardDownloadData absent = new CardDownloadData("Missing", "M21", "99", false, 0);
        List<CardDownloadData> batch = Arrays.asList(card1, card2, token, absent);

        Path folderSrcDir = tempDir.resolve("folder-src");
        Path zipMidDir = tempDir.resolve("zip-mid");
        Path folderJpgDir = tempDir.resolve("folder-jpg");

        // Prepare source folder collection (1 alpha WebP, 1 JPG, 1 WebP token)
        try (FolderImageStorage srcFolder = new FolderImageStorage(folderSrcDir);
             ZipImageStorage midZip = new ZipImageStorage(zipMidDir)) {
            srcFolder.write(card1, alphaWebp, ImageFormat.WEBP);
            srcFolder.write(card2, validJpg, ImageFormat.JPG);
            srcFolder.write(token, alphaWebp, ImageFormat.WEBP);

            AtomicInteger progressCalls = new AtomicInteger();
            AtomicBoolean sawTransferWorkerThread = new AtomicBoolean(false);
            AtomicBoolean workerWasNonDaemon = new AtomicBoolean(true);
            ImageTransferService.TransferRequest moveRequest = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(srcFolder), midZip, batch)
                    .formatPolicy(ImageFormatPolicy.AUTO)
                    .deleteFromSourceAfterSetFlush(true)
                    .threads(2)
                    .progressListener((done, total, key) -> {
                        progressCalls.incrementAndGet();
                        if ("M21".equals(key)) {
                            Thread current = Thread.currentThread();
                            if (current.getName().startsWith(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_TRANSFER)) {
                                sawTransferWorkerThread.set(true);
                            }
                            if (current.isDaemon()) {
                                workerWasNonDaemon.set(false);
                            }
                        }
                    })
                    .build();

            ImageTransferService.TransferResult moveRes = ImageTransferService.transferBatch(moveRequest);
            Assert.assertEquals(4, moveRes.getTotalRequested());
            Assert.assertEquals(4, moveRes.getProcessedCount());
            Assert.assertEquals(3, moveRes.getSavedCount());
            Assert.assertEquals(0, moveRes.getConvertedCount());
            Assert.assertEquals(1, moveRes.getMissingSourceCount());
            Assert.assertEquals(0, moveRes.getFailedCount());
            Assert.assertFalse(moveRes.isCancelled());
            Assert.assertEquals(4, progressCalls.get());
            Assert.assertTrue("Multi-threaded transfer must use ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_TRANSFER",
                    sawTransferWorkerThread.get());
            Assert.assertTrue("Writeable transfer worker threads must be non-daemon",
                    workerWasNonDaemon.get());
            Assert.assertTrue(moveRes.getTouchedContainers().contains("SLD"));
            Assert.assertTrue(moveRes.getTouchedContainers().contains("M21"));
            Assert.assertTrue(moveRes.getTouchedContainers().contains("TOK"));

            // Source entries must be deleted after verified target flushSet
            Assert.assertFalse(srcFolder.exists(card1));
            Assert.assertFalse(srcFolder.exists(card2));
            Assert.assertFalse(srcFolder.exists(token));

            // Target ZIP archives exist on disk and keep original formats
            Assert.assertTrue(Files.isRegularFile(zipMidDir.resolve("SLD.zip")));
            Assert.assertTrue(Files.isRegularFile(zipMidDir.resolve("M21.zip")));
            Assert.assertTrue(Files.isRegularFile(zipMidDir.resolve("TOK.zip")));
            Assert.assertEquals(ImageFormat.WEBP, midZip.findExistingFormat(card1));
            Assert.assertEquals(ImageFormat.JPG, midZip.findExistingFormat(card2));
            Assert.assertEquals(ImageFormat.WEBP, midZip.findExistingFormat(token));
        }

        // Convert ZIP -> Folder with JPG policy (WebP converts with black alpha background; existing JPG passes through unchanged)
        try (ZipImageStorage midZip = new ZipImageStorage(zipMidDir);
             FolderImageStorage jpgFolder = new FolderImageStorage(folderJpgDir)) {
            ImageTransferService.TransferRequest convertRequest = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(midZip), jpgFolder, Arrays.asList(card1, card2, token))
                    .formatPolicy(ImageFormatPolicy.JPG)
                    .threads(2)
                    .build();

            ImageTransferService.TransferResult convRes = ImageTransferService.transferBatch(convertRequest);
            Assert.assertEquals(3, convRes.getSavedCount());
            Assert.assertEquals(2, convRes.getConvertedCount()); // card1 + token converted; card2 JPG untouched
            Assert.assertEquals(0, convRes.getFailedCount());

            Assert.assertEquals(ImageFormat.JPG, jpgFolder.findExistingFormat(card1));
            Assert.assertEquals(ImageFormat.JPG, jpgFolder.findExistingFormat(card2));
            Assert.assertEquals(ImageFormat.JPG, jpgFolder.findExistingFormat(token));
            Assert.assertArrayEquals("Existing JPG must pass through byte-for-byte unchanged",
                    validJpg, jpgFolder.readBytes(card2));

            // Verify converted alpha WebP flattened transparent top-left pixel onto black
            ImageStorage.LoadedImage loaded = jpgFolder.readImage(card1);
            Assert.assertNotNull(loaded);
            BufferedImage img = loaded.getImage();
            int topLeft = img.getRGB(1, 1);
            Assert.assertTrue(((topLeft >> 16) & 0xFF) < 30
                    && ((topLeft >> 8) & 0xFF) < 30
                    && (topLeft & 0xFF) < 30);

            // Second run with overwriteExisting=false skips all 3
            ImageTransferService.TransferResult skipRes = ImageTransferService.transferBatch(convertRequest);
            Assert.assertEquals(0, skipRes.getSavedCount());
            Assert.assertEquals(3, skipRes.getSkippedCount());
        }
    }

    @Test
    public void test_TransferBatch_InPlaceWebpToJpgDoesNotDeleteConvertedImage() throws Exception {
        byte[] webp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);
        CardDownloadData card = new CardDownloadData("Sol Ring", "CMD", "1", false, 0);

        try (FolderImageStorage storage = new FolderImageStorage(tempDir.resolve("in-place"))) {
            storage.write(card, webp, ImageFormat.WEBP);

            ImageTransferService.TransferRequest inPlaceReq = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(storage), storage, Collections.singletonList(card))
                    .formatPolicy(ImageFormatPolicy.JPG)
                    .overwriteExisting(true)
                    .deleteFromSourceAfterSetFlush(true) // must safely ignore same-storage deletion
                    .threads(1)
                    .build();

            ImageTransferService.TransferResult res = ImageTransferService.transferBatch(inPlaceReq);
            Assert.assertEquals(1, res.getSavedCount());
            Assert.assertEquals(1, res.getConvertedCount());
            Assert.assertEquals(1, res.getReplacedCount());
            Assert.assertEquals(Collections.singletonList(ImageFormat.JPG), storage.findAllExistingFormats(card));
            Assert.assertNotNull(storage.readImage(card));
        }
    }

    @Test
    public void test_TransferBatch_MovePreservesHealthyTargetAndReplacesCorruptTargetWhileRemovingSourceDuplicates() throws Exception {
        // User scenario: during a mixed-mode merge (1 stray ZIP -> 27 set folders with removeSourceAfterVerify=true):
        // 1. A card already present as a healthy .webp in Folders must NOT be downgraded by an older .jpg in the ZIP,
        //    yet its duplicate in the ZIP must still be deleted so the stray ZIP archive disappears cleanly.
        // 2. A card missing from Folders is copied from the ZIP.
        // 3. A card whose Folders copy is corrupt IS replaced by the healthy copy from the ZIP.
        byte[] webp = ImageFormatTest.decodeBase64(ImageFormatTest.WEBP_VP8_LOSSY_RGB_B64);
        byte[] jpg = ImageFormatTest.createJpgBytes(16, 16);
        CardDownloadData existingHealthy = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        CardDownloadData missingInTarget = new CardDownloadData("Shock", "SLD", "2", false, 0);
        CardDownloadData corruptInTarget = new CardDownloadData("Opt", "SLD", "3", false, 0);

        Path rootDir = Files.createDirectories(tempDir.resolve("mixed-preserve-target"));
        try (ZipImageStorage srcZip = new ZipImageStorage(rootDir);
             FolderImageStorage dstFolder = new FolderImageStorage(rootDir)) {
            srcZip.write(existingHealthy, jpg, ImageFormat.JPG);
            srcZip.write(missingInTarget, jpg, ImageFormat.JPG);
            srcZip.write(corruptInTarget, jpg, ImageFormat.JPG);
            srcZip.flush();

            dstFolder.write(existingHealthy, webp, ImageFormat.WEBP);
            // Write corrupt HTML stub as .webp in target for corruptInTarget
            Path corruptPath = rootDir.resolve("SLD").resolve("Opt.full.webp");
            Files.write(corruptPath, "<html>502 Bad Gateway</html>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            dstFolder.invalidateIndex();

            ImageTransferService.TransferRequest req = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(srcZip), dstFolder,
                            Arrays.asList(existingHealthy, missingInTarget, corruptInTarget))
                    .formatPolicy(ImageFormatPolicy.AUTO)
                    .overwriteExisting(false)
                    .deleteFromSourceAfterSetFlush(true)
                    .threads(2)
                    .build();

            ImageTransferService.TransferResult res = ImageTransferService.transferBatch(req);
            Assert.assertEquals(0, res.getFailedCount());
            Assert.assertEquals("Healthy target card must be skipped, not overwritten", 1, res.getSkippedCount());
            Assert.assertEquals("Missing card + corrupt card must be written to target", 2, res.getSavedCount());

            Assert.assertEquals("Healthy .webp in target must NOT be downgraded to .jpg",
                    ImageFormat.WEBP, dstFolder.findExistingFormat(existingHealthy));
            Assert.assertArrayEquals(webp, dstFolder.readBytes(existingHealthy));
            Assert.assertEquals(ImageFormat.JPG, dstFolder.findExistingFormat(missingInTarget));
            Assert.assertEquals("Corrupt target .webp must be replaced by valid .jpg from source",
                    ImageFormat.JPG, dstFolder.findExistingFormat(corruptInTarget));
            Assert.assertNotNull(dstFolder.readImage(corruptInTarget));
            Assert.assertFalse("Emptied source SLD.zip must be removed after all duplicates are cleaned",
                    Files.exists(rootDir.resolve("SLD.zip")));
        }
    }

    @Test
    public void test_TransferBatch_LockedTargetArchiveFailsOnlyThatSetAndContinuesRemainingSets() throws Exception {
        // User scenario: converting multiple sets to ZIP when one existing archive (M21.zip) is locked/unreadable
        // by another program. The transfer must isolate the flush error to M21 and still finish SLD cleanly.
        byte[] jpg = ImageFormatTest.createJpgBytes(16, 16);
        CardDownloadData m21Card = new CardDownloadData("Bolt", "M21", "1", false, 0);
        CardDownloadData sldCard = new CardDownloadData("Shock", "SLD", "1", false, 0);

        Path srcDir = Files.createDirectories(tempDir.resolve("iso-src"));
        Path dstDir = Files.createDirectories(tempDir.resolve("iso-dst"));
        try (FolderImageStorage src = new FolderImageStorage(srcDir)) {
            src.write(m21Card, jpg, ImageFormat.JPG);
            src.write(sldCard, jpg, ImageFormat.JPG);
        }

        // Pre-create an unreadable M21.zip in target so flushing M21 fails with IOException
        Path lockedM21Zip = dstDir.resolve("M21.zip");
        try (ZipImageStorage pre = new ZipImageStorage(dstDir)) {
            pre.write(new CardDownloadData("Old", "M21", "9", false, 0), jpg, ImageFormat.JPG);
            pre.flush();
        }
        boolean locked = lockedM21Zip.toFile().setReadable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce unreadable file permissions",
                locked && !Files.isReadable(lockedM21Zip));

        try (FolderImageStorage src = new FolderImageStorage(srcDir);
             ZipImageStorage dst = new ZipImageStorage(dstDir)) {
            ImageTransferService.TransferRequest req = ImageTransferService.TransferRequest
                    .builder(new StorageImageSource(src), dst, Arrays.asList(m21Card, sldCard))
                    .formatPolicy(ImageFormatPolicy.AUTO)
                    .overwriteExisting(false)
                    .deleteFromSourceAfterSetFlush(true)
                    .threads(1)
                    .build();

            ImageTransferService.TransferResult res = ImageTransferService.transferBatch(req);
            Assert.assertTrue("Locked M21.zip flush must record failure", res.getFailedCount() > 0);
            Assert.assertTrue("SLD.zip must still be created cleanly despite M21 failure",
                    Files.isRegularFile(dstDir.resolve("SLD.zip")));
            Assert.assertTrue("Unflushed M21 source card must remain intact in source folder",
                    src.exists(m21Card));
            Assert.assertFalse("Successfully flushed SLD source card must be deleted from source",
                    src.exists(sldCard));
        } finally {
            Assert.assertTrue(lockedM21Zip.toFile().setReadable(true, false));
        }
    }
}
