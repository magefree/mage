package org.mage.plugins.card.images.storage;

import mage.cards.repository.ExpansionRepository;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.utils.CardImageUtils;

import java.awt.image.BufferedImage;
import java.io.Closeable;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Images: base contract for instance-based card and token image storages
 * <p>
 * Decouples image reads, writes, scans, and migrations from static preferences and TrueVFS paths.
 * <p>
 * Capabilities:
 * - indexed existence, format lookup, and byte/image reading with corrupt-format fallback (WEBP -> JPG -> PNG)
 * - safe format replacement on write (removes old formats only after writing new bytes)
 * - container listing, fast summary scanning, index invalidation, and per-set flushing
 * - reuses CardImageUtils naming and writability rules as a single source of truth
 *
 * @author JayDi85
 */
public interface ImageStorage extends Closeable {

    String TOKENS_CONTAINER_KEY = "TOK";

    Pattern CARD_CONTAINER_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{2,8}$");

    Set<String> UTILITY_FOLDER_NAMES = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            CardImageUtils.DOWNLOADING_FOLDER,
            "symbols",
            "sets",
            "default",
            "face",
            "temp"
    )));

    /**
     * Images: decoded card image paired with the format and resolved path that succeeded
     */
    final class LoadedImage {
        private final BufferedImage image;
        private final ImageFormat format;
        private final String resolvedPath;

        public LoadedImage(BufferedImage image, ImageFormat format, String resolvedPath) {
            if (image == null || format == null) {
                throw new IllegalArgumentException("Loaded image and format must not be null");
            }
            this.image = image;
            this.format = format;
            this.resolvedPath = resolvedPath;
        }

        public BufferedImage getImage() {
            return image;
        }

        public ImageFormat getFormat() {
            return format;
        }

        public String getResolvedPath() {
            return resolvedPath;
        }
    }

    ImageStorageType getType();

    Path getRootPath();

    /**
     * True when individual card writes are cheap without per-set batching (e.g. FolderImageStorage).
     */
    boolean supportsIncrementalWrites();

    /**
     * True when writes are staged and must be flushed per set or on completion (e.g. ZipImageStorage).
     */
    boolean requiresBatchFlush();

    default boolean isReadOnly() {
        return false;
    }

    /**
     * Canonical path string for saving or displaying a card/token image in the given format.
     */
    String resolveCardPath(CardDownloadData card, ImageFormat format);

    /**
     * Path string of the highest-priority existing non-zero image for the card, or null if absent.
     */
    String resolveExistingPath(CardDownloadData card);

    /**
     * Path string of the existing non-zero image in the requested format, or null if absent.
     */
    String resolveExistingPath(CardDownloadData card, ImageFormat format);

    /**
     * Fast indexed check for whether at least one non-zero image exists for the card.
     */
    boolean exists(CardDownloadData card);

    /**
     * Highest-priority existing non-zero format (WEBP -> JPG -> PNG), or null if absent.
     */
    ImageFormat findExistingFormat(CardDownloadData card);

    /**
     * All existing non-zero formats for the card in load preference order.
     */
    List<ImageFormat> findAllExistingFormats(CardDownloadData card);

    /**
     * Byte size of the highest-priority existing non-zero entry, or -1 if absent.
     */
    long getEntrySize(CardDownloadData card);

    /**
     * Read raw bytes of the highest-priority existing non-zero image, or null if absent.
     */
    byte[] readBytes(CardDownloadData card) throws IOException;

    /**
     * Read raw bytes of the existing non-zero image in the requested format, or null if absent.
     */
    byte[] readBytes(CardDownloadData card, ImageFormat format) throws IOException;

    /**
     * Load and decode the card image, trying formats in preference order (WEBP -> JPG -> PNG).
     * If a higher-priority file (e.g. .webp) exists but is corrupt or undecodable, falls back to
     * the next available format (e.g. .jpg) instead of failing permanently.
     */
    default LoadedImage readImage(CardDownloadData card) {
        if (card == null) {
            return null;
        }
        for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
            try {
                byte[] bytes = readBytes(card, format);
                if (bytes == null || bytes.length == 0) {
                    continue;
                }
                BufferedImage image = ImageFormat.decode(bytes);
                String resolvedPath = resolveExistingPath(card, format);
                return new LoadedImage(image, format, resolvedPath != null ? resolvedPath : resolveCardPath(card, format));
            } catch (IOException e) {
                Logger.getLogger(getClass()).warn("Can't read image data (" + format
                        + "), trying next format if available: " + resolveCardPath(card, format)
                        + " - " + e.getMessage());
            }
        }
        return null;
    }

    /**
     * Save image bytes under the specified format, removing any other-format copies of the same card
     * only after the new data has been written safely.
     */
    void write(CardDownloadData card, byte[] data, ImageFormat format) throws IOException;

    /**
     * Delete all format copies of the card from this storage.
     *
     * @return true if at least one file/entry was removed
     */
    boolean delete(CardDownloadData card) throws IOException;

    /**
     * Delete only the specified format copy of the card from this storage.
     *
     * @return true if a matching file/entry was removed
     */
    boolean delete(CardDownloadData card, ImageFormat format) throws IOException;

    /**
     * List container keys currently present on disk (set codes plus TOK when present).
     */
    Set<String> listContainerKeys() throws IOException;

    /**
     * Check whether the storage root is writable (delegates to CardImageUtils.checkImagesFolderWritable).
     *
     * @return null if writable, or a user-facing error message if not writable
     */
    default String checkWritable() {
        return CardImageUtils.checkImagesFolderWritable(getRootPath());
    }

    /**
     * Fast, non-decoding summary scan of the storage directory.
     */
    ImageStorageScanResult scanSummary();

    /**
     * Clear all cached directory or archive indexes so subsequent lookups re-read disk state.
     */
    void invalidateIndex();

    /**
     * Clear cached index for one container key (set code or TOK).
     */
    void invalidateContainerIndex(String containerKey);

    /**
     * Commit pending staged changes for one container (set code or TOK). No-op for folder storage.
     */
    void flushSet(String containerKey) throws IOException;

    /**
     * Commit all pending staged changes across all containers. No-op for folder storage.
     */
    void flush() throws IOException;

    /**
     * Discard uncommitted staged changes for one container (e.g. after a final flush failed because
     * the target archive is locked by another program) so subsequent reads and missing scans stay consistent.
     */
    default void discardPendingSet(String containerKey) {
        // no-op for storages without staged writes
    }

    /**
     * Discard all uncommitted staged changes across all containers.
     */
    default void discardPending() {
        // no-op for storages without staged writes
    }

    /**
     * True when the given path belongs to this storage's live staging directory and must not be
     * deleted by stray temp-file cleanup.
     */
    default boolean isActiveStagingPath(Path path) {
        return false;
    }

    @Override
    void close() throws IOException;

    /**
     * Atomically replace target with source, retrying briefly on transient Windows file locks
     * (e.g. Explorer thumbnail preview or antivirus scan holding a file for tens of milliseconds).
     */
    static void moveReplacingWithRetry(Path source, Path target) throws IOException {
        final int[] retryDelaysMs = {50, 150, 300};
        for (int attempt = 0; ; attempt++) {
            try {
                try {
                    Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
                }
                return;
            } catch (IOException e) {
                if (attempt >= retryDelaysMs.length || !isTransientFileLockError(e)) {
                    throw e;
                }
                try {
                    Thread.sleep(retryDelaysMs[attempt]);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    /**
     * Returns true for OS file-lock / sharing-violation errors (Windows throws plain FileSystemException
     * for ERROR_SHARING_VIOLATION and AccessDeniedException for ERROR_ACCESS_DENIED).
     */
    static boolean isTransientFileLockError(IOException e) {
        if (e == null) {
            return false;
        }
        return e instanceof AccessDeniedException || e.getClass() == FileSystemException.class;
    }

    static boolean isUtilityFolderName(String folderName) {
        if (folderName == null || folderName.isEmpty()) {
            return true;
        }
        return UTILITY_FOLDER_NAMES.contains(folderName.toLowerCase(Locale.ENGLISH));
    }

    /**
     * Load uppercase on-disk container keys (TOK + known expansion set codes mapped through fixSetNameForWindows).
     * Returns an empty set when the local expansion repository has not been populated yet (e.g. early startup or tests).
     */
    static Set<String> loadKnownSetContainerKeys() {
        List<String> setCodes = ExpansionRepository.instance.getSetCodes();
        if (setCodes == null || setCodes.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> keys = new LinkedHashSet<>(setCodes.size() + 1);
        keys.add(TOKENS_CONTAINER_KEY);
        for (String code : setCodes) {
            if (code != null && !code.trim().isEmpty()) {
                keys.add(CardImageUtils.fixSetNameForWindows(code.trim().toUpperCase(Locale.ENGLISH)));
            }
        }
        return keys;
    }

    /**
     * Check whether a top-level container name (folder name or ZIP stem) represents an XMage card set or TOK container.
     */
    static boolean isCardContainerName(String name) {
        return isCardContainerName(name, loadKnownSetContainerKeys());
    }

    static boolean isCardContainerName(String name, Set<String> knownSetKeys) {
        if (name == null || name.isEmpty() || isUtilityFolderName(name)) {
            return false;
        }
        if (TOKENS_CONTAINER_KEY.equalsIgnoreCase(name)) {
            return true;
        }
        if (knownSetKeys != null && !knownSetKeys.isEmpty()) {
            return knownSetKeys.contains(name.toUpperCase(Locale.ENGLISH));
        }
        return CARD_CONTAINER_NAME_PATTERN.matcher(name).matches();
    }

    /**
     * Check whether a top-level file name is an XMage card set or token ZIP archive (excludes utility/foreign/thumb ZIPs).
     */
    static boolean isCardContainerZipFileName(String fileName) {
        return isCardContainerZipFileName(fileName, loadKnownSetContainerKeys());
    }

    static boolean isCardContainerZipFileName(String fileName, Set<String> knownSetKeys) {
        if (fileName == null || fileName.isEmpty()) {
            return false;
        }
        String lower = fileName.toLowerCase(Locale.ENGLISH);
        if (!lower.endsWith(".zip") || lower.endsWith(".thumb.zip")) {
            return false;
        }
        String stem = fileName.substring(0, fileName.length() - 4);
        return isCardContainerName(stem, knownSetKeys);
    }

    static String getNormalizedSetDir(CardDownloadData card) {
        if (card == null || card.getSet() == null || card.getSet().trim().isEmpty()) {
            throw new IllegalArgumentException("Card " + (card == null ? "null" : card.getName()) + " has empty set");
        }
        return CardImageUtils.fixSetNameForWindows(card.getSet().trim().toUpperCase(Locale.ENGLISH));
    }

    static String getContainerKey(CardDownloadData card) {
        if (card == null) {
            throw new IllegalArgumentException("Card must not be null");
        }
        return card.isToken() ? TOKENS_CONTAINER_KEY : getNormalizedSetDir(card);
    }

    static String stripKnownImageExtension(String pathOrName) {
        if (pathOrName == null || pathOrName.isEmpty()) {
            return null;
        }
        String lower = pathOrName.toLowerCase(Locale.ENGLISH);
        for (ImageFormat format : ImageFormat.values()) {
            for (String ext : format.getMatchedExtensions()) {
                if (lower.endsWith(ext)) {
                    return pathOrName.substring(0, pathOrName.length() - ext.length());
                }
            }
        }
        return null;
    }
}
