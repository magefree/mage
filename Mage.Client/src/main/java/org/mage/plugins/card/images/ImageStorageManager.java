package org.mage.plugins.card.images;

import mage.client.dialog.PreferencesDialog;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.storage.FolderImageStorage;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.storage.ZipImageStorage;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Images: manages the active card image storage instance and exclusive write locking
 * <p>
 * Responsibilities:
 * - caches the active ImageStorage (FolderImageStorage or ZipImageStorage) for the current images path and container mode
 * - automatically recreates the active storage when images path or folder/zip mode changes
 * - provides a factory for creating standalone storage instances (e.g. side-by-side migration or probing)
 * - coordinates an exclusive process-wide write lock so download, migration, and cleanup never mutate storage concurrently
 *
 * @author JayDi85
 */
public final class ImageStorageManager {

    private static final Logger LOGGER = Logger.getLogger(ImageStorageManager.class);

    private static final Object ACTIVE_STORAGE_LOCK = new Object();
    private static final ReentrantLock WRITE_LOCK = new ReentrantLock();

    private static ImageStorage activeStorage;
    private static Path activeRootPath;
    private static ImageStorageType activeStorageType;
    private static volatile String activeWriterOwner;

    private static volatile Path testOverrideRootPath;
    private static volatile ImageStorageType testOverrideStorageType;

    private ImageStorageManager() {
    }

    /**
     * Images: auto-closeable guard representing exclusive write ownership of the active image storage
     */
    public static final class WriteLockGuard implements AutoCloseable {
        private final String ownerName;
        private final AtomicBoolean released = new AtomicBoolean(false);

        private WriteLockGuard(String ownerName) {
            this.ownerName = ownerName;
        }

        public String getOwnerName() {
            return ownerName;
        }

        @Override
        public void close() {
            if (released.compareAndSet(false, true)) {
                if (WRITE_LOCK.isHeldByCurrentThread()) {
                    if (WRITE_LOCK.getHoldCount() == 1) {
                        activeWriterOwner = null;
                    }
                    WRITE_LOCK.unlock();
                }
            }
        }
    }

    /**
     * Create a standalone ImageStorage instance for the given directory and container type.
     */
    public static ImageStorage createStorage(Path rootPath, ImageStorageType type) {
        if (rootPath == null) {
            throw new IllegalArgumentException("Storage root path must not be null");
        }
        ImageStorageType effectiveType = type == null ? ImageStorageType.FOLDER : type;
        if (effectiveType == ImageStorageType.ZIP) {
            return new ZipImageStorage(rootPath);
        }
        return new FolderImageStorage(rootPath);
    }

    /**
     * Return the active ImageStorage matching current images settings (creating or switching it automatically on change).
     */
    public static ImageStorage getActiveStorage() {
        Path desiredRoot = resolveConfiguredRootPath();
        ImageStorageType desiredType = resolveConfiguredStorageType();

        synchronized (ACTIVE_STORAGE_LOCK) {
            if (activeStorage != null
                    && Objects.equals(activeRootPath, desiredRoot)
                    && activeStorageType == desiredType) {
                return activeStorage;
            }
            closeQuietly(activeStorage);
            activeStorage = createStorage(desiredRoot, desiredType);
            activeRootPath = desiredRoot;
            activeStorageType = desiredType;
            return activeStorage;
        }
    }

    /**
     * Clear cached directory or archive indexes on the active storage so subsequent lookups reflect disk changes.
     */
    public static void invalidateActiveIndex() {
        synchronized (ACTIVE_STORAGE_LOCK) {
            if (activeStorage != null) {
                activeStorage.invalidateIndex();
            }
        }
    }

    /**
     * Clear cached index for one set/container key on the active storage.
     */
    public static void invalidateActiveContainerIndex(String containerKey) {
        synchronized (ACTIVE_STORAGE_LOCK) {
            if (activeStorage != null) {
                activeStorage.invalidateContainerIndex(containerKey);
            }
        }
    }

    /**
     * Flush and close the cached active storage instance (e.g. on application shutdown or test teardown).
     */
    public static void closeActiveStorage() {
        synchronized (ACTIVE_STORAGE_LOCK) {
            closeQuietly(activeStorage);
            activeStorage = null;
            activeRootPath = null;
            activeStorageType = null;
        }
    }

    /**
     * Try to acquire exclusive write access immediately without blocking.
     *
     * @return WriteLockGuard to close in try-with-resources, or null if another writer currently holds the lock
     */
    public static WriteLockGuard tryLockForWrite(String ownerName) {
        String normalizedOwner = normalizeOwnerName(ownerName);
        if (!WRITE_LOCK.tryLock()) {
            return null;
        }
        activeWriterOwner = normalizedOwner;
        return new WriteLockGuard(normalizedOwner);
    }

    /**
     * Try to acquire exclusive write access within the given timeout.
     *
     * @return WriteLockGuard to close in try-with-resources, or null if timeout elapsed while busy
     */
    public static WriteLockGuard tryLockForWrite(String ownerName, long timeout, TimeUnit unit) throws InterruptedException {
        String normalizedOwner = normalizeOwnerName(ownerName);
        if (!WRITE_LOCK.tryLock(timeout, unit)) {
            return null;
        }
        activeWriterOwner = normalizedOwner;
        return new WriteLockGuard(normalizedOwner);
    }

    public static boolean isWriteLocked() {
        return WRITE_LOCK.isLocked();
    }

    public static String getActiveWriterOwner() {
        return WRITE_LOCK.isLocked() ? activeWriterOwner : null;
    }

    static void setActiveConfigOverrideForTests(Path rootPath, ImageStorageType storageType) {
        synchronized (ACTIVE_STORAGE_LOCK) {
            testOverrideRootPath = rootPath == null ? null : rootPath.toAbsolutePath().normalize();
            testOverrideStorageType = storageType;
            closeQuietly(activeStorage);
            activeStorage = null;
            activeRootPath = null;
            activeStorageType = null;
        }
    }

    static void clearActiveConfigOverrideForTests() {
        setActiveConfigOverrideForTests(null, null);
    }

    private static Path resolveConfiguredRootPath() {
        Path override = testOverrideRootPath;
        if (override != null) {
            return override;
        }
        return new File(CardImageUtils.getImagesDir()).toPath().toAbsolutePath().normalize();
    }

    private static ImageStorageType resolveConfiguredStorageType() {
        ImageStorageType override = testOverrideStorageType;
        if (override != null) {
            return override;
        }
        return ImageStorageType.fromSaveToZipFlag(PreferencesDialog.isSaveImagesToZip());
    }

    private static String normalizeOwnerName(String ownerName) {
        if (ownerName == null || ownerName.trim().isEmpty()) {
            return "Images operation";
        }
        return ownerName.trim();
    }

    private static void closeQuietly(ImageStorage storage) {
        if (storage == null) {
            return;
        }
        try {
            storage.close();
        } catch (IOException e) {
            LOGGER.warn("Can't close previous image storage cleanly: " + e.getMessage(), e);
        }
    }
}
