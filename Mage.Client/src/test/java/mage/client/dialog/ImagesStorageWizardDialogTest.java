package mage.client.dialog;

import mage.client.util.GUISizeHelper;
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
import org.mage.plugins.card.images.wizard.actions.ConvertFormatWizardAction;
import org.mage.plugins.card.images.wizard.actions.DiagnosticsWizardAction;
import org.mage.plugins.card.images.wizard.actions.DownloadUsedCardsWizardAction;
import org.mage.plugins.card.images.wizard.actions.ImageWizardActionEvaluation;
import org.mage.plugins.card.images.wizard.actions.ImageWizardPlanFactory;
import org.mage.plugins.card.images.wizard.actions.MergeCollectionsWizardAction;
import org.mage.plugins.card.images.wizard.actions.MoveOrCopyWizardAction;
import org.mage.plugins.card.images.wizard.actions.MoveToDefaultWizardAction;
import org.mage.plugins.card.images.wizard.actions.SwitchStorageWizardAction;
import org.mage.plugins.card.images.wizard.diag.ForeignAndObsoleteFilesHealthCheck;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsRunner;
import org.mage.plugins.card.images.wizard.diag.ImageHealthCheck;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.diag.ImageHealthSeverity;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;
import org.mage.plugins.card.images.wizard.ui.ImageWizardDiagnosticsPanel;
import org.mage.plugins.card.images.wizard.ui.ImageWizardTheme;

import javax.imageio.ImageIO;
import javax.swing.JDesktopPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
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
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * Images: headless Swing tests for ImagesStorageWizardDialog flows and UI invariants (IW3d-2)
 * <p>
 * Covers end-to-end user scenarios without requiring a native display or MageFrame:
 * - Step 1 Normal vs Expert mode card visibility (Priority #1 Recommended Move, amber Diagnostics, hidden Expert tasks)
 * - top-bar [Change folder...] jumping directly to Final Screen with [Apply] and clean < Back recovery
 * - Collection Diagnostics JTable (advisory rows non-checkable, fixable rows checked, Download Images handoff + symbols reminder)
 * - Expert [Configure manually >] unlocking [x] Edit settings with live plan rebuild and ImageCollectionPathGuard blocking
 * - Move/Copy folder picker rejecting foreign folders and executing an end-to-end offline move
 *
 * @author JayDi85
 */
public class ImagesStorageWizardDialogTest {

    private static final byte[] VALID_WEBP = Base64.getDecoder().decode(
            "UklGRloAAABXRUJQVlA4IE4AAACwAwCdASoIAAgAAMASJagCdLoB+AEsA/gH4AXf/dgH8ABq5xdmgAD++b/32dNH/z1OHRTMxpcE3/dAn/ugT/6tWKrS/y1YqtL/GkfKaAA="
    );

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        UsedMissingImagesTracker.clear();
        tempDir = Files.createTempDirectory("xmage-wizard-dialog-test");
    }

    @After
    public void tearDown() throws Exception {
        UsedMissingImagesTracker.clear();
        deleteRecursively(tempDir);
    }

    @Test
    public void test_Step1_NormalVsExpertCards_ShowsRecommendedMoveAmberDiagnosticsAndHidesExpertControls() throws Exception {
        // User scenario: an existing player with a legacy plugins/images ZIP collection opens the Wizard.
        // In Normal mode, Priority #1 MoveToDefault is RECOMMENDED, Diagnostics is amber WARNING (missing symbols),
        // and Expert cards + [Configure manually >] are hidden. Enabling [x] Expert mode reveals Expert tasks
        // and [Configure manually >].
        Path legacyDir = Files.createDirectories(tempDir.resolve("legacy-plugins-images"));
        Path defaultDir = tempDir.resolve("xmage-user").resolve("images");
        CardDownloadData card = new CardDownloadData("Lightning Bolt", "SLD", "1", false, 0);
        try (ZipImageStorage zip = new ZipImageStorage(legacyDir)) {
            zip.write(card, VALID_WEBP, ImageFormat.WEBP);
            zip.flush();
        }

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        legacyDir, false, ImageStorageType.ZIP, ImageFormatPolicy.AUTO, defaultDir, true))
                .catalogSupplier(() -> Collections.singletonList(card))
                .settingsApplier((u, r, t, p) -> {
                    // no-op
                })
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue("Initial scan must finish promptly", dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_ACTIONS, dialog.getCurrentStep());
            Assert.assertTrue(dialog.getHeaderPanel().getPathSummaryText().contains(legacyDir.toString()));
            Assert.assertFalse("Normal mode must hide [Configure manually >]",
                    dialog.getActionsPanel().getConfigureManuallyButton().isVisible());

            Map<String, ImageWizardActionEvaluation> normalCards = dialog.getActionsPanel().getVisibleEvaluationsByActionId();
            Assert.assertEquals(ImageWizardActionEvaluation.State.RECOMMENDED,
                    normalCards.get(MoveToDefaultWizardAction.ACTION_ID).getState());
            Assert.assertEquals(ImageWizardActionEvaluation.State.WARNING,
                    normalCards.get(DiagnosticsWizardAction.ACTION_ID).getState());
            Assert.assertFalse("Normal mode must hide SwitchStorage", normalCards.containsKey(SwitchStorageWizardAction.ACTION_ID));
            Assert.assertFalse("Normal mode must hide ConvertFormat", normalCards.containsKey(ConvertFormatWizardAction.ACTION_ID));

            // Toggle [x] Expert mode
            dialog.getActionsPanel().getExpertModeCheckBox().doClick();
            Assert.assertTrue("Expert mode must reveal [Configure manually >]",
                    dialog.getActionsPanel().getConfigureManuallyButton().isVisible());
            Map<String, ImageWizardActionEvaluation> expertCards = dialog.getActionsPanel().getVisibleEvaluationsByActionId();
            Assert.assertTrue(expertCards.containsKey(SwitchStorageWizardAction.ACTION_ID));
            Assert.assertTrue(expertCards.containsKey(ConvertFormatWizardAction.ACTION_ID));
        });
    }

    @Test
    public void test_TopBarChangeFolder_RemembersLastDirShowsTargetStatsWarnsOnSmallerAndConfirmsUnappliedLeave() throws Exception {
        // User scenario: a player opens [Change folder...] in the wizard top bar:
        // 1. First pick starts at the active main folder; picking a smaller folder shows live image stats in Target
        //    configuration, turns Target yellow with a degradation warning, hides < Back, shows the prominent yellow
        //    [Apply New Folder] banner and the gray [Open Full Wizard...] card.
        // 2. Trying to Close or open the full wizard while unapplied prompts confirmation (declining stays open).
        // 3. Clicking [Change folder...] a second time starts the chooser at the 1st picked folder (not the original);
        //    picking a larger ZIP collection clears the degradation warning; clicking [Apply New Folder] switches
        //    settings cleanly and allows leaving/opening full wizard without any discard warning.
        byte[] jpg = createValidJpgBytes(Color.GREEN);
        Path currentDir = Files.createDirectories(tempDir.resolve("current-folders"));
        Path currentM21 = Files.createDirectories(currentDir.resolve("M21"));
        Files.write(currentM21.resolve("Card1.full.jpg"), jpg);
        Files.write(currentM21.resolve("Card2.full.jpg"), jpg);

        Path smallerFolder = Files.createDirectories(tempDir.resolve("smaller-folder"));
        Files.write(Files.createDirectories(smallerFolder.resolve("SLD")).resolve("OneCard.full.jpg"), jpg);

        Path largerZipDir = Files.createDirectories(tempDir.resolve("larger-zips"));
        try (ZipImageStorage zip = new ZipImageStorage(largerZipDir)) {
            zip.write(new CardDownloadData("Bolt 1", "SLD", "1", false, 0), jpg, ImageFormat.JPG);
            zip.write(new CardDownloadData("Bolt 2", "SLD", "2", false, 0), jpg, ImageFormat.JPG);
            zip.write(new CardDownloadData("Bolt 3", "SLD", "3", false, 0), jpg, ImageFormat.JPG);
            zip.flush();
        }

        AtomicReference<Path> activePath = new AtomicReference<>(currentDir);
        AtomicReference<ImageStorageType> activeType = new AtomicReference<>(ImageStorageType.FOLDER);
        List<Path> seenChooserSeeds = Collections.synchronizedList(new ArrayList<>());
        AtomicReference<Path> nextPick = new AtomicReference<>(smallerFolder);
        AtomicBoolean confirmAnswer = new AtomicBoolean(false);
        AtomicInteger confirmPrompts = new AtomicInteger();
        AtomicInteger fullWizardClicks = new AtomicInteger();

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        activePath.get(), false, activeType.get(), ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .directoryChooser(seed -> {
                    seenChooserSeeds.add(seed);
                    return nextPick.get();
                })
                .confirmDiscardHandler(msg -> {
                    confirmPrompts.incrementAndGet();
                    return confirmAnswer.get();
                })
                .onOpenFullWizard(fullWizardClicks::incrementAndGet)
                .catalogSupplier(Collections::emptyList)
                .settingsApplier((u, targetRoot, type, policy) -> {
                    activePath.set(targetRoot);
                    activeType.set(type);
                })
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.setVisible(true);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        // 1. First [Change folder...] pick: starts at currentDir, selects smallerFolder (1 image vs 2 current)
        SwingUtilities.invokeAndWait(() -> dialog.getHeaderPanel().getChangeFolderButton().doClick());
        Assert.assertTrue("Target folder background scan must finish", dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals(1, seenChooserSeeds.size());
            Assert.assertEquals("First pick must start at current active collection folder",
                    currentDir.toAbsolutePath().normalize(), seenChooserSeeds.get(0));
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FINAL, dialog.getCurrentStep());
            Assert.assertTrue(dialog.getFinalPanel().isFolderSwitchMode());
            Assert.assertFalse("< Back button must be hidden in folder-switch mode",
                    dialog.getFinalPanel().getBackButton().isVisible());
            Assert.assertFalse("Simplified folder-switch mode must hide redundant Execution plan card",
                    dialog.getFinalPanel().isPlanCardVisible());
            Assert.assertTrue("Yellow confirmation banner must be visible before apply",
                    dialog.getFinalPanel().isFolderSwitchConfirmVisible());
            Assert.assertTrue("Gray full-wizard card must be visible in folder-switch mode",
                    dialog.getFinalPanel().isFullWizardHandoffVisible());
            Assert.assertTrue("Target card must display scanned image statistics: " + dialog.getFinalPanel().getTargetDetailsText(),
                    dialog.getFinalPanel().getTargetDetailsText().contains("1 images"));
            Assert.assertTrue("Target card must show degradation warning when target has fewer images",
                    dialog.getFinalPanel().isTargetWarningVisible());
            Assert.assertTrue("Warning must explain fewer images: " + dialog.getFinalPanel().getTargetWarningText(),
                    dialog.getFinalPanel().getTargetWarningText().contains("fewer images"));

            // Trying to Close or Open Full Wizard with unapplied change asks confirmation; declining keeps dialog open
            confirmAnswer.set(false);
            dialog.getFinalPanel().getCloseButton().doClick();
            Assert.assertEquals(1, confirmPrompts.get());
            Assert.assertTrue("Declining close confirmation must keep dialog open", dialog.isVisible());

            dialog.getFinalPanel().getOpenFullWizardButton().doClick();
            Assert.assertEquals(2, confirmPrompts.get());
            Assert.assertEquals("Declining full-wizard confirmation must not open full wizard", 0, fullWizardClicks.get());
            Assert.assertTrue(dialog.isVisible());
        });

        // 2. Second [Change folder...] pick: MUST start at smallerFolder (last picked), now picks largerZipDir (3 images)
        nextPick.set(largerZipDir);
        SwingUtilities.invokeAndWait(() -> dialog.getHeaderPanel().getChangeFolderButton().doClick());
        Assert.assertTrue("Second target scan must finish", dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals(2, seenChooserSeeds.size());
            Assert.assertEquals("Second pick must start from last chosen folder instead of original root",
                    smallerFolder.toAbsolutePath().normalize(), seenChooserSeeds.get(1));
            Assert.assertEquals(ImageStorageType.ZIP, dialog.getFinalPanel().getActivePlan().getTargetStorageType());
            Assert.assertTrue("Target card must show scanned ZIP image count: " + dialog.getFinalPanel().getTargetDetailsText(),
                    dialog.getFinalPanel().getTargetDetailsText().contains("3 images"));
            Assert.assertFalse("Target degradation warning must clear when target has more images than current",
                    dialog.getFinalPanel().isTargetWarningVisible());
            Assert.assertTrue(dialog.getFinalPanel().getConfirmFolderSwitchButton().isEnabled());

            // 3. Apply via the prominent yellow banner button
            dialog.getFinalPanel().getConfirmFolderSwitchButton().doClick();
        });

        Assert.assertTrue("Apply plan must finish cleanly", dialog.awaitActiveWorker(5000));
        flushEdt();

        Assert.assertEquals(largerZipDir.toAbsolutePath().normalize(), activePath.get());
        Assert.assertEquals(ImageStorageType.ZIP, activeType.get());
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue(dialog.getFinalPanel().isFinished());
            Assert.assertFalse("Pending confirmation banner must hide after applying",
                    dialog.getFinalPanel().isFolderSwitchConfirmVisible());
            Assert.assertFalse(dialog.getFinalPanel().hasPendingUnappliedFolderSwitch());
            Assert.assertTrue(dialog.getHeaderPanel().getPathSummaryText().contains(largerZipDir.toString()));

            // After applying, clicking [Open Full Wizard...] leaves immediately with zero extra discard prompt
            int promptsBefore = confirmPrompts.get();
            dialog.getFinalPanel().getOpenFullWizardButton().doClick();
            Assert.assertEquals("Applied switch must not trigger unapplied-changes prompt", promptsBefore, confirmPrompts.get());
            Assert.assertEquals("Full wizard handoff callback must fire", 1, fullWizardClicks.get());
            Assert.assertFalse(dialog.isVisible());
        });
    }

    @Test
    public void test_TopBarChangeFolder_EmptyTargetWarnsAndConfirmingDiscardLeavesCleanly() throws Exception {
        // User scenario: a player chooses an empty folder while their current collection has images.
        // Target card shows Empty (0 images) with amber warning; confirming the discard warning when clicking
        // [Open Full Wizard...] closes the switch view without modifying settings and opens the full wizard.
        byte[] jpg = createValidJpgBytes(Color.ORANGE);
        Path currentDir = Files.createDirectories(tempDir.resolve("non-empty-current"));
        Files.write(Files.createDirectories(currentDir.resolve("M21")).resolve("Card1.full.jpg"), jpg);
        Path emptyTarget = Files.createDirectories(tempDir.resolve("empty-target"));

        AtomicReference<Path> activePath = new AtomicReference<>(currentDir);
        AtomicInteger confirmPrompts = new AtomicInteger();
        AtomicInteger fullWizardOpens = new AtomicInteger();

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        activePath.get(), false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .directoryChooser(seed -> emptyTarget)
                .confirmDiscardHandler(msg -> {
                    confirmPrompts.incrementAndGet();
                    return true;
                })
                .onOpenFullWizard(fullWizardOpens::incrementAndGet)
                .catalogSupplier(Collections::emptyList)
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.setVisible(true);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> dialog.getHeaderPanel().getChangeFolderButton().doClick());
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue("Empty target must show Empty (0 images) stats",
                    dialog.getFinalPanel().getTargetDetailsText().contains("Empty (0 images)"));
            Assert.assertTrue("Empty target must display degradation warning",
                    dialog.getFinalPanel().isTargetWarningVisible());
            Assert.assertTrue("Warning must mention 0 images",
                    dialog.getFinalPanel().getTargetWarningText().contains("0 images"));

            // Confirming discard opens full wizard and leaves activePath unchanged
            dialog.getFinalPanel().getOpenFullWizardButton().doClick();
            Assert.assertEquals(1, confirmPrompts.get());
            Assert.assertEquals(1, fullWizardOpens.get());
            Assert.assertFalse(dialog.isVisible());
            Assert.assertEquals(currentDir, activePath.get());
        });
    }

    @Test
    public void test_DiagnosticsTable_ExecutesFixPlanAndShowsDownloadHandoffAndSymbolsReminder() throws Exception {
        // User scenario: user opens Collection Diagnostics directly on a folder with a 0-byte broken card image
        // and missing mana symbols. Diagnostics table checks only fixable rows, leaves advisory Symbols row
        // non-checkable, removes the broken file on [Start], and displays both [Open Download Images...] handoff
        // and the mana symbols reminder.
        Path folderRoot = Files.createDirectories(tempDir.resolve("diag-folder"));
        Path sldDir = Files.createDirectories(folderRoot.resolve("SLD"));
        Path brokenZero = sldDir.resolve("Broken.full.webp");
        Files.write(brokenZero, new byte[0]);
        Files.write(sldDir.resolve("Healthy.full.webp"), VALID_WEBP);

        AtomicBoolean downloadHandoffCalled = new AtomicBoolean(false);
        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        folderRoot, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .catalogSupplier(Collections::emptyList)
                .settingsApplier((u, r, t, p) -> {
                    // no-op
                })
                .onOpenDownloadImages(() -> downloadHandoffCalled.set(true))
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.DIAGNOSTICS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_DIAGNOSTICS, dialog.getCurrentStep());
            JTable table = dialog.getDiagnosticsPanel().getIssuesTable();
            Assert.assertTrue("Diagnostics table must list broken file + missing symbols", table.getRowCount() >= 2);

            boolean foundNonEditableAdvisory = false;
            boolean foundCheckedFix = false;
            for (int r = 0; r < table.getRowCount(); r++) {
                boolean editable = table.getModel().isCellEditable(r, 0);
                if (!editable) {
                    foundNonEditableAdvisory = true;
                    Assert.assertNull("Non-fixable advisory row must have null checkbox value", table.getModel().getValueAt(r, 0));
                } else if (Boolean.TRUE.equals(table.getModel().getValueAt(r, 0))) {
                    foundCheckedFix = true;
                }
            }
            Assert.assertTrue(foundNonEditableAdvisory);
            Assert.assertTrue(foundCheckedFix);
            Assert.assertTrue(dialog.getDiagnosticsPanel().getContinueButton().isEnabled());

            dialog.getDiagnosticsPanel().getContinueButton().doClick();
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FINAL, dialog.getCurrentStep());
            Assert.assertTrue("Normal wizard flows must still show Execution plan card",
                    dialog.getFinalPanel().isPlanCardVisible());
            Assert.assertFalse("Normal mode must hide Edit settings",
                    dialog.getFinalPanel().getEditSettingsCheckBox().isVisible());
            dialog.getFinalPanel().getStartButton().doClick();
        });

        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        Assert.assertFalse("0-byte broken card image must be deleted", Files.exists(brokenZero));
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue("Must show [Open Download Images...] handoff after deleting broken image",
                    dialog.getFinalPanel().getOpenDownloadImagesButton().isVisible());
            Assert.assertTrue("Must show symbols reminder when mana symbols are missing",
                    dialog.getFinalPanel().isSymbolsReminderVisible());
            dialog.getFinalPanel().getOpenDownloadImagesButton().doClick();
        });
        Assert.assertTrue("Clicking [Open Download Images...] must invoke download handoff", downloadHandoffCalled.get());
    }

    @Test
    public void test_ExpertConfigureManually_UnlocksEditSettingsLiveRebuildsPlanAndBlocksForeignTarget() throws Exception {
        // User scenario: an expert enables [x] Expert mode and clicks [Configure manually >].
        // Final Screen opens with [x] Edit settings unlocked. Choosing a clean target folder with ZIP + JPG + Move
        // live-rebuilds a ConvertStoragePlanTask + SwitchStorageConfigPlanTask plan; pointing at a foreign project
        // folder (.git) immediately triggers ImageCollectionPathGuard and disables [Apply].
        Path srcDir = Files.createDirectories(tempDir.resolve("expert-src"));
        Files.write(Files.createDirectories(srcDir.resolve("M21")).resolve("Card.full.webp"), VALID_WEBP);
        Path cleanTarget = tempDir.resolve("expert-clean-target");
        Path foreignTarget = Files.createDirectories(tempDir.resolve("foreign-repo"));
        Files.createDirectories(foreignTarget.resolve(".git"));

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        srcDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .catalogSupplier(Collections::emptyList)
                .settingsApplier((u, r, t, p) -> {
                    // no-op
                })
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            dialog.getActionsPanel().getExpertModeCheckBox().doClick();
            dialog.getActionsPanel().getConfigureManuallyButton().doClick();
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FINAL, dialog.getCurrentStep());
            Assert.assertTrue(dialog.getFinalPanel().getEditSettingsCheckBox().isVisible());
            Assert.assertTrue(dialog.getFinalPanel().getEditSettingsCheckBox().isSelected());

            // 1. Configure clean move + Folder->ZIP + JPG
            dialog.getFinalPanel().getEditPathField().setText(cleanTarget.toString());
            dialog.getFinalPanel().getEditStorageCombo().setSelectedItem(ImageStorageType.ZIP);
            dialog.getFinalPanel().getEditFormatCombo().setSelectedItem(ImageFormatPolicy.JPG);
            dialog.getFinalPanel().getEditPathModeCombo().setSelectedItem(ImageWizardPlanFactory.PathChangeMode.MOVE_CURRENT_TO_TARGET);

            Assert.assertEquals(2, dialog.getFinalPanel().getActivePlan().getTasks().size());
            Assert.assertTrue(dialog.getFinalPanel().getActivePlan().getTasks().get(0) instanceof ConvertStoragePlanTask);
            Assert.assertTrue(dialog.getFinalPanel().getActivePlan().getTasks().get(1) instanceof SwitchStorageConfigPlanTask);
            Assert.assertTrue(dialog.getFinalPanel().getStartButton().isEnabled());

            // 2. Point to foreign git project -> guard blocks [Apply] immediately
            dialog.getFinalPanel().getEditPathField().setText(foreignTarget.toString());
            Assert.assertFalse("Foreign project folder must disable [Apply]",
                    dialog.getFinalPanel().getStartButton().isEnabled());
        });
    }

    @Test
    public void test_FolderPicker_BlocksForeignTargetAndCompletesEndToEndMove() throws Exception {
        // User scenario: user clicks "Move / Copy to another folder", first types a foreign documents folder
        // (blocked immediately by ImageCollectionPathGuard), then picks a clean new folder and completes the move.
        byte[] jpg = createValidJpgBytes(Color.BLUE);
        Path srcDir = Files.createDirectories(tempDir.resolve("move-src"));
        Files.write(Files.createDirectories(srcDir.resolve("SLD")).resolve("Bolt.full.jpg"), jpg);

        Path foreignDocs = Files.createDirectories(tempDir.resolve("my-docs"));
        Files.write(foreignDocs.resolve("invoice.pdf"), "%PDF".getBytes(StandardCharsets.UTF_8));
        Path cleanTarget = tempDir.resolve("moved-collection");

        AtomicReference<Path> activePath = new AtomicReference<>(srcDir);
        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        activePath.get(), false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .catalogSupplier(Collections::emptyList)
                .settingsApplier((u, targetRoot, type, policy) -> activePath.set(targetRoot))
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            dialog.triggerActionById(MoveOrCopyWizardAction.ACTION_ID);
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FOLDER, dialog.getCurrentStep());

            // Foreign documents folder blocked immediately
            dialog.getFolderStepPanel().getPathField().setText(foreignDocs.toString());
            Assert.assertFalse("Foreign documents folder must block Continue",
                    dialog.getFolderStepPanel().getContinueButton().isEnabled());

            // Clean target folder accepted
            dialog.getFolderStepPanel().getPathField().setText(cleanTarget.toString());
            Assert.assertTrue("Clean target folder must enable Continue",
                    dialog.getFolderStepPanel().getContinueButton().isEnabled());

            dialog.getFolderStepPanel().getContinueButton().doClick();
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FINAL, dialog.getCurrentStep());
            dialog.getFinalPanel().getStartButton().doClick();
        });

        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        Assert.assertEquals(cleanTarget.toAbsolutePath().normalize(), activePath.get());
        Assert.assertTrue(Files.isRegularFile(cleanTarget.resolve("SLD").resolve("Bolt.full.jpg")));
    }

    @Test
    public void test_FindVisibleDialog_DetectsOpenWizardAndIgnoresHiddenOrEmptyDesktop() throws Exception {
        // User scenario: clicking 'Download Images -> Verify my images collection' while the wizard is already open
        // focuses the existing window instead of opening a second copy; after closing the wizard, a fresh one can be opened.
        Path collection = tempDir.resolve("single-instance-check");
        Files.createDirectories(collection);

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        collection, true, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO))
                .refreshClientCaches(false)
                .build();

        SwingUtilities.invokeAndWait(() -> {
            JDesktopPane desktop = new JDesktopPane();
            Assert.assertNull(ImagesStorageWizardDialog.findVisibleDialog(null));
            Assert.assertNull(ImagesStorageWizardDialog.findVisibleDialog(desktop));

            ImagesStorageWizardDialog dialog = new ImagesStorageWizardDialog(env);
            desktop.add(dialog);
            dialog.setVisible(true);
            Assert.assertSame(dialog, ImagesStorageWizardDialog.findVisibleDialog(desktop));

            dialog.setIconifiable(true);
            try {
                dialog.setIcon(true);
            } catch (Exception e) {
                Assert.fail("Unexpected veto when iconifying wizard: " + e.getMessage());
            }
            Assert.assertSame("Iconified wizard must still be detected by findVisibleDialog",
                    dialog, ImagesStorageWizardDialog.findVisibleDialog(desktop));

            try {
                dialog.setIcon(false);
            } catch (Exception e) {
                Assert.fail("Unexpected veto when restoring wizard: " + e.getMessage());
            }
            dialog.hideDialog();
            Assert.assertNull(ImagesStorageWizardDialog.findVisibleDialog(desktop));

            // Verify live detail progress text updates the diagnostics status label cleanly
            dialog.getDiagnosticsPanel().updateScanDetailProgress(
                    8, 9, "Image Content & Format", 50, 126,
                    "Checking images: 10 / 27 folders (50 / 126 files) - XLN"
            );
            Assert.assertEquals(
                    "Checking images: 10 / 27 folders (50 / 126 files) - XLN",
                    dialog.getDiagnosticsPanel().getScanStatusText()
            );
        });
    }

    @Test
    public void test_DiagnosticsTable_HoverTooltipShowsFullTextAndRespectsSorting() throws Exception {
        // User scenario: when long diagnostic Details or Planned Local Task values are truncated with '...' in the
        // table, hovering the mouse over any cell in that row displays a tooltip containing the full untruncated
        // summary, planned task path, details, and example path (properly HTML-escaped and matching sorted rows).
        Path collection = tempDir.resolve("tooltip-check");
        Files.createDirectories(collection);
        ImageCollectionSnapshot snapshot = ImageCollectionSnapshot.capture(
                collection, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO
        );

        String longPlannedPath = "/home/user_with_long_name/xmage/images & backups/<cards>";
        List<ImageHealthIssue> issues = Arrays.asList(
                ImageHealthIssue.builder(
                                "z-issue",
                                "Storage Mode",
                                ImageHealthSeverity.WARNING,
                                "Mixed storage detected: 1 ZIP archive(s) and 27 set folder(s)"
                        )
                        .details("Both ZIP archives and set folders exist in the same folder.")
                        .impactText("1 ZIP + 27 folders")
                        .plannedActionText("Merge zip into folder (offline)")
                        .samplePath(collection.toString())
                        .build(),
                ImageHealthIssue.builder(
                                "a-issue",
                                "Legacy Location",
                                ImageHealthSeverity.INFO,
                                "Image collection is still inside legacy plugins/images folder"
                        )
                        .details("Moving keeps card images outside client installation files.")
                        .impactText("3.52 GB")
                        .plannedActionText("Move collection to " + longPlannedPath)
                        .samplePath(collection.resolve("plugins").toString())
                        .build()
        );
        ImageDiagnosticsReport report = new ImageDiagnosticsReport(
                snapshot, ImageDiagnosticsMode.QUICK, issues, false, 12L
        );

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> snapshot)
                .refreshClientCaches(false)
                .build();

        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dialog = new ImagesStorageWizardDialog(env);
            dialog.getDiagnosticsPanel().updateReport(snapshot, report);
            JTable table = dialog.getDiagnosticsPanel().getIssuesTable();
            table.setSize(860, 220);
            table.doLayout();

            // Hover over truncated Planned Local Task cell on row 1 (Legacy Location)
            Rectangle row1Col5 = table.getCellRect(1, 5, false);
            MouseEvent hoverRow1 = new MouseEvent(
                    table, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                    row1Col5.x + 10, row1Col5.y + 5, 0, false
            );
            String tip1 = table.getToolTipText(hoverRow1);
            Assert.assertNotNull("Hovering over a diagnostics row must show a tooltip", tip1);
            String unwrappedTip1 = tip1.replace("<br>", " ");
            Assert.assertTrue("Tooltip must include full untruncated summary: " + tip1,
                    unwrappedTip1.contains("Image collection is still inside legacy plugins/images folder"));
            Assert.assertTrue("Tooltip must include full untruncated Planned Local Task with HTML escaping: " + tip1,
                    unwrappedTip1.contains("Move collection to /home/user_with_long_name/xmage/images &amp; backups/&lt;cards&gt;"));
            Assert.assertTrue("Tooltip must include full details: " + tip1,
                    unwrappedTip1.contains("Moving keeps card images outside client installation files."));

            // Hover over empty space below last row must safely return null
            MouseEvent hoverEmpty = new MouseEvent(
                    table, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                    20, 200, 0, false
            );
            Assert.assertNull("Hovering below rows must not show a tooltip", table.getToolTipText(hoverEmpty));

            // Sort by Category ascending ("Legacy Location" moves to view row 0) and verify tooltip follows sorted row
            table.getRowSorter().toggleSortOrder(2);
            Rectangle row0Col3 = table.getCellRect(0, 3, false);
            MouseEvent hoverSortedRow0 = new MouseEvent(
                    table, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                    row0Col3.x + 10, row0Col3.y + 5, 0, false
            );
            String sortedTip0 = table.getToolTipText(hoverSortedRow0);
            Assert.assertNotNull(sortedTip0);
            Assert.assertTrue("Sorted view row 0 must show Legacy Location tooltip: " + sortedTip0,
                    sortedTip0.contains("Legacy Location"));
        });
    }

    @Test
    public void test_FolderPickers_AutoResolveXmageInstallRootForSwitchAndMergeButNotMoveDestination() throws Exception {
        // User scenario: a player who downloaded XMage via the launcher selects the top-level XMage folder
        // (containing XMageLauncher.jar and xmage/mage-client/plugins/images/ with 2 card images):
        // 1. In top-bar [Change folder...], the dialog auto-resolves to xmage/mage-client/plugins/images,
        //    scans and shows 2 images cleanly, and enables [Apply New Folder].
        // 2. Picking a foreign git folder with no nested XMage images is NOT auto-resolved and disables Apply.
        // 3. In "Merge / Copy existing collection here", Browse auto-resolves the launcher root to its nested images;
        //    in "Move / Copy to another folder", Browse keeps the raw selected folder without redirecting.
        byte[] jpg = createValidJpgBytes(Color.MAGENTA);
        Path currentDir = Files.createDirectories(tempDir.resolve("auto-current"));
        Files.write(Files.createDirectories(currentDir.resolve("M21")).resolve("Card1.full.jpg"), jpg);

        Path launcherRoot = Files.createDirectories(tempDir.resolve("OldXMageLauncher"));
        Files.write(launcherRoot.resolve("XMageLauncher.jar"), new byte[]{1, 2});
        Path nestedImages = Files.createDirectories(
                launcherRoot.resolve("xmage").resolve("mage-client").resolve("plugins").resolve("images")
        );
        try (ZipImageStorage zip = new ZipImageStorage(nestedImages)) {
            zip.write(new CardDownloadData("Bolt 1", "SLD", "1", false, 0), jpg, ImageFormat.JPG);
            zip.write(new CardDownloadData("Bolt 2", "SLD", "2", false, 0), jpg, ImageFormat.JPG);
            zip.flush();
        }

        Path foreignDir = Files.createDirectories(tempDir.resolve("foreign-repo-no-xmage"));
        Files.createDirectories(foreignDir.resolve(".git"));

        AtomicReference<Path> nextPick = new AtomicReference<>(launcherRoot);
        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        currentDir, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .directoryChooser(seed -> nextPick.get())
                .catalogSupplier(Collections::emptyList)
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        // 1. Top-bar [Change folder...] auto-resolves launcherRoot -> nestedImages
        SwingUtilities.invokeAndWait(() -> dialog.getHeaderPanel().getChangeFolderButton().doClick());
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals(nestedImages.toAbsolutePath().normalize(),
                    dialog.getFinalPanel().getActivePlan().getTargetRootPath());
            Assert.assertTrue("Auto-resolved target must scan nested ZIP images: " + dialog.getFinalPanel().getTargetDetailsText(),
                    dialog.getFinalPanel().getTargetDetailsText().contains("2 images"));
            Assert.assertTrue("Auto-resolved target must enable [Apply New Folder]",
                    dialog.getFinalPanel().getConfirmFolderSwitchButton().isEnabled());
        });

        // 2. Paired negative: picking foreign git folder is NOT redirected and blocks Apply
        nextPick.set(foreignDir);
        SwingUtilities.invokeAndWait(() -> dialog.getHeaderPanel().getChangeFolderButton().doClick());
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals(foreignDir.toAbsolutePath().normalize(),
                    dialog.getFinalPanel().getActivePlan().getTargetRootPath());
            Assert.assertFalse("Foreign folder must disable [Apply New Folder]",
                    dialog.getFinalPanel().getConfirmFolderSwitchButton().isEnabled());
        });

        // 3. Merge source Browse auto-resolves launcherRoot -> nestedImages; Move target Browse does NOT redirect
        nextPick.set(launcherRoot);
        SwingUtilities.invokeAndWait(() -> {
            dialog.triggerActionById(MergeCollectionsWizardAction.ACTION_ID);
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FOLDER, dialog.getCurrentStep());
            dialog.getFolderStepPanel().getBrowseButton().doClick();
            Assert.assertEquals(nestedImages.toAbsolutePath().normalize().toString(),
                    dialog.getFolderStepPanel().getPathField().getText());
            Assert.assertTrue("Auto-resolved Merge source must enable Continue",
                    dialog.getFolderStepPanel().getContinueButton().isEnabled());

            dialog.triggerActionById(MoveOrCopyWizardAction.ACTION_ID);
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FOLDER, dialog.getCurrentStep());
            dialog.getFolderStepPanel().getBrowseButton().doClick();
            Assert.assertEquals("Move destination must NOT auto-redirect into nested plugins/images",
                    launcherRoot.toAbsolutePath().normalize().toString(),
                    dialog.getFolderStepPanel().getPathField().getText());
            Assert.assertFalse("Move destination pointing at XMage launcher root must stay blocked",
                    dialog.getFolderStepPanel().getContinueButton().isEnabled());
        });
    }

    @Test
    public void test_DiagnosticsScan_CancelAndEscapeWaitForWorkerStopBeforeUnlockingOrClosing() throws Exception {
        // User scenario: a player runs Collection Diagnostics on a large folder.
        // 1. While scanning, all controls except [Cancel scan] are disabled; clicking [Cancel scan] disables
        //    the button as "Stopping..." and keeps controls locked until the worker actually exits, then unlocks
        //    everything and reports the cancelled scan cleanly.
        // 2. Starting another scan and pressing Esc keeps the dialog open in "Stopping..." state until the
        //    worker exits, then hides the dialog automatically.
        Path collection = Files.createDirectories(tempDir.resolve("diag-stop-check"));
        AtomicReference<CountDownLatch> startedLatch = new AtomicReference<>(new CountDownLatch(1));
        AtomicReference<CountDownLatch> allowExitLatch = new AtomicReference<>(new CountDownLatch(1));

        ImageHealthCheck blockingCheck = new ImageHealthCheck() {
            @Override
            public String getId() {
                return "test-blocking-check";
            }

            @Override
            public String getCategory() {
                return "Blocking Test";
            }

            @Override
            public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                                ImageDiagnosticsMode mode,
                                                BooleanSupplier cancelCheck) {
                startedLatch.get().countDown();
                try {
                    allowExitLatch.get().await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return Collections.emptyList();
            }
        };

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        collection, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .diagnosticsRunner(new ImageDiagnosticsRunner(Collections.singletonList(blockingCheck)))
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.setVisible(true);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.DIAGNOSTICS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();

        // 1. Verify UI locked during active scan, then Cancel waits for worker stop before unlocking
        Assert.assertTrue("Diagnostics scan must start promptly", startedLatch.get().await(5, TimeUnit.SECONDS));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue(dialog.getDiagnosticsPanel().getCancelScanButton().isVisible());
            Assert.assertTrue(dialog.getDiagnosticsPanel().getCancelScanButton().isEnabled());
            Assert.assertEquals("Cancel scan", dialog.getDiagnosticsPanel().getCancelScanButton().getText());
            Assert.assertFalse(dialog.getDiagnosticsPanel().getRescanButton().isEnabled());
            Assert.assertFalse(dialog.getDiagnosticsPanel().getModeCombo().isEnabled());
            Assert.assertFalse(dialog.getDiagnosticsPanel().getBackButton().isEnabled());
            Assert.assertFalse(dialog.getDiagnosticsPanel().getCloseButton().isEnabled());
            Assert.assertFalse(dialog.getHeaderPanel().getChangeFolderButton().isEnabled());

            dialog.getDiagnosticsPanel().getCancelScanButton().doClick();
            Assert.assertFalse("Cancel button must disable while stopping",
                    dialog.getDiagnosticsPanel().getCancelScanButton().isEnabled());
            Assert.assertEquals("Stopping...", dialog.getDiagnosticsPanel().getCancelScanButton().getText());
            Assert.assertFalse("Back button must remain locked until worker exits",
                    dialog.getDiagnosticsPanel().getBackButton().isEnabled());
            Assert.assertFalse("Close button must remain locked until worker exits",
                    dialog.getDiagnosticsPanel().getCloseButton().isEnabled());
            Assert.assertTrue(dialog.getDiagnosticsPanel().getScanStatusText().contains("Stopping"));
        });

        allowExitLatch.get().countDown();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue("Dialog must remain open after Cancel scan", dialog.isVisible());
            Assert.assertFalse(dialog.getDiagnosticsPanel().getCancelScanButton().isVisible());
            Assert.assertTrue(dialog.getDiagnosticsPanel().getRescanButton().isEnabled());
            Assert.assertTrue(dialog.getDiagnosticsPanel().getModeCombo().isEnabled());
            Assert.assertTrue(dialog.getDiagnosticsPanel().getBackButton().isEnabled());
            Assert.assertTrue(dialog.getDiagnosticsPanel().getCloseButton().isEnabled());
            Assert.assertTrue(dialog.getHeaderPanel().getChangeFolderButton().isEnabled());
            Assert.assertTrue("Status must report cancelled scan: " + dialog.getDiagnosticsPanel().getScanStatusText(),
                    dialog.getDiagnosticsPanel().getScanStatusText().contains("cancelled"));
        });

        // 2. Start a second scan and press Esc -> dialog stays open until worker stops, then hides automatically
        startedLatch.set(new CountDownLatch(1));
        allowExitLatch.set(new CountDownLatch(1));
        SwingUtilities.invokeAndWait(() -> dialog.getDiagnosticsPanel().getRescanButton().doClick());
        Assert.assertTrue("Second scan must start promptly", startedLatch.get().await(5, TimeUnit.SECONDS));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            dialog.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0))
                    .actionPerformed(new ActionEvent(dialog, ActionEvent.ACTION_PERFORMED, "escape"));
            Assert.assertTrue("Dialog must wait for worker stop before closing on Esc", dialog.isVisible());
            Assert.assertFalse(dialog.getDiagnosticsPanel().getCancelScanButton().isEnabled());
            Assert.assertEquals("Stopping...", dialog.getDiagnosticsPanel().getCancelScanButton().getText());
        });

        allowExitLatch.get().countDown();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> Assert.assertFalse(
                "Dialog must close automatically once the cancelled scan finishes",
                dialog.isVisible()
        ));
    }

    @Test
    public void test_DiagnosticsDetailsButtonColumn_OpensFullMemoPanelWithAllAffectedFiles() throws Exception {
        // User scenario: Diagnostics reports multiple foreign/obsolete files (symbols.zip, readme.txt) and
        // multiple broken items. A compact '...' button column sits directly next to Details; invoking it
        // opens a full-text memo panel displaying complete details plus every affected file path.
        byte[] jpg = createValidJpgBytes(Color.BLUE);
        Path collection = Files.createDirectories(tempDir.resolve("diag-details-memo"));
        Path sldDir = Files.createDirectories(collection.resolve("SLD"));
        Files.write(sldDir.resolve("Bolt.full.jpg"), jpg);
        Files.write(sldDir.resolve("Zero.full.jpg"), new byte[0]);
        Files.write(collection.resolve("symbols.zip"), "non-card-archive".getBytes(StandardCharsets.UTF_8));
        Files.write(collection.resolve("readme.txt"), "user notes".getBytes(StandardCharsets.UTF_8));
        Files.write(collection.resolve("BAD.zip"), "corrupt-zip".getBytes(StandardCharsets.UTF_8));

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        collection, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.DIAGNOSTICS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            ImageWizardDiagnosticsPanel diag = dialog.getDiagnosticsPanel();
            JTable table = diag.getIssuesTable();
            Assert.assertEquals("Table must include compact '...' button column next to Details",
                    7, table.getColumnCount());
            Assert.assertEquals("Details", table.getColumnName(ImageWizardDiagnosticsPanel.COL_DETAILS));
            Assert.assertEquals("", table.getColumnName(ImageWizardDiagnosticsPanel.COL_VIEW_FULL));

            int foreignModelRow = -1;
            for (int r = 0; r < table.getModel().getRowCount(); r++) {
                Assert.assertEquals("...", table.getModel().getValueAt(r, ImageWizardDiagnosticsPanel.COL_VIEW_FULL));
                Assert.assertTrue("Button column must be clickable on every row",
                        table.getModel().isCellEditable(r, ImageWizardDiagnosticsPanel.COL_VIEW_FULL));
                if ("Foreign & Obsolete Files".equals(table.getModel().getValueAt(r, ImageWizardDiagnosticsPanel.COL_CATEGORY))) {
                    foreignModelRow = r;
                }
            }
            Assert.assertTrue("Foreign & Obsolete Files row must be present", foreignModelRow >= 0);

            // Trigger opening details for the Foreign & Obsolete Files row
            diag.openIssueDetailsForModelRow(foreignModelRow);
            ImageHealthIssue opened = diag.getLastOpenedDetailsIssue();
            Assert.assertNotNull(opened);
            Assert.assertEquals(ForeignAndObsoleteFilesHealthCheck.CHECK_ID, opened.getCheckId());
            Assert.assertEquals(ImageHealthSeverity.INFO, opened.getSeverity());

            // Verify memo panel renders complete text including BOTH symbols.zip and readme.txt
            JPanel memoPanel = diag.createIssueDetailsContentPanel(opened, () -> {
            });
            JTextArea memoArea = findFirstTextArea(memoPanel);
            Assert.assertNotNull("Memo panel must contain a read-only JTextArea", memoArea);
            Assert.assertFalse(memoArea.isEditable());
            String memoText = memoArea.getText();
            Assert.assertTrue("Memo must contain full explanation", memoText.contains("Copy existing collection here"));
            Assert.assertTrue("Memo must list symbols.zip", memoText.contains("symbols.zip"));
            Assert.assertTrue("Memo must list readme.txt", memoText.contains("readme.txt"));

            diag.closeIssueDetailsDialog();
        });
    }

    @Test
    public void test_OptionalForeignFilesOnly_KeepsHeaderHealthyAndStep1NeutralWhileListingRowInDiagnosticsTable() throws Exception {
        // User scenario: after an XMage update removes or renames old sets/cards (or symbols.zip sits in the
        // images root), ForeignAndObsoleteFilesHealthCheck reports optional INFO only. The wizard header must stay
        // green "Healthy", Step 1 "Check collection for errors" must stay neutral (not amber Recommended), and
        // opening Diagnostics must still list the Foreign & Obsolete Files INFO row in the table below the healthy banner.
        Path collection = Files.createDirectories(tempDir.resolve("optional-foreign-only"));
        Files.write(Files.createDirectories(collection.resolve("SLD")).resolve("Lightning Bolt.full.jpg"),
                createValidJpgBytes(Color.GREEN));
        Files.write(collection.resolve("symbols.zip"), new byte[]{1, 2, 3, 4});

        ImageCollectionSnapshot snapshot = ImageCollectionSnapshot.capture(
                collection, true, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, collection, false
        );
        ImageDiagnosticsRunner runner = new ImageDiagnosticsRunner(
                Collections.singletonList(new ForeignAndObsoleteFilesHealthCheck())
        );

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> snapshot)
                .diagnosticsRunner(runner)
                .refreshClientCaches(false)
                .build();

        AtomicReference<ImagesStorageWizardDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.DIAGNOSTICS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        SwingUtilities.invokeAndWait(() -> {
            Assert.assertEquals("Header badge must stay Healthy when only optional INFO items exist",
                    "Healthy", dialog.getHeaderPanel().getStatusBadgeText());

            ImageDiagnosticsReport quickReport = runner.run(snapshot, ImageDiagnosticsMode.QUICK, () -> false, null);
            ImageWizardActionEvaluation eval = new DiagnosticsWizardAction().evaluate(snapshot, quickReport, false);
            Assert.assertEquals("Step 1 diagnostics card must stay neutral ENABLED (not amber WARNING)",
                    ImageWizardActionEvaluation.State.ENABLED, eval.getState());
            Assert.assertTrue("Step 1 diagnostics card must have no Recommended badge", eval.getBadgeText().isEmpty());

            ImageWizardDiagnosticsPanel diag = dialog.getDiagnosticsPanel();
            JTable table = diag.getIssuesTable();
            Assert.assertEquals("Diagnostics table must still display the optional INFO row", 1, table.getRowCount());
            Assert.assertEquals("INFO", table.getModel().getValueAt(0, ImageWizardDiagnosticsPanel.COL_SEVERITY));
            Assert.assertEquals("Foreign & Obsolete Files", table.getModel().getValueAt(0, ImageWizardDiagnosticsPanel.COL_CATEGORY));
            Assert.assertFalse("No auto-fix is selected so Continue stays disabled", diag.getContinueButton().isEnabled());
        });
    }

    @Test
    public void test_DownloadUsedCardsWizardAction_ShowsAmberCardWhenMissingAndHandsOffToUsedDownload() throws Exception {
        // User scenario: when missing recently used cards have been tracked, Step 1 displays a highlighted amber
        // "Download used cards (N miss)" card in Priority section; clicking it closes the wizard and opens
        // Download Images in used-missing-cards mode. When 0 cards are missing, the card is hidden.
        UsedMissingImagesTracker.clear();
        try {
            Path collection = Files.createDirectories(tempDir.resolve("used-cards-wizard-handoff"));
            Files.write(Files.createDirectories(collection.resolve("SLD")).resolve("Lightning Bolt.full.jpg"),
                    createValidJpgBytes(Color.GREEN));
            ImageCollectionSnapshot snapshot = ImageCollectionSnapshot.capture(
                    collection, true, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, collection, false
            );
            ImageDiagnosticsRunner runner = new ImageDiagnosticsRunner(Collections.emptyList());

            AtomicInteger handoffCount = new AtomicInteger();
            ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                    .snapshotSupplier(() -> snapshot)
                    .diagnosticsRunner(runner)
                    .onOpenDownloadUsedImages(handoffCount::incrementAndGet)
                    .refreshClientCaches(false)
                    .build();

            // 1. With 0 missing used cards -> card must be hidden
            AtomicReference<ImagesStorageWizardDialog> refEmpty = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
                dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
                refEmpty.set(dlg);
            });
            Assert.assertTrue(refEmpty.get().awaitActiveWorker(5000));
            flushEdt();
            SwingUtilities.invokeAndWait(() -> Assert.assertFalse(
                    "Download used cards card must be hidden when 0 missing",
                    refEmpty.get().getActionsPanel().getVisibleEvaluationsByActionId()
                            .containsKey(DownloadUsedCardsWizardAction.ACTION_ID)));

            // 2. Record 2 missing used cards -> amber card appears with "2 miss" badge and hands off on click
            Assert.assertTrue(UsedMissingImagesTracker.recordMissing(new CardDownloadData("Opt", "M21", "59", false, 0)));
            Assert.assertTrue(UsedMissingImagesTracker.recordMissing(new CardDownloadData("Shock", "M21", "159", false, 0)));

            AtomicReference<ImagesStorageWizardDialog> refMissing = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                ImagesStorageWizardDialog dlg = new ImagesStorageWizardDialog(env);
                dlg.setVisible(true);
                dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
                refMissing.set(dlg);
            });
            Assert.assertTrue(refMissing.get().awaitActiveWorker(5000));
            flushEdt();
            SwingUtilities.invokeAndWait(() -> {
                ImageWizardActionEvaluation eval = refMissing.get().getActionsPanel()
                        .getVisibleEvaluationsByActionId().get(DownloadUsedCardsWizardAction.ACTION_ID);
                Assert.assertNotNull("Download used cards card must appear when missing > 0", eval);
                Assert.assertEquals(ImageWizardActionEvaluation.State.WARNING, eval.getState());
                Assert.assertEquals("2 miss", eval.getBadgeText());
                Assert.assertTrue(eval.getTitle().contains("2 miss"));

                refMissing.get().triggerActionById(DownloadUsedCardsWizardAction.ACTION_ID);
                Assert.assertEquals("Triggering card must invoke used-cards download handoff", 1, handoffCount.get());
                Assert.assertFalse("Wizard must close cleanly before handing off to Download Images",
                        refMissing.get().isVisible());
            });
        } finally {
            UsedMissingImagesTracker.clear();
        }
    }

    @Test
    public void test_LiveChangeGUISize_UpdatesFontsTablesAndDialogSizesWithoutDrift() throws Exception {
        // User scenario: user opens ImagesStorageWizardDialog, CheckDeckImagesDialog, or DownloadImagesDialog
        // at 14pt, drags Preferences -> GUI Size slider up to 20pt and then back to 14pt. Every open dialog must
        // rescale its fonts, table row/header heights, column widths, and window bounds live with zero rounding drift.
        Font prevDialogFont = GUISizeHelper.dialogFont;
        float prevDialogScale = GUISizeHelper.dialogGuiScale;
        Path collection = Files.createDirectories(tempDir.resolve("gui-size-test"));
        Files.write(Files.createDirectories(collection.resolve("SLD")).resolve("Bolt.full.jpg"),
                createValidJpgBytes(Color.GREEN));

        try {
            SwingUtilities.invokeAndWait(() -> {
                GUISizeHelper.dialogFont = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
                GUISizeHelper.dialogGuiScale = 1.0f;

                ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                        .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                                collection, false, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                        .refreshClientCaches(false)
                        .build();
                ImagesStorageWizardDialog wizard = new ImagesStorageWizardDialog(env);
                CheckDeckImagesDialog checkDecks = new CheckDeckImagesDialog();
                DownloadImagesDialog downloadDialog = new DownloadImagesDialog() {
                    @Override
                    public void makeWindowCentered() {
                        // no-op in headless tests
                    }
                };
                downloadDialog.setUsedMissingCount(5, false);
                downloadDialog.showDownloadControls(true);

                JTable diagTable = wizard.getDiagnosticsPanel().getIssuesTable();
                float wizardBtnFont14 = wizard.getDiagnosticsPanel().getCloseButton().getFont().getSize2D();
                float diagTableFont14 = diagTable.getFont().getSize2D();
                int diagRowHeight14 = diagTable.getRowHeight();
                Dimension wizardSize14 = wizard.getSize();
                float checkBtnFont14 = checkDecks.getAddDecksButton().getFont().getSize2D();
                Dimension downloadSize14 = downloadDialog.getSize();
                float downloadBtnFont14 = downloadDialog.getStartButton().getFont().getSize2D();
                float usedOnlyBtnFont14 = downloadDialog.getDownloadUsedOnlyButton().getFont().getSize2D();

                ImageWizardTheme sharedTheme = ImageWizardTheme.fromCurrentTheme();
                // Also build a memo panel at 14pt to verify shared ImageWizardTheme scales secondary roots independently
                ImageHealthIssue sampleIssue = ImageHealthIssue.builder(
                                "foreign-files", "Foreign & Obsolete Files", ImageHealthSeverity.WARNING, "Found 1 foreign item(s)")
                        .affectedItems(Collections.singletonList("symbols.zip"))
                        .build();
                JPanel memoPanel = wizard.getDiagnosticsPanel().createIssueDetailsContentPanel(sampleIssue, () -> {});
                JTextArea memoArea = findFirstTextArea(memoPanel);
                Assert.assertNotNull(memoArea);
                float memoFont14 = memoArea.getFont().getSize2D();

                // Scale UP to 20pt
                GUISizeHelper.dialogFont = new Font(Font.SANS_SERIF, Font.PLAIN, 20);
                GUISizeHelper.dialogGuiScale = 20.0f / 14.0f;
                wizard.changeGUISize();
                checkDecks.changeGUISize();
                downloadDialog.changeGUISize();
                sharedTheme.applyGuiSizeRecursive(memoPanel);

                Assert.assertEquals("Wizard base button font must scale to 20pt",
                        20.0f, wizard.getDiagnosticsPanel().getCloseButton().getFont().getSize2D(), 0.01f);
                Assert.assertEquals("Diagnostics table header font must scale to smallBoldFont without double-scaling",
                        sharedTheme.smallBoldFont().getSize2D(), diagTable.getTableHeader().getFont().getSize2D(), 0.01f);
                Assert.assertTrue("Diagnostics table font must grow", diagTable.getFont().getSize2D() > diagTableFont14);
                Assert.assertTrue("Diagnostics table row height must grow", diagTable.getRowHeight() > diagRowHeight14);
                Assert.assertTrue("Wizard dialog width must grow", wizard.getSize().width > wizardSize14.width);
                Assert.assertTrue("CheckDeckImagesDialog button font must grow",
                        checkDecks.getAddDecksButton().getFont().getSize2D() > checkBtnFont14);
                Assert.assertTrue("DownloadImagesDialog width must grow",
                        downloadDialog.getSize().width > downloadSize14.width);
                Assert.assertEquals("DownloadImagesDialog bold button font must scale to 20pt",
                        20.0f, downloadDialog.getStartButton().getFont().getSize2D(), 0.01f);
                Assert.assertTrue("DownloadImagesDialog used-only banner button font must grow",
                        downloadDialog.getDownloadUsedOnlyButton().getFont().getSize2D() > usedOnlyBtnFont14);
                Assert.assertTrue("Memo panel text font must grow independently from wizard",
                        memoArea.getFont().getSize2D() > memoFont14);

                // Scale BACK DOWN to 14pt -> exact restoration with zero rounding drift
                GUISizeHelper.dialogFont = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
                GUISizeHelper.dialogGuiScale = 1.0f;
                wizard.changeGUISize();
                checkDecks.changeGUISize();
                downloadDialog.changeGUISize();
                sharedTheme.applyGuiSizeRecursive(memoPanel);

                Assert.assertEquals("Wizard button font must restore exactly to 14pt",
                        wizardBtnFont14, wizard.getDiagnosticsPanel().getCloseButton().getFont().getSize2D(), 0.01f);
                Assert.assertEquals("Diagnostics table font must restore exactly",
                        diagTableFont14, diagTable.getFont().getSize2D(), 0.01f);
                Assert.assertEquals("Diagnostics table header font must restore exactly",
                        sharedTheme.smallBoldFont().getSize2D(), diagTable.getTableHeader().getFont().getSize2D(), 0.01f);
                Assert.assertEquals("Diagnostics row height must restore exactly",
                        diagRowHeight14, diagTable.getRowHeight());
                Assert.assertEquals("Wizard dialog size must restore exactly", wizardSize14, wizard.getSize());
                Assert.assertEquals("CheckDeckImagesDialog button font must restore exactly",
                        checkBtnFont14, checkDecks.getAddDecksButton().getFont().getSize2D(), 0.01f);
                Assert.assertEquals("DownloadImagesDialog size must restore exactly",
                        downloadSize14, downloadDialog.getSize());
                Assert.assertEquals("DownloadImagesDialog button font must restore exactly",
                        downloadBtnFont14, downloadDialog.getStartButton().getFont().getSize2D(), 0.01f);
                Assert.assertEquals("DownloadImagesDialog used-only banner button font must restore exactly",
                        usedOnlyBtnFont14, downloadDialog.getDownloadUsedOnlyButton().getFont().getSize2D(), 0.01f);
                Assert.assertEquals("Memo panel text font must restore exactly",
                        memoFont14, memoArea.getFont().getSize2D(), 0.01f);
            });
        } finally {
            GUISizeHelper.dialogFont = prevDialogFont;
            GUISizeHelper.dialogGuiScale = prevDialogScale;
        }
    }

    private static JTextArea findFirstTextArea(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTextArea) {
                return (JTextArea) c;
            }
            if (c instanceof JScrollPane) {
                Component view = ((JScrollPane) c).getViewport().getView();
                if (view instanceof JTextArea) {
                    return (JTextArea) view;
                }
            }
            if (c instanceof Container) {
                JTextArea nested = findFirstTextArea((Container) c);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    private static void flushEdt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // drain queued SwingUtilities.invokeLater updates
        });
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
