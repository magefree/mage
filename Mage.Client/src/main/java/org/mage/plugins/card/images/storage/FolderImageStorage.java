package org.mage.plugins.card.images.storage;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.utils.CardImageUtils;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Images: works with an images collection stored in per-set folders
 * <p>
 * Card and token image storage backed by individual files inside per-set folders:
 * - <root>/<SET>/<Name>[.<collector>].full.<ext>
 * - <root>/TOK/<SET>/<Name>.full.<ext>
 * <p>
 * Support:
 * - per-directory mtime-validated indexes for fast existence/format checks
 * - case-insensitive file/folder matching across platforms (.JPG, .jpeg, .WEBP, .PNG)
 * - atomic writes via temp file + move before removing old format variants
 * - skipping zero-byte files on lookup while reporting them in scanSummary()
 *
 * @author JayDi85
 */
public class FolderImageStorage implements ImageStorage {

    private static final Logger LOGGER = Logger.getLogger(FolderImageStorage.class);

    private final Path rootPath;
    private volatile ConcurrentHashMap<String, DirIndex> dirIndexCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantReadWriteLock> dirLocks = new ConcurrentHashMap<>();
    private volatile ConcurrentHashMap<Path, ChildDirMap> childDirCache = new ConcurrentHashMap<>();

    public FolderImageStorage(Path rootPath) {
        if (rootPath == null) {
            throw new IllegalArgumentException("Storage root path must not be null");
        }
        this.rootPath = rootPath.toAbsolutePath().normalize();
    }

    @Override
    public ImageStorageType getType() {
        return ImageStorageType.FOLDER;
    }

    @Override
    public Path getRootPath() {
        return rootPath;
    }

    @Override
    public boolean supportsIncrementalWrites() {
        return true;
    }

    @Override
    public boolean requiresBatchFlush() {
        return false;
    }

    @Override
    public String resolveCardPath(CardDownloadData card, ImageFormat format) {
        if (card == null || format == null) {
            throw new IllegalArgumentException("Card and format must not be null");
        }
        Path dir = getCanonicalSetDir(card);
        String fileName = CardImageUtils.buildCardOrTokenFileNameWithoutExtension(card) + format.getExtension();
        return dir.resolve(fileName).toString();
    }

    @Override
    public String resolveExistingPath(CardDownloadData card) {
        if (card == null) {
            return null;
        }
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            DirIndex index = getOrLoadDirIndex(card);
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                FileEntry entry = findBestNonZeroEntry(index, card, format);
                if (entry != null) {
                    return entry.path.toString();
                }
            }
            return null;
        } finally {
            dirLock.readLock().unlock();
        }
    }

    @Override
    public String resolveExistingPath(CardDownloadData card, ImageFormat format) {
        if (card == null || format == null) {
            return null;
        }
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            FileEntry entry = findBestNonZeroEntry(getOrLoadDirIndex(card), card, format);
            return entry != null ? entry.path.toString() : null;
        } finally {
            dirLock.readLock().unlock();
        }
    }

    @Override
    public boolean exists(CardDownloadData card) {
        return findExistingFormat(card) != null;
    }

    @Override
    public ImageFormat findExistingFormat(CardDownloadData card) {
        if (card == null) {
            return null;
        }
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            DirIndex index = getOrLoadDirIndex(card);
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                if (findBestNonZeroEntry(index, card, format) != null) {
                    return format;
                }
            }
            return null;
        } finally {
            dirLock.readLock().unlock();
        }
    }

    @Override
    public List<ImageFormat> findAllExistingFormats(CardDownloadData card) {
        if (card == null) {
            return Collections.emptyList();
        }
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            DirIndex index = getOrLoadDirIndex(card);
            List<ImageFormat> found = new ArrayList<>();
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                if (findBestNonZeroEntry(index, card, format) != null) {
                    found.add(format);
                }
            }
            return found;
        } finally {
            dirLock.readLock().unlock();
        }
    }

    @Override
    public long getEntrySize(CardDownloadData card) {
        if (card == null) {
            return -1;
        }
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            DirIndex index = getOrLoadDirIndex(card);
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                FileEntry entry = findBestNonZeroEntry(index, card, format);
                if (entry != null) {
                    return entry.size;
                }
            }
            return -1;
        } finally {
            dirLock.readLock().unlock();
        }
    }

    @Override
    public byte[] readBytes(CardDownloadData card) throws IOException {
        if (card == null) {
            return null;
        }
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            DirIndex index = getOrLoadDirIndex(card);
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                FileEntry entry = findBestNonZeroEntry(index, card, format);
                if (entry == null) {
                    continue;
                }
                byte[] bytes = readEntryBytesQuietly(card, entry);
                if (bytes != null && bytes.length > 0) {
                    return bytes;
                }
            }
            return null;
        } finally {
            dirLock.readLock().unlock();
        }
    }

    @Override
    public byte[] readBytes(CardDownloadData card, ImageFormat format) throws IOException {
        if (card == null || format == null) {
            return null;
        }
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            FileEntry entry = findBestNonZeroEntry(getOrLoadDirIndex(card), card, format);
            if (entry == null) {
                return null;
            }
            return readEntryBytesQuietly(card, entry);
        } finally {
            dirLock.readLock().unlock();
        }
    }

    @Override
    public LoadedImage readImage(CardDownloadData card) {
        if (card == null) {
            return null;
        }
        // Read existing format candidates under one dirLock.readLock() so a concurrent write()
        // swapping .jpg <-> .webp cannot fall between format probes; decode images outside the lock.
        List<ReadCandidate> candidates = new ArrayList<>(2);
        ReentrantReadWriteLock dirLock = getDirLock(card);
        dirLock.readLock().lock();
        try {
            DirIndex index = getOrLoadDirIndex(card);
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                FileEntry entry = findBestNonZeroEntry(index, card, format);
                if (entry == null) {
                    continue;
                }
                try {
                    byte[] bytes = readEntryBytesQuietly(card, entry);
                    if (bytes != null && bytes.length > 0) {
                        candidates.add(new ReadCandidate(format, bytes, entry.path.toString()));
                    }
                } catch (IOException e) {
                    LOGGER.warn("Can't read image data (" + format
                            + "), trying next format if available: " + entry.path
                            + " - " + e.getMessage());
                }
            }
        } finally {
            dirLock.readLock().unlock();
        }

        for (ReadCandidate candidate : candidates) {
            try {
                BufferedImage image = ImageFormat.decode(candidate.bytes);
                return new LoadedImage(image, candidate.format, candidate.resolvedPath);
            } catch (IOException e) {
                LOGGER.warn("Can't read image data (" + candidate.format
                        + "), trying next format if available: " + candidate.resolvedPath
                        + " - " + e.getMessage());
            }
        }
        return null;
    }

    private byte[] readEntryBytesQuietly(CardDownloadData card, FileEntry entry) throws IOException {
        try {
            return Files.readAllBytes(entry.path);
        } catch (NoSuchFileException e) {
            dirIndexCache.remove(getDirCacheKey(card));
            return null;
        }
    }

    @Override
    public void write(CardDownloadData card, byte[] data, ImageFormat format) throws IOException {
        if (card == null || format == null) {
            throw new IllegalArgumentException("Card and format must not be null");
        }
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Image data must not be null or empty");
        }

        String dirKey = getDirCacheKey(card);
        ReentrantReadWriteLock dirLock = getDirLock(dirKey);

        // Prepare temp file outside writeLock so concurrent readers stay unblocked during disk write
        Path targetDir = resolveActualSetDir(card, true);
        Files.createDirectories(targetDir);
        String baseName = CardImageUtils.buildCardOrTokenFileNameWithoutExtension(card);
        String baseLower = baseName.toLowerCase(Locale.ENGLISH);
        Path targetFile = targetDir.resolve(baseName + format.getExtension());
        Path tempFile = Files.createTempFile(targetDir, ".xmage-img-", ".tmp");
        try {
            Files.write(tempFile, data);
        } catch (IOException e) {
            deleteQuietly(tempFile);
            throw e;
        }

        dirLock.writeLock().lock();
        try {
            // 1. Move temp file into place atomically before removing old formats
            try {
                ImageStorage.moveReplacingWithRetry(tempFile, targetFile);
            } catch (IOException e) {
                deleteQuietly(tempFile);
                throw e;
            }

            // 2. Delete any other-format copies or case/alias duplicates of the same card
            deleteOtherVariantsInDir(targetDir, baseLower, targetFile);

            // 3. Refresh index for this directory
            dirIndexCache.remove(dirKey);
            childDirCache.remove(targetDir.getParent());
            if (card.isToken()) {
                childDirCache.remove(rootPath);
            }
        } finally {
            dirLock.writeLock().unlock();
        }
    }

    @Override
    public boolean delete(CardDownloadData card) throws IOException {
        return deleteInternal(card, null);
    }

    @Override
    public boolean delete(CardDownloadData card, ImageFormat format) throws IOException {
        if (format == null) {
            throw new IllegalArgumentException("Format must not be null");
        }
        return deleteInternal(card, format);
    }

    private boolean deleteInternal(CardDownloadData card, ImageFormat onlyFormat) throws IOException {
        if (card == null) {
            return false;
        }
        String dirKey = getDirCacheKey(card);
        ReentrantReadWriteLock dirLock = getDirLock(dirKey);
        dirLock.writeLock().lock();
        try {
            Path dir = resolveActualSetDir(card, false);
            if (dir == null || !Files.isDirectory(dir)) {
                dirIndexCache.remove(dirKey);
                return false;
            }
            String baseLower = CardImageUtils.buildCardOrTokenFileNameWithoutExtension(card).toLowerCase(Locale.ENGLISH);
            boolean deletedAny = false;
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path file : stream) {
                    if (!Files.isRegularFile(file)) {
                        continue;
                    }
                    String fileName = file.getFileName().toString();
                    ImageFormat fmt = ImageFormat.fromExtension(fileName);
                    if (fmt == null) {
                        continue;
                    }
                    if (onlyFormat != null && fmt != onlyFormat) {
                        continue;
                    }
                    String stripped = ImageStorage.stripKnownImageExtension(fileName);
                    if (stripped != null && stripped.toLowerCase(Locale.ENGLISH).equals(baseLower)) {
                        if (Files.deleteIfExists(file)) {
                            deletedAny = true;
                        }
                    }
                }
            }
            if (deletedAny) {
                dirIndexCache.remove(dirKey);
            }
            return deletedAny;
        } finally {
            dirLock.writeLock().unlock();
        }
    }

    @Override
    public Set<String> listContainerKeys() throws IOException {
        if (!Files.isDirectory(rootPath)) {
            return Collections.emptySet();
        }
        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
        List<String> keys = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(rootPath)) {
            for (Path child : stream) {
                if (!Files.isDirectory(child)) {
                    continue;
                }
                String name = child.getFileName().toString();
                if (!ImageStorage.isCardContainerName(name, knownKeys)) {
                    continue;
                }
                keys.add(name);
            }
        }
        Collections.sort(keys, String.CASE_INSENSITIVE_ORDER);
        return new LinkedHashSet<>(keys);
    }

    @Override
    public ImageStorageScanResult scanSummary() {
        ImageStorageScanResult.Builder builder = ImageStorageScanResult.builder(rootPath, ImageStorageType.FOLDER);
        if (!Files.isDirectory(rootPath)) {
            return builder.rootExists(false).build();
        }
        builder.rootExists(true);

        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
        int setFolders = 0;
        int setZips = 0;
        List<Path> foldersToScan = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(rootPath)) {
            for (Path child : stream) {
                String name = child.getFileName().toString();
                if (Files.isDirectory(child)) {
                    if (ImageStorage.isCardContainerName(name, knownKeys)) {
                        setFolders++;
                        foldersToScan.add(child);
                    }
                } else if (Files.isRegularFile(child)) {
                    if (ImageStorage.isCardContainerZipFileName(name, knownKeys)) {
                        setZips++;
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Can't list root images folder for scan: " + rootPath + " - " + e.getMessage());
        }

        builder.setFoldersCount(setFolders);
        builder.setZipArchivesCount(setZips);

        for (Path folder : foldersToScan) {
            if (TOKENS_CONTAINER_KEY.equalsIgnoreCase(folder.getFileName().toString())) {
                scanTokenRootFolder(folder, builder);
            } else {
                scanSingleImageFolder(folder, builder);
            }
        }

        return builder.build();
    }

    private void scanTokenRootFolder(Path tokFolder, ImageStorageScanResult.Builder builder) {
        scanSingleImageFolder(tokFolder, builder);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(tokFolder)) {
            for (Path child : stream) {
                if (Files.isDirectory(child)) {
                    scanSingleImageFolder(child, builder);
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Can't list TOK folder for scan: " + tokFolder + " - " + e.getMessage());
        }
    }

    private void scanSingleImageFolder(Path folder, ImageStorageScanResult.Builder builder) {
        Map<String, List<Path>> nonZeroByBase = new HashMap<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path file : stream) {
                BasicFileAttributes attrs;
                try {
                    attrs = Files.readAttributes(file, BasicFileAttributes.class);
                } catch (IOException e) {
                    continue;
                }
                if (!attrs.isRegularFile()) {
                    continue;
                }
                String fileName = file.getFileName().toString();
                ImageFormat format = ImageFormat.fromExtension(fileName);
                if (format == null) {
                    continue;
                }
                long size = attrs.size();
                if (size == 0) {
                    builder.addZeroByteEntry(file.toString());
                    continue;
                }
                builder.addImage(format, size);
                String stripped = ImageStorage.stripKnownImageExtension(fileName);
                if (stripped != null) {
                    String baseLower = stripped.toLowerCase(Locale.ENGLISH);
                    nonZeroByBase.computeIfAbsent(baseLower, k -> new ArrayList<>()).add(file);
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Can't scan image folder: " + folder + " - " + e.getMessage());
        }

        for (List<Path> filesForCard : nonZeroByBase.values()) {
            if (filesForCard.size() > 1) {
                builder.addDuplicateFormatCard(filesForCard.get(0).toString());
            }
        }
    }

    @Override
    public void invalidateIndex() {
        dirIndexCache = new ConcurrentHashMap<>();
        childDirCache = new ConcurrentHashMap<>();
    }

    @Override
    public void invalidateContainerIndex(String containerKey) {
        if (containerKey == null) {
            return;
        }
        String upper = containerKey.trim().toUpperCase(Locale.ENGLISH);
        if (TOKENS_CONTAINER_KEY.equals(upper)) {
            String tokenPrefix = TOKENS_CONTAINER_KEY + File.separator;
            dirIndexCache.keySet().removeIf(key -> key.startsWith(tokenPrefix));
            childDirCache = new ConcurrentHashMap<>();
        } else {
            dirIndexCache.remove(upper);
            childDirCache.remove(rootPath);
        }
    }

    @Override
    public void flushSet(String containerKey) {
        // Folder storage writes immediately on write()
    }

    @Override
    public void flush() {
        // Folder storage writes immediately on write()
    }

    @Override
    public void close() {
        // No open file handles or staging folders to release
    }

    private ReentrantReadWriteLock getDirLock(CardDownloadData card) {
        return getDirLock(getDirCacheKey(card));
    }

    private ReentrantReadWriteLock getDirLock(String dirKey) {
        return dirLocks.computeIfAbsent(dirKey, k -> new ReentrantReadWriteLock());
    }

    private FileEntry findBestNonZeroEntry(DirIndex index, CardDownloadData card, ImageFormat format) {
        if (index == null || !index.exists) {
            return null;
        }
        String baseLower = CardImageUtils.buildCardOrTokenFileNameWithoutExtension(card).toLowerCase(Locale.ENGLISH);
        List<FileEntry> candidates = index.entriesByBaseLower.get(baseLower);
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        FileEntry best = null;
        for (FileEntry entry : candidates) {
            if (entry.format != format || entry.size <= 0) {
                continue;
            }
            if (best == null || isCanonicalPreferred(entry, best)) {
                best = entry;
            }
        }
        return best;
    }

    private static final class ReadCandidate {
        final ImageFormat format;
        final byte[] bytes;
        final String resolvedPath;

        ReadCandidate(ImageFormat format, byte[] bytes, String resolvedPath) {
            this.format = format;
            this.bytes = bytes;
            this.resolvedPath = resolvedPath;
        }
    }

    private static boolean isCanonicalPreferred(FileEntry candidate, FileEntry currentBest) {
        // Prefer exact canonical lowercase extension (e.g. ".jpg" over ".jpeg" or ".JPG")
        boolean candExact = candidate.path.getFileName().toString().endsWith(candidate.format.getExtension());
        boolean bestExact = currentBest.path.getFileName().toString().endsWith(currentBest.format.getExtension());
        return candExact && !bestExact;
    }

    private DirIndex getOrLoadDirIndex(CardDownloadData card) {
        ConcurrentHashMap<String, DirIndex> indexCache = this.dirIndexCache;
        String dirKey = getDirCacheKey(card);
        DirIndex cached = indexCache.get(dirKey);

        Path parentDir = card.isToken() ? resolveTokenParentDir(false) : rootPath;
        if (cached != null) {
            if (cached.exists) {
                FileTime currentMtime = getLastModifiedQuietly(cached.dirPath);
                if (currentMtime != null && currentMtime.equals(cached.dirMtime)) {
                    return cached;
                }
            } else {
                FileTime currentParentMtime = parentDir != null ? getLastModifiedQuietly(parentDir) : null;
                if (Objects.equals(currentParentMtime, cached.parentMtime)) {
                    return cached;
                }
            }
        }

        FileTime parentMtimeBeforeProbe = parentDir != null ? getLastModifiedQuietly(parentDir) : null;
        Path actualDir = resolveActualSetDir(card, false);
        if (actualDir == null || !Files.isDirectory(actualDir)) {
            DirIndex missing = DirIndex.missing(parentMtimeBeforeProbe);
            indexCache.put(dirKey, missing);
            return missing;
        }

        DirIndex loaded = buildDirIndex(actualDir);
        indexCache.put(dirKey, loaded);
        return loaded;
    }

    private DirIndex buildDirIndex(Path dir) {
        FileTime mtime = getLastModifiedQuietly(dir);
        Map<String, List<FileEntry>> map = new HashMap<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path file : stream) {
                BasicFileAttributes attrs;
                try {
                    attrs = Files.readAttributes(file, BasicFileAttributes.class);
                } catch (IOException e) {
                    continue;
                }
                if (!attrs.isRegularFile()) {
                    continue;
                }
                String fileName = file.getFileName().toString();
                ImageFormat format = ImageFormat.fromExtension(fileName);
                if (format == null) {
                    continue;
                }
                String stripped = ImageStorage.stripKnownImageExtension(fileName);
                if (stripped == null) {
                    continue;
                }
                String baseLower = stripped.toLowerCase(Locale.ENGLISH);
                map.computeIfAbsent(baseLower, k -> new ArrayList<>())
                        .add(new FileEntry(file, format, attrs.size()));
            }
        } catch (IOException e) {
            LOGGER.warn("Can't index image folder: " + dir + " - " + e.getMessage());
        }
        return new DirIndex(dir, true, mtime, null, map);
    }

    private Path getCanonicalSetDir(CardDownloadData card) {
        String setDir = ImageStorage.getNormalizedSetDir(card);
        if (card.isToken()) {
            return rootPath.resolve(TOKENS_CONTAINER_KEY).resolve(setDir);
        }
        return rootPath.resolve(setDir);
    }

    private Path resolveTokenParentDir(boolean forWrite) {
        Path canonicalTok = rootPath.resolve(TOKENS_CONTAINER_KEY);
        if (Files.isDirectory(canonicalTok)) {
            return canonicalTok;
        }
        Path matchedTok = findChildDirCaseInsensitive(rootPath, TOKENS_CONTAINER_KEY);
        if (matchedTok != null) {
            return matchedTok;
        }
        return forWrite ? canonicalTok : null;
    }

    private Path resolveActualSetDir(CardDownloadData card, boolean forWrite) {
        String setDir = ImageStorage.getNormalizedSetDir(card);
        Path parent = card.isToken() ? resolveTokenParentDir(forWrite) : rootPath;
        if (parent == null) {
            return null;
        }
        Path canonical = parent.resolve(setDir);
        if (Files.isDirectory(canonical)) {
            return canonical;
        }
        Path matched = findChildDirCaseInsensitive(parent, setDir);
        if (matched != null) {
            return matched;
        }
        return forWrite ? canonical : null;
    }

    private Path findChildDirCaseInsensitive(Path parent, String name) {
        if (parent == null || !Files.isDirectory(parent)) {
            return null;
        }
        ConcurrentHashMap<Path, ChildDirMap> cache = this.childDirCache;
        FileTime mtime = getLastModifiedQuietly(parent);
        ChildDirMap cached = cache.get(parent);
        if (cached == null || !Objects.equals(cached.parentMtime, mtime)) {
            Map<String, Path> children = new HashMap<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(parent)) {
                for (Path child : stream) {
                    if (Files.isDirectory(child)) {
                        children.put(child.getFileName().toString().toLowerCase(Locale.ENGLISH), child);
                    }
                }
            } catch (IOException e) {
                return null;
            }
            cached = new ChildDirMap(mtime, children);
            cache.put(parent, cached);
        }
        return cached.byLowerName.get(name.toLowerCase(Locale.ENGLISH));
    }

    private void deleteOtherVariantsInDir(Path dir, String baseLower, Path keepTarget) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path file : stream) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                String fileName = file.getFileName().toString();
                if (ImageFormat.fromExtension(fileName) == null) {
                    continue;
                }
                String stripped = ImageStorage.stripKnownImageExtension(fileName);
                if (stripped == null || !stripped.toLowerCase(Locale.ENGLISH).equals(baseLower)) {
                    continue;
                }
                if (isSameFileSafe(file, keepTarget)) {
                    continue;
                }
                try {
                    Files.deleteIfExists(file);
                } catch (IOException e) {
                    LOGGER.warn("Images: can't delete replaced image (file may be open in another program): "
                            + file + " - " + e.getMessage());
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Can't clean other-format variants in folder " + dir + ": " + e.getMessage());
        }
    }

    private static String getDirCacheKey(CardDownloadData card) {
        String setDir = ImageStorage.getNormalizedSetDir(card);
        return card.isToken() ? TOKENS_CONTAINER_KEY + File.separator + setDir : setDir;
    }

    private static boolean isSameFileSafe(Path a, Path b) {
        if (a.equals(b)) {
            return true;
        }
        try {
            return Files.isSameFile(a, b);
        } catch (IOException e) {
            return false;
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

    private static FileTime getLastModifiedQuietly(Path path) {
        if (path == null) {
            return null;
        }
        try {
            return Files.getLastModifiedTime(path);
        } catch (IOException e) {
            return null;
        }
    }

    private static final class FileEntry {
        final Path path;
        final ImageFormat format;
        final long size;

        FileEntry(Path path, ImageFormat format, long size) {
            this.path = path;
            this.format = format;
            this.size = size;
        }
    }

    private static final class DirIndex {
        final Path dirPath;
        final boolean exists;
        final FileTime dirMtime;
        final FileTime parentMtime;
        final Map<String, List<FileEntry>> entriesByBaseLower;

        DirIndex(Path dirPath, boolean exists, FileTime dirMtime, FileTime parentMtime,
                 Map<String, List<FileEntry>> entriesByBaseLower) {
            this.dirPath = dirPath;
            this.exists = exists;
            this.dirMtime = dirMtime;
            this.parentMtime = parentMtime;
            this.entriesByBaseLower = entriesByBaseLower;
        }

        static DirIndex missing(FileTime parentMtime) {
            return new DirIndex(null, false, null, parentMtime, Collections.emptyMap());
        }
    }

    private static final class ChildDirMap {
        final FileTime parentMtime;
        final Map<String, Path> byLowerName;

        ChildDirMap(FileTime parentMtime, Map<String, Path> byLowerName) {
            this.parentMtime = parentMtime;
            this.byLowerName = byLowerName;
        }
    }
}
