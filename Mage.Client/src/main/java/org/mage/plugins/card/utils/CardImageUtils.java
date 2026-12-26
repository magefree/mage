package org.mage.plugins.card.utils;

import mage.cards.repository.TokenRepository;
import mage.client.constants.Constants;
import mage.client.dialog.PreferencesDialog;
import mage.view.CardView;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.DownloadLog;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Images: card/token image path formatting, writability probes, and active collection cleanup helpers
 *
 * @author JayDi85
 */
public final class CardImageUtils {

    private static final Logger LOGGER = Logger.getLogger(CardImageUtils.class);

    public static String prepareCardNameForFile(String cardName) {
        if (cardName == null) {
            return "";
        }
        // remove characters that are invalid in Windows file names: \ / : * ? " < > |
        // note: // is used in split card names like "Fire // Ice" and replaced with -
        return cardName
                .replace("//", "-")
                .replace("\\", "")
                .replace("/", "")
                .replace(":", "")
                .replace("*", "")
                .replace("?", "")
                .replace("\"", "")
                .replace("<", "")
                .replace(">", "")
                .replace("|", "");
    }

    public static String getImagesDir() {
        // return real images dir (path without separator)

        String path = null;

        // user path
        if (!PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "true").equals("true")) {
            path = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_IMAGES_PATH, null);
        }

        // default path (~/xmage/images)
        if (path == null || path.trim().isEmpty()) {
            path = ImageStorageConfig.getDefaultImagesDir().toString();
        }

        while (path.endsWith(File.separator)) {
            path = path.substring(0, path.length() - 1);
        }

        return path;
    }

    public static String buildImagePathToDefault(String defaultFileName) {
        // default downloadable images like card back
        return getImagesDir() + Constants.RESOURCE_PATH_DEFAULT_IMAGES + File.separator + defaultFileName;
    }

    public static String buildImagePathToDefault(Path imagesRootPath, String defaultFileName) {
        if (imagesRootPath == null) {
            return buildImagePathToDefault(defaultFileName);
        }
        return imagesRootPath.toString() + Constants.RESOURCE_PATH_DEFAULT_IMAGES + File.separator + defaultFileName;
    }

    public static String fixSetNameForWindows(String setCode) {
        if (setCode == null) {
            return "";
        }
        // windows can't create con folders
        if (setCode.equals("CON") || setCode.equals("con")) {
            return "COX";
        } else {
            return setCode;
        }
    }

    public static String buildImagePathToTokens() {
        String imagesPath = getImagesDir() + File.separator;

        if (PreferencesDialog.isSaveImagesToZip()) {
            return imagesPath + "TOK.zip" + File.separator;
        } else {
            return imagesPath + "TOK" + File.separator;
        }
    }

    public static String buildImagePathToSet(CardDownloadData card) {
        if (card.getSet() == null) {
            throw new IllegalArgumentException("Card " + card.getName() + " have empty set.");
        }
        String setCode = card.getSet().toUpperCase(Locale.ENGLISH);

        if (card.isToken()) {
            return buildImagePathToSetAsToken(setCode);
        } else {
            return buildImagePathToSetAsCard(setCode);
        }
    }

    private static String buildImagePathToSetAsCard(String setCode) {
        String imagesPath = getImagesDir() + File.separator;

        if (PreferencesDialog.isSaveImagesToZip()) {
            return imagesPath + fixSetNameForWindows(setCode) + ".zip" + File.separator + fixSetNameForWindows(setCode) + File.separator;
        } else {
            return imagesPath + fixSetNameForWindows(setCode) + File.separator;
        }
    }

    private static String buildImagePathToSetAsToken(String setCode) {
        return buildImagePathToTokens() + fixSetNameForWindows(setCode) + File.separator;
    }

    /**
     * Default image format, used only when there is no image file on disk yet for missing image info text.
     */
    private static final ImageFormat IMAGE_FORMAT_DEFAULT = ImageFormat.WEBP;

    /**
     * Card or token image file name without extension (e.g., "Burgeoning.full" or "Plains.145star.full").
     */
    public static String buildCardOrTokenFileNameWithoutExtension(CardDownloadData card) {
        String prefixType = "";
        Integer imageNumber = card.getImageNumber();
        if (imageNumber != null && imageNumber != 0) {
            prefixType = " " + imageNumber;
        }

        String cardName = prepareCardNameForFile(card.getName());

        if (card.getUsesVariousArt()) {
            // different arts uses name + collector id
            String collectorFile = card.getCollectorId() == null ? "" : card.getCollectorIdAsFileName();
            return cardName + prefixType + '.' + collectorFile + ".full";
        } else {
            // basic arts uses name
            return cardName + prefixType + ".full";
        }
    }

    /**
     * Image file path without the extension. E.g., ...\C16\Burgeoning.full
     */
    private static String buildImagePathToCardOrTokenWithoutExtension(CardDownloadData card) {
        return buildImagePathToSet(card) + buildCardOrTokenFileNameWithoutExtension(card);
    }

    /**
     * Image path to SAVE a card or token image with the image data's real extension.
     * <p>
     * Use findImagePathToCardOrToken to LOAD an image instead.
     *
     * @param imageExtension extension of the downloaded image data, see CardImageSource.getImageExtension
     */
    public static String buildImagePathToCardOrToken(CardDownloadData card, String imageExtension) {
        return buildImagePathToCardOrTokenWithoutExtension(card) + imageExtension;
    }

    /**
     * Image path to a card or token image with the default extension (no image data on disk yet).
     * <p>
     * Use findImagePathToCardOrToken to LOAD an image instead.
     */
    public static String buildImagePathToCardOrToken(CardDownloadData card) {
        return buildImagePathToCardOrToken(card, IMAGE_FORMAT_DEFAULT.getExtension());
    }

    /**
     * Image path to LOAD a card or token image. Searches all supported extensions through the active
     * indexed ImageStorage so old and new image collections can be mixed cleanly.
     *
     * @return Path to the existing image file or path with the default extension if nothing found
     */
    public static String findImagePathToCardOrToken(CardDownloadData card) {
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        String existing = storage.resolveExistingPath(card);
        if (existing != null) {
            return existing;
        }
        // nothing found, so return default path (used for missing images info, nothing else)
        return storage.resolveCardPath(card, IMAGE_FORMAT_DEFAULT);
    }

    /**
     * Image paths of the same card or token in other supported formats (e.g., an old jpg image on a full webp image redownload)
     * <p>
     * Must be deleted on save to keep one image only, otherwise a loading can find the old image first and a re-download will be useless
     *
     * @param imagePath path to an image file (can be inside a zip archive)
     * @return paths with other supported extensions (files may not exist) or empty list for unsupported extension
     */
    public static List<String> findOtherFormatImagePaths(String imagePath) {
        List<String> res = new ArrayList<>();
        ImageFormat currentFormat = ImageFormat.fromExtension(imagePath);
        if (currentFormat == null) {
            return res;
        }
        String pathWithoutExtension = ImageStorage.stripKnownImageExtension(imagePath);
        if (pathWithoutExtension == null) {
            return res;
        }
        for (ImageFormat otherFormat : ImageFormat.getLoadPreferenceOrder()) {
            if (otherFormat != currentFormat) {
                res.add(pathWithoutExtension + otherFormat.getExtension());
            }
        }
        return res;
    }

    private static CardDownloadData buildCardDownloadData(CardView card) {
        String imageFileName = card.getImageFileName();
        if (imageFileName.isEmpty()) {
            imageFileName = card.getName();
        }
        if (imageFileName.isEmpty()) {
            return null;
        }

        boolean isTokenRepository = card.getMageObjectType().isUseTokensRepository()
                || card.getExpansionSetCode().equals(TokenRepository.XMAGE_TOKENS_SET_CODE);
        // if token from a card then must use card repository instead
        if (isTokenRepository && !card.getCardNumber().isEmpty()) {
            isTokenRepository = false;
        }

        if (isTokenRepository) {
            // images from tokens repository (token + xmage token)
            CardDownloadData cardData = new CardDownloadData(
                    imageFileName.replace(" Token", ""),
                    card.getExpansionSetCode(),
                    card.getCardNumber(),
                    card.getUsesVariousArt(),
                    card.getImageNumber());
            cardData.setToken(true);
            return cardData;
        } else {
            // images from cards repository (card + token from cards)
            return new CardDownloadData(
                    imageFileName,
                    card.getExpansionSetCode(),
                    card.getCardNumber(),
                    card.getUsesVariousArt(),
                    card.getImageNumber());
        }
    }

    /**
     * Special version for CardView and direct images info
     * (real card images uses image cache and key logic, see ImageCache.getKey)
     *
     * @return relative image path or "ERROR + reason"
     */
    public static String buildImagePathToCardView(CardView card) {
        CardDownloadData cardData = buildCardDownloadData(card);
        if (cardData == null) {
            return "ERROR: empty image file name, object type - " + card.getMageObjectType();
        }
        return findImagePathToCardOrToken(cardData);
    }

    /**
     * Check via the active indexed ImageStorage whether a CardView's image is missing.
     *
     * @return null if image exists on disk, or expected path / "ERROR: ..." text for missing image tooltip
     */
    public static String findMissingImagePathForCardView(CardView card) {
        CardDownloadData cardData = buildCardDownloadData(card);
        if (cardData == null) {
            return "ERROR: empty image file name, object type - " + card.getMageObjectType();
        }
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        if (storage.exists(cardData)) {
            return null;
        }
        return storage.resolveCardPath(cardData, IMAGE_FORMAT_DEFAULT);
    }

    public static String generateFaceImagePath(String cardName, String setCode) {
        Path faceDir = ImageStorageManager.getActiveStorage().getRootPath()
                .resolve("FACE")
                .resolve(fixSetNameForWindows(setCode));
        String baseName = prepareCardNameForFile(cardName);
        for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
            Path candidate = faceDir.resolve(baseName + format.getExtension());
            if (Files.isRegularFile(candidate)) {
                return candidate.toString();
            }
        }
        return faceDir.resolve(baseName + IMAGE_FORMAT_DEFAULT.getExtension()).toString();
    }

    public static final String DOWNLOADING_FOLDER = "downloading"; // temp files of the images download
    private static final int MAX_LOGGED_BROKEN_FILES = 20;

    /**
     * Images folder must be writable for temp and images files (e.g. no access to Program Files on Windows)
     *
     * @return error message or null on fine
     */
    public static String checkImagesFolderWritable() {
        return checkImagesFolderWritable(new File(getImagesDir()).toPath());
    }

    /**
     * Check whether the given images root folder is writable for temp and image files.
     *
     * @return error message or null on fine
     */
    public static String checkImagesFolderWritable(Path imagesRootPath) {
        if (imagesRootPath == null) {
            return "Images folder is not writable, choose another folder in preferences: null";
        }
        Path normRoot = imagesRootPath.toAbsolutePath().normalize();
        // Probe the nearest existing ancestor so live validation and previews never create partial typed folders
        // or empty downloading/ directories on disk before the user actually runs an operation.
        Path probeDir = normRoot;
        while (probeDir != null && !Files.exists(probeDir)) {
            probeDir = probeDir.getParent();
        }
        if (probeDir == null || !Files.isDirectory(probeDir)) {
            return "Images folder is not writable, choose another folder in preferences: "
                    + normRoot + " (path is not a directory)";
        }
        if (probeDir.equals(normRoot)) {
            Path existingDownloading = normRoot.resolve(DOWNLOADING_FOLDER);
            if (Files.isDirectory(existingDownloading)) {
                probeDir = existingDownloading;
            } else if (Files.exists(existingDownloading)) {
                return "Images folder is not writable, choose another folder in preferences: "
                        + normRoot + " ('" + DOWNLOADING_FOLDER + "' exists as a file)";
            }
        }
        try {
            Path probe = Files.createTempFile(probeDir, ".xmage-write-test-", ".tmp");
            try {
                Files.write(probe, new byte[]{1});
            } finally {
                Files.deleteIfExists(probe);
            }
            return null;
        } catch (Throwable e) {
            return "Images folder is not writable, choose another folder in preferences: "
                    + normRoot + " (" + e.getMessage() + ")";
        }
    }

    /**
     * Search and delete broken, temp or outdated files and broken archives
     * <p>
     * WARNING: call it only when no one writes images (temporary archive and staging .tmp files
     * are deleted during cleanup)
     *
     * @return list of found problems
     */
    public static List<String> checkAndFixImageFiles() {
        List<String> problems = new ArrayList<>();

        // make sure any pending storage writes are flushed before checking files and archives
        ImageStorage activeStorage = ImageStorageManager.getActiveStorage();
        try {
            activeStorage.flush();
        } catch (IOException e) {
            LOGGER.error("Couldn't flush image storage on searching broken images " + e, e);
            problems.add("can't flush image storage: " + e.getMessage());
        }

        // real images check is slow, so it used on images download only (not here)
        Path rootPath = new File(CardImageUtils.getImagesDir()).toPath().toAbsolutePath().normalize();
        if (!Files.exists(rootPath)) {
            return problems;
        }
        String pathSafetyErr = ImageCollectionPathGuard.validateSafeForCleanup(rootPath);
        if (pathSafetyErr != null) {
            LOGGER.error("Images check: refusing to scan/clean unsafe images folder " + rootPath + " - " + pathSafetyErr);
            problems.add("unsafe images folder skipped: " + pathSafetyErr);
            return problems;
        }

        Path downloadLogPath = rootPath.resolve(DOWNLOADING_FOLDER).resolve(DownloadLog.LOG_FILE_NAME);
        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
        Collection<Path> brokenFilesList = new ArrayList<>();
        Collection<Path> tempFilesList = new ArrayList<>();
        Collection<Path> outdatedFilesList = new ArrayList<>();
        Collection<Path> archivesList = new ArrayList<>();
        try {
            Files.walkFileTree(rootPath, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    // 0. ignore download log file (stays open during download finish and can't be deleted, see #16966)
                    if (file.equals(downloadLogPath)) {
                        return FileVisitResult.CONTINUE;
                    }
                    // 0b. ignore active storage staging files (managed by ImageStorage, never stray leftovers)
                    if (activeStorage.isActiveStagingPath(file)) {
                        return FileVisitResult.CONTINUE;
                    }

                    String lowerName = file.getFileName().toString().toLowerCase(Locale.ENGLISH);

                    // 1. temp files delete without warning
                    if (lowerName.endsWith(".tmp")) {
                        tempFilesList.add(file);
                        return FileVisitResult.CONTINUE;
                    }

                    // 2. outdated files delete without warning
                    if (lowerName.endsWith(".thumb.zip")) {
                        outdatedFilesList.add(file);
                        return FileVisitResult.CONTINUE;
                    }

                    // 3. broken files (need zero size files): delete with warning
                    if (attrs.size() == 0) {
                        brokenFilesList.add(file);
                        return FileVisitResult.CONTINUE;
                    }

                    // 4. card archives must be readable (checks later; ignore non-set/utility archives such as symbols.zip)
                    if (rootPath.equals(file.getParent())
                            && ImageStorage.isCardContainerZipFileName(file.getFileName().toString(), knownKeys)) {
                        archivesList.add(file);
                    }

                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            LOGGER.error("Can't load files list from images folder: " + rootPath.toAbsolutePath().toString(), e);
        }

        // temp and outdated files must be deleted without errors
        Collection<Path> list = new ArrayList<>();
        list.addAll(tempFilesList);
        list.addAll(outdatedFilesList);
        for (Path path : list) {
            try {
                Files.delete(path);
                problems.add("deleted temp or outdated file: " + path);
            } catch (Throwable e) {
                // ignore any error (e.g. it opened by xmage app)
            }
        }

        // broken files must be informed
        if (!brokenFilesList.isEmpty()) {
            LOGGER.warn("Images: found " + brokenFilesList.size() + " broken files. Trying to fix it...");
            int loggedDeleted = 0;
            for (Path brokenFile : brokenFilesList) {
                try {
                    Files.delete(brokenFile);
                    problems.add("deleted broken file: " + brokenFile);
                    if (loggedDeleted < MAX_LOGGED_BROKEN_FILES) {
                        LOGGER.warn("Images check: deleted broken file: " + brokenFile.toAbsolutePath());
                    }
                    loggedDeleted++;
                } catch (Throwable e) {
                    // stop clean on any error
                    LOGGER.error("Images check: ERROR, can't delete broken file: " + brokenFile.toAbsolutePath(), e);
                    problems.add("can't delete broken file: " + brokenFile + " - " + e.getMessage());
                    break;
                }
            }
            if (loggedDeleted > MAX_LOGGED_BROKEN_FILES) {
                LOGGER.warn("Images check: ... and " + (loggedDeleted - MAX_LOGGED_BROKEN_FILES) + " more broken files deleted");
            }
        }

        // broken archives must be deleted (fast check of the zip structure only, not the images data):
        // a download can't save anything to a broken archive, so a user re-downloads the whole set to a new file
        for (Path archive : archivesList) {
            try (ZipFile zip = new ZipFile(archive.toFile())) {
                zip.stream().count(); // read all entries info
            } catch (ZipException e) {
                LOGGER.error("Images check: found broken archive, deleting it (re-run images download to restore): " + archive + " - " + e.getMessage());
                try {
                    Files.delete(archive);
                    problems.add("deleted broken archive: " + archive + " - " + e.getMessage());
                } catch (Throwable e2) {
                    LOGGER.error("Images check: ERROR, can't delete broken archive: " + archive.toAbsolutePath(), e2);
                    problems.add("can't delete broken archive: " + archive + " - " + e2.getMessage());
                }
            } catch (IOException e) {
                // Do NOT delete a healthy archive that is currently locked/open in another program (e.g. 7-Zip or Explorer on Windows)
                LOGGER.warn("Images check: archive is locked or unreadable (may be open in another program), skipping: "
                        + archive.toAbsolutePath() + " - " + e.getMessage());
                problems.add("locked or unreadable archive (close other programs and retry): " + archive + " - " + e.getMessage());
            } catch (Throwable e) {
                LOGGER.error("Images check: ERROR verifying archive: " + archive.toAbsolutePath() + " - " + e.getMessage(), e);
                problems.add("can't verify archive: " + archive + " - " + e.getMessage());
            }
        }

        ImageStorageManager.invalidateActiveIndex();
        return problems;
    }
}
