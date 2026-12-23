package org.mage.plugins.card.images.wizard.diag;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.ImagePlanContext;
import org.mage.plugins.card.images.wizard.plans.ImagePlanExecutionResult;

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
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Images: unit tests for deep ContentAndFormatHealthCheck and full Diagnostics -> Fix Plan integration (IW3b-2)
 * <p>
 * Covers user-facing scenarios:
 * - Quick scan skips content inspection so routine checks finish quickly
 * - Deep magic-byte scan finds real JPEG saved as .webp and HTML error pages saved as .jpg in both Folder and ZIP modes,
 *   and executing the generated fix plan renames valid images offline while deleting corrupt HTML stubs
 * - Full-decode scan additionally catches truncated JPEG images (valid JPEG header, broken body) and removes them
 *
 * @author JayDi85
 */
public class ImageDiagnosticsDeepChecksTest {

    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-diag-deep-test");
    }

    @After
    public void tearDown() throws Exception {
        deleteRecursively(tempDir);
    }

    @Test
    public void test_DeepMagicScanAndOfflineRepair_FolderAndZip() throws Exception {
        // User scenario: a player runs Deep Scan on an image collection containing real JPEG bytes saved as .webp
        // (from an earlier build) and an HTML 502 error page saved as .jpg. Quick scan must skip content checks;
        // Deep scan must flag both, and executing the generated fix plan must rename the valid image locally and
        // delete the corrupt HTML stub (recommending Download Images to replace only the deleted broken card).
        byte[] validJpg = createValidJpgBytes(Color.MAGENTA);
        byte[] htmlError = "<html><body>502 Bad Gateway</body></html>".getBytes(StandardCharsets.UTF_8);

        // 1. Folder mode
        Path folderRoot = Files.createDirectories(tempDir.resolve("deep-folder"));
        Path sldDir = Files.createDirectories(folderRoot.resolve("SLD"));
        Files.write(sldDir.resolve("Bolt.full.webp"), validJpg);      // real JPG under .webp
        Files.write(sldDir.resolve("HtmlError.full.jpg"), htmlError); // HTML stub under .jpg
        Files.write(sldDir.resolve("Healthy.full.webp"), VALID_WEBP); // valid WebP

        ImageDiagnosticsRunner deepOnly = new ImageDiagnosticsRunner(
                Collections.singletonList(new ContentAndFormatHealthCheck())
        );
        ImageCollectionSnapshot folderSnap = ImageCollectionSnapshot.capture(
                folderRoot, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );

        Assert.assertTrue("Quick scan must skip deep content check",
                deepOnly.run(folderSnap, ImageDiagnosticsMode.QUICK).getIssues().isEmpty());

        ImageDiagnosticsReport magicReport = deepOnly.run(folderSnap, ImageDiagnosticsMode.DEEP_MAGIC);
        Assert.assertEquals(1, magicReport.getErrorCount());
        Assert.assertEquals(1, magicReport.getWarningCount());

        ImagePlan fixPlan = magicReport.buildFixPlan(magicReport.getDefaultSelectedFixIssues());
        ImagePlanExecutionResult res = fixPlan.execute(createContext(folderRoot, ImageStorageType.FOLDER));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, res.getStatus());
        Assert.assertTrue(res.isSuggestDownloadImages());

        Assert.assertFalse("Wrong .webp must be renamed", Files.exists(sldDir.resolve("Bolt.full.webp")));
        Assert.assertArrayEquals("Valid JPEG must survive under .jpg", validJpg, Files.readAllBytes(sldDir.resolve("Bolt.full.jpg")));
        Assert.assertFalse("Corrupt HTML stub must be deleted", Files.exists(sldDir.resolve("HtmlError.full.jpg")));
        Assert.assertTrue("Healthy WebP must remain untouched", Files.isRegularFile(sldDir.resolve("Healthy.full.webp")));

        // Re-running Deep scan after fixes must report 0 issues
        ImageCollectionSnapshot afterFolder = ImageCollectionSnapshot.capture(
                folderRoot, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );
        Assert.assertTrue(deepOnly.run(afterFolder, ImageDiagnosticsMode.DEEP_FULL_DECODE).getIssues().isEmpty());

        // 2. ZIP mode
        Path zipRoot = Files.createDirectories(tempDir.resolve("deep-zip"));
        Path sldZip = zipRoot.resolve("SLD.zip");
        writeStoredZip(sldZip,
                new String[]{"SLD/Bolt.full.webp", "SLD/HtmlError.full.jpg", "SLD/Healthy.full.webp"},
                new byte[][]{validJpg, htmlError, VALID_WEBP});

        ImageCollectionSnapshot zipSnap = ImageCollectionSnapshot.capture(
                zipRoot, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO
        );
        ImageDiagnosticsReport zipReport = deepOnly.run(zipSnap, ImageDiagnosticsMode.DEEP_MAGIC);
        Assert.assertEquals(1, zipReport.getErrorCount());
        Assert.assertEquals(1, zipReport.getWarningCount());

        ImagePlanExecutionResult zipRes = zipReport.buildFixPlan(zipReport.getDefaultSelectedFixIssues())
                .execute(createContext(zipRoot, ImageStorageType.ZIP));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, zipRes.getStatus());

        try (ZipFile zf = new ZipFile(sldZip.toFile())) {
            Assert.assertNull(zf.getEntry("SLD/Bolt.full.webp"));
            Assert.assertNotNull(zf.getEntry("SLD/Bolt.full.jpg"));
            Assert.assertNull(zf.getEntry("SLD/HtmlError.full.jpg"));
            Assert.assertNotNull(zf.getEntry("SLD/Healthy.full.webp"));
        }
    }

    @Test
    public void test_FullDecodeScan_CatchesTruncatedJpegThatPassesHeaderOnlyCheck() throws Exception {
        // User scenario: a card download was cut off mid-stream leaving a valid JPEG header (FF D8 FF) followed
        // by truncated garbage. Magic-byte scan sees a JPEG header, while Full Decode catches the broken stream
        // and deletes it cleanly so the user can re-download that card.
        byte[] fullJpg = createValidJpgBytes(Color.BLUE);
        byte[] truncatedJpg = Arrays.copyOf(fullJpg, Math.min(48, fullJpg.length / 4));

        Path folderRoot = Files.createDirectories(tempDir.resolve("full-decode"));
        Path m21Dir = Files.createDirectories(folderRoot.resolve("M21"));
        Path truncFile = m21Dir.resolve("Truncated.full.jpg");
        Files.write(truncFile, truncatedJpg);

        ImageDiagnosticsRunner deepOnly = new ImageDiagnosticsRunner(
                Collections.singletonList(new ContentAndFormatHealthCheck())
        );
        ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                folderRoot, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );

        Assert.assertTrue("Header-only magic check does not catch truncated JPEG body",
                deepOnly.run(snap, ImageDiagnosticsMode.DEEP_MAGIC).getIssues().isEmpty());

        ImageDiagnosticsReport fullReport = deepOnly.run(snap, ImageDiagnosticsMode.DEEP_FULL_DECODE);
        Assert.assertEquals(1, fullReport.getErrorCount());
        Assert.assertEquals(ContentAndFormatHealthCheck.CHECK_ID_CORRUPT_CONTENT, fullReport.getIssues().get(0).getCheckId());

        ImagePlanExecutionResult execRes = fullReport.buildFixPlan(fullReport.getDefaultSelectedFixIssues())
                .execute(createContext(folderRoot, ImageStorageType.FOLDER));
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, execRes.getStatus());
        Assert.assertFalse("Truncated JPEG must be deleted after executing full-decode fix plan", Files.exists(truncFile));
    }

    @Test
    public void test_DeepCheck_LockedUnreadableFolderImage_ReportsWarningAndNeverQueuesForDeletion() throws Exception {
        // User scenario: a player runs Deep Scan (or Full Decode) while a healthy card image in a set folder is
        // locked by another program (for example an image editor or antivirus on Windows). Diagnostics must report
        // a non-destructive WARNING without any delete fix, and the healthy image must survive even after unlocking.
        Path folderRoot = Files.createDirectories(tempDir.resolve("deep-locked"));
        Path sldDir = Files.createDirectories(folderRoot.resolve("SLD"));
        Path lockedCard = sldDir.resolve("Open In Editor.full.webp");
        Files.write(lockedCard, VALID_WEBP);

        boolean locked = lockedCard.toFile().setReadable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce unreadable permissions", locked && !Files.isReadable(lockedCard));
        try {
            ImageDiagnosticsRunner deepOnly = new ImageDiagnosticsRunner(
                    Collections.singletonList(new ContentAndFormatHealthCheck())
            );
            ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                    folderRoot, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
            );

            for (ImageDiagnosticsMode mode : new ImageDiagnosticsMode[]{
                    ImageDiagnosticsMode.DEEP_MAGIC, ImageDiagnosticsMode.DEEP_FULL_DECODE}) {
                ImageDiagnosticsReport report = deepOnly.run(snap, mode);
                Assert.assertEquals("Locked file must NEVER be reported as a corrupt ERROR in " + mode,
                        0, report.getErrorCount());
                Assert.assertEquals("Locked file must emit one non-destructive WARNING in " + mode,
                        1, report.getWarningCount());
                ImageHealthIssue issue = report.getIssues().get(0);
                Assert.assertEquals(ContentAndFormatHealthCheck.CHECK_ID_UNREADABLE, issue.getCheckId());
                Assert.assertFalse("Locked-file warning must NEVER offer a delete fix", issue.hasFix());
                Assert.assertTrue("Default fix plan must be empty for locked files",
                        report.buildFixPlan(report.getDefaultSelectedFixIssues()).isEmpty());
            }
        } finally {
            Assert.assertTrue(lockedCard.toFile().setReadable(true, false));
        }

        Assert.assertArrayEquals("Healthy image must remain completely intact after unlocking",
                VALID_WEBP, Files.readAllBytes(lockedCard));
    }

    private static ImagePlanContext createContext(Path root, ImageStorageType type) {
        return ImagePlanContext.builder(root, type, ImageFormatPolicy.AUTO)
                .catalog(Collections.emptyList())
                .refreshClientCaches(false)
                .settingsApplier((u, r, t, p) -> {
                    // no-op
                })
                .build();
    }

    private static byte[] createValidJpgBytes(Color color) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(color);
            g.fillRect(0, 0, 32, 32);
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
