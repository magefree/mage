package org.mage.plugins.card.images;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.storage.ImageStorage;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Images: fool-proof safety guard preventing collection operations from targeting system, root, or foreign folders
 * <p>
 * Protects users against accidentally pointing XMage's image collection at:
 * - drive or filesystem roots (C:\, D:\, /)
 * - OS user home directory or direct personal folders (Desktop, Documents, Downloads, Pictures, OneDrive, etc.)
 * - OS / program directories (Program Files, Windows, /usr, /etc, /Applications, etc.)
 * - foreign non-empty directories holding executables, documents, source projects, or XMage's own install files
 * <p>
 * Target vs source distinction:
 * - target validation strictly blocks Program Files and OS system trees
 * - source / cleanup validation still allows moving OUT of legacy Program Files\XMage\plugins\images while
 *   blocking system roots and foreign directories
 * <p>
 * XMage installation auto-resolution:
 * - when a user picks an XMage root directory instead of its inner images directory (launcher root, extracted
 *   xmage/, mage-client/, plugins/, or ~/xmage/), standard nested XMage subpaths are checked automatically
 *   and the first valid nested images directory is selected
 *
 * @author JayDi85
 */
public final class ImageCollectionPathGuard {

    private static final Logger LOGGER = Logger.getLogger(ImageCollectionPathGuard.class);

    private static final int MAX_ROOT_ENTRIES_TO_INSPECT = 64;
    private static final int MAX_SUBDIR_ENTRIES_TO_INSPECT = 24;
    private static final Pattern SET_CODE_ZIP_PATTERN = Pattern.compile("^[A-Za-z0-9_]{2,8}$");

    private static final String[][] NESTED_XMAGE_IMAGE_SUBPATHS = {
            {ImageStorageConfig.IMAGES_DIR_NAME},
            {"plugins", ImageStorageConfig.IMAGES_DIR_NAME},
            {"mage-client", "plugins", ImageStorageConfig.IMAGES_DIR_NAME},
            {ImageStorageConfig.USER_DATA_DIR_NAME, "mage-client", "plugins", ImageStorageConfig.IMAGES_DIR_NAME}
    };

    private static final Set<String> OS_JUNK_FILES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            ".ds_store",
            "thumbs.db",
            "desktop.ini"
    )));

    private static final Set<String> DIRECT_USER_PERSONAL_DIRS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "desktop",
            "documents",
            "my documents",
            "downloads",
            "pictures",
            "my pictures",
            "music",
            "my music",
            "videos",
            "my videos",
            "appdata",
            "application data",
            "library",
            "onedrive",
            "dropbox",
            "google drive",
            "icloud drive",
            "public",
            "favorites",
            "contacts",
            "links",
            "saved games",
            "searches"
    )));

    private static final Set<String> WINDOWS_SYSTEM_SEGMENTS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "program files",
            "program files (x86)",
            "programdata",
            "$recycle.bin",
            "system volume information"
    )));

    private static final Set<String> WINDOWS_ROOT_ONLY_SYSTEM_SEGMENTS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "windows",
            "recovery",
            "perflogs",
            "msocache"
    )));

    private static final Set<String> UNIX_ROOT_SYSTEM_SEGMENTS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "bin",
            "sbin",
            "usr",
            "etc",
            "var",
            "lib",
            "lib64",
            "boot",
            "dev",
            "proc",
            "sys",
            "root",
            "run",
            "system",
            "library",
            "applications",
            "cores",
            "private"
    )));

    private static final Set<String> FOREIGN_DIRECTORY_NAMES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            ".git",
            ".svn",
            ".hg",
            ".idea",
            ".vscode",
            "node_modules",
            "__pycache__",
            "venv",
            ".venv",
            "src",
            "target",
            "build",
            "dist",
            "bin",
            "lib",
            "plugins",
            "config",
            "db",
            "logs",
            "jre",
            "jdk",
            "windows",
            "system32",
            "syswow64",
            "program files",
            "program files (x86)",
            "users",
            "desktop",
            "documents",
            "downloads",
            "appdata"
    )));

    private static final Set<String> FOREIGN_FILE_EXTENSIONS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            ".exe", ".dll", ".sys", ".msi", ".bat", ".cmd", ".ps1", ".sh",
            ".app", ".dmg", ".pkg", ".deb", ".rpm",
            ".jar", ".war", ".class", ".java", ".py", ".js", ".ts", ".c", ".cpp", ".h", ".cs", ".go", ".rs",
            ".html", ".htm", ".css", ".xml", ".json", ".yml", ".yaml", ".properties", ".ini", ".cfg", ".conf",
            ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".odt", ".rtf", ".csv",
            ".mp3", ".wav", ".flac", ".ogg", ".mp4", ".mkv", ".avi", ".mov", ".wmv",
            ".iso", ".rar", ".7z", ".tar", ".gz", ".bz2", ".xz",
            ".db", ".sqlite", ".mdb", ".psd", ".ai", ".indd", ".lnk", ".url", ".dck"
    )));

    private ImageCollectionPathGuard() {
    }

    /**
     * Validate a folder chosen as the TARGET for storing, switching, moving, copying, or converting a collection.
     *
     * @return null if safe, or a clear user-facing error message explaining why the folder is rejected
     */
    public static String validateTargetCollectionPath(Path targetDir) {
        return validateTargetCollectionPath(targetDir, resolveSystemUserHome());
    }

    public static String validateTargetCollectionPath(Path targetDir, Path userHome) {
        if (targetDir == null) {
            return "Image collection folder path must not be empty";
        }
        Path norm = targetDir.toAbsolutePath().normalize();
        String baseErr = validateCommonForbiddenRoots(norm, userHome);
        if (baseErr != null) {
            return baseErr;
        }
        if (isInsideSystemDirectory(norm)) {
            return "Cannot store the image collection inside a system or Program Files directory (" + norm
                    + "). Pick a dedicated user folder instead.";
        }
        return inspectForeignContent(norm);
    }

    /**
     * Validate a folder used as an existing SOURCE collection (allows moving OUT of legacy Program Files\XMage\plugins\images
     * while still blocking drive roots, user home, direct personal folders, OS roots, and foreign folders).
     */
    public static String validateSourceCollectionPath(Path sourceDir) {
        return validateSourceCollectionPath(sourceDir, resolveSystemUserHome());
    }

    public static String validateSourceCollectionPath(Path sourceDir, Path userHome) {
        if (sourceDir == null) {
            return "Image collection folder path must not be empty";
        }
        Path norm = sourceDir.toAbsolutePath().normalize();
        String baseErr = validateCommonForbiddenRoots(norm, userHome);
        if (baseErr != null) {
            return baseErr;
        }
        if (isSystemDirectoryRoot(norm)) {
            return "Refusing to access system directory (" + norm + ") as an image collection folder.";
        }
        return inspectForeignContent(norm);
    }

    /**
     * Validate that recursive cleanup (CardImageUtils.checkAndFixImageFiles, CleanTempFilesPlanTask,
     * DeleteBrokenFilesPlanTask) is safe to run inside rootDir.
     */
    public static String validateSafeForCleanup(Path rootDir) {
        return validateSourceCollectionPath(rootDir, resolveSystemUserHome());
    }

    public static String validateSafeForCleanup(Path rootDir, Path userHome) {
        return validateSourceCollectionPath(rootDir, userHome);
    }

    /**
     * Resolve a user-picked folder to an existing nested XMage images folder when the picked folder itself
     * fails target validation (for example, when the user selects an XMage launcher directory, extracted
     * xmage/, mage-client/, plugins/, or ~/xmage/ instead of the inner images folder).
     * <p>
     * Already-valid target folders, drive roots, user home, and folders with no valid nested XMage images
     * directory are returned untouched.
     */
    public static Path resolveExistingCollectionTargetPath(Path chosenDir) {
        return resolveExistingCollectionTargetPath(chosenDir, resolveSystemUserHome());
    }

    public static Path resolveExistingCollectionTargetPath(Path chosenDir, Path userHome) {
        return resolveNestedCollectionPath(chosenDir, userHome, false);
    }

    /**
     * Resolve a user-picked existing source folder (for example, in Merge / Copy existing collection) to a
     * nested XMage images folder when the picked folder is an XMage installation root (including legacy
     * Program Files installations so users can copy/merge collections out of them).
     */
    public static Path resolveExistingCollectionSourcePath(Path chosenDir) {
        return resolveExistingCollectionSourcePath(chosenDir, resolveSystemUserHome());
    }

    public static Path resolveExistingCollectionSourcePath(Path chosenDir, Path userHome) {
        return resolveNestedCollectionPath(chosenDir, userHome, true);
    }

    private static Path resolveNestedCollectionPath(Path chosenDir, Path userHome, boolean allowSourceSystemSubtree) {
        if (chosenDir == null) {
            return null;
        }
        Path norm = chosenDir.toAbsolutePath().normalize();
        if (!Files.isDirectory(norm)) {
            return norm;
        }
        String directErr = allowSourceSystemSubtree
                ? validateSourceCollectionPath(norm, userHome)
                : validateTargetCollectionPath(norm, userHome);
        if (directErr == null) {
            if (!allowSourceSystemSubtree || ImageStorageConfig.probeImagesDir(norm).hasCardCollection()) {
                return norm;
            }
            Path nestedWithCards = findValidNestedImagesPath(norm, userHome, true, true);
            if (nestedWithCards != null) {
                LOGGER.info("Images: auto-resolved XMage images folder " + norm + " -> " + nestedWithCards);
                return nestedWithCards;
            }
            return norm;
        }
        if (isForbiddenAutoResolveOrigin(norm, userHome)) {
            return norm;
        }
        Path resolved = findValidNestedImagesPath(norm, userHome, allowSourceSystemSubtree, true);
        if (resolved == null) {
            resolved = findValidNestedImagesPath(norm, userHome, allowSourceSystemSubtree, false);
        }
        if (resolved != null) {
            LOGGER.info("Images: auto-resolved XMage images folder " + norm + " -> " + resolved);
            return resolved;
        }
        return norm;
    }

    private static boolean isForbiddenAutoResolveOrigin(Path norm, Path userHome) {
        if (norm.getParent() == null) {
            return true;
        }
        if (userHome != null && norm.equals(userHome.toAbsolutePath().normalize())) {
            return true;
        }
        return false;
    }

    private static Path findValidNestedImagesPath(Path baseDir, Path userHome,
                                                  boolean allowSourceSystemSubtree,
                                                  boolean requireCardCollection) {
        for (String[] segments : NESTED_XMAGE_IMAGE_SUBPATHS) {
            Path candidate = baseDir;
            for (String segment : segments) {
                candidate = candidate.resolve(segment);
            }
            if (!Files.isDirectory(candidate)) {
                continue;
            }
            String err = allowSourceSystemSubtree
                    ? validateSourceCollectionPath(candidate, userHome)
                    : validateTargetCollectionPath(candidate, userHome);
            if (err != null) {
                continue;
            }
            boolean hasCards = ImageStorageConfig.probeImagesDir(candidate).hasCardCollection();
            if (requireCardCollection) {
                if (hasCards) {
                    return candidate.toAbsolutePath().normalize();
                }
            } else if (segments.length > 1 || hasCards || isEmptyBareImagesCandidateAllowed(baseDir, candidate)) {
                return candidate.toAbsolutePath().normalize();
            }
        }
        return null;
    }

    private static boolean isEmptyBareImagesCandidateAllowed(Path baseDir, Path imagesCandidate) {
        Path baseNamePath = baseDir.getFileName();
        String baseLower = baseNamePath != null ? baseNamePath.toString().toLowerCase(Locale.ENGLISH) : "";
        if (ImageStorageConfig.USER_DATA_DIR_NAME.equals(baseLower) || "plugins".equals(baseLower)) {
            return true;
        }
        if (Files.isRegularFile(baseDir.resolve(ImageStorageConfig.CONFIG_DIR_NAME)
                .resolve(ImageStorageConfig.IMAGES_CONFIG_FILE_NAME))) {
            return true;
        }
        for (String utilityFolder : ImageStorage.UTILITY_FOLDER_NAMES) {
            if (Files.isDirectory(imagesCandidate.resolve(utilityFolder))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check whether a file name is harmless OS metadata (such as .DS_Store, Thumbs.db, or desktop.ini).
     */
    public static boolean isOsJunkFileName(String fileName) {
        return fileName != null && OS_JUNK_FILES.contains(fileName.toLowerCase(Locale.ENGLISH));
    }

    /**
     * Check whether a top-level ZIP file name looks like an XMage set or token archive (e.g. SLD.zip, TOK.zip, M21.thumb.zip).
     */
    public static boolean isLikelySetZipFileName(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return false;
        }
        String lower = fileName.toLowerCase(Locale.ENGLISH);
        if (lower.endsWith(".thumb.zip")) {
            String stem = fileName.substring(0, fileName.length() - ".thumb.zip".length());
            return !ImageStorage.isUtilityFolderName(stem) && SET_CODE_ZIP_PATTERN.matcher(stem).matches();
        }
        return ImageStorage.isCardContainerZipFileName(fileName);
    }

    /**
     * Check whether a top-level subdirectory inside an image collection looks like an actual set or token image folder
     * rather than an unrelated user directory.
     */
    public static boolean isRecognizedCollectionSetDir(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
            return false;
        }
        Path fileNamePath = dir.getFileName();
        if (fileNamePath == null) {
            return false;
        }
        String name = fileNamePath.toString();
        String lower = name.toLowerCase(Locale.ENGLISH);
        if (!ImageStorage.isCardContainerName(name) || FOREIGN_DIRECTORY_NAMES.contains(lower)) {
            return false;
        }
        if (ImageStorage.TOKENS_CONTAINER_KEY.equalsIgnoreCase(name)) {
            return true;
        }
        return containsCardImageFiles(dir, false);
    }

    private static String validateCommonForbiddenRoots(Path norm, Path userHome) {
        if (norm.getParent() == null) {
            return "Cannot use a drive or filesystem root (" + norm
                    + ") as an image collection folder. Create a dedicated subfolder (for example, xmage"
                    + File.separator + "images).";
        }
        if (userHome != null) {
            Path normHome = userHome.toAbsolutePath().normalize();
            if (norm.equals(normHome)) {
                return "Cannot use your user home directory (" + norm
                        + ") directly as an image collection folder. Use a dedicated subfolder such as xmage"
                        + File.separator + "images.";
            }
            Path parent = norm.getParent();
            Path fileName = norm.getFileName();
            if (parent != null && parent.equals(normHome) && fileName != null) {
                String lower = fileName.toString().toLowerCase(Locale.ENGLISH);
                if (DIRECT_USER_PERSONAL_DIRS.contains(lower)) {
                    return "Cannot use your personal '" + fileName + "' folder directly as an image collection folder. "
                            + "Create a dedicated subfolder (for example, " + norm.resolve("xmage-images") + ").";
                }
            }
        }
        return null;
    }

    private static boolean isInsideSystemDirectory(Path norm) {
        if (norm.getNameCount() == 0) {
            return true;
        }
        String firstLower = norm.getName(0).toString().toLowerCase(Locale.ENGLISH);
        if (WINDOWS_ROOT_ONLY_SYSTEM_SEGMENTS.contains(firstLower)) {
            return true;
        }
        Path root = norm.getRoot();
        if (root != null && File.separator.equals(root.toString()) && UNIX_ROOT_SYSTEM_SEGMENTS.contains(firstLower)) {
            return true;
        }
        for (Path segment : norm) {
            String lower = segment.toString().toLowerCase(Locale.ENGLISH);
            if (WINDOWS_SYSTEM_SEGMENTS.contains(lower)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSystemDirectoryRoot(Path norm) {
        if (norm.getNameCount() == 0) {
            return true;
        }
        Path fileName = norm.getFileName();
        String lastLower = fileName != null ? fileName.toString().toLowerCase(Locale.ENGLISH) : "";
        if (WINDOWS_SYSTEM_SEGMENTS.contains(lastLower)
                || WINDOWS_ROOT_ONLY_SYSTEM_SEGMENTS.contains(lastLower)
                || "system32".equals(lastLower)
                || "syswow64".equals(lastLower)) {
            return true;
        }
        Path root = norm.getRoot();
        if (root != null && File.separator.equals(root.toString()) && norm.getNameCount() == 1) {
            String firstLower = norm.getName(0).toString().toLowerCase(Locale.ENGLISH);
            return UNIX_ROOT_SYSTEM_SEGMENTS.contains(firstLower);
        }
        return false;
    }

    private static String inspectForeignContent(Path dir) {
        if (!Files.isDirectory(dir)) {
            return null;
        }
        int inspected = 0;
        int xmageIndicators = 0;
        int unknownEntries = 0;
        String sampleForeign = null;
        String sampleUnknown = null;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path child : stream) {
                if (inspected >= MAX_ROOT_ENTRIES_TO_INSPECT) {
                    break;
                }
                Path namePath = child.getFileName();
                if (namePath == null) {
                    continue;
                }
                String name = namePath.toString();
                String lower = name.toLowerCase(Locale.ENGLISH);
                if (OS_JUNK_FILES.contains(lower)) {
                    continue;
                }
                inspected++;

                if (Files.isDirectory(child)) {
                    if (ImageStorage.isUtilityFolderName(name) || ImageStorage.TOKENS_CONTAINER_KEY.equalsIgnoreCase(name)) {
                        xmageIndicators++;
                    } else if (FOREIGN_DIRECTORY_NAMES.contains(lower)) {
                        sampleForeign = name;
                        break;
                    } else {
                        SubdirInspection sub = inspectSubdirectory(child);
                        if (sub == SubdirInspection.FOREIGN) {
                            sampleForeign = name;
                            break;
                        } else if (sub == SubdirInspection.XMAGE_SET) {
                            xmageIndicators++;
                        } else {
                            unknownEntries++;
                            if (sampleUnknown == null) {
                                sampleUnknown = name;
                            }
                        }
                    }
                } else {
                    if (lower.endsWith(".tmp")) {
                        continue;
                    }
                    if (isLikelySetZipFileName(name)) {
                        xmageIndicators++;
                    } else if (hasForeignExtension(lower)) {
                        sampleForeign = name;
                        break;
                    } else {
                        unknownEntries++;
                        if (sampleUnknown == null) {
                            sampleUnknown = name;
                        }
                    }
                }
            }
        } catch (IOException ignored) {
            // Unreadable directories are handled by writability / I/O checks
            return null;
        }

        if (sampleForeign != null) {
            return "Folder appears to contain non-image or program files (for example: '" + sampleForeign
                    + "'). Pick an empty folder or a dedicated XMage images folder.";
        }
        if (xmageIndicators == 0 && unknownEntries > 0) {
            return "Folder is not empty and does not look like an XMage image collection (found: '" + sampleUnknown
                    + "'). Pick an empty folder or create a dedicated 'images' subfolder.";
        }
        if (unknownEntries >= 3 && unknownEntries > xmageIndicators) {
            return "Folder contains mostly unrelated files or folders (for example: '" + sampleUnknown
                    + "'). Pick an empty folder or a dedicated XMage images folder.";
        }
        return null;
    }

    private enum SubdirInspection {
        XMAGE_SET,
        FOREIGN,
        UNKNOWN
    }

    private static SubdirInspection inspectSubdirectory(Path subDir) {
        int inspected = 0;
        boolean foundFullCardImage = false;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(subDir)) {
            for (Path child : stream) {
                if (inspected >= MAX_SUBDIR_ENTRIES_TO_INSPECT) {
                    break;
                }
                Path namePath = child.getFileName();
                if (namePath == null) {
                    continue;
                }
                String name = namePath.toString();
                String lower = name.toLowerCase(Locale.ENGLISH);
                if (OS_JUNK_FILES.contains(lower)) {
                    continue;
                }
                inspected++;

                if (Files.isDirectory(child)) {
                    if (FOREIGN_DIRECTORY_NAMES.contains(lower)) {
                        return SubdirInspection.FOREIGN;
                    }
                } else {
                    if (hasForeignExtension(lower)) {
                        return SubdirInspection.FOREIGN;
                    }
                    if (ImageFormat.fromExtension(name) != null && lower.contains(".full.")) {
                        foundFullCardImage = true;
                    }
                }
            }
        } catch (IOException ignored) {
            return SubdirInspection.UNKNOWN;
        }
        return foundFullCardImage ? SubdirInspection.XMAGE_SET : SubdirInspection.UNKNOWN;
    }

    private static boolean containsCardImageFiles(Path dir, boolean requireFullMarker) {
        int inspected = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path child : stream) {
                if (inspected >= MAX_SUBDIR_ENTRIES_TO_INSPECT) {
                    break;
                }
                if (!Files.isRegularFile(child)) {
                    continue;
                }
                inspected++;
                String name = child.getFileName().toString();
                if (ImageFormat.fromExtension(name) != null) {
                    if (!requireFullMarker || name.toLowerCase(Locale.ENGLISH).contains(".full.")) {
                        return true;
                    }
                }
            }
        } catch (IOException ignored) {
            return false;
        }
        return false;
    }

    private static boolean hasForeignExtension(String lowerName) {
        int dot = lowerName.lastIndexOf('.');
        if (dot < 0) {
            return false;
        }
        return FOREIGN_FILE_EXTENSIONS.contains(lowerName.substring(dot));
    }

    private static Path resolveSystemUserHome() {
        String home = System.getProperty("user.home");
        if (home == null || home.trim().isEmpty()) {
            return null;
        }
        try {
            return Paths.get(home).toAbsolutePath().normalize();
        } catch (Exception e) {
            return null;
        }
    }
}
