package org.mage.plugins.card.images.wizard.plans;

import org.mage.plugins.card.images.storage.ImageStorage;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Images: package-private helper for atomic ZipEntry.STORED archive rewrites used by cleanup and repair tasks
 * <p>
 * Guarantees:
 * - writes to a sibling temp file and replaces atomically via ImageStorage.moveReplacingWithRetry
 * - preserves untouched entries verbatim using ZipEntry.STORED
 * - deletes empty archives cleanly when zero entries remain (avoids Java 8 ZipOutputStream ZipException)
 * - never treats a locked/unreadable archive (non-ZipException IOException) as corrupt
 *
 * @author JayDi85
 */
final class ZipArchiveRewriteHelper {

    // ZIP archive format specification (PKWARE APPNOTE 4.4.17.1) uses '/' inside archive entry names
    static final char ZIP_ENTRY_SEPARATOR = '/';
    private static final int BUFFER_SIZE = 64 * 1024;

    private ZipArchiveRewriteHelper() {
    }

    static byte[] readZipEntryBytes(ZipFile zip, ZipEntry entry) throws IOException {
        try (InputStream in = zip.getInputStream(entry)) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(
                    entry.getSize() > 0 && entry.getSize() <= 16L * 1024L * 1024L ? (int) entry.getSize() : 32 * 1024
            );
            byte[] buf = new byte[BUFFER_SIZE];
            int n;
            while ((n = in.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        }
    }

    /**
     * Rewrite an existing ZIP archive removing entriesToDelete and adding/replacing entriesToAdd using STORED entries.
     *
     * @return net byte size delta (newArchiveSize - oldArchiveSize)
     */
    static long rewriteZipArchive(Path archivePath,
                                  Set<String> entriesToDelete,
                                  Map<String, byte[]> entriesToAdd) throws IOException {
        Set<String> deleteSet = entriesToDelete == null ? Collections.emptySet() : entriesToDelete;
        Map<String, byte[]> addMap = entriesToAdd == null ? Collections.emptyMap() : entriesToAdd;
        if (deleteSet.isEmpty() && addMap.isEmpty()) {
            return 0L;
        }
        long oldSize = Files.isRegularFile(archivePath) ? Files.size(archivePath) : 0L;
        Path parent = archivePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Path tmpArchive = Files.createTempFile(parent, archivePath.getFileName() + ".", ".tmp");
        int entriesWritten = 0;
        boolean rewriteLoopCompleted = false;
        try {
            try (ZipFile existingZip = new ZipFile(archivePath.toFile());
                 ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmpArchive)))) {
                Set<String> writtenNames = new LinkedHashSet<>();
                Enumeration<? extends ZipEntry> en = existingZip.entries();
                while (en.hasMoreElements()) {
                    ZipEntry entry = en.nextElement();
                    if (entry.isDirectory()) {
                        continue;
                    }
                    String name = entry.getName();
                    if (deleteSet.contains(name) || addMap.containsKey(name) || !writtenNames.add(name)) {
                        continue;
                    }
                    byte[] data = readZipEntryBytes(existingZip, entry);
                    writeStoredBytes(zos, name, data);
                    entriesWritten++;
                }
                for (Map.Entry<String, byte[]> added : addMap.entrySet()) {
                    String name = added.getKey();
                    byte[] data = added.getValue();
                    if (name == null || data == null || data.length == 0 || !writtenNames.add(name)) {
                        continue;
                    }
                    writeStoredBytes(zos, name, data);
                    entriesWritten++;
                }
                rewriteLoopCompleted = true;
            } catch (ZipException e) {
                // Java 8 ZipOutputStream.close() throws ZipException when all entries were intentionally removed;
                // never swallow a ZipException thrown while opening or reading the existing archive
                if (!rewriteLoopCompleted || entriesWritten != 0) {
                    throw e;
                }
            }

            if (rewriteLoopCompleted && entriesWritten == 0) {
                Files.deleteIfExists(tmpArchive);
                Files.deleteIfExists(archivePath);
                return -oldSize;
            }

            long newSize = Files.size(tmpArchive);
            ImageStorage.moveReplacingWithRetry(tmpArchive, archivePath);
            return newSize - oldSize;
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tmpArchive);
            } catch (IOException ignored) {
                // best-effort temp cleanup
            }
            throw e;
        }
    }

    private static void writeStoredBytes(ZipOutputStream zos, String entryName, byte[] data) throws IOException {
        CRC32 crc = new CRC32();
        crc.update(data);
        ZipEntry entry = new ZipEntry(entryName);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(data.length);
        entry.setCompressedSize(data.length);
        entry.setCrc(crc.getValue());
        zos.putNextEntry(entry);
        zos.write(data);
        zos.closeEntry();
    }
}
