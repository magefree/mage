package org.mage.plugins.card.images.wizard.plans;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.dl.sources.ScryfallImageSource;
import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorageType;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Images: unit tests for ImagePlan engine and cleanup/repair/config plan tasks (IW3a-1)
 * <p>
 * Covers user-facing scenarios:
 * - cleaning stray temp/outdated files without ever deleting Scryfall bulk cache or download log
 * - removing 0-byte files, corrupt ZIP archives, and 0-byte ZIP entries while keeping locked archives untouched
 * - deduplicating multi-format card images only after decoding the kept copy (corrupt .webp never kills valid .jpg)
 * - fixing mismatched file extensions offline (e.g. JPEG saved under .webp) in folder and ZIP modes
 * - sequential ImagePlan execution, settings switch, progress callbacks, and exclusive write-lock protection
 *
 * @author JayDi85
 */
public class ImagePlanCleanupTasksTest {

    // Real 8x8 WebP VP8 image
    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-plan-cleanup-test");
    }

    @After
    public void tearDown() throws Exception {
        deleteRecursively(tempDir);
    }

    @Test
    public void test_CleanTempFiles_DeletesTmpAndThumbZipWhilePreservingScryfallBulkAndDownloadLog() throws Exception {
        // User scenario: after interrupted downloads or an older XMage version, the user runs temp cleanup.
        // Stray .tmp and .thumb.zip files must be removed, while downloading/scryfall_bulk_cards.jsonl and
        // downloading/last-download.log must NEVER be deleted.
        Path downloading = Files.createDirectories(tempDir.resolve(CardImageUtils.DOWNLOADING_FOLDER));
        Path bulkFile = downloading.resolve(ScryfallImageSource.BULK_STATIC_FILE_NAME);
        Path logFile = downloading.resolve(DownloadLog.LOG_FILE_NAME);
        Path strayTmp = downloading.resolve("partial.tmp");
        Path strayRootTmp = tempDir.resolve("SLD.zip.12345.tmp");
        Path oldThumbZip = tempDir.resolve("M21.thumb.zip");

        Files.write(bulkFile, "{\"id\":\"bulk\"}\n".getBytes(StandardCharsets.UTF_8));
        Files.write(logFile, "download log\n".getBytes(StandardCharsets.UTF_8));
        Files.write(strayTmp, new byte[128]);
        Files.write(strayRootTmp, new byte[256]);
        Files.write(oldThumbZip, new byte[512]);

        ImagePlan plan = ImagePlan.builder("Clean temp files")
                .addTask(new CleanTempFilesPlanTask(tempDir, 3, 896L))
                .build();
        ImagePlanContext ctx = createTestContext(tempDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO);

        ImagePlanExecutionResult result = plan.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, result.getStatus());
        Assert.assertEquals(3, result.getTotalChangedCount());
        Assert.assertEquals(-896L, result.getTotalBytesDelta());
        Assert.assertFalse(result.isSuggestDownloadImages());

        Assert.assertFalse("Stray .tmp in downloading must be deleted", Files.exists(strayTmp));
        Assert.assertFalse("Stray root .tmp must be deleted", Files.exists(strayRootTmp));
        Assert.assertFalse("Outdated .thumb.zip must be deleted", Files.exists(oldThumbZip));
        Assert.assertTrue("Scryfall bulk cache MUST NEVER be deleted", Files.isRegularFile(bulkFile));
        Assert.assertTrue("Download log MUST NEVER be deleted", Files.isRegularFile(logFile));
    }

    @Test
    public void test_DeleteBrokenFiles_RemovesZeroByteCorruptArchivesAndZeroByteZipEntries_NeverDeletesLockedArchive() throws Exception {
        // User scenario: the user runs broken-file cleanup on a image collection containing a 0-byte card file, a corrupt
        // BAD.zip archive, a TS1.zip with one healthy card and one 0-byte entry, and a healthy LOCKED.zip currently
        // opened in another program. Broken items must be cleaned and trigger suggestDownloadImages=true, while
        // the locked healthy archive and healthy card inside TS1.zip must remain completely intact.
        byte[] validJpg = createValidJpgBytes(Color.GREEN);

        Path setFolder = Files.createDirectories(tempDir.resolve("M21"));
        Path zeroFile = setFolder.resolve("Broken Card.full.webp");
        Files.write(zeroFile, new byte[0]);
        Path healthyFile = setFolder.resolve("Healthy Card.full.jpg");
        Files.write(healthyFile, validJpg);

        Path corruptZip = tempDir.resolve("BAD.zip");
        Files.write(corruptZip, "not-a-valid-zip-header".getBytes(StandardCharsets.UTF_8));

        Path ts1Zip = tempDir.resolve("TS1.zip");
        writeStoredZip(ts1Zip, new String[]{"TS1/Good.full.jpg", "TS1/Zero.full.webp"},
                new byte[][]{validJpg, new byte[0]});

        Path lockedZip = tempDir.resolve("LOCKED.zip");
        writeStoredZip(lockedZip, new String[]{"LOCKED/Safe.full.jpg"}, new byte[][]{validJpg});

        boolean locked = lockedZip.toFile().setReadable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce unreadable permissions", locked && !Files.isReadable(lockedZip));
        try {
            ImagePlan plan = ImagePlan.builder("Clean broken files")
                    .addTask(new DeleteBrokenFilesPlanTask(tempDir, true, Collections.emptyList(), Collections.emptyMap(), 3))
                    .build();
            ImagePlanContext ctx = createTestContext(tempDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO);

            ImagePlanExecutionResult result = plan.execute(ctx);
            Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, result.getStatus());
            Assert.assertTrue("Removing broken images must recommend opening Download Images",
                    result.isSuggestDownloadImages());
            Assert.assertEquals(3, result.getTotalChangedCount()); // zeroFile + corruptZip + Zero.full.webp entry

            Assert.assertFalse("0-byte file must be deleted", Files.exists(zeroFile));
            Assert.assertTrue("Healthy file must stay intact", Files.isRegularFile(healthyFile));
            Assert.assertFalse("Structurally corrupt ZIP must be deleted", Files.exists(corruptZip));
            Assert.assertTrue("Locked healthy ZIP must NEVER be deleted", Files.isRegularFile(lockedZip));

            // TS1.zip must be cleanly rebuilt with STORED healthy entry and without the 0-byte entry
            try (ZipFile zf = new ZipFile(ts1Zip.toFile())) {
                Assert.assertNotNull(zf.getEntry("TS1/Good.full.jpg"));
                Assert.assertEquals(ZipEntry.STORED, zf.getEntry("TS1/Good.full.jpg").getMethod());
                Assert.assertNull("0-byte entry must be stripped from TS1.zip", zf.getEntry("TS1/Zero.full.webp"));
            }
        } finally {
            Assert.assertTrue(lockedZip.toFile().setReadable(true, false));
        }

        // Verify LOCKED.zip remained intact after unlocking
        try (ZipFile zf = new ZipFile(lockedZip.toFile())) {
            Assert.assertNotNull(zf.getEntry("LOCKED/Safe.full.jpg"));
        }
    }

    @Test
    public void test_CleanDuplicates_KeepsValidFallbackWhenPreferredWebpIsCorrupt_FolderAndZip() throws Exception {
        // User scenario: a image collection accumulated duplicate .webp + .jpg files for the same cards.
        // Cleaning duplicates under AUTO policy must keep valid .webp and remove redundant .jpg,
        // EXCEPT when .webp is corrupt - in that case it must keep the valid .jpg and delete the corrupt .webp.
        byte[] validJpg = createValidJpgBytes(Color.BLUE);
        byte[] corruptBytes = "<html>broken</html>".getBytes(StandardCharsets.UTF_8);

        // 1. Folder mode
        Path folderRoot = Files.createDirectories(tempDir.resolve("folder-mode"));
        Path sldDir = Files.createDirectories(folderRoot.resolve("SLD"));
        Path bothValidWebp = sldDir.resolve("Card A.full.webp");
        Path bothValidJpg = sldDir.resolve("Card A.full.jpg");
        Path corruptWebp = sldDir.resolve("Card B.full.webp");
        Path fallbackJpg = sldDir.resolve("Card B.full.jpg");
        Files.write(bothValidWebp, VALID_WEBP);
        Files.write(bothValidJpg, validJpg);
        Files.write(corruptWebp, corruptBytes);
        Files.write(fallbackJpg, validJpg);

        ImagePlan folderPlan = ImagePlan.builder("Clean folder duplicates")
                .addTask(new CleanDuplicatesPlanTask(folderRoot, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, 2, 0L))
                .build();
        ImagePlanExecutionResult folderRes = folderPlan.execute(
                createTestContext(folderRoot, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, folderRes.getStatus());
        Assert.assertEquals(2, folderRes.getTotalChangedCount());
        Assert.assertTrue("Valid .webp must be kept for Card A", Files.isRegularFile(bothValidWebp));
        Assert.assertFalse("Redundant .jpg must be deleted for Card A", Files.exists(bothValidJpg));
        Assert.assertFalse("Corrupt .webp must be deleted for Card B", Files.exists(corruptWebp));
        Assert.assertTrue("Valid fallback .jpg MUST be preserved for Card B", Files.isRegularFile(fallbackJpg));

        // 2. ZIP mode
        Path zipRoot = Files.createDirectories(tempDir.resolve("zip-mode"));
        Path sldZip = zipRoot.resolve("SLD.zip");
        writeStoredZip(sldZip,
                new String[]{"SLD/Card A.full.webp", "SLD/Card A.full.jpg", "SLD/Card B.full.webp", "SLD/Card B.full.jpg"},
                new byte[][]{VALID_WEBP, validJpg, corruptBytes, validJpg});

        ImagePlan zipPlan = ImagePlan.builder("Clean zip duplicates")
                .addTask(new CleanDuplicatesPlanTask(zipRoot, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, 2, 0L))
                .build();
        ImagePlanExecutionResult zipRes = zipPlan.execute(
                createTestContext(zipRoot, ImageStorageType.ZIP, ImageFormatPolicy.AUTO));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, zipRes.getStatus());
        Assert.assertEquals(2, zipRes.getTotalChangedCount());
        try (ZipFile zf = new ZipFile(sldZip.toFile())) {
            Assert.assertNotNull(zf.getEntry("SLD/Card A.full.webp"));
            Assert.assertNull(zf.getEntry("SLD/Card A.full.jpg"));
            Assert.assertNull(zf.getEntry("SLD/Card B.full.webp"));
            Assert.assertNotNull("Valid fallback .jpg must survive inside ZIP", zf.getEntry("SLD/Card B.full.jpg"));
        }
    }

    @Test
    public void test_FixWrongExtension_RenamesJpgSavedAsWebpOffline_FolderAndZip() throws Exception {
        // User scenario: an earlier XMage build saved real JPEG images with a .webp extension.
        // The offline repair task must rename valid mismatched images to .jpg locally without touching Scryfall,
        // and must leave corrupt non-image stubs untouched for DeleteBrokenFilesPlanTask.
        byte[] validJpg = createValidJpgBytes(Color.RED);
        byte[] htmlStub = "<html>404</html>".getBytes(StandardCharsets.UTF_8);

        // 1. Folder mode
        Path folderRoot = Files.createDirectories(tempDir.resolve("fix-ext-folder"));
        Path sldDir = Files.createDirectories(folderRoot.resolve("SLD"));
        Path wrongWebp = sldDir.resolve("Lightning Bolt.full.webp");
        Path brokenStub = sldDir.resolve("Broken.full.webp");
        Files.write(wrongWebp, validJpg);
        Files.write(brokenStub, htmlStub);

        ImagePlan folderPlan = ImagePlan.builder("Fix folder extensions")
                .addTask(new FixWrongExtensionPlanTask())
                .build();
        ImagePlanExecutionResult folderRes = folderPlan.execute(
                createTestContext(folderRoot, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, folderRes.getStatus());
        Assert.assertEquals(1, folderRes.getTotalChangedCount());
        Assert.assertFalse(Files.exists(wrongWebp));
        Assert.assertArrayEquals(validJpg, Files.readAllBytes(sldDir.resolve("Lightning Bolt.full.jpg")));
        Assert.assertTrue("Corrupt HTML stub must not be renamed by extension-fix task", Files.isRegularFile(brokenStub));

        // 2. ZIP mode
        Path zipRoot = Files.createDirectories(tempDir.resolve("fix-ext-zip"));
        Path sldZip = zipRoot.resolve("SLD.zip");
        writeStoredZip(sldZip,
                new String[]{"SLD/Lightning Bolt.full.webp", "SLD/Valid.full.webp"},
                new byte[][]{validJpg, VALID_WEBP});

        ImagePlan zipPlan = ImagePlan.builder("Fix zip extensions")
                .addTask(new FixWrongExtensionPlanTask())
                .build();
        ImagePlanExecutionResult zipRes = zipPlan.execute(
                createTestContext(zipRoot, ImageStorageType.ZIP, ImageFormatPolicy.AUTO));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, zipRes.getStatus());
        Assert.assertEquals(1, zipRes.getTotalChangedCount());
        try (ZipFile zf = new ZipFile(sldZip.toFile())) {
            Assert.assertNull(zf.getEntry("SLD/Lightning Bolt.full.webp"));
            Assert.assertNotNull(zf.getEntry("SLD/Lightning Bolt.full.jpg"));
            Assert.assertNotNull(zf.getEntry("SLD/Valid.full.webp"));
        }
    }

    @Test
    public void test_ImagePlan_SequentialConfigSwitchProgressAndWriteLockProtection() throws Exception {
        // User scenario: the user applies a storage settings switch (e.g. changing folder/mode) via the Wizard.
        // While another download holds the write lock, the plan must fail cleanly with LOCK_BUSY; once free,
        // tasks execute in order, report progress, and persist the updated settings cleanly.
        Path newTarget = Files.createDirectories(tempDir.resolve("new-collection"));
        AtomicReference<String> appliedSummary = new AtomicReference<>();
        List<String> progressEvents = new ArrayList<>();

        ImagePlan plan = ImagePlan.builder("Switch folder and policy")
                .targetPreview(newTarget, ImageStorageType.ZIP, ImageFormatPolicy.JPG)
                .suggestDownloadSymbols(true)
                .addTask(new SwitchStorageConfigPlanTask(false, newTarget, ImageStorageType.ZIP, ImageFormatPolicy.JPG))
                .build();

        ImagePlanContext ctx = ImagePlanContext.builder(tempDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO)
                .catalog(Collections.emptyList())
                .refreshClientCaches(false)
                .settingsApplier((useDefault, targetRoot, type, policy) ->
                        appliedSummary.set(useDefault + "|" + targetRoot + "|" + type + "|" + policy))
                .progressListener(new ImagePlanProgressListener() {
                    @Override
                    public void onTaskStarted(int taskIndex, int totalTasks, ImagePlanTask task) {
                        progressEvents.add("START:" + task.getId());
                    }

                    @Override
                    public void onTaskProgress(int taskIndex, int totalTasks, int currentItem, int totalItems, String detail) {
                        // tracked via start/finish
                    }

                    @Override
                    public void onTaskFinished(int taskIndex, int totalTasks, ImagePlanTask task, ImagePlanTaskResult result) {
                        progressEvents.add("END:" + task.getId() + ":" + result.getStatus());
                    }
                })
                .build();

        // 1. Blocked cleanly while another operation holds exclusive write lock
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            try (ImageStorageManager.WriteLockGuard guard = ImageStorageManager.tryLockForWrite("Images Download")) {
                Assert.assertNotNull(guard);
                locked.countDown();
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        holder.start();
        Assert.assertTrue(locked.await(5, TimeUnit.SECONDS));
        try {
            ImagePlanExecutionResult busy = plan.execute(ctx);
            Assert.assertEquals(ImagePlanExecutionResult.Status.LOCK_BUSY, busy.getStatus());
            Assert.assertTrue(busy.getErrorMessage().contains("Images Download"));
            Assert.assertNull(appliedSummary.get());
        } finally {
            release.countDown();
            holder.join(5000);
        }

        // 2. Succeeds once lock is free
        Assert.assertTrue(plan.validateAll(ctx).isEmpty());
        ImagePlanExecutionResult ok = plan.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, ok.getStatus());
        Assert.assertTrue(ok.isSuggestDownloadSymbols());
        Assert.assertEquals("false|" + newTarget.toAbsolutePath().normalize() + "|ZIP|JPG", appliedSummary.get());
        Assert.assertEquals(newTarget.toAbsolutePath().normalize(), ctx.getActiveRootPath());
        Assert.assertEquals(ImageStorageType.ZIP, ctx.getActiveStorageType());
        Assert.assertEquals(ImageFormatPolicy.JPG, ctx.getActiveFormatPolicy());
        Assert.assertEquals(2, progressEvents.size());
        Assert.assertEquals("START:" + SwitchStorageConfigPlanTask.TASK_ID, progressEvents.get(0));
        Assert.assertEquals("END:" + SwitchStorageConfigPlanTask.TASK_ID + ":SUCCESS", progressEvents.get(1));
    }

    @Test
    public void test_DeleteBrokenFiles_RefusesToDeleteLockedOrRepairedExplicitFiles() throws Exception {
        // User scenario: between a Deep Diagnostics scan and clicking Start, a file either becomes locked by an
        // external program or was replaced by a valid image. DeleteBrokenFilesPlanTask must re-verify explicit
        // targets right before deleting: remove only genuinely corrupt files, skip healthy ones, and never delete locked ones.
        Path folderRoot = Files.createDirectories(tempDir.resolve("reverify-delete"));
        Path setDir = Files.createDirectories(folderRoot.resolve("SLD"));
        Path lockedHealthy = setDir.resolve("Locked.full.webp");
        Path nowHealthy = setDir.resolve("Repaired.full.webp");
        Path reallyCorrupt = setDir.resolve("Corrupt.full.jpg");
        Files.write(lockedHealthy, VALID_WEBP);
        Files.write(nowHealthy, VALID_WEBP);
        Files.write(reallyCorrupt, "<html>503</html>".getBytes(StandardCharsets.UTF_8));

        boolean locked = lockedHealthy.toFile().setReadable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce unreadable permissions", locked && !Files.isReadable(lockedHealthy));
        try {
            DeleteBrokenFilesPlanTask task = new DeleteBrokenFilesPlanTask(
                    folderRoot,
                    false,
                    Arrays.asList(lockedHealthy, nowHealthy, reallyCorrupt),
                    Collections.emptyMap(),
                    3
            );
            ImagePlanExecutionResult res = ImagePlan.builder("Re-verify broken delete")
                    .addTask(task)
                    .build()
                    .execute(createTestContext(folderRoot, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO));
            Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, res.getStatus());
            Assert.assertEquals("Only genuinely corrupt HTML stub may be deleted", 1, res.getTotalChangedCount());
            Assert.assertFalse(Files.exists(reallyCorrupt));
            Assert.assertTrue("Valid image must be skipped, never deleted", Files.isRegularFile(nowHealthy));
            Assert.assertTrue("Locked image must NEVER be deleted", Files.isRegularFile(lockedHealthy));
            Assert.assertTrue(res.getTotalErrorCount() >= 1);
            Assert.assertTrue(res.getTotalSkippedCount() >= 1);
        } finally {
            Assert.assertTrue(lockedHealthy.toFile().setReadable(true, false));
        }
        Assert.assertArrayEquals(VALID_WEBP, Files.readAllBytes(lockedHealthy));
    }

    @Test
    public void test_ZipArchiveRewriteHelper_ZipExceptionBeforeLoopCompletes_NeverDeletesArchive() throws Exception {
        // User scenario: a ZIP rewrite task attempts to rewrite an archive, but opening or reading it fails with
        // ZipException before any entries are copied. The helper must propagate the error and leave the original
        // file untouched instead of mistaking 0 written entries for an intentionally emptied archive.
        Path fakeZip = tempDir.resolve("UNEXPECTED.zip");
        byte[] originalPayload = "not-a-valid-zip-file".getBytes(StandardCharsets.UTF_8);
        Files.write(fakeZip, originalPayload);

        try {
            ZipArchiveRewriteHelper.rewriteZipArchive(
                    fakeZip,
                    Collections.singleton("SLD/Card.full.jpg"),
                    Collections.emptyMap()
            );
            Assert.fail("Expected ZipException when opening unreadable/non-ZIP archive");
        } catch (ZipException expected) {
            // expected
        }
        Assert.assertTrue("Archive file must NOT be deleted when rewrite fails before loop completes",
                Files.isRegularFile(fakeZip));
        Assert.assertArrayEquals(originalPayload, Files.readAllBytes(fakeZip));
    }

    @Test
    public void test_CleanDuplicatesAndFixWrongExtension_SkipSafelyWhenTargetOrPreferredFileIsLocked() throws Exception {
        // User scenario 1: card has duplicate .webp + .jpg in folder mode, and the preferred .webp is currently
        // open/locked in another program. CleanDuplicatesPlanTask must skip that card cleanly without deleting either copy.
        // User scenario 2: card has JPEG saved as .webp alongside a locked healthy .jpg. FixWrongExtensionPlanTask
        // must abort cleanly on that file instead of mistaking the locked .jpg for corrupt and overwriting it.
        byte[] jpgA = createValidJpgBytes(Color.ORANGE);
        byte[] jpgB = createValidJpgBytes(Color.CYAN);

        // 1. CleanDuplicates with locked preferred .webp
        Path dedupRoot = Files.createDirectories(tempDir.resolve("dedup-locked"));
        Path dedupSet = Files.createDirectories(dedupRoot.resolve("M21"));
        Path lockedWebp = dedupSet.resolve("Bolt.full.webp");
        Path healthyJpg = dedupSet.resolve("Bolt.full.jpg");
        Files.write(lockedWebp, VALID_WEBP);
        Files.write(healthyJpg, jpgA);

        // 2. FixWrongExtension with locked existing .jpg target
        Path extRoot = Files.createDirectories(tempDir.resolve("ext-locked"));
        Path extSet = Files.createDirectories(extRoot.resolve("M21"));
        Path wrongWebp = extSet.resolve("Bolt.full.webp");
        Path lockedTargetJpg = extSet.resolve("Bolt.full.jpg");
        Files.write(wrongWebp, jpgB);
        Files.write(lockedTargetJpg, jpgA);

        boolean locked1 = lockedWebp.toFile().setReadable(false, false);
        boolean locked2 = lockedTargetJpg.toFile().setReadable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce unreadable permissions",
                locked1 && locked2 && !Files.isReadable(lockedWebp) && !Files.isReadable(lockedTargetJpg));
        try {
            ImagePlanExecutionResult dedupRes = ImagePlan.builder("Dedup locked")
                    .addTask(new CleanDuplicatesPlanTask(dedupRoot, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, 1, 0L))
                    .build()
                    .execute(createTestContext(dedupRoot, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO));
            Assert.assertEquals(0, dedupRes.getTotalChangedCount());
            Assert.assertTrue(dedupRes.getTotalErrorCount() >= 1);
            Assert.assertTrue(dedupRes.getTotalSkippedCount() >= 1);
            Assert.assertTrue("Locked .webp must stay untouched", Files.isRegularFile(lockedWebp));
            Assert.assertTrue("Companion .jpg must stay untouched while group is locked", Files.isRegularFile(healthyJpg));

            ImagePlanExecutionResult extRes = ImagePlan.builder("Fix ext locked")
                    .addTask(new FixWrongExtensionPlanTask(extRoot, ImageStorageType.FOLDER, null, null, 1))
                    .build()
                    .execute(createTestContext(extRoot, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO));
            Assert.assertEquals(0, extRes.getTotalChangedCount());
            Assert.assertTrue(extRes.getTotalErrorCount() >= 1);
            Assert.assertTrue("Mismatched source must remain untouched on locked target", Files.isRegularFile(wrongWebp));
            Assert.assertTrue("Locked target .jpg must remain untouched", Files.isRegularFile(lockedTargetJpg));
        } finally {
            Assert.assertTrue(lockedWebp.toFile().setReadable(true, false));
            Assert.assertTrue(lockedTargetJpg.toFile().setReadable(true, false));
        }

        Assert.assertArrayEquals("Original locked .jpg bytes must NOT be overwritten",
                jpgA, Files.readAllBytes(lockedTargetJpg));
    }

    private static ImagePlanContext createTestContext(Path root, ImageStorageType type, ImageFormatPolicy policy) {
        return ImagePlanContext.builder(root, type, policy)
                .catalog(Collections.emptyList())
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

    private static void writeStoredZip(Path zipPath, String[] entryNames, byte[][] payloads) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            for (int i = 0; i < entryNames.length; i++) {
                byte[] data = payloads[i];
                CRC32 crc = new CRC32();
                crc.update(data);
                ZipEntry entry = new ZipEntry(entryNames[i]);
                entry.setMethod(ZipEntry.STORED);
                entry.setSize(data.length);
                entry.setCompressedSize(data.length);
                entry.setCrc(crc.getValue());
                zos.putNextEntry(entry);
                zos.write(data);
                zos.closeEntry();
            }
        }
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
