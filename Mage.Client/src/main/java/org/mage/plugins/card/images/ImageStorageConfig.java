package org.mage.plugins.card.images;

import mage.client.MageFrame;
import mage.client.constants.Constants;
import mage.client.dialog.PreferencesDialog;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.prefs.Preferences;

/**
 * Images: manages user-home paths, disk auto-detection, legacy pinning, and durable images.properties mirror
 * <p>
 * User directory layout under ~/xmage/ (overridable via -Dxmage.userDataDir=...):
 * - ~/xmage/images/ : default card images collection folder (accessible to users, outside Program Files)
 * - ~/xmage/config/images.properties : durable UTF-8 mirror of image storage, format policy, rendering, and background settings
 * - ~/xmage/config/app.properties : reserved path for future general client settings migration
 * <p>
 * Startup data-safety rules:
 * - restores missing Java Preferences from ~/xmage/config/images.properties (protects against lost Java prefs)
 * - silently pins legacy plugins/images/ when an existing collection is found there during migration
 * - auto-corrects FOLDER vs ZIP mismatches when disk unambiguously contains only one container type
 * - preserves mixed collections (both set folders and ZIP archives) untouched with a clear warning
 *
 * @author JayDi85
 */
public final class ImageStorageConfig {

    private static final Logger LOGGER = Logger.getLogger(ImageStorageConfig.class);

    public static final String USER_DATA_DIR_PROPERTY = "xmage.userDataDir";
    public static final String USER_DATA_DIR_NAME = "xmage";
    public static final String CONFIG_DIR_NAME = "config";
    public static final String IMAGES_DIR_NAME = "images";
    public static final String IMAGES_CONFIG_FILE_NAME = "images.properties";
    public static final String APP_CONFIG_FILE_NAME = "app.properties";

    public static final String KEY_CONFIG_VERSION = "configVersion";
    public static final String CURRENT_CONFIG_VERSION = "1";
    public static final int MIXED_PREFER_ZIP_MIN_TOTAL_SETS = 51;
    public static final int MIXED_PREFER_ZIP_MIN_RATIO = 5;

    public static final List<String> MIRRORED_PREF_KEYS = Collections.unmodifiableList(Arrays.asList(
            // Card images storage, format, language, tooltip
            PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT,
            PreferencesDialog.KEY_CARD_IMAGES_PATH,
            PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP,
            PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY,
            PreferencesDialog.KEY_CARD_IMAGES_PREF_LANGUAGE,
            PreferencesDialog.KEY_SHOW_FULL_IMAGE_PATH,
            // Card rendering and appearance
            PreferencesDialog.KEY_CARD_RENDERING_IMAGE_MODE,
            PreferencesDialog.KEY_CARD_RENDERING_ICONS_FOR_ABILITIES,
            PreferencesDialog.KEY_CARD_RENDERING_ICONS_FOR_PLAYABLE,
            PreferencesDialog.KEY_CARD_RENDERING_REMINDER_TEXT,
            PreferencesDialog.KEY_CARD_RENDERING_ABILITY_TEXT_OVERLAY,
            PreferencesDialog.KEY_CARD_RENDERING_SET_SYMBOL,
            // Backgrounds and battlefield images
            PreferencesDialog.KEY_BACKGROUND_IMAGE_DEFAULT,
            PreferencesDialog.KEY_BACKGROUND_IMAGE,
            PreferencesDialog.KEY_BATTLEFIELD_IMAGE_DEFAULT,
            PreferencesDialog.KEY_BATTLEFIELD_IMAGE_RANDOM,
            PreferencesDialog.KEY_BATTLEFIELD_IMAGE
    ));

    private static final Set<String> MIRRORED_PREF_KEYS_SET = Collections.unmodifiableSet(
            new LinkedHashSet<>(MIRRORED_PREF_KEYS)
    );

    private static volatile StartupResult lastStartupResult;

    private ImageStorageConfig() {
    }

    /**
     * Images: minimal abstraction over key-value Preferences storage for production and reflection-free testing
     */
    public interface PrefsStore {
        /**
         * Return stored value for key, or null if the key is absent.
         */
        String get(String key);

        void put(String key, String value);

        void flush();
    }

    /**
     * Images: container state discovered by a fast top-level probe of an images folder
     */
    public enum DiskContainerState {
        EMPTY,
        FOLDER_ONLY,
        ZIP_ONLY,
        MIXED
    }

    /**
     * Images: result of a fast top-level disk probe of an images directory
     */
    public static final class DiskProbeResult {
        private final Path directory;
        private final boolean exists;
        private final int setFoldersCount;
        private final int setZipArchivesCount;
        private final DiskContainerState state;

        public DiskProbeResult(Path directory, boolean exists, int setFoldersCount, int setZipArchivesCount) {
            this.directory = directory;
            this.exists = exists;
            this.setFoldersCount = setFoldersCount;
            this.setZipArchivesCount = setZipArchivesCount;
            if (setFoldersCount > 0 && setZipArchivesCount > 0) {
                this.state = DiskContainerState.MIXED;
            } else if (setZipArchivesCount > 0) {
                this.state = DiskContainerState.ZIP_ONLY;
            } else if (setFoldersCount > 0) {
                this.state = DiskContainerState.FOLDER_ONLY;
            } else {
                this.state = DiskContainerState.EMPTY;
            }
        }

        public Path getDirectory() {
            return directory;
        }

        public boolean exists() {
            return exists;
        }

        public int getSetFoldersCount() {
            return setFoldersCount;
        }

        public int getSetZipArchivesCount() {
            return setZipArchivesCount;
        }

        public DiskContainerState getState() {
            return state;
        }

        public boolean hasCardCollection() {
            return state != DiskContainerState.EMPTY;
        }

        @Override
        public String toString() {
            return "DiskProbeResult{state=" + state
                    + ", setFolders=" + setFoldersCount
                    + ", setZips=" + setZipArchivesCount
                    + ", dir=" + directory + '}';
        }
    }

    /**
     * Choose the recommended storage type for a MIXED collection containing both set folders and ZIP archives.
     * <p>
     * Folders mode is the application default and always has priority, EXCEPT for large legacy ZIP collections
     * with more than 50 total set containers (&gt;= 51) where ZIP archives outnumber set folders by at least 5x
     * (more than 80% in ZIP).
     */
    public static ImageStorageType resolveRecommendedMixedStorageType(DiskProbeResult probe) {
        if (probe == null || probe.getState() != DiskContainerState.MIXED) {
            return ImageStorageType.FOLDER;
        }
        int zips = probe.getSetZipArchivesCount();
        int folders = probe.getSetFoldersCount();
        int total = zips + folders;
        if (total >= MIXED_PREFER_ZIP_MIN_TOTAL_SETS && zips >= (long) folders * MIXED_PREFER_ZIP_MIN_RATIO) {
            return ImageStorageType.ZIP;
        }
        return ImageStorageType.FOLDER;
    }

    /**
     * Images: summary of startup config resolution, recovery, legacy pinning, and disk verification
     */
    public static final class StartupResult {
        private final Path effectiveImagesDir;
        private final boolean usingDefaultPath;
        private final ImageStorageType effectiveStorageType;
        private final ImageFormatPolicy effectiveFormatPolicy;
        private final boolean restoredFromMirror;
        private final int restoredKeysCount;
        private final boolean pinnedLegacyPath;
        private final ImageStorageType autoDetectedStorageType;
        private final boolean mixedContainersDetected;
        private final DiskProbeResult diskProbe;

        public StartupResult(Path effectiveImagesDir,
                             boolean usingDefaultPath,
                             ImageStorageType effectiveStorageType,
                             ImageFormatPolicy effectiveFormatPolicy,
                             boolean restoredFromMirror,
                             int restoredKeysCount,
                             boolean pinnedLegacyPath,
                             ImageStorageType autoDetectedStorageType,
                             boolean mixedContainersDetected,
                             DiskProbeResult diskProbe) {
            this.effectiveImagesDir = effectiveImagesDir;
            this.usingDefaultPath = usingDefaultPath;
            this.effectiveStorageType = effectiveStorageType;
            this.effectiveFormatPolicy = effectiveFormatPolicy;
            this.restoredFromMirror = restoredFromMirror;
            this.restoredKeysCount = restoredKeysCount;
            this.pinnedLegacyPath = pinnedLegacyPath;
            this.autoDetectedStorageType = autoDetectedStorageType;
            this.mixedContainersDetected = mixedContainersDetected;
            this.diskProbe = diskProbe;
        }

        public Path getEffectiveImagesDir() {
            return effectiveImagesDir;
        }

        public boolean isUsingDefaultPath() {
            return usingDefaultPath;
        }

        public ImageStorageType getEffectiveStorageType() {
            return effectiveStorageType;
        }

        public ImageFormatPolicy getEffectiveFormatPolicy() {
            return effectiveFormatPolicy;
        }

        public boolean isRestoredFromMirror() {
            return restoredFromMirror;
        }

        public int getRestoredKeysCount() {
            return restoredKeysCount;
        }

        public boolean isPinnedLegacyPath() {
            return pinnedLegacyPath;
        }

        public ImageStorageType getAutoDetectedStorageType() {
            return autoDetectedStorageType;
        }

        public boolean isMixedContainersDetected() {
            return mixedContainersDetected;
        }

        public DiskProbeResult getDiskProbe() {
            return diskProbe;
        }
    }

    /**
     * Root XMage user data directory: ~/xmage (or -Dxmage.userDataDir=... when specified).
     */
    public static Path getUserDataDir() {
        String override = System.getProperty(USER_DATA_DIR_PROPERTY);
        if (override != null && !override.trim().isEmpty()) {
            return Paths.get(override.trim()).toAbsolutePath().normalize();
        }
        String userHome = System.getProperty("user.home");
        if (userHome == null || userHome.trim().isEmpty()) {
            return Paths.get(USER_DATA_DIR_NAME).toAbsolutePath().normalize();
        }
        return Paths.get(userHome, USER_DATA_DIR_NAME).toAbsolutePath().normalize();
    }

    /**
     * Configuration directory under user data dir: ~/xmage/config.
     */
    public static Path getConfigDir() {
        return getUserDataDir().resolve(CONFIG_DIR_NAME);
    }

    /**
     * Durable images & card rendering settings mirror: ~/xmage/config/images.properties.
     */
    public static Path getImagesConfigFile() {
        return getConfigDir().resolve(IMAGES_CONFIG_FILE_NAME);
    }

    /**
     * Reserved path for future general client settings: ~/xmage/config/app.properties.
     */
    public static Path getAppConfigFile() {
        return getConfigDir().resolve(APP_CONFIG_FILE_NAME);
    }

    /**
     * Default card images collection folder: ~/xmage/images.
     */
    public static Path getDefaultImagesDir() {
        return getUserDataDir().resolve(IMAGES_DIR_NAME);
    }

    /**
     * Legacy relative images directory inside the client installation: plugins/images.
     */
    public static Path getLegacyImagesDir() {
        return Paths.get(Constants.IO.DEFAULT_IMAGES_DIR).toAbsolutePath().normalize();
    }

    public static boolean isLegacyImagesPath(Path candidate) {
        if (candidate == null) {
            return false;
        }
        return candidate.toAbsolutePath().normalize().equals(getLegacyImagesDir());
    }

    public static boolean isMirroredPreferenceKey(String key) {
        return key != null && MIRRORED_PREF_KEYS_SET.contains(key);
    }

    public static StartupResult getLastStartupResult() {
        return lastStartupResult;
    }

    public static ImageFormatPolicy getFormatPolicy() {
        String code = PreferencesDialog.getCachedValue(
                PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY,
                ImageFormatPolicy.AUTO.getCode()
        );
        return ImageFormatPolicy.fromCode(code);
    }

    public static void saveFormatPolicy(ImageFormatPolicy policy) {
        ImageFormatPolicy effective = policy == null ? ImageFormatPolicy.AUTO : policy;
        PreferencesDialog.saveValue(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY, effective.getCode());
        syncMirrorFromPreferences();
    }

    /**
     * Atomically update core image storage settings in both Preferences and ~/xmage/config/images.properties.
     */
    public static void saveStorageSettings(boolean useDefault,
                                           String customPath,
                                           ImageStorageType storageType,
                                           ImageFormatPolicy formatPolicy) {
        PrefsStore store = createPreferencesDialogStore();
        store.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, String.valueOf(useDefault));
        if (!useDefault && customPath != null) {
            store.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, customPath);
        }
        if (storageType != null) {
            store.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, String.valueOf(storageType.isZip()));
        }
        if (formatPolicy != null) {
            store.put(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY, formatPolicy.getCode());
        }
        store.flush();
        syncMirrorFromPrefs(store, getImagesConfigFile());
        ImageStorageManager.invalidateActiveIndex();
    }

    /**
     * Run startup recovery, legacy plugins/images pinning, disk verification, and mirror sync
     * against the live client Preferences and ~/xmage/config/images.properties.
     */
    public static StartupResult initializeOnStartup(boolean isSettingsMigrationToV2) {
        StartupResult result = initializeOnStartup(
                createPreferencesDialogStore(),
                getImagesConfigFile(),
                getDefaultImagesDir(),
                getLegacyImagesDir(),
                isSettingsMigrationToV2
        );
        lastStartupResult = result;
        return result;
    }

    /**
     * Run startup recovery, legacy pinning, real-disk container check, and mirror sync using injected paths/store.
     */
    public static StartupResult initializeOnStartup(PrefsStore prefs,
                                                    Path configFile,
                                                    Path defaultImagesDir,
                                                    Path legacyImagesDir,
                                                    boolean isSettingsMigrationToV2) {
        if (prefs == null || configFile == null || defaultImagesDir == null) {
            throw new IllegalArgumentException("PrefsStore, configFile, and defaultImagesDir must not be null");
        }
        Path normalizedDefault = defaultImagesDir.toAbsolutePath().normalize();
        Path normalizedLegacy = legacyImagesDir == null ? null : legacyImagesDir.toAbsolutePath().normalize();

        boolean prefsHaveStorageSettings = hasCoreStorageSettings(prefs);
        Map<String, String> mirrorValues = loadMirrorProperties(configFile);

        boolean restoredFromMirror = false;
        int restoredKeysCount = 0;
        boolean prefsChanged = false;

        // 1. Recover missing Java Preferences from durable ~/xmage/config/images.properties
        if (!mirrorValues.isEmpty()) {
            if (!prefsHaveStorageSettings) {
                for (String key : MIRRORED_PREF_KEYS) {
                    String mirrored = mirrorValues.get(key);
                    if (mirrored != null) {
                        prefs.put(key, mirrored);
                        restoredKeysCount++;
                        prefsChanged = true;
                    }
                }
                if (restoredKeysCount > 0) {
                    restoredFromMirror = true;
                    LOGGER.warn("Images config: Java preferences were missing, restored " + restoredKeysCount
                            + " image/rendering settings from " + configFile);
                }
            } else {
                // Also recover individual missing mirrored keys (e.g. partial prefs loss)
                for (String key : MIRRORED_PREF_KEYS) {
                    if (prefs.get(key) == null && mirrorValues.get(key) != null) {
                        prefs.put(key, mirrorValues.get(key));
                        restoredKeysCount++;
                        prefsChanged = true;
                    }
                }
                if (restoredKeysCount > 0) {
                    LOGGER.info("Images config: restored " + restoredKeysCount
                            + " missing image/rendering keys from " + configFile);
                }
            }
        }

        // 2. Silent pin of legacy plugins/images/ when an existing collection lives there
        boolean pinnedLegacyPath = false;
        boolean useDefault = isUseDefaultSelected(prefs);
        String customPathStr = prefs.get(PreferencesDialog.KEY_CARD_IMAGES_PATH);
        boolean shouldCheckLegacyPin = useDefault
                && !restoredFromMirror
                && (isSettingsMigrationToV2 || !prefsHaveStorageSettings)
                && normalizedLegacy != null
                && !normalizedLegacy.equals(normalizedDefault);

        if (shouldCheckLegacyPin) {
            DiskProbeResult defaultProbe = probeImagesDir(normalizedDefault);
            if (!defaultProbe.hasCardCollection()) {
                DiskProbeResult legacyProbe = probeImagesDir(normalizedLegacy);
                if (legacyProbe.hasCardCollection()) {
                    useDefault = false;
                    customPathStr = normalizedLegacy.toString();
                    prefs.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "false");
                    prefs.put(PreferencesDialog.KEY_CARD_IMAGES_PATH, customPathStr);
                    if (legacyProbe.getState() == DiskContainerState.ZIP_ONLY) {
                        prefs.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");
                    } else if (legacyProbe.getState() == DiskContainerState.FOLDER_ONLY) {
                        prefs.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");
                    }
                    pinnedLegacyPath = true;
                    prefsChanged = true;
                    LOGGER.info("Images config: pinned existing collection in legacy folder "
                            + normalizedLegacy + " (" + legacyProbe + ")");
                }
            }
        }

        // 3. Resolve effective directory and check real disk containers (FOLDER vs ZIP vs MIXED)
        Path effectiveDir = resolveEffectiveDir(useDefault, customPathStr, normalizedDefault);
        if (!useDefault && (customPathStr == null || customPathStr.trim().isEmpty())) {
            useDefault = true;
        }

        DiskProbeResult activeProbe = probeImagesDir(effectiveDir);
        String rawSaveToZip = prefs.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP);
        boolean configuredZip = "true".equalsIgnoreCase(rawSaveToZip);
        ImageStorageType effectiveType = ImageStorageType.fromSaveToZipFlag(configuredZip);
        ImageStorageType autoDetectedType = null;
        boolean mixedContainers = false;

        if (activeProbe.getState() == DiskContainerState.ZIP_ONLY && effectiveType != ImageStorageType.ZIP) {
            effectiveType = ImageStorageType.ZIP;
            autoDetectedType = ImageStorageType.ZIP;
            prefs.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "true");
            prefsChanged = true;
            LOGGER.warn("Images config: storage mode was FOLDER, but " + effectiveDir + " contains only ZIP archives ("
                    + activeProbe.getSetZipArchivesCount() + "); auto-switched to ZIP to prevent duplicate downloads");
        } else if (activeProbe.getState() == DiskContainerState.FOLDER_ONLY && effectiveType != ImageStorageType.FOLDER) {
            effectiveType = ImageStorageType.FOLDER;
            autoDetectedType = ImageStorageType.FOLDER;
            prefs.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, "false");
            prefsChanged = true;
            LOGGER.warn("Images config: storage mode was ZIP, but " + effectiveDir + " contains only set folders ("
                    + activeProbe.getSetFoldersCount() + "); auto-switched to FOLDER to prevent duplicate downloads");
        } else if (activeProbe.getState() == DiskContainerState.MIXED) {
            mixedContainers = true;
            if (rawSaveToZip == null) {
                effectiveType = resolveRecommendedMixedStorageType(activeProbe);
                LOGGER.warn("Images config: mixed storage detected in " + effectiveDir + " ("
                        + activeProbe.getSetFoldersCount() + " set folders and " + activeProbe.getSetZipArchivesCount()
                        + " ZIP archives) with no saved mode; defaulting to " + effectiveType + " without modifying files");
            } else {
                LOGGER.warn("Images config: mixed storage detected in " + effectiveDir + " ("
                        + activeProbe.getSetFoldersCount() + " set folders and " + activeProbe.getSetZipArchivesCount()
                        + " ZIP archives); keeping current mode " + effectiveType + " without modifying files");
            }
        }

        // 4. Normalize format policy (default AUTO)
        ImageFormatPolicy formatPolicy = ImageFormatPolicy.fromCode(prefs.get(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY));
        if (prefs.get(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY) == null) {
            prefs.put(PreferencesDialog.KEY_CARD_IMAGES_FORMAT_POLICY, formatPolicy.getCode());
            prefsChanged = true;
        }

        // Persist core storage keys explicitly when newly initialized so Preferences and mirror stay aligned
        if (prefs.get(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT) == null) {
            prefs.put(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, String.valueOf(useDefault));
            prefsChanged = true;
        }
        if (prefs.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP) == null) {
            prefs.put(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP, String.valueOf(effectiveType.isZip()));
            prefsChanged = true;
        }

        if (prefsChanged) {
            prefs.flush();
        }

        // 5. Sync durable mirror ~/xmage/config/images.properties
        syncMirrorIfChanged(prefs, configFile, mirrorValues);

        return new StartupResult(
                effectiveDir,
                useDefault,
                effectiveType,
                formatPolicy,
                restoredFromMirror,
                restoredKeysCount,
                pinnedLegacyPath,
                autoDetectedType,
                mixedContainers,
                activeProbe
        );
    }

    /**
     * Mirror all current image storage and rendering preferences into ~/xmage/config/images.properties.
     */
    public static void syncMirrorFromPreferences() {
        syncMirrorFromPrefs(createPreferencesDialogStore(), getImagesConfigFile());
    }

    /**
     * Mirror all mirrored keys from prefs into configFile atomically.
     */
    public static void syncMirrorFromPrefs(PrefsStore prefs, Path configFile) {
        if (prefs == null || configFile == null) {
            return;
        }
        Map<String, String> values = collectMirroredValues(prefs);
        try {
            saveMirrorProperties(configFile, values);
        } catch (IOException e) {
            LOGGER.warn("Images config: can't save settings mirror to " + configFile + ": " + e.getMessage());
        }
    }

    /**
     * Fast top-level probe of an images directory (ignores utility folders and .thumb.zip archives).
     */
    public static DiskProbeResult probeImagesDir(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
            return new DiskProbeResult(dir, false, 0, 0);
        }
        int setFolders = 0;
        int setZips = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path child : stream) {
                String name = child.getFileName().toString();
                if (Files.isDirectory(child)) {
                    if (!ImageStorage.isUtilityFolderName(name) && isNonEmptyDirectory(child)) {
                        setFolders++;
                    }
                } else if (Files.isRegularFile(child)) {
                    String lower = name.toLowerCase(Locale.ENGLISH);
                    if (lower.endsWith(".zip") && !lower.endsWith(".thumb.zip") && getFileSizeQuietly(child) > 0) {
                        setZips++;
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Images config: can't probe images folder " + dir + ": " + e.getMessage());
        }
        return new DiskProbeResult(dir, true, setFolders, setZips);
    }

    public static Map<String, String> loadMirrorProperties(Path configFile) {
        if (configFile == null || !Files.isRegularFile(configFile)) {
            return Collections.emptyMap();
        }
        Properties props = new Properties();
        try (Reader reader = new InputStreamReader(Files.newInputStream(configFile), StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.warn("Images config: can't read settings mirror " + configFile + ": " + e.getMessage());
            return Collections.emptyMap();
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (String key : MIRRORED_PREF_KEYS) {
            String value = props.getProperty(key);
            if (value != null) {
                result.put(key, value);
            }
        }
        return result;
    }

    public static void saveMirrorProperties(Path configFile, Map<String, String> values) throws IOException {
        if (configFile == null) {
            throw new IllegalArgumentException("Config file path must not be null");
        }
        Path parent = configFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        SortedProperties props = new SortedProperties();
        props.setProperty(KEY_CONFIG_VERSION, CURRENT_CONFIG_VERSION);
        if (values != null) {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    props.setProperty(entry.getKey(), entry.getValue());
                }
            }
        }

        Path tempDir = parent != null ? parent : configFile.toAbsolutePath().getParent();
        Path tempFile = Files.createTempFile(tempDir, "images-config-", ".tmp");
        try {
            try (Writer writer = new OutputStreamWriter(Files.newOutputStream(tempFile), StandardCharsets.UTF_8)) {
                props.store(writer, "XMage images and card rendering settings mirror (auto-synced with client Preferences)");
            }
            moveReplacing(tempFile, configFile);
        } catch (IOException e) {
            deleteQuietly(tempFile);
            throw e;
        }
    }

    private static void syncMirrorIfChanged(PrefsStore prefs, Path configFile, Map<String, String> previousMirror) {
        Map<String, String> currentValues = collectMirroredValues(prefs);
        if (Files.isRegularFile(configFile) && Objects.equals(previousMirror, currentValues)) {
            return;
        }
        try {
            saveMirrorProperties(configFile, currentValues);
        } catch (IOException e) {
            LOGGER.warn("Images config: can't update settings mirror " + configFile + ": " + e.getMessage());
        }
    }

    private static Map<String, String> collectMirroredValues(PrefsStore prefs) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String key : MIRRORED_PREF_KEYS) {
            String val = prefs.get(key);
            if (val != null) {
                values.put(key, val);
            }
        }
        return values;
    }

    private static boolean hasCoreStorageSettings(PrefsStore prefs) {
        return prefs.get(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT) != null
                || prefs.get(PreferencesDialog.KEY_CARD_IMAGES_PATH) != null
                || prefs.get(PreferencesDialog.KEY_CARD_IMAGES_SAVE_TO_ZIP) != null;
    }

    private static boolean isUseDefaultSelected(PrefsStore prefs) {
        String val = prefs.get(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT);
        return val == null || "true".equalsIgnoreCase(val);
    }

    private static Path resolveEffectiveDir(boolean useDefault, String customPath, Path defaultImagesDir) {
        if (!useDefault && customPath != null && !customPath.trim().isEmpty()) {
            return Paths.get(customPath.trim()).toAbsolutePath().normalize();
        }
        return defaultImagesDir;
    }

    private static boolean isNonEmptyDirectory(Path dir) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            return stream.iterator().hasNext();
        } catch (IOException e) {
            return false;
        }
    }

    private static long getFileSizeQuietly(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return -1L;
        }
    }

    private static void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }

    private static PrefsStore createPreferencesDialogStore() {
        return new PrefsStore() {
            @Override
            public String get(String key) {
                Preferences prefs = MageFrame.getPreferences();
                return prefs.get(key, null);
            }

            @Override
            public void put(String key, String value) {
                PreferencesDialog.saveValue(key, value);
            }

            @Override
            public void flush() {
                // PreferencesDialog.saveValue flushes Preferences and updates CACHE
            }
        };
    }

    /**
     * Properties subclass that writes keys in deterministic sorted order for clean human-readable config files.
     */
    private static final class SortedProperties extends Properties {
        @Override
        public synchronized Enumeration<Object> keys() {
            List<String> sorted = new ArrayList<>();
            for (Object key : super.keySet()) {
                sorted.add(String.valueOf(key));
            }
            Collections.sort(sorted);
            return Collections.enumeration(new ArrayList<>(sorted));
        }
    }
}
