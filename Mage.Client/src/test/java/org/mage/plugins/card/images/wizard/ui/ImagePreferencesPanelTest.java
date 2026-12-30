package org.mage.plugins.card.images.wizard.ui;

import mage.client.ClientGuiTestBase;
import mage.client.dialog.PreferencesDialog;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.theme.ThemePluginImpl;

import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Images: headless Swing tests for guarded ImagePreferencesPanel, format policy selector, and .webp filters (IW3e-3)
 * <p>
 * Covers user-facing scenarios:
 * - non-empty image collection locks direct location and ZIP mode checkboxes while keeping format policy, language,
 *   and [Change / Migrate collection...] / [Check & Fix...] wizard buttons usable
 * - empty folder allows direct location browse and ZIP mode selection
 * - active images window (ImagesToolsLock) locks both storage and format policy controls with a clear warning
 * - PreferencesDialog.ImageFileFilter and ThemePluginImpl accept .webp (case-insensitively) alongside png/jpg/bmp
 *
 * @author JayDi85
 */
public class ImagePreferencesPanelTest extends ClientGuiTestBase {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-image-prefs-panel-test");
    }

    @After
    public void tearDown() throws Exception {
        drainSwing();
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        }
    }

    @Test
    public void test_NonEmptyCollection_LocksStorageControlsAndExposesFormatPolicyAndWizardHandoff() throws Exception {
        // User scenario: a player already has an image collection (set folders + ZIP archive) and opens
        // Preferences -> GUI Images. Direct location and Save-to-ZIP controls must be locked to prevent
        // accidental split-brain re-downloads, while format policy, language, and Wizard buttons stay active.
        Path collection = Files.createDirectories(tempDir.resolve("existing-collection"));
        Files.createDirectories(collection.resolve("M21"));
        Files.write(collection.resolve("M21").resolve("Forest.full.jpg"), new byte[]{1, 2, 3});
        Files.write(collection.resolve("SLD.zip"), new byte[]{0x50, 0x4b, 0x05, 0x06});

        AtomicInteger wizardClicks = new AtomicInteger();
        AtomicInteger diagClicks = new AtomicInteger();

        SwingUtilities.invokeAndWait(() -> {
            ImagePreferencesPanel panel = new ImagePreferencesPanel(
                    ImageStorageConfig::probeImagesDir,
                    () -> collection,
                    () -> null,
                    null,
                    wizardClicks::incrementAndGet,
                    diagClicks::incrementAndGet
            );
            panel.loadFromValues(true, "", false, ImageFormatPolicy.AUTO, "en");

            Assert.assertFalse("Storage settings must be locked for non-empty collection",
                    panel.isStorageSettingsEditable());
            Assert.assertTrue("Format policy must stay editable when no images window is active",
                    panel.isFormatPolicyEditable());
            Assert.assertFalse(panel.getUseDefaultCheckBox().isEnabled());
            Assert.assertFalse(panel.getBrowseButton().isEnabled());
            Assert.assertFalse(panel.getSaveToZipCheckBox().isEnabled());
            Assert.assertTrue(panel.getFormatPolicyCombo().isEnabled());
            Assert.assertTrue(panel.getPreferredLanguageCombo().isEnabled());

            String msg = panel.getGuardMessageArea().getText();
            Assert.assertTrue("Guard message must describe existing collection: " + msg,
                    msg.contains("1 ZIP archive(s)") && msg.contains("1 set folder(s)"));

            // Format policy selector switches between Auto and Always JPG
            Assert.assertEquals(ImageFormatPolicy.AUTO, panel.getSelectedFormatPolicy());
            panel.getFormatPolicyCombo().setSelectedItem(ImageFormatPolicy.JPG);
            Assert.assertEquals(ImageFormatPolicy.JPG, panel.getSelectedFormatPolicy());

            // Clicking [Change / Migrate collection...] and [Check & Fix...] triggers callbacks
            panel.getChangeMigrateButton().doClick();
            panel.getCheckFixButton().doClick();
            Assert.assertEquals(1, wizardClicks.get());
            Assert.assertEquals(1, diagClicks.get());
        });
    }

    @Test
    public void test_EmptyFolder_AllowsDirectLocationBrowseAndZipModeToggle() throws Exception {
        // User scenario: a new player opens Preferences -> GUI Images while their active images folder is empty.
        // Direct location selection, Browse..., and Store images in zip files must all be editable.
        Path emptyDefault = Files.createDirectories(tempDir.resolve("empty-default"));
        Path chosenCustom = Files.createDirectories(tempDir.resolve("chosen-custom"));
        AtomicReference<Path> nextChoice = new AtomicReference<>(chosenCustom);

        SwingUtilities.invokeAndWait(() -> {
            ImagePreferencesPanel panel = new ImagePreferencesPanel(
                    ImageStorageConfig::probeImagesDir,
                    () -> emptyDefault,
                    () -> null,
                    nextChoice::get,
                    null,
                    null
            );
            panel.loadFromValues(true, "", false, ImageFormatPolicy.AUTO, "en");

            Assert.assertTrue("Empty folder must allow direct storage edits", panel.isStorageSettingsEditable());
            Assert.assertTrue(panel.getUseDefaultCheckBox().isEnabled());
            Assert.assertTrue(panel.getSaveToZipCheckBox().isEnabled());
            Assert.assertFalse("Browse button stays disabled while Use default is checked",
                    panel.getBrowseButton().isEnabled());

            // Unchecking Use default unlocks custom path + Browse...
            panel.getUseDefaultCheckBox().doClick();
            Assert.assertFalse(panel.isUseDefaultImageFolder());
            Assert.assertTrue(panel.getBrowseButton().isEnabled());
            Assert.assertTrue(panel.getImageFolderPathField().isEnabled());

            panel.getBrowseButton().doClick();
            Assert.assertEquals(chosenCustom.toAbsolutePath().normalize().toString(), panel.getCustomImagesPath());

            panel.getSaveToZipCheckBox().doClick();
            Assert.assertTrue(panel.isSaveToZipFiles());

            // Re-checking Use default restores default path and disables Browse...
            panel.getUseDefaultCheckBox().doClick();
            Assert.assertTrue(panel.isUseDefaultImageFolder());
            Assert.assertEquals(emptyDefault.toString(), panel.getImageFolderPathField().getText());
            Assert.assertFalse(panel.getBrowseButton().isEnabled());
        });
    }

    @Test
    public void test_ActiveImagesTool_LocksStorageAndFormatPolicyWithBusyWarning() throws Exception {
        // User scenario: Download Card Images is open in the background and the player opens Preferences -> GUI Images.
        // Even on an empty folder, storage and format policy controls must be locked with a clear warning naming the active window.
        Path emptyDefault = Files.createDirectories(tempDir.resolve("empty-while-busy"));

        SwingUtilities.invokeAndWait(() -> {
            ImagePreferencesPanel panel = new ImagePreferencesPanel(
                    ImageStorageConfig::probeImagesDir,
                    () -> emptyDefault,
                    () -> "Download Card Images",
                    null,
                    null,
                    null
            );
            panel.loadFromValues(true, "", false, ImageFormatPolicy.AUTO, "en");

            Assert.assertFalse("Storage settings must lock when another images tool is open",
                    panel.isStorageSettingsEditable());
            Assert.assertFalse("Format policy must lock when another images tool is open",
                    panel.isFormatPolicyEditable());
            Assert.assertFalse(panel.getUseDefaultCheckBox().isEnabled());
            Assert.assertFalse(panel.getSaveToZipCheckBox().isEnabled());
            Assert.assertFalse(panel.getFormatPolicyCombo().isEnabled());
            Assert.assertTrue("Language preference remains editable", panel.getPreferredLanguageCombo().isEnabled());

            String msg = panel.getGuardMessageArea().getText();
            Assert.assertTrue("Busy warning must name the open tool: " + msg,
                    msg.contains("Download Card Images"));
        });
    }

    @Test
    public void test_ImageFileFilterAndThemePlugin_AcceptWebpCaseInsensitivelyAndRejectNonImages() {
        // User scenario: a player picks a custom .webp background or battlefield image in Preferences -> GUI Theme,
        // or places .webp files in backgrounds/. Both the file chooser filter and ThemePluginImpl must accept .webp.
        PreferencesDialog.ImageFileFilter filter = new PreferencesDialog.ImageFileFilter();
        Assert.assertTrue("Filter description must advertise *.webp: " + filter.getDescription(),
                filter.getDescription().contains("*.webp"));
        Assert.assertTrue(filter.accept(tempDir.toFile()));
        Assert.assertTrue(filter.accept(new File("custom-bg.webp")));
        Assert.assertTrue(filter.accept(new File("CUSTOM-BG.WEBP")));
        Assert.assertTrue(filter.accept(new File("battlefield.JPG")));
        Assert.assertTrue(filter.accept(new File("frame.jpeg")));
        Assert.assertTrue(filter.accept(new File("table.png")));
        Assert.assertTrue(filter.accept(new File("legacy.bmp")));
        Assert.assertFalse(filter.accept(new File("notes.txt")));
        Assert.assertFalse(filter.accept(new File("deck.dck")));

        Assert.assertTrue(ThemePluginImpl.isSupportedBackgroundImageName("art.webp"));
        Assert.assertTrue(ThemePluginImpl.isSupportedBackgroundImageName("ART.WEBP"));
        Assert.assertTrue(ThemePluginImpl.isSupportedBackgroundImageName("art.jpeg"));
        Assert.assertTrue(ThemePluginImpl.isSupportedBackgroundImageName("art.JPG"));
        Assert.assertTrue(ThemePluginImpl.isSupportedBackgroundImageName("art.png"));
        Assert.assertTrue(ThemePluginImpl.isSupportedBackgroundImageName("art.bmp"));
        Assert.assertFalse(ThemePluginImpl.isSupportedBackgroundImageName("readme.txt"));
        Assert.assertFalse(ThemePluginImpl.isSupportedBackgroundImageName(""));
        Assert.assertFalse(ThemePluginImpl.isSupportedBackgroundImageName(null));
    }

    @Test
    public void test_EmptyFolder_BrowseAutoResolvesXmageInstallFolderToNestedImages() throws Exception {
        // User scenario: a new user with an empty default folder disables 'Use default' in Preferences -> GUI Images
        // and browses to their old XMage client folder (containing lib/ + plugins/images/SLD.zip).
        // Browse must auto-resolve directly to plugins/images.
        Path emptyDefault = Files.createDirectories(tempDir.resolve("prefs-empty-default"));
        Path clientRoot = Files.createDirectories(tempDir.resolve("old-mage-client"));
        Files.createDirectories(clientRoot.resolve("lib"));
        Path nestedImages = Files.createDirectories(clientRoot.resolve("plugins").resolve("images"));
        Files.write(nestedImages.resolve("SLD.zip"), new byte[]{1, 2, 3});

        SwingUtilities.invokeAndWait(() -> {
            ImagePreferencesPanel panel = new ImagePreferencesPanel(
                    ImageStorageConfig::probeImagesDir,
                    () -> emptyDefault,
                    () -> null,
                    () -> clientRoot,
                    null,
                    null
            );
            panel.loadFromValues(true, "", false, ImageFormatPolicy.AUTO, "en");
            panel.getUseDefaultCheckBox().doClick();
            panel.getBrowseButton().doClick();

            Assert.assertEquals(nestedImages.toAbsolutePath().normalize().toString(),
                    panel.getImageFolderPathField().getText());
        });
    }
}
