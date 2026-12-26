package mage.client.dialog;

import org.junit.Assert;
import org.junit.Test;
import org.mage.plugins.card.images.DownloadPicturesService;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.diag.ImageHealthSeverity;

import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Images: headless Swing tests for tabless DownloadImagesDialog storage strip, conditional warnings, and navigation buttons (IW3e-2)
 * <p>
 * Covers user-facing scenarios:
 * - DownloadImagesDialog has no unused JTabbedPane tabs and displays the top Storage Status Strip
 * - conditional amber warning banner stays hidden for healthy collections and appears only when quick issues exist
 * - Check / Fix, Storage / Migrate, and Check decks buttons invoke their callbacks and disable while downloading
 * - storage summary and warning formatters handle empty, healthy, and multi-issue collections cleanly
 *
 * @author JayDi85
 */
public class DownloadImagesDialogTest {

    @Test
    public void test_DownloadImagesDialog_TablessStorageStripConditionalWarningAndNavigationGuards() throws Exception {
        // User scenario: a player opens Download Images; the dialog has no unused Standard/Custom tabs,
        // displays the current storage strip at the top, shows the amber warning banner only when issues exist,
        // wires Check/Fix, Storage/Migrate, and Check decks buttons, and disables them while a download runs.
        AtomicInteger checkFixClicks = new AtomicInteger();
        AtomicInteger storageMigrateClicks = new AtomicInteger();
        AtomicInteger checkDecksClicks = new AtomicInteger();

        SwingUtilities.invokeAndWait(() -> {
            DownloadImagesDialog dialog = new DownloadImagesDialog() {
                @Override
                public void makeWindowCentered() {
                    // headless test environment without screen toolkit
                }
            };
            dialog.setNavigationActions(
                    checkFixClicks::incrementAndGet,
                    storageMigrateClicks::incrementAndGet,
                    checkDecksClicks::incrementAndGet
            );
            dialog.showDownloadControls(true);

            // No JTabbedPane anywhere in the redesigned dialog
            Assert.assertFalse("DownloadImagesDialog must not contain legacy JTabbedPane tabs",
                    containsComponentOfType(dialog.getContentPane(), JTabbedPane.class));
            Assert.assertEquals("Idle action button must be labeled Close", "Close", dialog.getCancelButton().getText());
            Assert.assertEquals("Initial loading button must be labeled Stop", "Stop", dialog.getStopButton().getText());

            // Storage summary strip updates text and full path tooltip
            dialog.setStorageSummary("Storage: /home/user/xmage/images  |  Folder (3.5 GB, 4,623 images)  |  Format: Auto",
                    "/home/user/xmage/images");
            Assert.assertTrue(dialog.getStorageSummaryLabel().getText().contains("4,623 images"));
            Assert.assertEquals("/home/user/xmage/images", dialog.getStorageSummaryLabel().getToolTipText());

            // Amber warning banner starts hidden, appears when non-empty warning is set, hides when cleared
            Assert.assertFalse(dialog.getStorageWarningArea().isVisible());
            dialog.setStorageWarning("Found 2 collection issue(s): Mixed storage detected - click 'Check / Fix...' to review.");
            Assert.assertTrue(dialog.getStorageWarningArea().isVisible());
            Assert.assertTrue(dialog.getStorageWarningArea().getText().contains("Mixed storage"));
            dialog.setStorageWarning(null);
            Assert.assertFalse(dialog.getStorageWarningArea().isVisible());

            // Clicking top strip navigation buttons invokes their respective actions
            dialog.getCheckFixButton().doClick();
            dialog.getStorageMigrateButton().doClick();
            dialog.getCheckDecksButton().doClick();
            Assert.assertEquals(1, checkFixClicks.get());
            Assert.assertEquals(1, storageMigrateClicks.get());
            Assert.assertEquals(1, checkDecksClicks.get());

            // Amber used-missing banner stays hidden at 0 or when already in used mode, shows with count > 0, and disables during download
            AtomicInteger usedOnlyClicks = new AtomicInteger();
            dialog.setUsedMissingAction(usedOnlyClicks::incrementAndGet);
            Assert.assertFalse(dialog.getUsedMissingBannerPanel().isVisible());
            dialog.setUsedMissingCount(7, false);
            Assert.assertTrue(dialog.getUsedMissingBannerPanel().isVisible());
            Assert.assertEquals("Download used only (7)", dialog.getDownloadUsedOnlyButton().getText());
            dialog.getDownloadUsedOnlyButton().doClick();
            Assert.assertEquals(1, usedOnlyClicks.get());

            // Disabling action controls during active download must also lock out wizard/deck/used-missing buttons
            dialog.enableActionControls(false);
            Assert.assertFalse(dialog.getCheckFixButton().isEnabled());
            Assert.assertFalse(dialog.getStorageMigrateButton().isEnabled());
            Assert.assertFalse(dialog.getCheckDecksButton().isEnabled());
            Assert.assertFalse(dialog.getDownloadUsedOnlyButton().isEnabled());
            Assert.assertFalse(dialog.getSourcesCombo().isEnabled());

            dialog.enableActionControls(true);
            Assert.assertTrue(dialog.getCheckFixButton().isEnabled());
            Assert.assertTrue(dialog.getStorageMigrateButton().isEnabled());
            Assert.assertTrue(dialog.getCheckDecksButton().isEnabled());
            Assert.assertTrue(dialog.getDownloadUsedOnlyButton().isEnabled());
            Assert.assertTrue(dialog.getSourcesCombo().isEnabled());

            dialog.setUsedMissingCount(7, true);
            Assert.assertFalse("Used-missing banner must hide when already in used-only mode",
                    dialog.getUsedMissingBannerPanel().isVisible());
            dialog.setUsedMissingCount(0, false);
            Assert.assertFalse(dialog.getUsedMissingBannerPanel().isVisible());
        });
    }

    @Test
    public void test_DownloadPicturesService_FormatsStorageSummaryAndWarningBanner() throws Exception {
        // User scenario: DownloadImagesDialog formats the top strip cleanly for both empty and populated collections
        // and summarizes multiple quick diagnostic issues into one readable amber banner line.
        Path emptyDir = Files.createTempDirectory("xmage-download-dialog-test");
        try {
            ImageCollectionSnapshot emptySnap = ImageCollectionSnapshot.capture(
                    emptyDir, true, ImageStorageType.FOLDER, ImageFormatPolicy.AUTO, emptyDir, false
            );
            String emptySummary = DownloadPicturesService.formatStorageSummary(emptySnap);
            Assert.assertTrue(emptySummary.contains("Folders (empty)"));
            Assert.assertTrue(emptySummary.contains("Format: Auto"));

            ImageDiagnosticsReport healthyReport = new ImageDiagnosticsReport(
                    emptySnap, ImageDiagnosticsMode.QUICK, Collections.emptyList(), false, 5L
            );
            Assert.assertNull(DownloadPicturesService.formatStorageWarning(healthyReport));

            // Optional INFO-only findings (such as Foreign & Obsolete Files or Legacy Location) must NOT show the amber warning banner
            ImageHealthIssue infoForeign = ImageHealthIssue.builder(
                    "foreign-and-obsolete-files", "Foreign & Obsolete Files", ImageHealthSeverity.INFO,
                    "Found 2 foreign or obsolete file(s)/folder(s) not used by XMage"
            ).build();
            ImageHealthIssue infoLegacy = ImageHealthIssue.builder(
                    "legacy", "Location", ImageHealthSeverity.INFO, "Legacy plugins/images folder"
            ).build();
            ImageDiagnosticsReport infoOnlyReport = new ImageDiagnosticsReport(
                    emptySnap, ImageDiagnosticsMode.QUICK, Arrays.asList(infoForeign, infoLegacy), false, 6L
            );
            Assert.assertNull("INFO-only report must not trigger amber warning banner",
                    DownloadPicturesService.formatStorageWarning(infoOnlyReport));

            // Real ERROR / WARNING issues show the amber warning banner while excluding optional INFO entries from count and summary
            ImageHealthIssue issue1 = ImageHealthIssue.builder("mixed", "Storage", ImageHealthSeverity.WARNING, "Mixed storage detected")
                    .build();
            ImageHealthIssue issue2 = ImageHealthIssue.builder("dups", "Duplicates", ImageHealthSeverity.WARNING, "Found 4 duplicate cards")
                    .build();
            ImageHealthIssue issue3 = ImageHealthIssue.builder("zero", "Files", ImageHealthSeverity.ERROR, "Found 3 empty files")
                    .build();
            ImageDiagnosticsReport issuesReport = new ImageDiagnosticsReport(
                    emptySnap, ImageDiagnosticsMode.QUICK, Arrays.asList(issue1, infoForeign, issue2, issue3), false, 10L
            );
            String warning = DownloadPicturesService.formatStorageWarning(issuesReport);
            Assert.assertNotNull(warning);
            Assert.assertTrue("Banner must count only ERROR/WARNING issues (3, excluding INFO): " + warning,
                    warning.contains("Found 3 collection issue(s)"));
            Assert.assertTrue(warning.contains("(+1 more)"));
            Assert.assertFalse("Banner must not include optional INFO summary: " + warning,
                    warning.contains("foreign or obsolete"));
            Assert.assertTrue(warning.contains("Check / Fix..."));
        } finally {
            Files.walk(emptyDir).sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (Exception ignored) {
                }
            });
        }
    }

    private static boolean containsComponentOfType(Component root, Class<?> type) {
        if (type.isInstance(root)) {
            return true;
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                if (containsComponentOfType(child, type)) {
                    return true;
                }
            }
        }
        return false;
    }
}
