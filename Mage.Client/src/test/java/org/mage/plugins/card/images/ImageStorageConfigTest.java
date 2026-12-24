package org.mage.plugins.card.images;

import mage.client.dialog.PreferencesDialog;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mage.plugins.card.images.storage.ImageStorageType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Images: unit tests for ImageStorageConfig user-home layout, mirror recovery, legacy pinning, and disk probing
 * <p>
 * Covers:
 * - user-home paths (~/xmage/images, ~/xmage/config/images.properties, app.properties) and -Dxmage.userDataDir override
 * - fresh install defaulting to ~/xmage/images (ignoring utility-only legacy plugins/images)
 * - silent legacy plugins/images pinning when existing card folders or ZIP archives are found
 * - lost Java Preferences full recovery (storage + format policy + rendering mode + backgrounds) from images.properties
 * - real-disk container auto-detection (ZIP_ONLY / FOLDER_ONLY) and non-destructive MIXED preservation
 * - corrupt mirror resilience and atomic properties write without leftover .tmp files
 *
 * @author JayDi85
 */
public class ImageStorageConfigTest {

    private Path tempDir;
    private Path userDataDir;
    private Path configFile;
    private Path defaultImagesDir;
    private Path legacyImagesDir;
    private String previousUserDataProp;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("xmage-storage-config-test");
        userDataDir = tempDir.resolve("xmage");
        configFile = userDataDir.resolve("config").resolve("images.properties");
        defaultImagesDir = userDataDir.resolve("images");
        legacyImagesDir = tempDir.resolve("client").resolve("plugins").resolve("images");
        previousUserDataProp = System.getProperty(ImageStorageConfig.USER_DATA_DIR_PROPERTY);
    }

    @After
    public void tearDown() throws Exception {
        if (previousUserDataProp == null) {
            System.clearProperty(ImageStorageConfig.USER_DATA_DIR_PROPERTY);
        } else {
            System.setProperty(ImageStorageConfig.USER_DATA_DIR_PROPERTY, previousUserDataProp);
        }
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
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

    @Test
    public void test_UserDataDirLayoutAndSystemPropertyOverride() {
        System.setProperty(ImageStorageConfig.USER_DATA_DIR_PROPERTY, userDataDir.toString());
        Assert.assertEquals(userDataDir.toAbsolutePath().normalize(), ImageStorageConfig.getUserDataDir());
        Assert.assertEquals(defaultImagesDir.toAbsolutePath().normalize(), ImageStorageConfig.getDefaultImagesDir());
        Assert.assertEquals(configFile.toAbsolutePath().normalize(), ImageStorageConfig.getImagesConfigFile());
        Assert.assertEquals(
                userDataDir.resolve("config").resolve("app.properties").toAbsolutePath().normalize(),
                ImageStorageConfig.getAppConfigFile()
        );
    }

    @Test
    public void test_FreshInstall_UsesNewDefaultUserDirAndIgnoresUtilityOnlyLegacyDir() throws Exception {
        // Legacy folder has only utility directories (no actual card sets or zips)
        Files.createDirectories(legacyImagesDir.resolve("downloading"));
        Files.createDirectories(legacyImagesDir.resolve("symbols"));
        Files.createDirectories(legacyImagesDir.resolve("default"));
        Files.write(legacyImagesDir.resolve("SLD.thumb.zip"), new byte[]{1, 2, 3});
        Files.createDirectories(legacyImagesDir.resolve("EMPTY_SET")); // empty folder is not a card collection

        InMemoryPrefsStore prefs = new InMemoryPrefsStore();
        ImageStorageConfig.StartupResult res = ImageStorageConfig.initializeOnStartup(
                prefs, configFile, defaultImagesDir, legacyImagesDir, true
        );

        Assert.assertTrue(res.isUsingDefaultPath());
        Assert.assertFalse(res.isPinnedLegacyPath());
        Assert.assertFalse(res.isRestoredFromMirror());
        Assert.assertNull(res.getAutoDetectedStorageType());
        Assert.assertFalse(res.isMixedContainersDetected());
        Assert.assertEquals(defaultImagesDir.toAbsolutePath().normalize(), res.getEffectiveImagesDir());
        Assert.assertEquals(ImageStorageType.FOLDER, res.getEffectiveStorageType());
        Assert.assertEquals(ImageFormatPolicy.AUTO, res.getEffectiveFormatPolicy());
        Assert.assertTrue("Mirror file must be written on startup", Files.isRegularFile(configFile));
        assertNoTempFiles(userDataDir);
    }

    @Test
    public void test_UpgradeMigration_SilentlyPinsExistingLegacyZipCollection() throws Exception {
        Files.createDirectories(legacyImagesDir);
        Files.write(legacyImagesDir.resolve("SLD.zip"), new byte[]{1, 2, 3, 4});
        Files.write(legacyImagesDir.resolve("TOK.zip"), new byte[]{1, 2, 3, 4});

        InMemoryPrefsStore prefs = new InMemoryPrefsStore();
        prefs.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "true");
        prefs.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false"); // outdated/wrong flag
        prefs.put(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, "IMAGE");

        ImageStorageConfig.StartupResult res = ImageStorageConfig.initializeOnStartup(
                prefs, configFile, defaultImagesDir, legacyImagesDir, true
        );

        Assert.assertTrue("Existing legacy collection must be silently pinned", res.isPinnedLegacyPath());
        Assert.assertFalse(res.isUsingDefaultPath());
        Assert.assertEquals(legacyImagesDir.toAbsolutePath().normalize(), res.getEffectiveImagesDir());
        Assert.assertEquals(ImageStorageType.ZIP, res.getEffectiveStorageType());
        Assert.assertEquals("false", prefs.get(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT));
        Assert.assertEquals(legacyImagesDir.toAbsolutePath().normalize().toString(),
                prefs.get(PreferencesDialog.KEY_CARD_IMAGES_PATH));
        Assert.assertEquals("true", prefs.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP));

        // Durable mirror preserves both pinned storage settings AND rendering mode
        Map<String, String> mirrored = ImageStorageConfig.loadMirrorProperties(configFile);
        Assert.assertEquals("false", mirrored.get(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT));
        Assert.assertEquals(legacyImagesDir.toAbsolutePath().normalize().toString(),
                mirrored.get(PreferencesDialog.KEY_CARD_IMAGES_PATH));
        Assert.assertEquals("true", mirrored.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP));
        Assert.assertEquals("IMAGE", mirrored.get(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE));
    }

    @Test
    public void test_LostJavaPreferences_RestoresStorageAndRenderingSettingsFromMirror() throws Exception {
        Path customDir = tempDir.resolve("my-custom-collection");
        Files.createDirectories(customDir);
        Files.write(customDir.resolve("M21.zip"), new byte[]{10, 20, 30, 40});

        // Simulate previous session having synced images.properties (storage + appearance/render settings)
        InMemoryPrefsStore oldPrefs = new InMemoryPrefsStore();
        oldPrefs.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        oldPrefs.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, customDir.toString());
        oldPrefs.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");
        oldPrefs.put(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY, "jpg");
        oldPrefs.put(PreferencesDialog.KEY_CARD_IMAGES_PREF_LANGUAGE, "de");
        oldPrefs.put(PreferencesDialog.KEY_SHOW_FULL_IMAGE_PATH, "true");
        oldPrefs.put(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE, "IMAGE");
        oldPrefs.put(PreferencesDialog.KEY_CARD_RENDERING_REMINDER_TEXT, "false");
        oldPrefs.put(PreferencesDialog.KEY_BACKGROUND_IMAGE_DEFAULT, "false");
        oldPrefs.put(PreferencesDialog.KEY_BACKGROUND_IMAGE, tempDir.resolve("bg.jpg").toString());
        ImageStorageConfig.syncMirrorFromPrefs(oldPrefs, configFile);

        // Simulate Java update wiping all Java Preferences (empty store, settingsVersion=0 -> migrateToV2=true)
        InMemoryPrefsStore wipedPrefs = new InMemoryPrefsStore();
        ImageStorageConfig.StartupResult res = ImageStorageConfig.initializeOnStartup(
                wipedPrefs, configFile, defaultImagesDir, legacyImagesDir, true
        );

        Assert.assertTrue("Must restore from images.properties", res.isRestoredFromMirror());
        Assert.assertEquals(10, res.getRestoredKeysCount());
        Assert.assertFalse(res.isPinnedLegacyPath());
        Assert.assertEquals(customDir.toAbsolutePath().normalize(), res.getEffectiveImagesDir());
        Assert.assertEquals(ImageStorageType.ZIP, res.getEffectiveStorageType());
        Assert.assertEquals(ImageFormatPolicy.JPG, res.getEffectiveFormatPolicy());

        // Verify all rendering & background settings were restored into Preferences too
        Assert.assertEquals("de", wipedPrefs.get(PreferencesDialog.KEY_CARD_IMAGES_PREF_LANGUAGE));
        Assert.assertEquals("true", wipedPrefs.get(PreferencesDialog.KEY_SHOW_FULL_IMAGE_PATH));
        Assert.assertEquals("IMAGE", wipedPrefs.get(PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE));
        Assert.assertEquals("false", wipedPrefs.get(PreferencesDialog.KEY_CARD_RENDERING_REMINDER_TEXT));
        Assert.assertEquals("false", wipedPrefs.get(PreferencesDialog.KEY_BACKGROUND_IMAGE_DEFAULT));
        Assert.assertEquals(tempDir.resolve("bg.jpg").toString(), wipedPrefs.get(PreferencesDialog.KEY_BACKGROUND_IMAGE));
    }

    @Test
    public void test_DiskMismatchAutoDetection_ZipOnlyFolderOnlyAndMixedPreservation() throws Exception {
        // 1. Prefs say FOLDER, disk has only ZIP archives -> auto-switch to ZIP
        Path zipOnlyDir = tempDir.resolve("zip-only");
        Files.createDirectories(zipOnlyDir);
        Files.write(zipOnlyDir.resolve("SLD.zip"), new byte[]{1, 2, 3, 4});

        InMemoryPrefsStore prefs1 = new InMemoryPrefsStore();
        prefs1.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        prefs1.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, zipOnlyDir.toString());
        prefs1.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");

        ImageStorageConfig.StartupResult resZip = ImageStorageConfig.initializeOnStartup(
                prefs1, tempDir.resolve("cfg1.properties"), defaultImagesDir, legacyImagesDir, false
        );
        Assert.assertEquals(ImageStorageType.ZIP, resZip.getEffectiveStorageType());
        Assert.assertEquals(ImageStorageType.ZIP, resZip.getAutoDetectedStorageType());
        Assert.assertEquals("true", prefs1.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP));

        // 2. Prefs say ZIP, disk has only set folders -> auto-switch to FOLDER
        Path folderOnlyDir = tempDir.resolve("folder-only");
        Files.createDirectories(folderOnlyDir.resolve("M21"));
        Files.write(folderOnlyDir.resolve("M21").resolve("Card.full.webp"), new byte[]{1, 2, 3});

        InMemoryPrefsStore prefs2 = new InMemoryPrefsStore();
        prefs2.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        prefs2.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, folderOnlyDir.toString());
        prefs2.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");

        ImageStorageConfig.StartupResult resFolder = ImageStorageConfig.initializeOnStartup(
                prefs2, tempDir.resolve("cfg2.properties"), defaultImagesDir, legacyImagesDir, false
        );
        Assert.assertEquals(ImageStorageType.FOLDER, resFolder.getEffectiveStorageType());
        Assert.assertEquals(ImageStorageType.FOLDER, resFolder.getAutoDetectedStorageType());
        Assert.assertEquals("false", prefs2.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP));

        // 3. Mixed disk (both set folder and ZIP) -> preserve current setting untouched, report mixedContainersDetected
        Path mixedDir = tempDir.resolve("mixed");
        Files.createDirectories(mixedDir.resolve("SLD"));
        Files.write(mixedDir.resolve("SLD").resolve("Card.full.webp"), new byte[]{1, 2, 3});
        Files.write(mixedDir.resolve("M21.zip"), new byte[]{1, 2, 3, 4});

        InMemoryPrefsStore prefs3 = new InMemoryPrefsStore();
        prefs3.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        prefs3.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, mixedDir.toString());
        prefs3.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");

        ImageStorageConfig.StartupResult resMixed = ImageStorageConfig.initializeOnStartup(
                prefs3, tempDir.resolve("cfg3.properties"), defaultImagesDir, legacyImagesDir, false
        );
        Assert.assertTrue(resMixed.isMixedContainersDetected());
        Assert.assertNull(resMixed.getAutoDetectedStorageType());
        Assert.assertEquals(ImageStorageType.ZIP, resMixed.getEffectiveStorageType());
        Assert.assertEquals("true", prefs3.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP));
        Assert.assertTrue(Files.exists(mixedDir.resolve("SLD").resolve("Card.full.webp")));
        Assert.assertTrue(Files.exists(mixedDir.resolve("M21.zip")));
    }

    @Test
    public void test_CorruptMirrorFileDoesNotCrashStartupAndGetsRewrittenCleanly() throws Exception {
        Files.createDirectories(configFile.getParent());
        // Invalid unicode escape triggers IllegalArgumentException in Properties.load
        Files.write(configFile, "cardImagesPath=\\uZZZZ".getBytes(StandardCharsets.UTF_8));

        InMemoryPrefsStore prefs = new InMemoryPrefsStore();
        ImageStorageConfig.StartupResult res = ImageStorageConfig.initializeOnStartup(
                prefs, configFile, defaultImagesDir, legacyImagesDir, false
        );

        Assert.assertFalse(res.isRestoredFromMirror());
        Assert.assertEquals(defaultImagesDir.toAbsolutePath().normalize(), res.getEffectiveImagesDir());
        // Startup rewrote valid mirror cleanly
        Map<String, String> reloaded = ImageStorageConfig.loadMirrorProperties(configFile);
        Assert.assertEquals("true", reloaded.get(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT));
        Assert.assertEquals("auto", reloaded.get(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY));
        assertNoTempFiles(userDataDir);
    }

    @Test
    public void test_ResolveRecommendedMixedStorageType_PrefersFoldersExceptLargeZipMajority() throws Exception {
        // User scenario: Folders is the application default, so mixed collections (both set folders and ZIP archives)
        // default to Folders unless the collection is a large legacy ZIP collection (> 50 total sets AND ZIP archives
        // outnumber set folders by at least 5x, i.e. > 80% in ZIP).
        Path dummy = tempDir.resolve("mixed-probe");

        // 27 folders + 1 ZIP -> Folders
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 27, 1)));
        // Small collection with many ZIPs (45 sets <= 50) -> Folders
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 5, 40)));
        // Boundary: exactly 50 sets (45 ZIPs + 5 folders, NOT > 50) -> Folders
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 5, 45)));
        // > 50 sets, but ratio 4.9x (< 5x) -> Folders
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 10, 49)));
        // > 50 sets, 66.7% ZIP (2x < 5x) -> Folders
        Assert.assertEquals(ImageStorageType.FOLDER, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 20, 40)));

        // Exception: 51 sets (> 50) and 50x (>= 5x) -> ZIP
        Assert.assertEquals(ImageStorageType.ZIP, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 1, 50)));
        // Exception boundary: 60 sets (> 50) and exactly 5x (50 ZIPs vs 10 folders = 83.3% ZIP) -> ZIP
        Assert.assertEquals(ImageStorageType.ZIP, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 10, 50)));
        // Veteran large ZIP collection with a few stray folders -> ZIP
        Assert.assertEquals(ImageStorageType.ZIP, ImageStorageConfig.resolveRecommendedMixedStorageType(
                new ImageStorageConfig.DiskProbeResult(dummy, true, 3, 300)));

        // Startup with wiped prefs (no saved ZIP flag) picks FOLDER for 27 folders + 1 ZIP and ZIP for 50 ZIPs + 1 folder
        Path folderMajorityDir = Files.createDirectories(tempDir.resolve("startup-mixed-folders"));
        Files.write(folderMajorityDir.resolve("S00.zip"), new byte[]{1, 2, 3});
        for (int i = 1; i <= 27; i++) {
            Path setDir = Files.createDirectories(folderMajorityDir.resolve("F" + String.format("%02d", i)));
            Files.write(setDir.resolve("Card.full.jpg"), new byte[]{1, 2, 3});
        }
        InMemoryPrefsStore prefsFolder = new InMemoryPrefsStore();
        prefsFolder.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        prefsFolder.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, folderMajorityDir.toString());
        ImageStorageConfig.StartupResult resFolder = ImageStorageConfig.initializeOnStartup(
                prefsFolder, tempDir.resolve("cfg-mf.properties"), defaultImagesDir, legacyImagesDir, false);
        Assert.assertTrue(resFolder.isMixedContainersDetected());
        Assert.assertEquals(ImageStorageType.FOLDER, resFolder.getEffectiveStorageType());

        Path zipMajorityDir = Files.createDirectories(tempDir.resolve("startup-mixed-zips"));
        Files.write(Files.createDirectories(zipMajorityDir.resolve("F01")).resolve("Card.full.jpg"), new byte[]{1, 2, 3});
        for (int i = 1; i <= 50; i++) {
            Files.write(zipMajorityDir.resolve("Z" + String.format("%02d", i) + ".zip"), new byte[]{1, 2, 3});
        }
        InMemoryPrefsStore prefsZip = new InMemoryPrefsStore();
        prefsZip.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
        prefsZip.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, zipMajorityDir.toString());
        ImageStorageConfig.StartupResult resZip = ImageStorageConfig.initializeOnStartup(
                prefsZip, tempDir.resolve("cfg-mz.properties"), defaultImagesDir, legacyImagesDir, false);
        Assert.assertTrue(resZip.isMixedContainersDetected());
        Assert.assertEquals(ImageStorageType.ZIP, resZip.getEffectiveStorageType());
    }

    private static void assertNoTempFiles(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        long tmpCount = Files.walk(dir)
                .filter(p -> p.getFileName().toString().endsWith(".tmp"))
                .count();
        Assert.assertEquals("No leftover .tmp files expected", 0L, tmpCount);
    }

    private static final class InMemoryPrefsStore implements ImageStorageConfig.PrefsStore {
        private final Map<String, String> map = new LinkedHashMap<>();

        @Override
        public String get(String key) {
            return map.get(key);
        }

        @Override
        public void put(String key, String value) {
            map.put(key, value);
        }

        @Override
        public void flush() {
            // no-op in memory
        }
    }
}
