package mage.client.dialog;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.storage.ZipImageStorage;
import org.mage.plugins.card.images.wizard.actions.ConvertFormatWizardAction;
import org.mage.plugins.card.images.wizard.actions.DiagnosticsWizardAction;
import org.mage.plugins.card.images.wizard.actions.ImageWizardActionEvaluation;
import org.mage.plugins.card.images.wizard.actions.ImageWizardPlanFactory;
import org.mage.plugins.card.images.wizard.actions.MoveOrCopyWizardAction;
import org.mage.plugins.card.images.wizard.actions.MoveToDefaultWizardAction;
import org.mage.plugins.card.images.wizard.actions.SwitchStorageWizardAction;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.diag.ImageHealthSeverity;
import org.mage.plugins.card.images.wizard.plans.ConvertStoragePlanTask;
import org.mage.plugins.card.images.wizard.plans.SwitchStorageConfigPlanTask;

import javax.imageio.ImageIO;
import javax.swing.JDesktopPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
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
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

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
        tempDir = Files.createTempDirectory("xmage-wizard-dialog-test");
    }

    @After
    public void tearDown() throws Exception {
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
    public void test_TopBarChangeFolder_JumpsToFinalScreen_BackReturnsUnchanged_ApplySwitchesSettings() throws Exception {
        // User scenario: user clicks [Change folder...] in the top bar and selects another folder holding ZIP archives.
        // Wizard jumps directly to Final Screen with [Apply] and auto-selected ZIP storage; clicking < Back returns
        // to Step 1 unchanged; picking again and clicking [Apply] persists the switched folder and storage mode.
        byte[] jpg = createValidJpgBytes(Color.GREEN);
        Path currentDir = Files.createDirectories(tempDir.resolve("current-folders"));
        Files.write(Files.createDirectories(currentDir.resolve("M21")).resolve("Card.full.jpg"), jpg);

        Path otherZipDir = Files.createDirectories(tempDir.resolve("other-zips"));
        try (ZipImageStorage zip = new ZipImageStorage(otherZipDir)) {
            zip.write(new CardDownloadData("Bolt", "SLD", "1", false, 0), jpg, ImageFormat.JPG);
            zip.flush();
        }

        AtomicReference<Path> activePath = new AtomicReference<>(currentDir);
        AtomicReference<ImageStorageType> activeType = new AtomicReference<>(ImageStorageType.FOLDER);

        ImagesStorageWizardDialog.WizardEnvironment env = ImagesStorageWizardDialog.WizardEnvironment.builder()
                .snapshotSupplier(() -> ImageCollectionSnapshot.capture(
                        activePath.get(), false, activeType.get(), ImageFormatPolicy.AUTO, tempDir.resolve("def"), false))
                .directoryChooser(seed -> otherZipDir)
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
            dlg.beginInitialLoad(ImagesStorageWizardDialog.StartStep.ACTIONS);
            ref.set(dlg);
        });
        ImagesStorageWizardDialog dialog = ref.get();
        Assert.assertTrue(dialog.awaitActiveWorker(5000));
        flushEdt();

        // 1. Click [Change folder...] -> jumps directly to STEP_FINAL with Apply button
        SwingUtilities.invokeAndWait(() -> {
            dialog.getHeaderPanel().getChangeFolderButton().doClick();
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_FINAL, dialog.getCurrentStep());
            Assert.assertEquals("Apply", dialog.getFinalPanel().getStartButton().getText());
            Assert.assertEquals(ImageStorageType.ZIP, dialog.getFinalPanel().getActivePlan().getTargetStorageType());
            Assert.assertFalse("Normal mode must hide [Edit settings] on Final Screen",
                    dialog.getFinalPanel().getEditSettingsCheckBox().isVisible());

            // 2. Click < Back -> returns cleanly to Step 1 with original path unchanged
            dialog.getFinalPanel().getBackButton().doClick();
            Assert.assertEquals(ImagesStorageWizardDialog.STEP_ACTIONS, dialog.getCurrentStep());
            Assert.assertEquals(currentDir, activePath.get());

            // 3. Pick again and Apply
            dialog.getHeaderPanel().getChangeFolderButton().doClick();
            Assert.assertTrue(dialog.getFinalPanel().getStartButton().isEnabled());
            dialog.getFinalPanel().getStartButton().doClick();
        });

        Assert.assertTrue("Apply plan must finish cleanly", dialog.awaitActiveWorker(5000));
        flushEdt();

        Assert.assertEquals(otherZipDir.toAbsolutePath().normalize(), activePath.get());
        Assert.assertEquals(ImageStorageType.ZIP, activeType.get());
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertTrue(dialog.getFinalPanel().isFinished());
            Assert.assertTrue(dialog.getHeaderPanel().getPathSummaryText().contains(otherZipDir.toString()));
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
        // User scenario: clicking 'Download Images -> Verify and download cards collection' while the wizard is already open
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
