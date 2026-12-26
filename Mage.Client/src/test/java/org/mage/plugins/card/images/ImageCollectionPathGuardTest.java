package org.mage.plugins.card.images;

import mage.client.dialog.PreferencesDialog;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.storage.ZipImageStorage;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.plans.CleanDuplicatesPlanTask;
import org.mage.plugins.card.images.wizard.plans.CleanTempFilesPlanTask;
import org.mage.plugins.card.images.wizard.plans.ConvertFormatPlanTask;
import org.mage.plugins.card.images.wizard.plans.DeleteBrokenFilesPlanTask;
import org.mage.plugins.card.images.wizard.plans.FixWrongExtensionPlanTask;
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

    @Test
    public void test_AutoResolveXmageImagesPath_ResolvesAllStandardNestedLayouts() throws Exception {
        // User scenario: a player clicks an XMage installation root instead of drilling down into images:
        // 1. Launcher folder (contains XMageLauncher.jar + xmage/mage-client/plugins/images)
        // 2. Extracted xmage folder (contains mage-server/ + mage-client/plugins/images)
        // 3. Client mage-client folder (contains lib/ + plugins/images)
        // 4. plugins folder (contains mage.theme.jar + images)
        // 5. User data ~/xmage folder (contains config/images.properties + empty images)
        // Every layout must auto-resolve cleanly to the inner XMage images folder.
        Path fakeHome = Files.createDirectories(tempDir.resolve("auto-resolve-home"));
        byte[] validJpg = createValidJpgBytes(Color.CYAN);

        // 1. Launcher root -> xmage/mage-client/plugins/images
        Path launcherRoot = Files.createDirectories(tempDir.resolve("XMageLauncherInstall"));
        Files.write(launcherRoot.resolve("XMageLauncher-0.3.8.jar"), new byte[]{1, 2});
        Path launcherImages = Files.createDirectories(
                launcherRoot.resolve("xmage").resolve("mage-client").resolve("plugins").resolve("images")
        );
        Files.write(Files.createDirectories(launcherImages.resolve("M21")).resolve("Bolt.full.jpg"), validJpg);

        Assert.assertEquals(launcherImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(launcherRoot, fakeHome));
        Assert.assertEquals(launcherImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionSourcePath(launcherRoot, fakeHome));

        // 2. Extracted xmage/ root -> mage-client/plugins/images
        Path extractedXmage = launcherRoot.resolve("xmage");
        Files.createDirectories(extractedXmage.resolve("mage-server"));
        Assert.assertEquals(launcherImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(extractedXmage, fakeHome));

        // 3. mage-client/ root -> plugins/images
        Path mageClientDir = extractedXmage.resolve("mage-client");
        Files.createDirectories(mageClientDir.resolve("lib"));
        Assert.assertEquals(launcherImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(mageClientDir, fakeHome));

        // 4. plugins/ root -> images
        Path pluginsDir = mageClientDir.resolve("plugins");
        Files.write(pluginsDir.resolve("mage.theme.jar"), new byte[]{1});
        Assert.assertEquals(launcherImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(pluginsDir, fakeHome));

        // 5. User data ~/xmage root with config/ and empty images/ -> ~/xmage/images
        Path userDataXmage = Files.createDirectories(fakeHome.resolve("xmage"));
        Files.write(Files.createDirectories(userDataXmage.resolve("config")).resolve("images.properties"),
                "configVersion=1\n".getBytes(StandardCharsets.UTF_8));
        Path userDataImages = Files.createDirectories(userDataXmage.resolve("images"));
        Assert.assertEquals(userDataImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(userDataXmage, fakeHome));
    }

    @Test
    public void test_AutoResolveXmageImagesPath_PrefersNestedFolderWithCardImagesOverEmptyImages() throws Exception {
        // User scenario: a launcher directory happens to contain an empty top-level images/ folder alongside
        // the real xmage/mage-client/plugins/images/ collection holding card ZIPs. Auto-resolve must prefer
        // the nested folder that actually contains card images.
        Path fakeHome = Files.createDirectories(tempDir.resolve("prefer-cards-home"));
        Path launcherRoot = Files.createDirectories(tempDir.resolve("XMageWithBoth"));
        Files.write(launcherRoot.resolve("XMageLauncher.jar"), new byte[]{1});
        Files.createDirectories(launcherRoot.resolve("images"));
        Path realImages = Files.createDirectories(
                launcherRoot.resolve("xmage").resolve("mage-client").resolve("plugins").resolve("images")
        );
        Files.write(realImages.resolve("SLD.zip"), new byte[]{1, 2, 3});

        Assert.assertEquals(realImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(launcherRoot, fakeHome));
        Assert.assertEquals(realImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionSourcePath(launcherRoot, fakeHome));
    }

    @Test
    public void test_AutoResolveXmageImagesPath_PreservesValidFolderAndRejectsForeignAndProgramFilesTarget() throws Exception {
        // User scenario:
        // 1. An already-valid collection folder is never redirected.
        // 2. An ordinary foreign project folder (even if it contains an empty images/ subfolder) is NOT hijacked
        //    and remains rejected by ImageCollectionPathGuard.
        // 3. The OS user home directory is never redirected even if ~/images exists.
        // 4. A legacy Program Files\XMage install refuses target auto-resolve (cannot switch active storage into
        //    Program Files), but allows source auto-resolve so Merge / Copy OUT of Program Files works cleanly.
        Path fakeHome = Files.createDirectories(tempDir.resolve("guard-home"));
        Files.createDirectories(fakeHome.resolve("images"));

        // 1. Already-valid collection folder -> returned untouched
        Path validCollection = Files.createDirectories(tempDir.resolve("already-valid"));
        Files.write(validCollection.resolve("SLD.zip"), new byte[]{1, 2, 3});
        Assert.assertEquals(validCollection.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(validCollection, fakeHome));

        // 2. Foreign web project with empty images/ -> NOT redirected, stays rejected
        Path foreignWebApp = Files.createDirectories(tempDir.resolve("my-web-app"));
        Files.createDirectories(foreignWebApp.resolve(".git"));
        Files.createDirectories(foreignWebApp.resolve("src"));
        Files.createDirectories(foreignWebApp.resolve("images"));
        Assert.assertEquals(foreignWebApp.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(foreignWebApp, fakeHome));
        Assert.assertNotNull("Foreign project must still be rejected after resolve attempt",
                ImageCollectionPathGuard.validateTargetCollectionPath(foreignWebApp, fakeHome));

        // 3. User home directory -> NOT redirected
        Assert.assertEquals(fakeHome.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(fakeHome, fakeHome));

        // 4. Program Files\XMage launcher install -> blocked for target, allowed for source
        Path pfXmage = Files.createDirectories(tempDir.resolve("Program Files").resolve("XMage"));
        Files.write(pfXmage.resolve("XMageLauncher.jar"), new byte[]{1});
        Path pfImages = Files.createDirectories(
                pfXmage.resolve("xmage").resolve("mage-client").resolve("plugins").resolve("images")
        );
        Files.write(pfImages.resolve("M21.zip"), new byte[]{1, 2, 3});

        Assert.assertEquals("Target resolve must never redirect into Program Files",
                pfXmage.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionTargetPath(pfXmage, fakeHome));
        Assert.assertNotNull("Program Files target must stay rejected",
                ImageCollectionPathGuard.validateTargetCollectionPath(pfXmage, fakeHome));

        Assert.assertEquals("Source resolve must locate nested images inside Program Files for Merge/Copy out",
                pfImages.toAbsolutePath().normalize(),
                ImageCollectionPathGuard.resolveExistingCollectionSourcePath(pfXmage, fakeHome));
        Assert.assertNull("Resolved Program Files source must pass source validation",
                ImageCollectionPathGuard.validateSourceCollectionPath(pfImages, fakeHome));
    }

    @Test
    public void test_CheckWritableAndReadOnlyPreview_NeverCreateFoldersOrTouchForeignDirectories() throws Exception {
        // User scenario:
        // 1. Typing a new target path character-by-character in Move/Copy or Expert mode calls checkImagesFolderWritable()
        //    on partial paths; it must NEVER create partial folders or empty downloading/ folders on disk.
        // 2. Previewing a foreign directory (such as a git repo) via captureReadOnlyPreview() must NEVER create
        //    downloading/ or temp files inside it.
        // 3. CleanDuplicatesPlanTask, FixWrongExtensionPlanTask, and ConvertFormatPlanTask must reject foreign
        //    folders in validate() and refuse to modify them in execute().
        // 4. Positive check: an actually read-only directory is still rejected by checkImagesFolderWritable().
        Path typedPartial = tempDir.resolve("typed-part").resolve("nested-new-images");
        Assert.assertNull("Non-existent path under writable parent must validate cleanly",
                CardImageUtils.checkImagesFolderWritable(typedPartial));
        Assert.assertFalse("checkImagesFolderWritable must NEVER create non-existent typed folders",
                Files.exists(tempDir.resolve("typed-part")));

        Path existingEmpty = Files.createDirectories(tempDir.resolve("existing-empty-preview"));
        Assert.assertNull(CardImageUtils.checkImagesFolderWritable(existingEmpty));
        Assert.assertFalse("checkImagesFolderWritable must NEVER create an empty downloading/ folder",
                Files.exists(existingEmpty.resolve(CardImageUtils.DOWNLOADING_FOLDER)));

        Path foreignDir = Files.createDirectories(tempDir.resolve("foreign-preview-repo"));
        Files.createDirectories(foreignDir.resolve(".git"));
        Path foreignScript = foreignDir.resolve("app.py");
        Files.write(foreignScript, "print(1)\n".getBytes(StandardCharsets.UTF_8));

        ImageCollectionSnapshot preview = ImageCollectionSnapshot.captureReadOnlyPreview(
                foreignDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false
        );
        Assert.assertNotNull(preview);
        Assert.assertFalse("Read-only preview must NEVER create downloading/ inside foreign folder",
                Files.exists(foreignDir.resolve(CardImageUtils.DOWNLOADING_FOLDER)));

        ImagePlanContext ctx = ImagePlanContext.builder(foreignDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO)
                .catalog(Collections.emptyList())
                .refreshClientCaches(false)
                .build();
        Assert.assertNotNull(new CleanDuplicatesPlanTask(foreignDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, 1, 0L).validate(ctx));
        Assert.assertNotNull(new FixWrongExtensionPlanTask(foreignDir, ImageStorageType.FOLDER, null, null, 1).validate(ctx));
        Assert.assertNotNull(new ConvertFormatPlanTask(foreignDir, ImageStorageType.FOLDER, ImageFormatPolicy.JPG, 1).validate(ctx));
        Assert.assertEquals(ImagePlanExecutionResult.Status.FAILED,
                ImagePlan.builder("Dedup foreign").addTask(new CleanDuplicatesPlanTask(foreignDir, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, 1, 0L))
                        .build().execute(ctx).getStatus());
        Assert.assertEquals(ImagePlanExecutionResult.Status.FAILED,
                ImagePlan.builder("FixExt foreign").addTask(new FixWrongExtensionPlanTask(foreignDir, ImageStorageType.FOLDER, null, null, 1))
                        .build().execute(ctx).getStatus());
        Assert.assertTrue(Files.isRegularFile(foreignScript));

        // Positive check: read-only directory must still fail writability check
        Path readOnlyDir = Files.createDirectories(tempDir.resolve("readonly-check"));
        boolean locked = readOnlyDir.toFile().setWritable(false, false);
        if (locked && !Files.isWritable(readOnlyDir)) {
            try {
                Assert.assertNotNull("Read-only directory must be rejected by checkImagesFolderWritable",
                        CardImageUtils.checkImagesFolderWritable(readOnlyDir));
                Assert.assertNotNull("Nested path under read-only directory must also be rejected",
                        CardImageUtils.checkImagesFolderWritable(readOnlyDir.resolve("sub").resolve("images")));
            } finally {
                readOnlyDir.toFile().setWritable(true, false);
            }
        }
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
