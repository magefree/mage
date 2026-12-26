package org.mage.plugins.card.images.wizard.actions;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.UsedMissingImagesTracker;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.storage.ZipImageStorage;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.diag.ImageHealthSeverity;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.ImagePlanContext;
import org.mage.plugins.card.images.wizard.plans.ImagePlanExecutionResult;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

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
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Images: unit tests for modular Wizard action cards, Normal vs Expert visibility, and plan factories (IW3c)
 * <p>
 * Covers user-facing Step 1 and Final Screen flows:
 * - Normal mode shows only actionable cards (Priority #1 Recommended Move, Priority #2 Diagnostics, Collection tasks)
 *   and hides Expert tasks and ineligible disabled cards
 * - Expert mode reveals all sections including grayed-out disabled cards with exact reasons and Expert conversions
 * - Diagnostics card turns amber WARNING + Recommended badge when quick scan finds problems
 * - Empty fresh install dynamically labels Merge as "Copy existing collection here"
 * - Legacy move card respects non-ASCII user home guard
 * - Top-bar [Change folder...] auto-detects ZIP vs Folders and Expert [Configure manually >] composes combined tasks
 *
 * @author JayDi85
 */
public class ImageWizardActionsTest {

    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        UsedMissingImagesTracker.clear();
        tempDir = Files.createTempDirectory("xmage-wizard-actions-test");
    }

    @After
    public void tearDown() throws Exception {
        UsedMissingImagesTracker.clear();
        deleteRecursively(tempDir);
    }

    @Test
    public void test_NormalVsExpertMode_LegacyCollectionShowsRecommendedMoveAndHidesExpertTasks() throws Exception {
        // User scenario: an existing player opens the Wizard with a legacy plugins/images ZIP collection containing
        // WebP images. In Normal mode, Priority #1 "Move to default user folder" is highlighted Recommended,
        // Diagnostics highlights amber when quick scan found errors, and Expert cards are completely hidden.
        // Checking Expert mode reveals Switch storage (ZIP -> Folders) and Convert images to JPG.
        Path legacyDir = Files.createDirectories(tempDir.resolve("legacy-plugins-images"));
        Path defaultDir = tempDir.resolve("xmage-user").resolve("images");
        CardDownloadData card = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        try (ZipImageStorage zip = new ZipImageStorage(legacyDir)) {
            zip.write(card, VALID_WEBP, ImageFormat.WEBP);
            zip.flush();
        }

        ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                legacyDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, defaultDir, true
        );
        ImageDiagnosticsReport healthyReport = new ImageDiagnosticsReport(
                snap, ImageDiagnosticsMode.QUICK, Collections.emptyList(), false, 10L
        );
        ImageDiagnosticsReport warningReport = new ImageDiagnosticsReport(
                snap,
                ImageDiagnosticsMode.QUICK,
                Collections.singletonList(ImageHealthIssue.builder(
                        "test-broken", "Broken Files", ImageHealthSeverity.ERROR, "Found 2 broken files").build()),
                false,
                10L
        );

        ImageWizardActionRegistry registry = new ImageWizardActionRegistry();

        // 1. Normal mode with healthy quick scan
        Map<ImageWizardSection, List<ImageWizardActionRegistry.EvaluatedAction>> normalHealthy =
                registry.evaluateVisibleBySection(snap, healthyReport, false);
        Assert.assertFalse("Normal mode must hide EXPERT section", normalHealthy.containsKey(ImageWizardSection.EXPERT));
        Assert.assertEquals(2, normalHealthy.get(ImageWizardSection.PRIORITY).size());
        Assert.assertEquals(ImageWizardActionEvaluation.State.RECOMMENDED,
                normalHealthy.get(ImageWizardSection.PRIORITY).get(0).getEvaluation().getState());
        Assert.assertEquals(MoveToDefaultWizardAction.ACTION_ID,
                normalHealthy.get(ImageWizardSection.PRIORITY).get(0).getAction().getId());
        Assert.assertEquals(ImageWizardActionEvaluation.State.ENABLED,
                normalHealthy.get(ImageWizardSection.PRIORITY).get(1).getEvaluation().getState());

        // 2. Normal mode with quick scan problems -> Diagnostics turns amber WARNING + Recommended badge
        Map<ImageWizardSection, List<ImageWizardActionRegistry.EvaluatedAction>> normalWarn =
                registry.evaluateVisibleBySection(snap, warningReport, false);
        ImageWizardActionEvaluation diagEval = normalWarn.get(ImageWizardSection.PRIORITY).get(1).getEvaluation();
        Assert.assertEquals(ImageWizardActionEvaluation.State.WARNING, diagEval.getState());
        Assert.assertEquals("Recommended", diagEval.getBadgeText());

        // 3. Expert mode -> reveals EXPERT section with both SwitchStorage (ZIP -> Folders) and ConvertFormat (JPG)
        Map<ImageWizardSection, List<ImageWizardActionRegistry.EvaluatedAction>> expert =
                registry.evaluateVisibleBySection(snap, healthyReport, true);
        Assert.assertTrue("Expert mode must reveal EXPERT section", expert.containsKey(ImageWizardSection.EXPERT));
        Assert.assertEquals(2, expert.get(ImageWizardSection.EXPERT).size());
        Assert.assertTrue(expert.get(ImageWizardSection.EXPERT).get(0).getEvaluation().getTitle().contains("ZIP -> Folders"));
        Assert.assertTrue(expert.get(ImageWizardSection.EXPERT).get(1).getEvaluation().isClickable());
    }

    @Test
    public void test_FreshEmptyCollection_NormalHidesMoveAndShowsCopyExistingHere_ExpertShowsDisabledReasons() throws Exception {
        // User scenario: a brand-new user opens the Wizard on an empty ~/xmage/images folder.
        // Normal mode hides inapplicable cards (no grayed-out clutter) and labels Merge as
        // "Copy existing collection here". Expert mode shows disabled cards with their exact reasons.
        Path emptyDefaultDir = Files.createDirectories(tempDir.resolve("xmage").resolve("images"));
        ImageCollectionSnapshot emptySnap = ImageCollectionSnapshot.capture(
                emptyDefaultDir, true, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, emptyDefaultDir, false
        );

        ImageWizardActionRegistry registry = new ImageWizardActionRegistry();
        Map<ImageWizardSection, List<ImageWizardActionRegistry.EvaluatedAction>> normal =
                registry.evaluateVisibleBySection(emptySnap, null, false);

        Assert.assertEquals("Normal mode on empty default shows only Diagnostics in PRIORITY",
                1, normal.get(ImageWizardSection.PRIORITY).size());
        Assert.assertEquals(DiagnosticsWizardAction.ACTION_ID,
                normal.get(ImageWizardSection.PRIORITY).get(0).getAction().getId());
        Assert.assertEquals("Normal mode on empty default shows only Copy existing collection in COLLECTION",
                1, normal.get(ImageWizardSection.COLLECTION).size());
        Assert.assertEquals("Copy existing collection here",
                normal.get(ImageWizardSection.COLLECTION).get(0).getEvaluation().getTitle());
        Assert.assertFalse(normal.containsKey(ImageWizardSection.EXPERT));

        // Expert mode shows grayed-out disabled cards with clear reasons
        Map<ImageWizardSection, List<ImageWizardActionRegistry.EvaluatedAction>> expert =
                registry.evaluateVisibleBySection(emptySnap, null, true);
        ImageWizardActionEvaluation moveDefaultEval = expert.get(ImageWizardSection.PRIORITY).get(0).getEvaluation();
        Assert.assertEquals(ImageWizardActionEvaluation.State.DISABLED, moveDefaultEval.getState());
        Assert.assertFalse(moveDefaultEval.getDisabledReason().isEmpty());

        ImageWizardActionEvaluation switchEval = expert.get(ImageWizardSection.EXPERT).get(0).getEvaluation();
        Assert.assertEquals(ImageWizardActionEvaluation.State.DISABLED, switchEval.getState());
        Assert.assertTrue(switchEval.getDisabledReason().contains("empty"));
    }

    @Test
    public void test_MoveToDefaultAction_HiddenInNormalAndDisabledInExpertWhenUserHomeHasUmlauts() throws Exception {
        // User scenario: a Windows user whose profile name contains umlauts has a legacy collection.
        // Normal mode hides "Move to default user folder" (so we don't move into a risky umlaut path);
        // Expert mode shows it disabled with the non-ASCII explanation.
        Path legacyDir = Files.createDirectories(tempDir.resolve("legacy-umlaut"));
        Path umlautDefault = tempDir.resolve("M\u00fcller").resolve("xmage").resolve("images");
        try (ZipImageStorage zip = new ZipImageStorage(legacyDir)) {
            zip.write(new CardDownloadData("Card", "SLD", "1", false, 0), VALID_WEBP, ImageFormat.WEBP);
            zip.flush();
        }

        ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                legacyDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, umlautDefault, true
        );
        MoveToDefaultWizardAction action = new MoveToDefaultWizardAction();

        Assert.assertFalse("Normal mode must hide MoveToDefault when default home has umlauts",
                action.evaluate(snap, null, false).isVisible());
        ImageWizardActionEvaluation expertEval = action.evaluate(snap, null, true);
        Assert.assertEquals(ImageWizardActionEvaluation.State.DISABLED, expertEval.getState());
        Assert.assertTrue(expertEval.getDisabledReason().contains("non-ASCII"));
    }

    @Test
    public void test_ChangeFolderAndManualConfigPlanFactories_AutoDetectDiskAndComposeTasks() throws Exception {
        // User scenario 1: user clicks top-bar [Change folder...] and picks an existing folder containing ZIP archives
        // while currently in Folders mode. Factory builds a direct 1-step config switch plan auto-selecting ZIP.
        // User scenario 2: Expert user uses [Configure manually >] to move to a new folder, convert Folders -> ZIP,
        // and switch format policy to JPG in one combined offline plan.
        byte[] jpg = createValidJpgBytes(Color.GREEN);
        Path currentDir = Files.createDirectories(tempDir.resolve("current-folders"));
        Path setDir = Files.createDirectories(currentDir.resolve("M21"));
        Files.write(setDir.resolve("Card.full.webp"), VALID_WEBP);

        Path existingZipDir = Files.createDirectories(tempDir.resolve("existing-zips"));
        try (ZipImageStorage zip = new ZipImageStorage(existingZipDir)) {
            zip.write(new CardDownloadData("Bolt", "SLD", "1", false, 0), jpg, ImageFormat.JPG);
            zip.flush();
        }

        ImageCollectionSnapshot snap = ImageCollectionSnapshot.capture(
                currentDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );

        // 1. Top-bar [Change folder...]
        ImagePlan switchPlan = ImageWizardPlanFactory.buildSwitchFolderPlan(snap, existingZipDir);
        Assert.assertEquals(ImageStorageType.ZIP, switchPlan.getTargetStorageType());
        Assert.assertEquals(existingZipDir.toAbsolutePath().normalize(), switchPlan.getTargetRootPath());
        Assert.assertEquals(1, switchPlan.getTasks().size());
        Assert.assertTrue(switchPlan.getTasks().get(0) instanceof SwitchStorageConfigPlanTask);

        // 2. Expert [Configure manually >] combined move + Folder->ZIP + JPG conversion
        Path newTargetDir = tempDir.resolve("expert-target");
        ImagePlan manualPlan = ImageWizardPlanFactory.buildManualConfigPlan(
                snap,
                newTargetDir,
                ImageStorageType.ZIP,
                ImageFormatPolicy.JPG,
                ImageWizardPlanFactory.PathChangeMode.MOVE_CURRENT_TO_TARGET,
                true
        );
        Assert.assertEquals(2, manualPlan.getTasks().size());
        Assert.assertTrue(manualPlan.getTasks().get(0) instanceof ConvertStoragePlanTask);
        Assert.assertTrue(manualPlan.getTasks().get(1) instanceof SwitchStorageConfigPlanTask);
    }

    @Test
    public void test_MoveToDefaultAndConvertFormatActions_BuildExecutableEndToEndPlans() throws Exception {
        // User scenario: user clicks Priority #1 "Move to default user folder", confirms Review & Start, and
        // later uses Expert "Convert images to JPG". Both actions produce immediately executable offline plans.
        Path legacyDir = Files.createDirectories(tempDir.resolve("e2e-legacy"));
        Path defaultDir = tempDir.resolve("e2e-default").resolve("images");
        CardDownloadData card = new CardDownloadData("Sol Ring", "CMD", "1", false, 0);
        try (ZipImageStorage zip = new ZipImageStorage(legacyDir)) {
            zip.write(card, VALID_WEBP, ImageFormat.WEBP);
            zip.flush();
        }

        ImageCollectionSnapshot legacySnap = ImageCollectionSnapshot.capture(
                legacyDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, defaultDir, true
        );
        AtomicReference<Path> savedPath = new AtomicReference<>();
        AtomicReference<ImageFormatPolicy> savedPolicy = new AtomicReference<>();

        ImagePlanContext ctx = ImagePlanContext.builder(legacyDir, ImageStorageType.ZIP, ImageFormatPolicy.AUTO)
                .catalog(Collections.singletonList(card))
                .refreshClientCaches(false)
                .settingsApplier((useDefault, targetRoot, type, policy) -> {
                    savedPath.set(targetRoot);
                    savedPolicy.set(policy);
                })
                .build();

        // 1. Execute MoveToDefaultWizardAction plan
        ImagePlan movePlan = new MoveToDefaultWizardAction().buildPlan(legacySnap, ImageWizardActionInput.EMPTY);
        ImagePlanExecutionResult moveRes = movePlan.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, moveRes.getStatus());
        Assert.assertEquals(defaultDir.toAbsolutePath().normalize(), savedPath.get());
        Assert.assertTrue(Files.isRegularFile(defaultDir.resolve("CMD.zip")));

        // 2. Execute ConvertFormatWizardAction plan on the moved collection
        ImageCollectionSnapshot movedSnap = ImageCollectionSnapshot.capture(
                defaultDir, true, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, defaultDir, false
        );
        ImagePlan convertPlan = new ConvertFormatWizardAction().buildPlan(movedSnap, ImageWizardActionInput.EMPTY);
        ImagePlanExecutionResult convertRes = convertPlan.execute(ctx);
        Assert.assertEquals(ImagePlanExecutionResult.Status.SUCCESS, convertRes.getStatus());
        Assert.assertEquals(ImageFormatPolicy.JPG, savedPolicy.get());

        try (ZipImageStorage zip = new ZipImageStorage(defaultDir)) {
            Assert.assertEquals(ImageFormat.JPG, zip.findExistingFormat(card));
        }
    }

    @Test
    public void test_SwitchFolderAndMergeResolveMixedStorageType_PrefersFoldersExceptLargeZipMajority() throws Exception {
        // User scenario: clicking [Change folder...] or merging from a mixed directory picks Folders by default
        // (for example, 27 set folders + 1 ZIP even when current mode is ZIP) and picks ZIP only for large
        // legacy ZIP collections (> 50 sets and >= 5x more ZIPs than folders).
        Path currentDir = Files.createDirectories(tempDir.resolve("mixed-plan-current"));
        Files.write(currentDir.resolve("SLD.zip"), new byte[]{1, 2, 3});

        Path mixedFoldersDir = Files.createDirectories(tempDir.resolve("mixed-plan-27f-1z"));
        Files.write(mixedFoldersDir.resolve("Z01.zip"), new byte[]{1, 2, 3});
        for (int i = 1; i <= 27; i++) {
            Path setDir = Files.createDirectories(mixedFoldersDir.resolve("S" + String.format("%02d", i)));
            Files.write(setDir.resolve("Card.full.jpg"), new byte[]{1, 2, 3});
        }

        Path mixedLargeZipDir = Files.createDirectories(tempDir.resolve("mixed-plan-50z-1f"));
        Files.write(Files.createDirectories(mixedLargeZipDir.resolve("F01")).resolve("Card.full.jpg"), new byte[]{1, 2, 3});
        for (int i = 1; i <= 50; i++) {
            Files.write(mixedLargeZipDir.resolve("Z" + String.format("%02d", i) + ".zip"), new byte[]{1, 2, 3});
        }

        ImageCollectionSnapshot zipSnap = ImageCollectionSnapshot.capture(
                currentDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO
        );
        ImagePlan toFolders = ImageWizardPlanFactory.buildSwitchFolderPlan(zipSnap, mixedFoldersDir);
        Assert.assertEquals(ImageStorageType.FOLDER, toFolders.getTargetStorageType());
        Assert.assertEquals(ImageStorageType.FOLDER,
                MergeCollectionsWizardAction.resolveSourceStorageType(mixedFoldersDir, null, ImageStorageType.ZIP));

        ImageCollectionSnapshot folderSnap = ImageCollectionSnapshot.capture(
                currentDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );
        ImagePlan toZip = ImageWizardPlanFactory.buildSwitchFolderPlan(folderSnap, mixedLargeZipDir);
        Assert.assertEquals(ImageStorageType.ZIP, toZip.getTargetStorageType());
        Assert.assertEquals(ImageStorageType.ZIP,
                MergeCollectionsWizardAction.resolveSourceStorageType(mixedLargeZipDir, null, ImageStorageType.FOLDER));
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
