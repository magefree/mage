package org.mage.plugins.card.images.wizard.diag;

import mage.client.constants.Constants.ResourceSymbolSize;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.card.arcane.ManaSymbols;
import org.mage.plugins.card.dl.sources.DirectLinksForDownload;
import org.mage.plugins.card.dl.sources.ScryfallImageSource;
import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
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
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Images: unit tests for ImageDiagnosticsRunner and the quick collection health checks
 * <p>
 * Covers user-facing scenarios:
 * - non-standard Windows paths (umlauts/non-ASCII, special chars, Downloads/OneDrive/Program Files, long paths)
 *   plus smart ASCII-path hint when user home itself contains non-ASCII characters
 * - legacy plugins/images location advisory (skipped when default user dir has non-ASCII characters)
 * - storage mode mismatch (ZIP on disk while Folders configured -> default fix) and MIXED warning
 * - stray temp/outdated files vs preserved Scryfall bulk cache & download log
 * - foreign files/archives (such as symbols.zip) and obsolete set/card names advisory warning without auto-delete
 * - 0-byte files, corrupt ZIP archives, 0-byte ZIP entries, and non-destructive warning for locked ZIP archives
 * - duplicate-format card images detection and mana symbols / default cardback check
 *
 * @author JayDi85
 */
public class ImageDiagnosticsQuickChecksTest {

    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-diag-quick-test");
    }

    @After
    public void tearDown() throws Exception {
        deleteRecursively(tempDir);
    }

    @Test
    public void test_StoragePathSafety_FlagsUmlautsDownloadsOneDriveAndAdaptsHintWhenDefaultHomeHasUmlauts() throws Exception {
        // User scenario: a Windows player unpacks XMage directly into Downloads or a profile with umlauts
        // (e.g. Users/Mueller/Downloads/xmage/images). Diagnostics must warn clearly and, when the default
        // ~/xmage/images path itself contains non-ASCII characters, recommend a simple ASCII folder instead.
        Path umlautDefault = tempDir.resolve("Users").resolve("M\u00fcller").resolve("xmage").resolve("images");
        Path umlautDownloads = Files.createDirectories(
                tempDir.resolve("Users").resolve("M\u00fcller").resolve("Downloads").resolve("xmage").resolve("images")
        );

        ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                umlautDownloads, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, umlautDefault, false
        );
        List<ImageHealthIssue> issues = new StoragePathSafetyHealthCheck()
                .check(snap, ImageDiagnosticsMode.QUICK, () -> false);

        Assert.assertEquals(1, issues.size());
        ImageHealthIssue issue = issues.get(0);
        Assert.assertEquals(ImageHealthSeverity.WARNING, issue.getSeverity());
        Assert.assertTrue("Must mention non-ASCII / umlauts: " + issue.getDetails(),
                issue.getDetails().contains("non-ASCII"));
        Assert.assertTrue("Must mention Downloads folder: " + issue.getDetails(),
                issue.getDetails().contains("Downloads"));
        Assert.assertTrue("Must recommend simple ASCII folder when default home has umlauts: " + issue.getDetails(),
                issue.getDetails().contains("simple ASCII folder"));

        // Also check helper detectors for OneDrive, Program Files, special chars, and clean ASCII path
        Assert.assertNotNull(StoragePathSafetyHealthCheck.detectRiskyLocationReason(
                Paths.get("C:", "Users", "Alex", "OneDrive", "XMage", "images")));
        Assert.assertNotNull(StoragePathSafetyHealthCheck.detectRiskyLocationReason(
                Paths.get("C:", "Program Files", "XMage", "images")));
        Assert.assertTrue(StoragePathSafetyHealthCheck.hasSpecialPathChars(
                Paths.get("C:", "Games", "XMage#1!", "images")));
        Assert.assertFalse(StoragePathSafetyHealthCheck.hasNonAscii(
                Paths.get("C:", "XMage", "images")));
        Assert.assertNull(StoragePathSafetyHealthCheck.detectRiskyLocationReason(
                Paths.get("C:", "XMage", "images")));
    }

    @Test
    public void test_LegacyLocationCheck_OffersOptionalMoveOnlyWhenDefaultDirIsAsciiSafe() throws Exception {
        // User scenario: an existing player's image collection is still inside legacy plugins/images.
        // Diagnostics emits an unchecked INFO recommendation to move to ~/xmage/images (unless ~/xmage/images
        // itself has non-ASCII characters in the user profile name).
        byte[] jpg = createValidJpgBytes(Color.BLUE);
        Path legacyDir = Files.createDirectories(tempDir.resolve("legacy-images"));
        writeStoredZip(legacyDir.resolve("SLD.zip"), new String[]{"SLD/Card.full.jpg"}, new byte[][]{jpg});

        Path asciiDefault = tempDir.resolve("xmage-user").resolve("images");
        ImageCollectionSnapshot legacySnap = ImageCollectionSnapshot.capture(
                legacyDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, asciiDefault, true
        );
        List<ImageHealthIssue> issues = new LegacyLocationHealthCheck()
                .check(legacySnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, issues.size());
        Assert.assertEquals(ImageHealthSeverity.INFO, issues.get(0).getSeverity());
        Assert.assertTrue(issues.get(0).hasFix());
        Assert.assertFalse("Legacy move must not be auto-checked by default in diagnostics",
                issues.get(0).isFixSelectedByDefault());
        Assert.assertEquals("Move fix must bundle move + config switch tasks", 2, issues.get(0).getFixTasks().size());

        // When default user folder has umlauts, do NOT suggest moving into it
        Path umlautDefault = tempDir.resolve("M\u00fcller").resolve("xmage").resolve("images");
        ImageCollectionSnapshot umlautSnap = ImageCollectionSnapshot.capture(
                legacyDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, umlautDefault, true
        );
        Assert.assertTrue(new LegacyLocationHealthCheck()
                .check(umlautSnap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());
    }

    @Test
    public void test_StorageModeMismatch_DetectsZipVsFolderMismatchAndMixedCollection() throws Exception {
        // User scenario: Java Preferences reset left Folders active even though the user's images are in ZIPs.
        // Diagnostics must report ERROR with a default-checked instant config-switch fix. If BOTH ZIPs and set
        // folders exist on disk, Diagnostics reports an unchecked WARNING offering offline merge.
        byte[] jpg = createValidJpgBytes(Color.GREEN);
        Path zipOnlyDir = Files.createDirectories(tempDir.resolve("zip-only"));
        writeStoredZip(zipOnlyDir.resolve("M21.zip"), new String[]{"M21/Card.full.jpg"}, new byte[][]{jpg});

        ImageCollectionSnapshot mismatchSnap = ImageCollectionSnapshot.capture(
                zipOnlyDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );
        List<ImageHealthIssue> mismatch = new StorageModeMismatchHealthCheck()
                .check(mismatchSnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, mismatch.size());
        Assert.assertEquals(ImageHealthSeverity.ERROR, mismatch.get(0).getSeverity());
        Assert.assertTrue(mismatch.get(0).isFixSelectedByDefault());

        // Add a set folder to create MIXED state
        Path setFolder = Files.createDirectories(zipOnlyDir.resolve("SLD"));
        Files.write(setFolder.resolve("Bolt.full.jpg"), jpg);

        ImageCollectionSnapshot mixedSnap = ImageCollectionSnapshot.capture(
                zipOnlyDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO
        );
        List<ImageHealthIssue> mixed = new StorageModeMismatchHealthCheck()
                .check(mixedSnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, mixed.size());
        Assert.assertEquals(ImageHealthSeverity.WARNING, mixed.get(0).getSeverity());
        Assert.assertTrue(mixed.get(0).hasFix());
        Assert.assertFalse("Mixed storage merge must stay unchecked by default", mixed.get(0).isFixSelectedByDefault());
    }

    @Test
    public void test_StorageModeMismatch_MixedCollectionPrefersFoldersUnlessLargeZipMajorityAndPropagatesToLegacyMove() throws Exception {
        // User scenario:
        // 1. A user has 27 set folders and 1 ZIP archive while ZIP mode is active. Diagnostics must NOT propose
        //    converting 27 folders into ZIP; it must propose merging the 1 ZIP into Folders and switching active
        //    mode to Folders. If combined with Legacy Location move, the move task must also use Folders.
        // 2. When Folders mode is already active on those 27 folders + 1 ZIP, only the offline merge task is needed.
        // 3. A veteran ZIP user with 50 ZIP archives and 1 stray set folder (51 sets > 50, >= 5x ZIP) while Folders
        //    mode is active must be offered merging the 1 folder into ZIP and switching active mode to ZIP.
        byte[] jpg = createValidJpgBytes(Color.GREEN);

        // 1 & 2. 27 folders + 1 ZIP in legacy folder
        Path folderMajorityDir = Files.createDirectories(tempDir.resolve("mixed-27-folders-1-zip"));
        writeStoredZip(folderMajorityDir.resolve("Z01.zip"), new String[]{"Z01/Card.full.jpg"}, new byte[][]{jpg});
        for (int i = 1; i <= 27; i++) {
            Path setDir = Files.createDirectories(folderMajorityDir.resolve("S" + String.format("%02d", i)));
            Files.write(setDir.resolve("Card.full.jpg"), jpg);
        }
        Path defaultDir = tempDir.resolve("new-default-xmage").resolve("images");

        ImageCollectionSnapshot zipConfiguredSnap = ImageCollectionSnapshot.capture(
                folderMajorityDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, defaultDir, true
        );
        List<ImageHealthIssue> mixedIssues = new StorageModeMismatchHealthCheck()
                .check(zipConfiguredSnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, mixedIssues.size());
        ImageHealthIssue mixedIssue = mixedIssues.get(0);
        Assert.assertEquals("Merge zip into folder and switch to Folders (offline)", mixedIssue.getPlannedActionText());
        Assert.assertEquals(2, mixedIssue.getFixTasks().size());
        Assert.assertTrue(mixedIssue.getFixTasks().get(0) instanceof ConvertStoragePlanTask);
        Assert.assertTrue(mixedIssue.getFixTasks().get(1) instanceof SwitchStorageConfigPlanTask);
        Assert.assertEquals(ImageStorageType.FOLDER,
                ((SwitchStorageConfigPlanTask) mixedIssue.getFixTasks().get(1)).getTargetStorageType());

        // Combining Storage Mode fix + Legacy Location move must propagate FOLDER to Move and trailing Switch
        List<ImageHealthIssue> legacyIssues = new LegacyLocationHealthCheck()
                .check(zipConfiguredSnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, legacyIssues.size());
        List<ImageHealthIssue> combined = java.util.Arrays.asList(mixedIssue, legacyIssues.get(0));
        ImageDiagnosticsReport report = new ImageDiagnosticsReport(
                zipConfiguredSnap, ImageDiagnosticsMode.QUICK, combined, false, 5L
        );
        ImagePlan combinedPlan = report.buildFixPlan(report.getIssues());
        Assert.assertEquals(ImageStorageType.FOLDER, combinedPlan.getTargetStorageType());
        Assert.assertEquals(defaultDir.toAbsolutePath().normalize(), combinedPlan.getTargetRootPath());
        Assert.assertEquals(4, combinedPlan.getTasks().size());
        Assert.assertTrue(combinedPlan.getTasks().get(2) instanceof MoveOrCopyCollectionPlanTask);
        Assert.assertEquals(ImageStorageType.FOLDER,
                ((MoveOrCopyCollectionPlanTask) combinedPlan.getTasks().get(2)).getStorageType());
        Assert.assertTrue(combinedPlan.getTasks().get(3) instanceof SwitchStorageConfigPlanTask);
        Assert.assertEquals(ImageStorageType.FOLDER,
                ((SwitchStorageConfigPlanTask) combinedPlan.getTasks().get(3)).getTargetStorageType());

        // Already configured as FOLDER -> only 1 task (no redundant SwitchStorageConfigPlanTask)
        ImageCollectionSnapshot folderConfiguredSnap = ImageCollectionSnapshot.capture(
                folderMajorityDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, defaultDir, false
        );
        List<ImageHealthIssue> alreadyFolderIssues = new StorageModeMismatchHealthCheck()
                .check(folderConfiguredSnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, alreadyFolderIssues.size());
        Assert.assertEquals("Merge zip into folder (offline)", alreadyFolderIssues.get(0).getPlannedActionText());
        Assert.assertEquals(1, alreadyFolderIssues.get(0).getFixTasks().size());
        Assert.assertTrue(alreadyFolderIssues.get(0).getFixTasks().get(0) instanceof ConvertStoragePlanTask);

        // 3. Large ZIP majority (50 ZIPs + 1 folder = 51 > 50, 50x >= 5x) while FOLDER active -> recommends ZIP + switch
        Path zipMajorityDir = Files.createDirectories(tempDir.resolve("mixed-50-zips-1-folder"));
        Files.write(Files.createDirectories(zipMajorityDir.resolve("F01")).resolve("Card.full.jpg"), jpg);
        for (int i = 1; i <= 50; i++) {
            String code = "Z" + String.format("%02d", i);
            writeStoredZip(zipMajorityDir.resolve(code + ".zip"), new String[]{code + "/Card.full.jpg"}, new byte[][]{jpg});
        }
        ImageCollectionSnapshot largeZipSnap = ImageCollectionSnapshot.capture(
                zipMajorityDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, defaultDir, false
        );
        List<ImageHealthIssue> largeZipIssues = new StorageModeMismatchHealthCheck()
                .check(largeZipSnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, largeZipIssues.size());
        Assert.assertEquals("Merge folder into zip and switch to ZIP (offline)", largeZipIssues.get(0).getPlannedActionText());
        Assert.assertEquals(2, largeZipIssues.get(0).getFixTasks().size());
        Assert.assertEquals(ImageStorageType.ZIP,
                ((SwitchStorageConfigPlanTask) largeZipIssues.get(0).getFixTasks().get(1)).getTargetStorageType());
    }

    @Test
    public void test_TempBrokenDuplicatesAndSymbolsChecks_EndToEndQuickScanAndFixPlan() throws Exception {
        // User scenario: a user runs Quick Diagnostics on an image collection that has stray .tmp files,
        // a 0-byte card file, a corrupt BAD.zip, a locked healthy LOCKED.zip, duplicate .webp+.jpg formats,
        // and missing mana symbols (while keeping Scryfall bulk cache intact). Diagnostics must report every
        // issue accurately, NEVER flag bulk cache or delete the locked archive, and executing the default fix
        // plan must clean all fixable issues cleanly.
        byte[] jpg = createValidJpgBytes(Color.ORANGE);
        Path colDir = Files.createDirectories(tempDir.resolve("full-quick-check"));

        // Preserved assets (must never be flagged or deleted)
        Path downloading = Files.createDirectories(colDir.resolve(CardImageUtils.DOWNLOADING_FOLDER));
        Path bulkFile = downloading.resolve(ScryfallImageSource.BULK_STATIC_FILE_NAME);
        Path logFile = downloading.resolve(DownloadLog.LOG_FILE_NAME);
        Files.write(bulkFile, "{\"id\":\"bulk\"}\n".getBytes(StandardCharsets.UTF_8));
        Files.write(logFile, "log\n".getBytes(StandardCharsets.UTF_8));

        // 1. Stray temp + outdated thumb.zip
        Files.write(downloading.resolve("stray.tmp"), new byte[128]);
        Files.write(colDir.resolve("OLD.thumb.zip"), new byte[256]);

        // 2. Duplicate formats inside TS1.zip + 0-byte entry
        Path ts1Zip = colDir.resolve("TS1.zip");
        writeStoredZip(ts1Zip,
                new String[]{"TS1/Card A.full.webp", "TS1/Card A.full.jpg", "TS1/Zero.full.webp"},
                new byte[][]{VALID_WEBP, jpg, new byte[0]});

        // 3. Corrupt ZIP archive
        Path badZip = colDir.resolve("BAD.zip");
        Files.write(badZip, "corrupt-zip".getBytes(StandardCharsets.UTF_8));

        // 4. Locked healthy ZIP archive
        Path lockedZip = colDir.resolve("LOCKED.zip");
        writeStoredZip(lockedZip, new String[]{"LOCKED/Safe.full.jpg"}, new byte[][]{jpg});

        boolean locked = lockedZip.toFile().setReadable(false, false);
        org.junit.Assume.assumeTrue("OS/user must enforce unreadable permissions", locked && !Files.isReadable(lockedZip));
        try {
            ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                    colDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO
            );
            ImageDiagnosticsRunner runner = new ImageDiagnosticsRunner();
            ImageDiagnosticsReport report = runner.run(snap, ImageDiagnosticsMode.QUICK);

            Assert.assertTrue("Must detect missing mana symbols", report.isSymbolsMissing());
            Assert.assertTrue("Must find temp files issue", hasCheckId(report, TempAndOutdatedFilesHealthCheck.CHECK_ID));
            Assert.assertTrue("Must find broken files/archives issue", hasCheckId(report, ZeroByteAndBrokenArchivesHealthCheck.CHECK_ID));
            Assert.assertTrue("Must warn on locked archive without offering delete fix",
                    hasCheckId(report, ZeroByteAndBrokenArchivesHealthCheck.CHECK_ID + "-locked"));
            Assert.assertTrue("Must find duplicate formats issue", hasCheckId(report, DuplicateFormatImagesHealthCheck.CHECK_ID));
            Assert.assertTrue("Must find missing symbols issue", hasCheckId(report, SymbolsHealthCheck.CHECK_ID));

            // Every file-based health check must expose its full affected item list for the memo dialog
            ImageHealthIssue brokenIssue = findByCheckId(report, ZeroByteAndBrokenArchivesHealthCheck.CHECK_ID);
            Assert.assertEquals(2, brokenIssue.getAffectedItems().size());
            Assert.assertTrue(brokenIssue.buildFullReportText().contains("BAD.zip"));
            Assert.assertTrue(brokenIssue.buildFullReportText().contains("Zero.full.webp"));

            ImageHealthIssue lockedIssue = findByCheckId(report, ZeroByteAndBrokenArchivesHealthCheck.CHECK_ID + "-locked");
            Assert.assertEquals(1, lockedIssue.getAffectedItems().size());
            Assert.assertTrue(lockedIssue.buildFullReportText().contains("LOCKED.zip"));

            ImageHealthIssue tempIssue = findByCheckId(report, TempAndOutdatedFilesHealthCheck.CHECK_ID);
            Assert.assertEquals(2, tempIssue.getAffectedItems().size());
            Assert.assertTrue(tempIssue.buildFullReportText().contains("stray.tmp"));
            Assert.assertTrue(tempIssue.buildFullReportText().contains("OLD.thumb.zip"));

            ImageHealthIssue dupIssue = findByCheckId(report, DuplicateFormatImagesHealthCheck.CHECK_ID);
            Assert.assertEquals(1, dupIssue.getAffectedItems().size());
            Assert.assertTrue(dupIssue.buildFullReportText().contains("Card A.full"));

            ImageHealthIssue symbolsIssue = findByCheckId(report, SymbolsHealthCheck.CHECK_ID);
            Assert.assertFalse(symbolsIssue.getAffectedItems().isEmpty());
            Assert.assertTrue(symbolsIssue.buildFullReportText().contains(DirectLinksForDownload.cardbackFilename));

            // Execute the default-selected offline fixes from the Diagnostics report
            ImagePlan fixPlan = report.buildFixPlan(report.getDefaultSelectedFixIssues());
            Assert.assertFalse(fixPlan.isEmpty());
            Assert.assertTrue(fixPlan.isSuggestDownloadSymbols());

            ImagePlanContext ctx = ImagePlanContext.builder(colDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO)
                    .catalog(Collections.emptyList())
                    .refreshClientCaches(false)
                    .settingsApplier((u, r, t, p) -> {
                        // no-op
                    })
                    .build();
            ImagePlanExecutionResult execRes = fixPlan.execute(ctx);
            Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, execRes.getStatus());
            Assert.assertTrue("Deleting broken items must recommend Download Images handoff",
                    execRes.isSuggestDownloadImages());

            Assert.assertTrue("Scryfall bulk cache must survive", Files.isRegularFile(bulkFile));
            Assert.assertTrue("Download log must survive", Files.isRegularFile(logFile));
            Assert.assertFalse("Corrupt BAD.zip must be removed", Files.exists(badZip));
            Assert.assertTrue("Locked healthy LOCKED.zip must NEVER be deleted", Files.isRegularFile(lockedZip));
            Assert.assertFalse("Stray temp file must be removed", Files.exists(downloading.resolve("stray.tmp")));
            Assert.assertFalse("Outdated thumb.zip must be removed", Files.exists(colDir.resolve("OLD.thumb.zip")));
        } finally {
            Assert.assertTrue(lockedZip.toFile().setReadable(true, false));
        }

        // Populate all expected mana symbols + cardback -> SymbolsHealthCheck must report 0 issues
        Path svgDir = Files.createDirectories(ManaSymbols.getResourceSymbolsPath(colDir, ResourceSymbolSize.SVG));
        Path pngDir = Files.createDirectories(ManaSymbols.getResourceSymbolsPath(colDir, ResourceSymbolSize.PNG));
        for (String sym : ManaSymbols.getExpectedManaSymbols()) {
            Files.write(svgDir.resolve(sym + ".svg"), "<svg/>".getBytes(StandardCharsets.UTF_8));
            Files.write(pngDir.resolve(sym + ".png"), jpg);
        }
        Path cardback = Paths.get(CardImageUtils.buildImagePathToDefault(colDir, DirectLinksForDownload.cardbackFilename));
        Files.createDirectories(cardback.getParent());
        Files.write(cardback, jpg);

        ImageCollectionSnapshot cleanSnap = ImageCollectionSnapshot.capture(
                colDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO
        );
        Assert.assertTrue("SymbolsHealthCheck must pass when all SVG, PNG, and cardback exist",
                new SymbolsHealthCheck().check(cleanSnap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());
        Assert.assertTrue("No broken files should remain after fix",
                new ZeroByteAndBrokenArchivesHealthCheck().check(cleanSnap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());
        Assert.assertTrue("No duplicates should remain after fix",
                new DuplicateFormatImagesHealthCheck().check(cleanSnap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());
        Assert.assertTrue("No temp files should remain after fix",
                new TempAndOutdatedFilesHealthCheck().check(cleanSnap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());
    }

    @Test
    public void test_SymbolsZipInFolderCollection_NotTreatedAsMixedStorageOrBrokenCardZip_ReportedAsOptionalInfo() throws Exception {
        // User scenario: a user has 28 set folders plus symbols/, default/, downloading/, temp/, TOK/ and a stray
        // symbols.zip in ~/xmage/images/. Diagnostics must NOT count symbols.zip as a card set ZIP (no false Mixed
        // storage warning loop and never deleted as a broken card archive); instead ForeignAndObsoleteFilesHealthCheck
        // emits an optional INFO advisory (leaving collection Healthy with no amber warning banners) and no auto-fix.
        byte[] jpg = createValidJpgBytes(Color.GREEN);
        Path colDir = Files.createDirectories(tempDir.resolve("symbols-zip-collection"));
        for (int i = 1; i <= 27; i++) {
            Path setDir = Files.createDirectories(colDir.resolve(String.format("S%02d", i)));
            Files.write(setDir.resolve("Card.full.jpg"), jpg);
        }
        Files.write(Files.createDirectories(colDir.resolve("TOK").resolve("S01")).resolve("Soldier.full.jpg"), jpg);
        Files.createDirectories(colDir.resolve("symbols"));
        Files.createDirectories(colDir.resolve("default"));
        Files.createDirectories(colDir.resolve("downloading"));
        Files.createDirectories(colDir.resolve("temp"));
        // Even a non-ZIP/corrupt symbols.zip must NOT be treated as a broken card archive
        Path symbolsZip = colDir.resolve("symbols.zip");
        Files.write(symbolsZip, "non-card-symbols-archive-bytes".getBytes(StandardCharsets.UTF_8));

        ImageStorageConfig.DiskProbeResult probe = ImageStorageConfig.probeImagesDir(colDir);
        Assert.assertEquals("symbols.zip must not count as a set ZIP archive", 0, probe.getSetZipArchivesCount());
        Assert.assertEquals("27 set folders + TOK = 28 card containers", 28, probe.getSetFoldersCount());
        Assert.assertEquals(ImageStorageConfig.DiskContainerState.FOLDER_ONLY, probe.getState());

        ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                colDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );
        Assert.assertTrue("StorageModeMismatchHealthCheck must NOT emit Mixed storage for symbols.zip",
                new StorageModeMismatchHealthCheck().check(snap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());
        Assert.assertTrue("ZeroByteAndBrokenArchivesHealthCheck must ignore non-card symbols.zip",
                new ZeroByteAndBrokenArchivesHealthCheck().check(snap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());

        List<ImageHealthIssue> foreignIssues = new ForeignAndObsoleteFilesHealthCheck()
                .check(snap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, foreignIssues.size());
        ImageHealthIssue issue = foreignIssues.get(0);
        Assert.assertEquals("Foreign/obsolete check must be optional INFO so it does not nag with yellow warnings",
                ImageHealthSeverity.INFO, issue.getSeverity());
        ImageDiagnosticsReport report = new ImageDiagnosticsReport(snap, ImageDiagnosticsMode.QUICK, foreignIssues, false, 1L);
        Assert.assertTrue("INFO-only foreign items must keep collection Healthy", report.isHealthy());
        Assert.assertFalse("INFO-only foreign items must not trigger warning banners", report.hasErrorsOrWarnings());
        Assert.assertEquals(0, report.getWarningCount());
        Assert.assertEquals(1, report.getInfoCount());
        Assert.assertEquals(1, issue.getAffectedCount());
        Assert.assertFalse("Foreign/obsolete info item must NOT offer automatic delete fix", issue.hasFix());
        Assert.assertFalse(issue.isFixSelectedByDefault());
        Assert.assertTrue("Sample path must point to symbols.zip: " + issue.getSamplePath(),
                issue.getSamplePath().endsWith("symbols.zip"));
        Assert.assertTrue("Details must advise copying to a new empty folder: " + issue.getDetails(),
                issue.getDetails().contains("Copy existing collection here"));
    }

    @Test
    public void test_ForeignAndObsoleteFiles_AllowsMixedContainersAndFormats_FlagsObsoleteSetsAndCardNames() throws Exception {
        // User scenario: a collection mixes valid set folders/ZIPs and .webp/.jpg/.png formats alongside utility
        // folders and OS metadata (all legal for this check), then receives foreign root items, obsolete/removed
        // set containers, and obsolete/renamed card and token filenames inside valid sets.
        byte[] jpg = createValidJpgBytes(Color.BLUE);
        Path colDir = Files.createDirectories(tempDir.resolve("obsolete-catalog-check"));

        Set<String> knownSets = new HashSet<>(Arrays.asList("SLD", "M21", "COX"));
        Map<String, Set<String>> expectedCards = new HashMap<>();
        expectedCards.put("SLD", new HashSet<>(Collections.singletonList("Lightning Bolt.full")));
        expectedCards.put("M21", new HashSet<>(Collections.singletonList("Opt.full")));
        expectedCards.put("COX", new HashSet<>(Collections.singletonList("Plains.145star.full")));

        Map<String, Set<String>> expectedTokens = new HashMap<>();
        expectedTokens.put("SLD", new HashSet<>(Collections.singletonList("Soldier.full")));
        expectedTokens.put("XMAGE", new HashSet<>(Collections.singletonList("Face Down.full")));

        ForeignAndObsoleteFilesHealthCheck check = new ForeignAndObsoleteFilesHealthCheck(
                knownSets, expectedCards, expectedTokens
        );

        // 1. Clean baseline: mixed Folders + ZIPs + .webp/.jpg/.png + utility folders + temp/thumb + OS junk -> 0 issues
        Path sldDir = Files.createDirectories(colDir.resolve("SLD"));
        Files.write(sldDir.resolve("Lightning Bolt.full.webp"), VALID_WEBP);
        Files.write(sldDir.resolve("Lightning Bolt.full.jpg"), jpg);
        Files.write(sldDir.resolve(".DS_Store"), new byte[]{1});
        writeStoredZip(colDir.resolve("M21.zip"),
                new String[]{"M21/Opt.full.jpg", "M21/Opt.full.png"},
                new byte[][]{jpg, jpg});
        writeStoredZip(colDir.resolve("COX.zip"),
                new String[]{"COX/Plains.145star.full.webp"},
                new byte[][]{VALID_WEBP});
        Files.write(Files.createDirectories(colDir.resolve("TOK").resolve("XMAGE")).resolve("Face Down.full.jpg"), jpg);
        writeStoredZip(colDir.resolve("TOK.zip"),
                new String[]{"SLD/Soldier.full.webp"},
                new byte[][]{VALID_WEBP});
        Files.createDirectories(colDir.resolve("symbols"));
        Files.createDirectories(colDir.resolve("default"));
        Files.createDirectories(colDir.resolve("downloading"));
        Files.write(colDir.resolve("SLD.thumb.zip"), new byte[]{1, 2});
        Files.write(colDir.resolve("partial.tmp"), new byte[]{1, 2});
        Files.write(colDir.resolve("Thumbs.db"), new byte[]{1, 2});

        ImageCollectionSnapshot cleanSnap = ImageCollectionSnapshot.capture(
                colDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );
        Assert.assertTrue("Valid mixed containers, formats, utility dirs, and OS junk must produce 0 warnings",
                check.check(cleanSnap, ImageDiagnosticsMode.QUICK, () -> false).isEmpty());

        // 2. Add 8 foreign / obsolete items across root, removed sets, and renamed card/token entries
        Files.write(colDir.resolve("symbols.zip"), new byte[]{1, 2, 3, 4});
        Files.write(colDir.resolve("readme.txt"), "notes".getBytes(StandardCharsets.UTF_8));
        Files.write(Files.createDirectories(colDir.resolve("OLDSET")).resolve("Legacy.full.jpg"), jpg);
        writeStoredZip(colDir.resolve("OLDSET.zip"), new String[]{"OLDSET/Legacy.full.jpg"}, new byte[][]{jpg});
        Files.write(sldDir.resolve("Old Renamed Card.full.jpg"), jpg);
        writeStoredZip(colDir.resolve("M21.zip"),
                new String[]{"M21/Opt.full.jpg", "M21/Removed Card.full.webp"},
                new byte[][]{jpg, VALID_WEBP});
        Files.write(Files.createDirectories(colDir.resolve("TOK").resolve("OLDSET")).resolve("Goblin.full.jpg"), jpg);
        writeStoredZip(colDir.resolve("TOK.zip"),
                new String[]{"SLD/Soldier.full.webp", "SLD/Old Token.full.jpg"},
                new byte[][]{VALID_WEBP, jpg});

        ImageCollectionSnapshot dirtySnap = ImageCollectionSnapshot.capture(
                colDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );
        List<ImageHealthIssue> issues = check.check(dirtySnap, ImageDiagnosticsMode.QUICK, () -> false);
        Assert.assertEquals(1, issues.size());
        ImageHealthIssue issue = issues.get(0);
        Assert.assertEquals(ImageHealthSeverity.INFO, issue.getSeverity());
        Assert.assertEquals("All 8 foreign/obsolete root and inner items must be counted", 8, issue.getAffectedCount());
        Assert.assertEquals("Every foreign/obsolete item must be listed in affectedItems", 8, issue.getAffectedItems().size());
        String fullReport = issue.buildFullReportText();
        Assert.assertTrue("Full report must include symbols.zip", fullReport.contains("symbols.zip"));
        Assert.assertTrue("Full report must include readme.txt", fullReport.contains("readme.txt"));
        Assert.assertTrue("Full report must include OLDSET.zip", fullReport.contains("OLDSET.zip"));
        Assert.assertTrue("Full report must include Old Renamed Card.full.jpg", fullReport.contains("Old Renamed Card.full.jpg"));
        Assert.assertTrue("Full report must include Removed Card.full.webp", fullReport.contains("Removed Card.full.webp"));
        Assert.assertTrue("Full report must include Old Token.full.jpg", fullReport.contains("Old Token.full.jpg"));
        Assert.assertFalse("Advisory warning must have no automatic fix", issue.hasFix());
        Assert.assertFalse(issue.isFixSelectedByDefault());
        Assert.assertNotNull(issue.getSamplePath());
    }

    private static boolean hasCheckId(ImageDiagnosticsReport report, String checkId) {
        return findByCheckId(report, checkId) != null;
    }

    private static ImageHealthIssue findByCheckId(ImageDiagnosticsReport report, String checkId) {
        for (ImageHealthIssue issue : report.getIssues()) {
            if (checkId.equals(issue.getCheckId())) {
                return issue;
            }
        }
        return null;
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
