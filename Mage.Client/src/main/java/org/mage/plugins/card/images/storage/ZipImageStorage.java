package org.mage.plugins.card.images.storage;

import org.apache.log4j.Logger;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.ImageFormat;
import org.mage.plugins.card.utils.CardImageUtils;

import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Images: works with an images collection stored in per-set ZIP archives
 * <p>
 * Card and token image storage backed by per-set ZIP archives:
 * - <root>/<SET>.zip -> <SET>/<Name>[.<collector>].full.<ext>
 * - <root>/TOK.zip -> <SET>/<Name>.full.<ext>
 * <p>
 * Support:
 * - fast java.util.zip.ZipFile central-directory indexes (no TrueVFS overhead on missing-card scans)
 * - staged writes under downloading/ so concurrent game readers never trigger archive rewrites (NeedsSyncException)
 * - atomic archive replacement via temp file + move using ZipEntry.STORED (uncompressed for pre-compressed images)
 * - case-insensitive archive and entry lookup (.JPG, .jpeg, .WEBP, .PNG)
 * - skipping corrupt/zero-byte entries and safe archive rebuild when individual entries are damaged
 *
 * @author JayDi85
 */
public class ZipImageStorage implements ImageStorage {

    private static final Logger LOGGER = Logger.getLogger(ZipImageStorage.class);
    // ZIP archive format specification (PKWARE APPNOTE 4.4.17.1) requires forward slash inside ZIP entry names on all OSes
    private static final char ZIP_ENTRY_SEPARATOR = '/';
    private static final int COPY_BUFFER_SIZE = 64 * 1024;
    private static final long IN_MEMORY_CRC_LIMIT_BYTES = 4L * 1024L * 1024L;

    private final Path rootPath;
    private final String instanceId = UUID.randomUUID().toString().substring(0, 8);
    private volatile ConcurrentHashMap<String, ArchiveIndex> archiveIndexCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PendingContainerState> pendingByContainer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantLock> containerWriteLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantReadWriteLock> archiveSwapLocks = new ConcurrentHashMap<>();
    private volatile RootZipMap rootZipMapCache;
    private final Object stagingDirLock = new Object();
    private volatile Path stagingRootDir;

    public ZipImageStorage(Path rootPath) {
        if (rootPath == null) {
            throw new IllegalArgumentException("Storage root path must not be null");
        }
        this.rootPath = rootPath.toAbsolutePath().normalize();
    }

    @Override
    public ImageStorageType getType() {
        return ImageStorageType.ZIP;
    }

    @Override
    public Path getRootPath() {
        return rootPath;
    }

    @Override
    public boolean supportsIncrementalWrites() {
        return false;
    }

    @Override
    public boolean requiresBatchFlush() {
        return true;
    }

    @Override
    public String resolveCardPath(CardDownloadData card, ImageFormat format) {
        if (card == null || format == null) {
            throw new IllegalArgumentException("Card and format must not be null");
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String entryPath = buildZipEntryBase(card) + format.getExtension();
        return formatArchiveDisplayPath(rootPath.resolve(containerKey + ".zip"), entryPath);
    }

    @Override
    public String resolveExistingPath(CardDownloadData card) {
        if (card == null) {
            return null;
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
        swapLock.readLock().lock();
        try {
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                String path = resolveExistingPathLocked(containerKey, baseLower, format);
                if (path != null) {
                    return path;
                }
            }
            return null;
        } finally {
            swapLock.readLock().unlock();
        }
    }

    @Override
    public String resolveExistingPath(CardDownloadData card, ImageFormat format) {
        if (card == null || format == null) {
            return null;
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
        swapLock.readLock().lock();
        try {
            return resolveExistingPathLocked(containerKey, baseLower, format);
        } finally {
            swapLock.readLock().unlock();
        }
    }

    private String resolveExistingPathLocked(String containerKey, String baseLower, ImageFormat format) {
        PendingWrite staged = getStagedWrite(containerKey, baseLower, format);
        if (staged != null && staged.size > 0) {
            Path archivePath = resolveArchivePath(containerKey, true);
            return formatArchiveDisplayPath(archivePath, staged.exactEntryName);
        }
        ZipEntryInfo committed = findBestCommittedNonZeroEntry(containerKey, baseLower, format);
        if (committed != null) {
            ArchiveIndex index = archiveIndexCache.get(containerKey);
            Path archivePath = index != null && index.archivePath != null
                    ? index.archivePath
                    : resolveArchivePath(containerKey, true);
            return formatArchiveDisplayPath(archivePath, committed.exactEntryName);
        }
        return null;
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
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
        swapLock.readLock().lock();
        try {
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                if (hasNonZeroFormatLocked(containerKey, baseLower, format)) {
                    return format;
                }
            }
            return null;
        } finally {
            swapLock.readLock().unlock();
        }
    }

    @Override
    public List<ImageFormat> findAllExistingFormats(CardDownloadData card) {
        if (card == null) {
            return Collections.emptyList();
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
        swapLock.readLock().lock();
        try {
            List<ImageFormat> found = new ArrayList<>();
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                if (hasNonZeroFormatLocked(containerKey, baseLower, format)) {
                    found.add(format);
                }
            }
            return found;
        } finally {
            swapLock.readLock().unlock();
        }
    }

    @Override
    public long getEntrySize(CardDownloadData card) {
        if (card == null) {
            return -1;
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
        swapLock.readLock().lock();
        try {
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                PendingWrite staged = getStagedWrite(containerKey, baseLower, format);
                if (staged != null && staged.size > 0) {
                    return staged.size;
                }
                ZipEntryInfo committed = findBestCommittedNonZeroEntry(containerKey, baseLower, format);
                if (committed != null) {
                    return committed.size;
                }
            }
            return -1;
        } finally {
            swapLock.readLock().unlock();
        }
    }

    @Override
    public byte[] readBytes(CardDownloadData card) throws IOException {
        if (card == null) {
            return null;
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
        swapLock.readLock().lock();
        try {
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                byte[] bytes = readBytesLocked(containerKey, baseLower, format);
                if (bytes != null && bytes.length > 0) {
                    return bytes;
                }
            }
            return null;
        } finally {
            swapLock.readLock().unlock();
        }
    }

    @Override
    public byte[] readBytes(CardDownloadData card, ImageFormat format) throws IOException {
        if (card == null || format == null) {
            return null;
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
        swapLock.readLock().lock();
        try {
            return readBytesLocked(containerKey, baseLower, format);
        } finally {
            swapLock.readLock().unlock();
        }
    }

    @Override
    public LoadedImage readImage(CardDownloadData card) {
        if (card == null) {
            return null;
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);
        ReentrantReadWriteLock swapLock = getSwapLock(containerKey);

        // Read all existing format candidates under one swapLock.readLock() so a concurrent write()
        // replacing .jpg with .webp cannot fall between format checks; decode images outside the lock.
        List<ReadCandidate> candidates = new ArrayList<>(2);
        swapLock.readLock().lock();
        try {
            for (ImageFormat format : ImageFormat.getLoadPreferenceOrder()) {
                try {
                    byte[] bytes = readBytesLocked(containerKey, baseLower, format);
                    if (bytes == null || bytes.length == 0) {
                        continue;
                    }
                    String resolvedPath = resolveExistingPathLocked(containerKey, baseLower, format);
                    candidates.add(new ReadCandidate(
                            format,
                            bytes,
                            resolvedPath != null ? resolvedPath : resolveCardPath(card, format)
                    ));
                } catch (IOException e) {
                    LOGGER.warn("Can't read image data (" + format
                            + "), trying next format if available: " + resolveCardPath(card, format)
                            + " - " + e.getMessage());
                }
            }
        } finally {
            swapLock.readLock().unlock();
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

    private byte[] readBytesLocked(String containerKey, String baseLower, ImageFormat format) throws IOException {
        PendingWrite staged = getStagedWrite(containerKey, baseLower, format);
        if (staged != null && staged.size > 0 && Files.isRegularFile(staged.tempFile)) {
            return Files.readAllBytes(staged.tempFile);
        }
        ZipEntryInfo committed = findBestCommittedNonZeroEntry(containerKey, baseLower, format);
        if (committed == null) {
            return null;
        }
        ArchiveIndex index = getOrLoadArchiveIndex(containerKey);
        if (!index.exists || index.broken || index.archivePath == null) {
            return null;
        }
        try (ZipFile zip = new ZipFile(index.archivePath.toFile())) {
            ZipEntry entry = zip.getEntry(committed.exactEntryName);
            if (entry == null || entry.isDirectory()) {
                return null;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                return readAllBytes(in);
            }
        }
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

    @Override
    public void write(CardDownloadData card, byte[] data, ImageFormat format) throws IOException {
        if (card == null || format == null) {
            throw new IllegalArgumentException("Card and format must not be null");
        }
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Image data must not be null or empty");
        }

        String containerKey = ImageStorage.getContainerKey(card);
        String relBase = buildZipEntryBase(card);
        String baseLower = relBase.toLowerCase(Locale.ENGLISH);
        String exactEntryName = relBase + format.getExtension();

        ReentrantLock writeLock = getWriteLock(containerKey);
        writeLock.lock();
        try {
            // Write staged temp file BEFORE touching in-memory pending state (readers stay unblocked)
            Path stageDir = ensureStagingDir(containerKey);
            Path stageFile = Files.createTempFile(stageDir, "entry-", ".tmp");
            try {
                Files.write(stageFile, data);
            } catch (IOException e) {
                deleteQuietly(stageFile);
                throw e;
            }

            // Look up any committed variants for this card so other formats / case duplicates are replaced on flush
            ArchiveIndex index = getOrLoadArchiveIndex(containerKey);
            List<ZipEntryInfo> existingCommitted = index.exists && !index.broken
                    ? index.entriesByBaseLower.get(baseLower)
                    : null;

            ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
            swapLock.writeLock().lock();
            try {
                PendingContainerState pending = pendingByContainer.computeIfAbsent(containerKey, k -> new PendingContainerState());
                Map<ImageFormat, PendingWrite> previousStaged = pending.writesByBaseLower.remove(baseLower);
                if (previousStaged != null) {
                    for (PendingWrite old : previousStaged.values()) {
                        deleteQuietly(old.tempFile);
                    }
                }
                if (existingCommitted != null) {
                    for (ZipEntryInfo info : existingCommitted) {
                        pending.deletedCommittedEntries.add(info.exactEntryName);
                    }
                }
                Map<ImageFormat, PendingWrite> slot = new LinkedHashMap<>();
                slot.put(format, new PendingWrite(exactEntryName, stageFile, data.length));
                pending.writesByBaseLower.put(baseLower, slot);
            } finally {
                swapLock.writeLock().unlock();
            }
        } finally {
            writeLock.unlock();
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

    private boolean deleteInternal(CardDownloadData card, ImageFormat onlyFormat) {
        if (card == null) {
            return false;
        }
        String containerKey = ImageStorage.getContainerKey(card);
        String baseLower = buildZipEntryBase(card).toLowerCase(Locale.ENGLISH);

        ReentrantLock writeLock = getWriteLock(containerKey);
        writeLock.lock();
        try {
            ArchiveIndex index = getOrLoadArchiveIndex(containerKey);
            List<ZipEntryInfo> existingCommitted = index.exists && !index.broken
                    ? index.entriesByBaseLower.get(baseLower)
                    : null;

            ReentrantReadWriteLock swapLock = getSwapLock(containerKey);
            swapLock.writeLock().lock();
            try {
                boolean removedAny = false;
                PendingContainerState pending = pendingByContainer.get(containerKey);

                // Remove matching staged writes
                if (pending != null) {
                    Map<ImageFormat, PendingWrite> stagedSlot = pending.writesByBaseLower.get(baseLower);
                    if (stagedSlot != null) {
                        if (onlyFormat == null) {
                            for (PendingWrite w : stagedSlot.values()) {
                                deleteQuietly(w.tempFile);
                                removedAny = true;
                            }
                            pending.writesByBaseLower.remove(baseLower);
                        } else {
                            PendingWrite removed = stagedSlot.remove(onlyFormat);
                            if (removed != null) {
                                deleteQuietly(removed.tempFile);
                                removedAny = true;
                            }
                            if (stagedSlot.isEmpty()) {
                                pending.writesByBaseLower.remove(baseLower);
                            }
                        }
                    }
                }

                // Mark matching committed entries for removal on flushSet
                if (existingCommitted != null) {
                    for (ZipEntryInfo info : existingCommitted) {
                        if (onlyFormat != null && info.format != onlyFormat) {
                            continue;
                        }
                        if (pending == null) {
                            pending = pendingByContainer.computeIfAbsent(containerKey, k -> new PendingContainerState());
                        }
                        if (pending.deletedCommittedEntries.add(info.exactEntryName)) {
                            removedAny = true;
                        }
                    }
                }

                return removedAny;
            } finally {
                swapLock.writeLock().unlock();
            }
        } finally {
            writeLock.unlock();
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
                if (!Files.isRegularFile(child)) {
                    continue;
                }
                String name = child.getFileName().toString();
                if (ImageStorage.isCardContainerZipFileName(name, knownKeys)) {
                    keys.add(name.substring(0, name.length() - 4));
                }
            }
        }
        Collections.sort(keys, String.CASE_INSENSITIVE_ORDER);
        return new LinkedHashSet<>(keys);
    }

    @Override
    public ImageStorageScanResult scanSummary() {
        ImageStorageScanResult.Builder builder = ImageStorageScanResult.builder(rootPath, ImageStorageType.ZIP);
        if (!Files.isDirectory(rootPath)) {
            return builder.rootExists(false).build();
        }
        builder.rootExists(true);

        Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
        int setFolders = 0;
        int setZips = 0;
        List<Path> zipArchives = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(rootPath)) {
            for (Path child : stream) {
                String name = child.getFileName().toString();
                if (Files.isDirectory(child)) {
                    if (ImageStorage.isCardContainerName(name, knownKeys)) {
                        setFolders++;
                    }
                } else if (Files.isRegularFile(child)) {
                    if (ImageStorage.isCardContainerZipFileName(name, knownKeys)) {
                        setZips++;
                        zipArchives.add(child);
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Can't list root images folder for scan: " + rootPath + " - " + e.getMessage());
        }

        builder.setFoldersCount(setFolders);
        builder.setZipArchivesCount(setZips);

        for (Path archive : zipArchives) {
            ArchiveIndex index = buildArchiveIndex(archive);
            if (index.broken) {
                builder.addBrokenArchive(archive.toString());
                continue;
            }
            if (!index.exists) {
                continue;
            }
            builder.addBytes(index.fileSize);
            for (List<ZipEntryInfo> cardEntries : index.entriesByBaseLower.values()) {
                int nonZeroForCard = 0;
                ZipEntryInfo firstNonZero = null;
                for (ZipEntryInfo info : cardEntries) {
                    if (info.size == 0) {
                        builder.addZeroByteEntry(formatArchiveDisplayPath(archive, info.exactEntryName));
                    } else {
                        // Add image count only; archive bytes were already added once via index.fileSize
                        builder.addImage(info.format, 0);
                        nonZeroForCard++;
                        if (firstNonZero == null) {
                            firstNonZero = info;
                        }
                    }
                }
                if (nonZeroForCard > 1 && firstNonZero != null) {
                    builder.addDuplicateFormatCard(formatArchiveDisplayPath(archive, firstNonZero.exactEntryName));
                }
            }
        }

        return builder.build();
    }

    @Override
    public void invalidateIndex() {
        archiveIndexCache = new ConcurrentHashMap<>();
        rootZipMapCache = null;
    }

    @Override
    public void invalidateContainerIndex(String containerKey) {
        if (containerKey == null) {
            return;
        }
        String normalized = normalizeContainerKey(containerKey);
        archiveIndexCache.remove(normalized);
        rootZipMapCache = null;
    }

    @Override
    public void flushSet(String containerKey) throws IOException {
        if (containerKey == null || containerKey.trim().isEmpty()) {
            return;
        }
        String normalized = normalizeContainerKey(containerKey);
        ReentrantLock writeLock = getWriteLock(normalized);
        writeLock.lock();
        try {
            PendingContainerState pending = pendingByContainer.get(normalized);
            if (pending == null || (pending.writesByBaseLower.isEmpty() && pending.deletedCommittedEntries.isEmpty())) {
                return;
            }

            List<PendingWrite> stagedWrites = new ArrayList<>();
            Set<String> stagedExactNames = new LinkedHashSet<>();
            for (Map<ImageFormat, PendingWrite> slot : pending.writesByBaseLower.values()) {
                for (PendingWrite w : slot.values()) {
                    stagedWrites.add(w);
                    stagedExactNames.add(w.exactEntryName);
                }
            }
            Set<String> deletedNames = new LinkedHashSet<>(pending.deletedCommittedEntries);

            Path archivePath = resolveArchivePath(normalized, true);
            boolean existingExists = Files.isRegularFile(archivePath);

            // Check if anything will remain after flush (avoids Java 8 ZipOutputStream 0-entry ZipException)
            List<String> preservedEntryNames = new ArrayList<>();
            boolean existingReadable = false;
            if (existingExists) {
                try (ZipFile existingZip = new ZipFile(archivePath.toFile())) {
                    existingReadable = true;
                    Set<String> seen = new LinkedHashSet<>();
                    Enumeration<? extends ZipEntry> entries = existingZip.entries();
                    while (entries.hasMoreElements()) {
                        ZipEntry entry = entries.nextElement();
                        if (entry.isDirectory()) {
                            continue;
                        }
                        String name = entry.getName();
                        if (deletedNames.contains(name) || stagedExactNames.contains(name) || !seen.add(name)) {
                            continue;
                        }
                        preservedEntryNames.add(name);
                    }
                } catch (ZipException e) {
                    LOGGER.error("Images: existing archive is corrupt during flush, rebuilding from new entries: "
                            + archivePath + " - " + e.getMessage());
                } catch (IOException e) {
                    // Do NOT treat a locked or inaccessible archive as corrupt (rebuilding would overwrite existing cards)
                    throw new IOException("Existing archive can't be read (may be open in another program): "
                            + archivePath + " - " + e.getMessage(), e);
                }
            }

            if (preservedEntryNames.isEmpty() && stagedWrites.isEmpty()) {
                ReentrantReadWriteLock swapLock = getSwapLock(normalized);
                swapLock.writeLock().lock();
                try {
                    if (existingExists) {
                        Files.deleteIfExists(archivePath);
                    }
                    clearPendingLocked(normalized);
                    archiveIndexCache.remove(normalized);
                    rootZipMapCache = null;
                } finally {
                    swapLock.writeLock().unlock();
                }
                return;
            }

            Files.createDirectories(rootPath);
            Path tmpArchive = Files.createTempFile(rootPath, normalized + ".zip.", ".tmp");
            int entriesWritten = 0;
            boolean flushLoopCompleted = false;
            try {
                try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmpArchive)))) {
                    Set<String> writtenNames = new LinkedHashSet<>();

                    // 1. Copy preserved entries from existing archive (STORED, skipping individually corrupted entries)
                    if (existingReadable && !preservedEntryNames.isEmpty()) {
                        try (ZipFile existingZip = new ZipFile(archivePath.toFile())) {
                            for (String entryName : preservedEntryNames) {
                                ZipEntry oldEntry = existingZip.getEntry(entryName);
                                if (oldEntry == null || !writtenNames.add(entryName)) {
                                    continue;
                                }
                                try {
                                    writeStoredEntryFromZip(zos, existingZip, oldEntry);
                                    entriesWritten++;
                                } catch (IOException e) {
                                    LOGGER.error("Images: skipping corrupted zip entry during flush: "
                                            + archivePath + "!" + entryName + " - " + e.getMessage());
                                }
                            }
                        } catch (ZipException e) {
                            if (stagedWrites.isEmpty()) {
                                // Never drop/delete an existing archive when reopen failed with no replacement writes
                                throw new IOException("Existing archive failed to reopen during flush: "
                                        + archivePath + " - " + e.getMessage(), e);
                            }
                            LOGGER.error("Images: existing archive became corrupt during flush: "
                                    + archivePath + " - " + e.getMessage());
                        } catch (IOException e) {
                            // Abort flush without replacing archivePath if another program locked it mid-read
                            throw new IOException("Existing archive can't be read during flush (may be open in another program): "
                                    + archivePath + " - " + e.getMessage(), e);
                        }
                    }

                    // 2. Write staged new/updated entries as STORED
                    for (PendingWrite staged : stagedWrites) {
                        if (!writtenNames.add(staged.exactEntryName)) {
                            continue;
                        }
                        writeStoredEntryFromFile(zos, staged.exactEntryName, staged.tempFile);
                        entriesWritten++;
                    }
                    flushLoopCompleted = true;
                } catch (ZipException e) {
                    // Java 8 ZipOutputStream throws ZipException on close() ONLY when 0 entries were intentionally written
                    if (!flushLoopCompleted || entriesWritten != 0) {
                        throw e;
                    }
                }

                if (flushLoopCompleted && entriesWritten == 0) {
                    deleteQuietly(tmpArchive);
                    ReentrantReadWriteLock swapLock = getSwapLock(normalized);
                    swapLock.writeLock().lock();
                    try {
                        if (existingExists) {
                            Files.deleteIfExists(archivePath);
                        }
                        clearPendingLocked(normalized);
                        archiveIndexCache.remove(normalized);
                        rootZipMapCache = null;
                    } finally {
                        swapLock.writeLock().unlock();
                    }
                    return;
                }

                // 3. Atomically swap the completed temp archive onto the target archive
                ReentrantReadWriteLock swapLock = getSwapLock(normalized);
                swapLock.writeLock().lock();
                try {
                    ImageStorage.moveReplacingWithRetry(tmpArchive, archivePath);
                    clearPendingLocked(normalized);
                    archiveIndexCache.remove(normalized);
                    rootZipMapCache = null;
                } finally {
                    swapLock.writeLock().unlock();
                }
            } catch (IOException e) {
                deleteQuietly(tmpArchive);
                throw e;
            }
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public void flush() throws IOException {
        List<String> dirtyKeys = new ArrayList<>(pendingByContainer.keySet());
        Collections.sort(dirtyKeys);
        IOException firstError = null;
        for (String key : dirtyKeys) {
            try {
                flushSet(key);
            } catch (IOException e) {
                if (firstError == null) {
                    firstError = e;
                } else {
                    firstError.addSuppressed(e);
                }
            }
        }
        cleanupStagingDirIfEmpty();
        if (firstError != null) {
            throw firstError;
        }
    }

    @Override
    public void discardPendingSet(String containerKey) {
        if (containerKey == null || containerKey.trim().isEmpty()) {
            return;
        }
        String normalized = normalizeContainerKey(containerKey);
        ReentrantLock writeLock = getWriteLock(normalized);
        writeLock.lock();
        try {
            ReentrantReadWriteLock swapLock = getSwapLock(normalized);
            swapLock.writeLock().lock();
            try {
                clearPendingLocked(normalized);
                archiveIndexCache.remove(normalized);
                rootZipMapCache = null;
            } finally {
                swapLock.writeLock().unlock();
            }
        } finally {
            writeLock.unlock();
        }
        cleanupStagingDirIfEmpty();
    }

    @Override
    public void discardPending() {
        List<String> dirtyKeys = new ArrayList<>(pendingByContainer.keySet());
        Collections.sort(dirtyKeys);
        for (String key : dirtyKeys) {
            discardPendingSet(key);
        }
    }

    @Override
    public boolean isActiveStagingPath(Path path) {
        Path stageRoot = stagingRootDir;
        if (stageRoot == null || path == null) {
            return false;
        }
        return path.toAbsolutePath().normalize().startsWith(stageRoot.toAbsolutePath().normalize());
    }

    @Override
    public void close() throws IOException {
        try {
            flush();
        } finally {
            deleteDirectoryRecursivelyQuietly(stagingRootDir);
            stagingRootDir = null;
        }
    }

    private boolean hasNonZeroFormatLocked(String containerKey, String baseLower, ImageFormat format) {
        PendingWrite staged = getStagedWrite(containerKey, baseLower, format);
        if (staged != null && staged.size > 0) {
            return true;
        }
        return findBestCommittedNonZeroEntry(containerKey, baseLower, format) != null;
    }

    private PendingWrite getStagedWrite(String containerKey, String baseLower, ImageFormat format) {
        PendingContainerState pending = pendingByContainer.get(containerKey);
        if (pending == null) {
            return null;
        }
        Map<ImageFormat, PendingWrite> slot = pending.writesByBaseLower.get(baseLower);
        return slot != null ? slot.get(format) : null;
    }

    private ZipEntryInfo findBestCommittedNonZeroEntry(String containerKey, String baseLower, ImageFormat format) {
        ArchiveIndex index = getOrLoadArchiveIndex(containerKey);
        if (!index.exists || index.broken) {
            return null;
        }
        List<ZipEntryInfo> candidates = index.entriesByBaseLower.get(baseLower);
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        PendingContainerState pending = pendingByContainer.get(containerKey);
        ZipEntryInfo best = null;
        for (ZipEntryInfo info : candidates) {
            if (info.format != format || info.size <= 0) {
                continue;
            }
            if (pending != null && pending.deletedCommittedEntries.contains(info.exactEntryName)) {
                continue;
            }
            if (best == null || isCanonicalPreferred(info, best)) {
                best = info;
            }
        }
        return best;
    }

    private static boolean isCanonicalPreferred(ZipEntryInfo candidate, ZipEntryInfo currentBest) {
        boolean candExact = candidate.exactEntryName.endsWith(candidate.format.getExtension());
        boolean bestExact = currentBest.exactEntryName.endsWith(currentBest.format.getExtension());
        return candExact && !bestExact;
    }

    private ArchiveIndex getOrLoadArchiveIndex(String containerKey) {
        ConcurrentHashMap<String, ArchiveIndex> indexCache = this.archiveIndexCache;
        ArchiveIndex cached = indexCache.get(containerKey);
        if (cached != null) {
            if (cached.exists) {
                FileTime mtime = getLastModifiedQuietly(cached.archivePath);
                long size = getFileSizeQuietly(cached.archivePath);
                if (mtime != null && mtime.equals(cached.lastModified) && size == cached.fileSize) {
                    return cached;
                }
            } else {
                FileTime currentRootMtime = getLastModifiedQuietly(rootPath);
                if (Objects.equals(currentRootMtime, cached.rootMtime)) {
                    return cached;
                }
            }
        }

        FileTime rootMtimeBeforeProbe = getLastModifiedQuietly(rootPath);
        Path archivePath = resolveArchivePath(containerKey, false);
        if (archivePath == null || !Files.isRegularFile(archivePath)) {
            ArchiveIndex missing = ArchiveIndex.missing(rootMtimeBeforeProbe);
            indexCache.put(containerKey, missing);
            return missing;
        }

        ArchiveIndex loaded = buildArchiveIndex(archivePath);
        if (loaded.lastModified != null) {
            indexCache.put(containerKey, loaded);
        }
        return loaded;
    }

    private ArchiveIndex buildArchiveIndex(Path archivePath) {
        FileTime mtime = getLastModifiedQuietly(archivePath);
        long fileSize = getFileSizeQuietly(archivePath);
        if (fileSize == 0L) {
            LOGGER.debug("Images: empty 0-byte zip archive: " + archivePath);
            return new ArchiveIndex(archivePath, true, true, mtime, fileSize, null, Collections.emptyMap());
        }
        Map<String, List<ZipEntryInfo>> map = new HashMap<>();
        try (ZipFile zip = new ZipFile(archivePath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String exactName = entry.getName();
                String normalized = normalizeEntryPath(exactName);
                ImageFormat format = ImageFormat.fromExtension(normalized);
                if (format == null) {
                    continue;
                }
                String stripped = ImageStorage.stripKnownImageExtension(normalized);
                if (stripped == null) {
                    continue;
                }
                String baseLower = stripped.toLowerCase(Locale.ENGLISH);
                long size = Math.max(0L, entry.getSize());
                map.computeIfAbsent(baseLower, k -> new ArrayList<>())
                        .add(new ZipEntryInfo(exactName, format, size));
            }
            return new ArchiveIndex(archivePath, true, false, mtime, fileSize, null, map);
        } catch (ZipException e) {
            LOGGER.error("Images: broken or unreadable zip archive: " + archivePath + " - " + e.getMessage());
            return new ArchiveIndex(archivePath, true, true, mtime, fileSize, null, Collections.emptyMap());
        } catch (IOException e) {
            // Do NOT mark a temporarily locked archive as broken or cache it with empty entries
            LOGGER.warn("Images: zip archive is locked or inaccessible (may be open in another program): "
                    + archivePath + " - " + e.getMessage());
            return new ArchiveIndex(archivePath, true, false, null, fileSize, null, Collections.emptyMap());
        }
    }

    private Path resolveArchivePath(String containerKey, boolean forWrite) {
        Path canonical = rootPath.resolve(containerKey + ".zip");
        if (Files.isRegularFile(canonical)) {
            return canonical;
        }
        Path matched = findZipCaseInsensitive(containerKey + ".zip");
        if (matched != null) {
            return matched;
        }
        return forWrite ? canonical : null;
    }

    private Path findZipCaseInsensitive(String zipFileName) {
        if (!Files.isDirectory(rootPath)) {
            return null;
        }
        FileTime rootMtime = getLastModifiedQuietly(rootPath);
        RootZipMap cached = rootZipMapCache;
        if (cached == null || !Objects.equals(cached.rootMtime, rootMtime)) {
            Set<String> knownKeys = ImageStorage.loadKnownSetContainerKeys();
            Map<String, Path> zips = new HashMap<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(rootPath)) {
                for (Path child : stream) {
                    if (!Files.isRegularFile(child)) {
                        continue;
                    }
                    String name = child.getFileName().toString();
                    if (ImageStorage.isCardContainerZipFileName(name, knownKeys)) {
                        zips.put(name.toLowerCase(Locale.ENGLISH), child);
                    }
                }
            } catch (IOException e) {
                return null;
            }
            cached = new RootZipMap(rootMtime, zips);
            rootZipMapCache = cached;
        }
        return cached.byLowerFileName.get(zipFileName.toLowerCase(Locale.ENGLISH));
    }

    private Path ensureStagingDir(String containerKey) throws IOException {
        synchronized (stagingDirLock) {
            Path root = stagingRootDir;
            if (root == null) {
                root = rootPath.resolve(CardImageUtils.DOWNLOADING_FOLDER).resolve(".zip-stage-" + instanceId);
                stagingRootDir = root;
            }
            Path containerDir = root.resolve(containerKey);
            Files.createDirectories(containerDir);
            return containerDir;
        }
    }

    private void clearPendingLocked(String containerKey) {
        PendingContainerState removed = pendingByContainer.remove(containerKey);
        if (removed != null) {
            for (Map<ImageFormat, PendingWrite> slot : removed.writesByBaseLower.values()) {
                for (PendingWrite w : slot.values()) {
                    deleteQuietly(w.tempFile);
                }
            }
        }
        Path stageRoot = stagingRootDir;
        if (stageRoot != null) {
            deleteQuietly(stageRoot.resolve(containerKey));
        }
    }

    private void cleanupStagingDirIfEmpty() {
        synchronized (stagingDirLock) {
            if (pendingByContainer.isEmpty() && stagingRootDir != null) {
                // Non-recursive delete only removes stagingRootDir when truly empty, never clobbering concurrent writes
                deleteQuietly(stagingRootDir);
            }
        }
    }

    private ReentrantLock getWriteLock(String containerKey) {
        return containerWriteLocks.computeIfAbsent(containerKey, k -> new ReentrantLock());
    }

    private ReentrantReadWriteLock getSwapLock(String containerKey) {
        return archiveSwapLocks.computeIfAbsent(containerKey, k -> new ReentrantReadWriteLock());
    }

    private static void writeStoredEntryFromFile(ZipOutputStream zos, String entryName, Path sourceFile) throws IOException {
        long size = Files.size(sourceFile);
        if (size <= IN_MEMORY_CRC_LIMIT_BYTES) {
            byte[] data = Files.readAllBytes(sourceFile);
            writeStoredBytes(zos, entryName, data);
            return;
        }
        CRC32 crc = new CRC32();
        long counted = 0;
        byte[] buf = new byte[COPY_BUFFER_SIZE];
        try (InputStream in = Files.newInputStream(sourceFile)) {
            int n;
            while ((n = in.read(buf)) != -1) {
                crc.update(buf, 0, n);
                counted += n;
            }
        }
        ZipEntry entry = createStoredZipEntry(entryName, counted, crc.getValue());
        zos.putNextEntry(entry);
        try (InputStream in = Files.newInputStream(sourceFile)) {
            int n;
            while ((n = in.read(buf)) != -1) {
                zos.write(buf, 0, n);
            }
        }
        zos.closeEntry();
    }

    private static void writeStoredEntryFromZip(ZipOutputStream zos, ZipFile zip, ZipEntry oldEntry) throws IOException {
        long declaredSize = oldEntry.getSize();
        if (declaredSize >= 0 && declaredSize <= IN_MEMORY_CRC_LIMIT_BYTES) {
            byte[] data;
            try (InputStream in = zip.getInputStream(oldEntry)) {
                data = readAllBytes(in);
            }
            writeStoredBytes(zos, oldEntry.getName(), data);
            return;
        }
        // Two-pass streaming for very large entries
        CRC32 crc = new CRC32();
        long counted = 0;
        byte[] buf = new byte[COPY_BUFFER_SIZE];
        try (InputStream in = zip.getInputStream(oldEntry)) {
            int n;
            while ((n = in.read(buf)) != -1) {
                crc.update(buf, 0, n);
                counted += n;
            }
        }
        ZipEntry entry = createStoredZipEntry(oldEntry.getName(), counted, crc.getValue());
        zos.putNextEntry(entry);
        try (InputStream in = zip.getInputStream(oldEntry)) {
            int n;
            while ((n = in.read(buf)) != -1) {
                zos.write(buf, 0, n);
            }
        }
        zos.closeEntry();
    }

    private static void writeStoredBytes(ZipOutputStream zos, String entryName, byte[] data) throws IOException {
        CRC32 crc = new CRC32();
        crc.update(data);
        ZipEntry entry = createStoredZipEntry(entryName, data.length, crc.getValue());
        zos.putNextEntry(entry);
        zos.write(data);
        zos.closeEntry();
    }

    private static ZipEntry createStoredZipEntry(String entryName, long size, long crc) {
        ZipEntry entry = new ZipEntry(entryName);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(size);
        entry.setCompressedSize(size);
        entry.setCrc(crc);
        return entry;
    }

    private static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[COPY_BUFFER_SIZE];
        int n;
        while ((n = in.read(buf)) != -1) {
            baos.write(buf, 0, n);
        }
        return baos.toByteArray();
    }

    private static String buildZipEntryBase(CardDownloadData card) {
        return ImageStorage.getNormalizedSetDir(card)
                + ZIP_ENTRY_SEPARATOR
                + CardImageUtils.buildCardOrTokenFileNameWithoutExtension(card);
    }

    private static String normalizeContainerKey(String containerKey) {
        String upper = containerKey.trim().toUpperCase(Locale.ENGLISH);
        if (upper.endsWith(".ZIP")) {
            upper = upper.substring(0, upper.length() - 4);
        }
        return CardImageUtils.fixSetNameForWindows(upper);
    }

    private static String normalizeEntryPath(String entryName) {
        String normalized = entryName.replace('\\', ZIP_ENTRY_SEPARATOR);
        while (!normalized.isEmpty() && normalized.charAt(0) == ZIP_ENTRY_SEPARATOR) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private static String formatArchiveDisplayPath(Path archivePath, String entryName) {
        String normalizedEntry = normalizeEntryPath(entryName).replace(ZIP_ENTRY_SEPARATOR, File.separatorChar);
        return archivePath.toString() + File.separator + normalizedEntry;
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

    private static void deleteDirectoryRecursivelyQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try {
            List<Path> toDelete = new ArrayList<>();
            Files.walk(dir).forEach(toDelete::add);
            Collections.reverse(toDelete);
            for (Path p : toDelete) {
                deleteQuietly(p);
            }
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

    private static long getFileSizeQuietly(Path path) {
        if (path == null) {
            return -1L;
        }
        try {
            return Files.size(path);
        } catch (IOException e) {
            return -1L;
        }
    }

    private static final class ZipEntryInfo {
        final String exactEntryName;
        final ImageFormat format;
        final long size;

        ZipEntryInfo(String exactEntryName, ImageFormat format, long size) {
            this.exactEntryName = exactEntryName;
            this.format = format;
            this.size = size;
        }
    }

    private static final class PendingWrite {
        final String exactEntryName;
        final Path tempFile;
        final long size;

        PendingWrite(String exactEntryName, Path tempFile, long size) {
            this.exactEntryName = exactEntryName;
            this.tempFile = tempFile;
            this.size = size;
        }
    }

    private static final class PendingContainerState {
        final Map<String, Map<ImageFormat, PendingWrite>> writesByBaseLower = new HashMap<>();
        final Set<String> deletedCommittedEntries = new LinkedHashSet<>();
    }

    private static final class ArchiveIndex {
        final Path archivePath;
        final boolean exists;
        final boolean broken;
        final FileTime lastModified;
        final long fileSize;
        final FileTime rootMtime;
        final Map<String, List<ZipEntryInfo>> entriesByBaseLower;

        ArchiveIndex(Path archivePath, boolean exists, boolean broken, FileTime lastModified,
                     long fileSize, FileTime rootMtime, Map<String, List<ZipEntryInfo>> entriesByBaseLower) {
            this.archivePath = archivePath;
            this.exists = exists;
            this.broken = broken;
            this.lastModified = lastModified;
            this.fileSize = fileSize;
            this.rootMtime = rootMtime;
            this.entriesByBaseLower = entriesByBaseLower;
        }

        static ArchiveIndex missing(FileTime rootMtime) {
            return new ArchiveIndex(null, false, false, null, -1L, rootMtime, Collections.emptyMap());
        }
    }

    private static final class RootZipMap {
        final FileTime rootMtime;
        final Map<String, Path> byLowerFileName;

        RootZipMap(FileTime rootMtime, Map<String, Path> byLowerFileName) {
            this.rootMtime = rootMtime;
            this.byLowerFileName = byLowerFileName;
        }
    }
}
