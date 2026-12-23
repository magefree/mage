package org.mage.plugins.card.images;

import mage.client.dialog.PreferencesDialog;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.storage.ZipImageStorage;
import org.mage.plugins.card.images.wizard.plans.CleanTempFilesPlanTask;
import org.mage.plugins.card.images.wizard.plans.DeleteBrokenFilesPlanTask;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.ImagePlanContext;
import org.mage.plugins.card.images.wizard.plans.ImagePlanExecutionResult;
import org.mage.plugins.card.images.wizard.plans.MoveOrCopyCollectionPlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;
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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Images: unit tests for ImageCollectionPathGuard fool-proof folder protection (IW3c-3)
 * <p>
 * Covers real-world safety scenarios:
 * - blocking drive/filesystem roots, OS user home, direct personal folders (Desktop, Documents, Downloads, OneDrive),
 *   and Program Files / OS system directories as targets while still allowing moving OUT of legacy Program Files
 * - detecting and blocking foreign non-empty folders (XMage install root, code projects, documents, personal photos)
 * - allowing empty folders and valid XMage ZIP / Folder collections
 * - preventing startup cleanup, temp cleanup, and broken-file deletion from touching files inside foreign folders
 * - ensuring MoveOrCopyCollectionPlanTask moves only recognized set folders/ZIPs and leaves stray unrelated items untouched
 *
 * @author JayDi85
 */
public class ImageCollectionPathGuardTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-path-guard-test");
    }

    @After
    public void tearDown() throws Exception {
        deleteRecursively(tempDir);
    }

    @Test
    public void test_ForbiddenRoots_BlocksDriveRootUserHomePersonalDirsAndSystemTargets_AllowsLegacySource() throws Exception {
        // User scenario: a user accidentally picks /, their OS home folder, Desktop, Documents, Downloads, or
        // Program Files as the target for their image collection. All must be rejected, while a dedicated subfolder
        // (Documents/xmage-images) is allowed and moving OUT of legacy Program Files/XMage/plugins/images is allowed.
        Path fakeHome = Files.createDirectories(tempDir.resolve("fake-home"));
        Path fsRoot = tempDir.toAbsolutePath().getRoot();
        Assert.assertNotNull(fsRoot);

        // Filesystem root blocked as both target and source
        Assert.assertNotNull("Filesystem root must be blocked as target",
                ImageCollectionPathGuard.validateTargetCollectionPath(fsRoot, fakeHome));
        Assert.assertNotNull("Filesystem root must be blocked as source",
                ImageCollectionPathGuard.validateSourceCollectionPath(fsRoot, fakeHome));

        // User home and direct personal folders blocked
        Assert.assertNotNull("User home directly must be blocked",
                ImageCollectionPathGuard.validateTargetCollectionPath(fakeHome, fakeHome));
        for (String personal : new String[]{"Desktop", "Documents", "Downloads", "Pictures", "OneDrive"}) {
            Path personalDir = Files.createDirectories(fakeHome.resolve(personal));
            Assert.assertNotNull("Direct personal folder must be blocked: " + personal,
                    ImageCollectionPathGuard.validateTargetCollectionPath(personalDir, fakeHome));
            Assert.assertNotNull("Direct personal folder must be blocked as source/cleanup: " + personal,
                    ImageCollectionPathGuard.validateSafeForCleanup(personalDir, fakeHome));
        }

        // Dedicated empty subfolder inside Documents or ~/xmage/images is allowed
        Path dedicatedSub = fakeHome.resolve("Documents").resolve("xmage-images");
        Assert.assertNull("Dedicated subfolder must be allowed",
                ImageCollectionPathGuard.validateTargetCollectionPath(dedicatedSub, fakeHome));
        Path defaultUserImages = fakeHome.resolve("xmage").resolve("images");
        Assert.assertNull("Default ~/xmage/images must be allowed",
                ImageCollectionPathGuard.validateTargetCollectionPath(defaultUserImages, fakeHome));

        // Program Files blocked as TARGET, while legacy Program Files/XMage/plugins/images allowed as SOURCE
        Path programFilesRoot = Files.createDirectories(tempDir.resolve("Program Files"));
        Path legacyInProgramFiles = Files.createDirectories(programFilesRoot.resolve("XMage").resolve("plugins").resolve("images"));
        Files.write(legacyInProgramFiles.resolve("SLD.zip"), new byte[]{1, 2, 3});

        Assert.assertNotNull("Program Files root must be blocked as target",
                ImageCollectionPathGuard.validateTargetCollectionPath(programFilesRoot, fakeHome));
        Assert.assertNotNull("Program Files root must be blocked as source",
                ImageCollectionPathGuard.validateSourceCollectionPath(programFilesRoot, fakeHome));
        Assert.assertNotNull("Subfolder inside Program Files must be blocked as target",
                ImageCollectionPathGuard.validateTargetCollectionPath(legacyInProgramFiles, fakeHome));
        Assert.assertNull("Existing legacy collection inside Program Files must be allowed as SOURCE so user can move out",
                ImageCollectionPathGuard.validateSourceCollectionPath(legacyInProgramFiles, fakeHome));
    }

    @Test
    public void test_ForeignFolders_BlocksXmageInstallProjectDocsAndPhotos_AllowsEmptyAndCollections() throws Exception {
        // User scenario: a user accidentally selects the XMage installation folder (mage-client/), a code repository,
        // a documents folder, or a personal photo folder as their image collection target. Each must be blocked with
        // a clear message, while an empty folder (even with OS metadata) or real XMage collection is accepted.
        Path fakeHome = Files.createDirectories(tempDir.resolve("home"));

        // 1. XMage install folder (contains lib/, plugins/, mage-client.jar)
        Path xmageInstall = Files.createDirectories(tempDir.resolve("mage-client"));
        Files.createDirectories(xmageInstall.resolve("lib"));
        Files.createDirectories(xmageInstall.resolve("plugins"));
        Files.write(xmageInstall.resolve("mage-client.jar"), new byte[]{1, 2});
        Assert.assertNotNull("XMage install root must be rejected",
                ImageCollectionPathGuard.validateTargetCollectionPath(xmageInstall, fakeHome));

        // 2. Software project folder (.git + src + pom.xml)
        Path projectDir = Files.createDirectories(tempDir.resolve("my-project"));
        Files.createDirectories(projectDir.resolve(".git"));
        Files.write(projectDir.resolve("pom.xml"), "<project/>".getBytes(StandardCharsets.UTF_8));
        Assert.assertNotNull("Code project folder must be rejected",
                ImageCollectionPathGuard.validateTargetCollectionPath(projectDir, fakeHome));

        // 3. Documents folder with PDF/DOCX
        Path docsDir = Files.createDirectories(tempDir.resolve("my-docs"));
        Files.write(docsDir.resolve("taxes-2026.pdf"), "%PDF".getBytes(StandardCharsets.UTF_8));
        Assert.assertNotNull("Documents folder must be rejected",
                ImageCollectionPathGuard.validateTargetCollectionPath(docsDir, fakeHome));

        // 4. Personal photo album (no .full. card images)
        Path photosDir = Files.createDirectories(tempDir.resolve("my-photos"));
        Files.write(photosDir.resolve("vacation.jpg"), createValidJpgBytes(Color.BLUE));
        Path album = Files.createDirectories(photosDir.resolve("2025"));
        Files.write(album.resolve("IMG_0001.jpg"), createValidJpgBytes(Color.BLUE));
        Assert.assertNotNull("Personal photo folder must be rejected",
                ImageCollectionPathGuard.validateTargetCollectionPath(photosDir, fakeHome));

        // 5. Empty folder (ignoring OS metadata files like .DS_Store / Thumbs.db) -> ALLOWED
        Path emptyDir = Files.createDirectories(tempDir.resolve("fresh-images"));
        Files.write(emptyDir.resolve(".DS_Store"), new byte[]{1});
        Files.write(emptyDir.resolve("Thumbs.db"), new byte[]{1});
        Assert.assertNull("Empty folder (with only OS junk) must be allowed",
                ImageCollectionPathGuard.validateTargetCollectionPath(emptyDir, fakeHome));

        // 6. Valid XMage ZIP collection -> ALLOWED
        Path zipCol = Files.createDirectories(tempDir.resolve("zip-collection"));
        Files.write(zipCol.resolve("SLD.zip"), new byte[]{1, 2, 3});
        Files.createDirectories(zipCol.resolve("symbols"));
        Assert.assertNull("Valid XMage ZIP collection must be allowed",
                ImageCollectionPathGuard.validateTargetCollectionPath(zipCol, fakeHome));

        // 7. Valid XMage Folder collection -> ALLOWED
        Path folderCol = Files.createDirectories(tempDir.resolve("folder-collection"));
        Files.write(Files.createDirectories(folderCol.resolve("M21")).resolve("Lightning Bolt.full.jpg"),
                createValidJpgBytes(Color.RED));
        Assert.assertNull("Valid XMage Folder collection must be allowed",
                ImageCollectionPathGuard.validateTargetCollectionPath(folderCol, fakeHome));
    }

    @Test
    public void test_PlanTasksAndStartupCleanup_RefuseToModifyOrDeleteFilesInForeignFolder() throws Exception {
        // User scenario: if a foreign folder containing user documents/code is ever passed to Move, Switch,
        // Temp Cleanup, Broken-File Cleanup, or startup checkAndFixImageFiles(), every operation must refuse
        // cleanly and NEVER delete .tmp or 0-byte files (such as __init__.py) inside that foreign folder.
        Path validSrc = Files.createDirectories(tempDir.resolve("valid-src"));
        Files.write(validSrc.resolve("SLD.zip"), new byte[]{1, 2, 3});

        Path foreignDir = Files.createDirectories(tempDir.resolve("foreign-python-app"));
        Files.createDirectories(foreignDir.resolve(".git"));
        Path zeroMarker = Files.createDirectories(foreignDir.resolve("pkg")).resolve("__init__.py");
        Files.write(zeroMarker, new byte[0]);
        Path strayTmp = foreignDir.resolve("editor.tmp");
        Files.write(strayTmp, "unsaved".getBytes(StandardCharsets.UTF_8));
        Path appScript = foreignDir.resolve("main.py");
        Files.write(appScript, "print('ok')\n".getBytes(StandardCharsets.UTF_8));

        ImagePlanContext ctx = ImagePlanContext.builder(validSrc, ImageStorageType.ZIP, ImageFormatPolicy.AUTO)
                .catalog(Collections.emptyList())
                .refreshClientCaches(false)
                .settingsApplier((u, r, t, p) -> {
                    // no-op
                })
                .build();

        // 1. Move and Switch reject foreign target at validation
        Assert.assertNotNull(new MoveOrCopyCollectionPlanTask(validSrc, foreignDir, ImageStorageType.ZIP, true, 1024L).validate(ctx));
        Assert.assertNotNull(new SwitchStorageConfigPlanTask(false, foreignDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO).validate(ctx));

        // 2. CleanTempFiles and DeleteBrokenFiles refuse to execute on foreign folder
        ImagePlanExecutionResult tempRes = ImagePlan.builder("Clean temp on foreign")
                .addTask(new CleanTempFilesPlanTask(foreignDir, 1, 7L))
                .build()
                .execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.FAILED, tempRes.getStatus());

        ImagePlanExecutionResult brokenRes = ImagePlan.builder("Delete broken on foreign")
                .addTask(new DeleteBrokenFilesPlanTask(foreignDir, true, Collections.emptyList(), Collections.emptyMap(), 1))
                .build()
                .execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.FAILED, brokenRes.getStatus());

        Assert.assertTrue("0-byte __init__.py in foreign folder must NEVER be deleted", Files.isRegularFile(zeroMarker));
        Assert.assertTrue(".tmp file in foreign folder must NEVER be deleted", Files.isRegularFile(strayTmp));

        // 3. Startup CardImageUtils.checkAndFixImageFiles also refuses to clean foreign folder
        String prevUseDefault = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "true");
        String prevPath = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, "");
        try {
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, foreignDir.toString());
            ImageStorageManager.closeActiveStorage();

            List<String> problems = CardImageUtils.checkAndFixImageFiles();
            Assert.assertFalse("Startup check must report skipped unsafe folder", problems.isEmpty());
            Assert.assertTrue("0-byte __init__.py must survive startup check", Files.isRegularFile(zeroMarker));
            Assert.assertTrue(".tmp file must survive startup check", Files.isRegularFile(strayTmp));
        } finally {
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, prevUseDefault);
            PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, prevPath);
            ImageStorageManager.closeActiveStorage();
        }
    }

    @Test
    public void test_MoveCollection_MovesOnlyRecognizedSetFoldersAndSetZips_LeavesStrayUnrelatedItemsUntouched() throws Exception {
        // User scenario: a player had a stray personal subfolder ("MyNotes/todo.txt") inside a Folder-mode images
        // directory, and a stray non-set archive ("my-vacation-backup-2026.zip") inside a ZIP-mode images directory.
        // Moving the collection must transfer only actual MTG set folders/ZIPs and utility files, leaving unrelated items untouched.
        byte[] validJpg = createValidJpgBytes(Color.GREEN);

        // 1. Folder mode
        Path folderSrc = Files.createDirectories(tempDir.resolve("folder-src"));
        Path folderDst = tempDir.resolve("folder-dst");
        Files.write(Files.createDirectories(folderSrc.resolve("SLD")).resolve("Bolt.full.jpg"), validJpg);
        Path straySubdir = Files.createDirectories(folderSrc.resolve("MyNotes"));
        Path strayNote = straySubdir.resolve("todo.txt");
        Files.write(strayNote, "buy milk".getBytes(StandardCharsets.UTF_8));

        ImagePlanContext folderCtx = ImagePlanContext.builder(folderSrc, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO)
                .catalog(Collections.emptyList())
                .refreshClientCaches(false)
                .settingsApplier((u, r, t, p) -> {
                    // no-op
                })
                .build();
        ImagePlanExecutionResult folderRes = ImagePlan.builder("Move folder collection")
                .addTask(new MoveOrCopyCollectionPlanTask(folderSrc, folderDst, ImageStorageType.FOLDER, true, 1024L))
                .build()
                .execute(folderCtx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, folderRes.getStatus());
        Assert.assertTrue("MTG set folder SLD must move to target", Files.isRegularFile(folderDst.resolve("SLD").resolve("Bolt.full.jpg")));
        Assert.assertTrue("Stray unrelated folder MyNotes must stay untouched in source", Files.isRegularFile(strayNote));
        Assert.assertFalse("Stray unrelated folder MyNotes must NOT be moved to target", Files.exists(folderDst.resolve("MyNotes")));

        // 2. ZIP mode
        Path zipSrc = Files.createDirectories(tempDir.resolve("zip-src"));
        Path zipDst = tempDir.resolve("zip-dst");
        try (ZipImageStorage zip = new ZipImageStorage(zipSrc)) {
            zip.write(new CardDownloadData("Bolt", "SLD", "1", false, 0), validJpg, ImageFormat.JPG);
            zip.flush();
        }
        Path unrelatedZip = zipSrc.resolve("my-vacation-backup-2026.zip");
        Files.write(unrelatedZip, new byte[]{5, 6, 7});

        ImagePlanContext zipCtx = ImagePlanContext.builder(zipSrc, ImageStorageType.ZIP, ImageFormatPolicy.AUTO)
                .catalog(Collections.emptyList())
                .refreshClientCaches(false)
                .settingsApplier((u, r, t, p) -> {
                    // no-op
                })
                .build();
        ImagePlanExecutionResult zipRes = ImagePlan.builder("Move zip collection")
                .addTask(new MoveOrCopyCollectionPlanTask(zipSrc, zipDst, ImageStorageType.ZIP, true, 1024L))
                .build()
                .execute(zipCtx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, zipRes.getStatus());
        Assert.assertTrue("MTG set archive SLD.zip must move to target", Files.isRegularFile(zipDst.resolve("SLD.zip")));
        Assert.assertTrue("Unrelated non-set ZIP must stay untouched in source", Files.isRegularFile(unrelatedZip));
        Assert.assertFalse("Unrelated non-set ZIP must NOT be moved to target", Files.exists(zipDst.resolve("my-vacation-backup-2026.zip")));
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
