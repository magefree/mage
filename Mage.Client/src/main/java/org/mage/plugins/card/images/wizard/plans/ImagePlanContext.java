package org.mage.plugins.card.images.wizard.plans;

import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.DownloadPicturesService;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageType;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Images: shared execution context passed through every ImagePlanTask in an ImagePlan
 * <p>
 * Provides:
 * - current active root path, storage type, and format policy (updated in sequence as tasks succeed)
 * - lazy card/token catalog loading (injectable for fast database-free unit tests)
 * - pluggable storage settings persistence (defaults to ImageStorageConfig.saveStorageSettings)
 * - cancellation checks, worker thread count, and per-task progress reporting
 *
 * @author JayDi85
 */
public final class ImagePlanContext {

    /**
     * Images: persistence hook for applying updated image storage settings
     */
    @FunctionalInterface
    public interface StorageSettingsApplier {
        void apply(boolean useDefault, Path targetRoot, ImageStorageType storageType, ImageFormatPolicy formatPolicy);
    }

    private Path activeRootPath;
    private ImageStorageType activeStorageType;
    private ImageFormatPolicy activeFormatPolicy;
    private final Supplier<List<CardDownloadData>> catalogSupplier;
    private final StorageSettingsApplier settingsApplier;
    private final BooleanSupplier cancelCheck;
    private final ImagePlanProgressListener progressListener;
    private final int threads;
    private final boolean refreshClientCaches;

    private List<CardDownloadData> cachedCatalog;
    private int currentTaskIndex;
    private int totalTasks;

    private ImagePlanContext(Builder builder) {
        this.activeRootPath = builder.activeRootPath.toAbsolutePath().normalize();
        this.activeStorageType = builder.activeStorageType;
        this.activeFormatPolicy = builder.activeFormatPolicy;
        this.catalogSupplier = builder.catalogSupplier;
        this.settingsApplier = builder.settingsApplier;
        this.cancelCheck = builder.cancelCheck;
        this.progressListener = builder.progressListener;
        this.threads = builder.threads;
        this.refreshClientCaches = builder.refreshClientCaches;
    }

    public Path getActiveRootPath() {
        return activeRootPath;
    }

    public ImageStorageType getActiveStorageType() {
        return activeStorageType;
    }

    public ImageFormatPolicy getActiveFormatPolicy() {
        return activeFormatPolicy;
    }

    public int getThreads() {
        return threads;
    }

    public boolean isRefreshClientCaches() {
        return refreshClientCaches;
    }

    public boolean isCancelled() {
        return cancelCheck.getAsBoolean() || Thread.currentThread().isInterrupted();
    }

    public BooleanSupplier getCancelCheck() {
        return this::isCancelled;
    }

    public ImagePlanProgressListener getProgressListener() {
        return progressListener;
    }

    /**
     * Load or return the cached card+token catalog for catalog-driven migration/conversion tasks.
     */
    public synchronized List<CardDownloadData> getCatalog() {
        if (cachedCatalog == null) {
            List<CardDownloadData> loaded = catalogSupplier.get();
            cachedCatalog = loaded == null ? Collections.emptyList() : Collections.unmodifiableList(loaded);
        }
        return cachedCatalog;
    }

    /**
     * Open an isolated ImageStorage instance for the requested directory and type.
     * Caller must close the returned storage in try-with-resources.
     */
    public ImageStorage openStorage(Path rootPath, ImageStorageType type) {
        return ImageStorageManager.createStorage(rootPath, type);
    }

    /**
     * Persist updated storage settings and update this context's active state for subsequent tasks in the plan.
     */
    public void applyStorageSettings(boolean useDefault,
                                     Path targetRoot,
                                     ImageStorageType storageType,
                                     ImageFormatPolicy formatPolicy) {
        Path resolvedRoot = targetRoot != null
                ? targetRoot.toAbsolutePath().normalize()
                : (useDefault ? ImageStorageConfig.getDefaultImagesDir() : this.activeRootPath);
        ImageStorageType resolvedType = storageType != null ? storageType : this.activeStorageType;
        ImageFormatPolicy resolvedPolicy = formatPolicy != null ? formatPolicy : this.activeFormatPolicy;

        settingsApplier.apply(useDefault, resolvedRoot, resolvedType, resolvedPolicy);
        this.activeRootPath = resolvedRoot;
        this.activeStorageType = resolvedType;
        this.activeFormatPolicy = resolvedPolicy;
    }

    /**
     * Report per-item progress inside the currently executing task.
     */
    public void reportProgress(int currentItem, int totalItems, String detail) {
        progressListener.onTaskProgress(currentTaskIndex, totalTasks, currentItem, totalItems, detail);
    }

    void setTaskScope(int taskIndex, int totalTasks) {
        this.currentTaskIndex = taskIndex;
        this.totalTasks = totalTasks;
    }

    public static Builder builder(Path activeRootPath,
                                  ImageStorageType activeStorageType,
                                  ImageFormatPolicy activeFormatPolicy) {
        return new Builder(activeRootPath, activeStorageType, activeFormatPolicy);
    }

    public static final class Builder {
        private final Path activeRootPath;
        private final ImageStorageType activeStorageType;
        private final ImageFormatPolicy activeFormatPolicy;
        private Supplier<List<CardDownloadData>> catalogSupplier = DownloadPicturesService::buildFullDownloadCatalog;
        private StorageSettingsApplier settingsApplier = (useDefault, targetRoot, storageType, formatPolicy) ->
                ImageStorageConfig.saveStorageSettings(
                        useDefault,
                        useDefault ? null : targetRoot.toString(),
                        storageType,
                        formatPolicy
                );
        private BooleanSupplier cancelCheck = () -> false;
        private ImagePlanProgressListener progressListener = ImagePlanProgressListener.NOOP;
        private int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors()));
        private boolean refreshClientCaches = true;

        private Builder(Path activeRootPath,
                        ImageStorageType activeStorageType,
                        ImageFormatPolicy activeFormatPolicy) {
            if (activeRootPath == null || activeStorageType == null) {
                throw new IllegalArgumentException("Active root path and storage type must not be null");
            }
            this.activeRootPath = activeRootPath;
            this.activeStorageType = activeStorageType;
            this.activeFormatPolicy = activeFormatPolicy == null ? ImageFormatPolicy.AUTO : activeFormatPolicy;
        }

        public Builder catalog(List<CardDownloadData> catalog) {
            this.catalogSupplier = () -> catalog;
            return this;
        }

        public Builder catalogSupplier(Supplier<List<CardDownloadData>> catalogSupplier) {
            if (catalogSupplier != null) {
                this.catalogSupplier = catalogSupplier;
            }
            return this;
        }

        public Builder settingsApplier(StorageSettingsApplier settingsApplier) {
            if (settingsApplier != null) {
                this.settingsApplier = settingsApplier;
            }
            return this;
        }

        public Builder cancelCheck(BooleanSupplier cancelCheck) {
            this.cancelCheck = cancelCheck == null ? () -> false : cancelCheck;
            return this;
        }

        public Builder progressListener(ImagePlanProgressListener progressListener) {
            this.progressListener = progressListener == null ? ImagePlanProgressListener.NOOP : progressListener;
            return this;
        }

        public Builder threads(int threads) {
            this.threads = Math.max(1, threads);
            return this;
        }

        public Builder refreshClientCaches(boolean refreshClientCaches) {
            this.refreshClientCaches = refreshClientCaches;
            return this;
        }

        public ImagePlanContext build() {
            return new ImagePlanContext(this);
        }
    }
}
