package org.mage.plugins.card.images.wizard.plans;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.sources.ScryfallImageSource;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.ImageFormatPolicy;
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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Images: unit tests for collection migration, merge, storage conversion, and offline format conversion tasks (IW3a-2)
 * <p>
 * Covers user-facing scenarios:
 * - Priority #1 move from legacy plugins/images to ~/xmage/images (preserving symbols/, default/, Scryfall bulk cache,
 *   and custom unrecognized files while skipping transient download logs)
 * - rejecting invalid nested/identical target paths before touching disk
 * - merging an external collection into the active collection without overwriting existing art or altering source
 * - converting offline between Folders and ZIP archives while preserving custom user files untouched
 * - converting WebP/PNG images offline to JPG while leaving existing JPG bytes completely unchanged
 *
 * @author JayDi85
 */
public class ImagePlanMigrationTasksTest {

    // Real 8x8 WebP VP8X alpha image (transparent top-left quadrant)
    private static final byte[] ALPHA_WEBP = Base64.getDecoder().decode(
            "UklGRo4AAABXRUJQVlA4WAoAAAAQAAAABwAABwAAQUxQSBgAAAABFyAQSFKffI2ICAeBAGHSpE4REf0PfBdWUDggUAAAALADAJ0BKggACAAAwBIlqAJ0ugH4ASwD+AfgBd/92AfwAFcsHjlAAP79nrfzhRTf+epw6KZmNLgm/7oE/90Cf/VqxVaX+WrFVpf40j5TQAAA"
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-plan-migration-test");
    }

    @After
    public void tearDown() throws Exception {
        deleteRecursively(tempDir);
    }

    @Test
    public void test_MoveCollectionToDefaultFolder_MovesArchivesSymbolsBulkCacheAndUpdatesConfig() throws Exception {
        // User scenario: an existing player migrates their ZIP collection from legacy plugins/images to the new
        // user folder (~/xmage/images). All ZIP archives, mana symbols, default cardback, and Scryfall bulk cache
        // must move cleanly, transient last-download.log must stay out of target, and active settings must switch.
        byte[] validJpg = createValidJpgBytes(Color.GREEN);
        Path legacyDir = Files.createDirectories(tempDir.resolve("legacy-plugins-images"));
        Path newDefaultDir = tempDir.resolve("user-xmage-images");

        CardDownloadData card = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        try (ZipImageStorage src = new ZipImageStorage(legacyDir)) {
            src.write(card, validJpg, ImageFormat.JPG);
            src.flush();
        }

        // Utility assets that must survive the move
        Path svgSymbol = Files.createDirectories(legacyDir.resolve("symbols").resolve("svg")).resolve("R.svg");
        Files.write(svgSymbol, "<svg/>".getBytes(StandardCharsets.UTF_8));
        Path cardback = Files.createDirectories(legacyDir.resolve("default")).resolve("cardback.jpg");
        Files.write(cardback, validJpg);
        Path downloading = Files.createDirectories(legacyDir.resolve(CardImageUtils.DOWNLOADING_FOLDER));
        Path bulkFile = downloading.resolve(ScryfallImageSource.BULK_STATIC_FILE_NAME);
        Files.write(bulkFile, "{\"id\":\"bulk\"}\n".getBytes(StandardCharsets.UTF_8));
        Path downloadLog = downloading.resolve(DownloadLog.LOG_FILE_NAME);
        Files.write(downloadLog, "old log\n".getBytes(StandardCharsets.UTF_8));

        AtomicReference<Path> savedPath = new AtomicReference<>();
        ImagePlan plan = ImagePlan.builder("Move to default folder")
                .targetPreview(newDefaultDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO)
                .addTask(new MoveOrCopyCollectionPlanTask(legacyDir, newDefaultDir, ImageStorageType.ZIP, true, 4096L))
                .addTask(new SwitchStorageConfigPlanTask(true, newDefaultDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO))
                .build();

        ImagePlanContext ctx = ImagePlanContext.builder(legacyDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO)
                .catalog(Collections.singletonList(card))
                .refreshClientCaches(false)
                .settingsApplier((useDefault, targetRoot, type, policy) -> savedPath.set(targetRoot))
                .build();

        Assert.assertTrue(plan.validateAll(ctx).isEmpty());
        ImagePlanExecutionResult result = plan.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, result.getStatus());
        Assert.assertEquals(newDefaultDir.toAbsolutePath().normalize(), savedPath.get());

        // Archives + utility files are in newDefaultDir and removed from legacyDir
        Assert.assertTrue(Files.isRegularFile(newDefaultDir.resolve("SLD.zip")));
        Assert.assertFalse(Files.exists(legacyDir.resolve("SLD.zip")));
        Assert.assertTrue("Mana symbol SVG must be moved", Files.isRegularFile(newDefaultDir.resolve("symbols").resolve("svg").resolve("R.svg")));
        Assert.assertTrue("Default cardback must be moved", Files.isRegularFile(newDefaultDir.resolve("default").resolve("cardback.jpg")));
        Assert.assertTrue("Scryfall bulk cache must be moved",
                Files.isRegularFile(ImageCollectionUtilityFiles.getScryfallBulkStaticFile(newDefaultDir)));
        Assert.assertFalse("Transient download log must not be copied to new folder",
                Files.exists(newDefaultDir.resolve(CardImageUtils.DOWNLOADING_FOLDER).resolve(DownloadLog.LOG_FILE_NAME)));

        try (ZipImageStorage moved = new ZipImageStorage(newDefaultDir)) {
            Assert.assertArrayEquals(validJpg, moved.readBytes(card));
        }
    }

    @Test
    public void test_MoveOrCopyCollection_RejectsNestedOrSameTargetPath() throws Exception {
        // User scenario: the user accidentally selects the same folder or a subfolder inside the active collection
        // as the move target. Validation must block execution cleanly before touching any files.
        Path srcDir = Files.createDirectories(tempDir.resolve("collection"));
        Path nestedDir = srcDir.resolve("nested");
        ImagePlanContext ctx = createContext(srcDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, Collections.emptyList());

        MoveOrCopyCollectionPlanTask sameTask = new MoveOrCopyCollectionPlanTask(srcDir, srcDir, ImageStorageType.FOLDER, true, 0L);
        Assert.assertNotNull("Same folder must fail validation", sameTask.validate(ctx));

        MoveOrCopyCollectionPlanTask nestedTask = new MoveOrCopyCollectionPlanTask(srcDir, nestedDir, ImageStorageType.FOLDER, true, 0L);
        Assert.assertNotNull("Nested target folder must fail validation", nestedTask.validate(ctx));
    }

    @Test
    public void test_MergeCollection_AddsMissingCardsWithoutOverwritingTargetOrModifyingExternalSource() throws Exception {
        // User scenario: the user merges another XMage collection (e.g. from a USB drive or friend's folder) into
        // their active ZIP image collection with overwriteExisting=false. Missing cards are added into target ZIPs, existing
        // target art is preserved untouched, and the external source collection is never modified.
        byte[] targetJpg = createValidJpgBytes(Color.BLUE);
        byte[] externalJpg = createValidJpgBytes(Color.RED);

        CardDownloadData sharedCard = new CardDownloadData("Sol Ring", "CMD", "1", false, 0);
        CardDownloadData onlyInExternal = new CardDownloadData("Command Tower", "CMD", "2", false, 0);
        List<CardDownloadData> catalog = Arrays.asList(sharedCard, onlyInExternal);

        Path externalDir = Files.createDirectories(tempDir.resolve("external-folder"));
        Path targetDir = Files.createDirectories(tempDir.resolve("active-zip"));

        try (FolderImageStorage ext = new FolderImageStorage(externalDir);
             ZipImageStorage tgt = new ZipImageStorage(targetDir)) {
            ext.write(sharedCard, externalJpg, ImageFormat.JPG);
            ext.write(onlyInExternal, ALPHA_WEBP, ImageFormat.WEBP);
            tgt.write(sharedCard, targetJpg, ImageFormat.JPG);
            tgt.flush();
        }

        ImagePlan plan = ImagePlan.builder("Merge external collection")
                .addTask(new MergeCollectionPlanTask(externalDir, ImageStorageType.FOLDER, targetDir, ImageStorageType.ZIP,
                        ImageFormatPolicy.AUTO, false, false, 4096L))
                .build();
        ImagePlanExecutionResult result = plan.execute(createContext(targetDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, catalog));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, result.getStatus());
        Assert.assertEquals(1, result.getTotalChangedCount());
        Assert.assertEquals(1, result.getTotalSkippedCount());

        try (ZipImageStorage tgt = new ZipImageStorage(targetDir);
             FolderImageStorage ext = new FolderImageStorage(externalDir)) {
            Assert.assertArrayEquals("Existing target art must not be overwritten", targetJpg, tgt.readBytes(sharedCard));
            Assert.assertEquals("Missing card from external source must be merged",
                    ImageFormat.WEBP, tgt.findExistingFormat(onlyInExternal));
            Assert.assertTrue("External source must never be modified or deleted", ext.exists(onlyInExternal));
        }
    }

    @Test
    public void test_ConvertStorage_FolderToZipAndBackPreservesCustomUnrecognizedFiles() throws Exception {
        // User scenario: an expert user converts their collection offline from Folders to ZIP archives in the same
        // directory (with source cleanup enabled). Standard card/token images move into SET.zip / TOK.zip, empty set
        // folders are removed, and an unrecognized custom user file inside SLD/ is kept strictly untouched.
        byte[] validJpg = createValidJpgBytes(Color.YELLOW);
        CardDownloadData card = new CardDownloadData("Dark Ritual", "SLD", "1", false, 0);
        CardDownloadData token = new CardDownloadData("Zombie", "SLD", "0", false, 0);
        token.setToken(true);
        List<CardDownloadData> catalog = Arrays.asList(card, token);

        Path collectionDir = Files.createDirectories(tempDir.resolve("convert-storage"));
        try (FolderImageStorage folder = new FolderImageStorage(collectionDir)) {
            folder.write(card, validJpg, ImageFormat.JPG);
            folder.write(token, ALPHA_WEBP, ImageFormat.WEBP);
        }
        // Custom user file that must NEVER be silently deleted when cleaning empty source folders
        Path customFile = collectionDir.resolve("SLD").resolve("my-custom-notes.txt");
        Files.write(customFile, "keep me".getBytes(StandardCharsets.UTF_8));

        ImagePlan toZip = ImagePlan.builder("Convert Folders -> ZIP")
                .addTask(new ConvertStoragePlanTask(collectionDir, ImageStorageType.FOLDER, collectionDir, ImageStorageType.ZIP,
                        ImageFormatPolicy.AUTO, true, 4096L))
                .addTask(new SwitchStorageConfigPlanTask(false, collectionDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO))
                .build();
        ImagePlanContext ctx = createContext(collectionDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, catalog);
        ImagePlanExecutionResult zipRes = toZip.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, zipRes.getStatus());
        Assert.assertEquals(ImageStorageType.ZIP, ctx.getActiveStorageType());

        Assert.assertTrue(Files.isRegularFile(collectionDir.resolve("SLD.zip")));
        Assert.assertTrue(Files.isRegularFile(collectionDir.resolve("TOK.zip")));
        Assert.assertFalse("Empty TOK folder must be cleaned up after verified conversion", Files.exists(collectionDir.resolve("TOK")));
        Assert.assertTrue("Custom unrecognized user file MUST remain untouched", Files.isRegularFile(customFile));

        try (ZipImageStorage zip = new ZipImageStorage(collectionDir)) {
            Assert.assertArrayEquals(validJpg, zip.readBytes(card));
            Assert.assertEquals(ImageFormat.WEBP, zip.findExistingFormat(token));
        }

        // Convert back ZIP -> Folders
        ImagePlan toFolder = ImagePlan.builder("Convert ZIP -> Folders")
                .addTask(new ConvertStoragePlanTask(collectionDir, ImageStorageType.ZIP, collectionDir, ImageStorageType.FOLDER,
                        ImageFormatPolicy.AUTO, true, 4096L))
                .build();
        ImagePlanExecutionResult folderRes = toFolder.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, folderRes.getStatus());
        Assert.assertFalse("Source SLD.zip must be removed after verified conversion back to folders",
                Files.exists(collectionDir.resolve("SLD.zip")));
        try (FolderImageStorage folder = new FolderImageStorage(collectionDir)) {
            Assert.assertArrayEquals(validJpg, folder.readBytes(card));
            Assert.assertEquals(ImageFormat.WEBP, folder.findExistingFormat(token));
        }
    }

    @Test
    public void test_ConvertFormat_OfflineWebpToJpgFlattensAlphaAndLeavesExistingJpgUntouched() throws Exception {
        // User scenario: an expert user converts their mixed WebP+JPG ZIP image collection offline to JPG for compatibility
        // with older tools. Alpha WebP images are converted to JPG on black background and replace old .webp entries,
        // while existing .jpg images pass through untouched without re-encoding.
        byte[] existingJpg = createValidJpgBytes(Color.CYAN);
        CardDownloadData webpCard = new CardDownloadData("Alpha Card", "M21", "1", false, 0);
        CardDownloadData jpgCard = new CardDownloadData("Legacy Card", "M21", "2", false, 0);
        List<CardDownloadData> catalog = Arrays.asList(webpCard, jpgCard);

        Path collectionDir = Files.createDirectories(tempDir.resolve("convert-format"));
        try (ZipImageStorage zip = new ZipImageStorage(collectionDir)) {
            zip.write(webpCard, ALPHA_WEBP, ImageFormat.WEBP);
            zip.write(jpgCard, existingJpg, ImageFormat.JPG);
            zip.flush();
        }

        ImagePlan plan = ImagePlan.builder("Convert images to JPG")
                .addTask(new ConvertFormatPlanTask(collectionDir, ImageStorageType.ZIP, ImageFormatPolicy.JPG, 1))
                .addTask(new SwitchStorageConfigPlanTask(false, collectionDir, ImageStorageType.ZIP, ImageFormatPolicy.JPG))
                .build();
        ImagePlanContext ctx = createContext(collectionDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, catalog);
        ImagePlanExecutionResult res = plan.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, res.getStatus());
        Assert.assertEquals(ImageFormatPolicy.JPG, ctx.getActiveFormatPolicy());

        try (ZipImageStorage zip = new ZipImageStorage(collectionDir)) {
            Assert.assertEquals(Collections.singletonList(ImageFormat.JPG), zip.findAllExistingFormats(webpCard));
            Assert.assertArrayEquals("Existing JPG bytes must pass through unchanged", existingJpg, zip.readBytes(jpgCard));
            ImageStorage.LoadedImage loaded = zip.readImage(webpCard);
            Assert.assertNotNull(loaded);
            int topLeft = loaded.getImage().getRGB(1, 1);
            Assert.assertTrue("Transparent alpha pixel must flatten onto black",
                    ((topLeft >> 16) & 0xFF) < 30 && ((topLeft >> 8) & 0xFF) < 30 && (topLeft & 0xFF) < 30);
        }
    }

    @Test
    public void test_MoveCollection_PartialLockedFailureBlocksPrematureConfigSwitch() throws Exception {
        // User scenario: the user moves a multi-set folder collection to a new location, and one set cannot be
        // moved because a file/folder is locked by another program. MoveOrCopyCollectionPlanTask must fail cleanly
        // so the chained SwitchStorageConfigPlanTask does NOT switch active settings until the user retries.
        byte[] validJpg = createValidJpgBytes(Color.GREEN);
        Path srcDir = Files.createDirectories(tempDir.resolve("partial-src"));
        Path dstDir = Files.createDirectories(tempDir.resolve("partial-dst"));
        Files.write(Files.createDirectories(srcDir.resolve("M21")).resolve("Card1.full.jpg"), validJpg);
        Files.write(Files.createDirectories(srcDir.resolve("SLD")).resolve("Card2.full.jpg"), validJpg);

        // Pre-create read-only SLD folder in target (already holding an existing card) so moving SLD fails while M21 succeeds
        Path lockedTargetSet = Files.createDirectories(dstDir.resolve("SLD"));
        Files.write(lockedTargetSet.resolve("Existing.full.jpg"), validJpg);
        boolean locked = lockedTargetSet.toFile().setWritable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce read-only directory permissions",
                locked && !Files.isWritable(lockedTargetSet));

        AtomicReference<Path> switchedPath = new AtomicReference<>();
        ImagePlan plan = ImagePlan.builder("Move with locked set")
                .addTask(new MoveOrCopyCollectionPlanTask(srcDir, dstDir, ImageStorageType.FOLDER, true, 4096L))
                .addTask(new SwitchStorageConfigPlanTask(false, dstDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO))
                .build();
        ImagePlanContext ctx = ImagePlanContext.builder(srcDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO)
                .catalog(Collections.emptyList())
                .refreshClientCaches(false)
                .settingsApplier((u, r, t, p) -> switchedPath.set(r))
                .build();

        try {
            ImagePlanExecutionResult res = plan.execute(ctx);
            Assert.assertEquals("Partial move failure must stop plan with FAILED",
                    ImagePlanExecutionResult.Status.FAILED, res.getStatus());
            Assert.assertNull("SwitchStorageConfigPlanTask must NOT run when move had errors", switchedPath.get());
            Assert.assertTrue("Unmoved source file must remain intact in source folder",
                    Files.isRegularFile(srcDir.resolve("SLD").resolve("Card2.full.jpg")));
        } finally {
            Assert.assertTrue(lockedTargetSet.toFile().setWritable(true, false));
        }

        // Retrying the exact same plan after unlocking finishes cleanly and switches active settings
        ImagePlanExecutionResult retryRes = plan.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, retryRes.getStatus());
        Assert.assertEquals(dstDir.toAbsolutePath().normalize(), switchedPath.get());
        Assert.assertTrue(Files.isRegularFile(dstDir.resolve("M21").resolve("Card1.full.jpg")));
        Assert.assertTrue(Files.isRegularFile(dstDir.resolve("SLD").resolve("Card2.full.jpg")));
    }

    private static ImagePlanContext createContext(Path root,
                                                  ImageStorageType type,
                                                  ImageFormatPolicy policy,
                                                  List<CardDownloadData> catalog) {
        return ImagePlanContext.builder(root, type, policy)
                .catalog(catalog)
                .threads(2)
                .refreshClientCaches(false)
                .settingsApplier((u, r, t, p) -> {
                    // no-op for isolated unit tests
                })
                .build();
    }

    private static byte[] createValidJpgBytes(Color color) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(color);
            g.fillRect(0, 0, 16, 16);
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Assert.assertTrue(ImageIO.write(img, "jpg", baos));
        return baos.toByteArray();
    }

    private static void deleteRecursively(Path dir) throws IOException {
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
}
