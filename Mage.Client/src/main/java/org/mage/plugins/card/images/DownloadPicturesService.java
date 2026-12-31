package org.mage.plugins.card.images;

import mage.cards.ExpansionSet;
import mage.cards.Sets;
import mage.cards.repository.CardCriteria;
import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.cards.repository.TokenRepository;
import mage.client.MageFrame;
import mage.client.dialog.CheckDeckImagesDialog;
import mage.client.dialog.DownloadImagesDialog;
import mage.client.dialog.ImagesStorageWizardDialog;
import mage.client.dialog.PreferencesDialog;
import mage.client.remote.XmageURLConnection;
import mage.client.util.CardLanguage;
import mage.client.util.GUISizeHelper;
import mage.client.util.sets.ConstructedFormats;
import mage.util.ThreadUtils;
import mage.util.XmageThreadFactory;
import org.apache.log4j.Logger;
import org.mage.plugins.card.dl.DownloadServiceInfo;
import org.mage.plugins.card.dl.sources.*;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.storage.ImageStorageScanResult;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsRunner;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.diag.ImageHealthSeverity;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.utils.CardImageUtils;

import javax.swing.*;
import java.awt.event.ItemEvent;
import java.io.*;
import java.net.MalformedURLException;
import java.net.SocketException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.file.AccessDeniedException;
import java.util.List;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

import static org.mage.plugins.card.utils.CardImageUtils.getImagesDir;

/**
 * App GUI: card images downloader service (for GUI control see DownloadImagesDialog)
 *
 * @author JayDi85
 */
public class DownloadPicturesService extends DefaultBoundedRangeModel implements DownloadServiceInfo, Runnable {

    private static DownloadPicturesService instance = null;

    private static final Logger logger = Logger.getLogger(DownloadPicturesService.class);

    private static final String ALL_IMAGES = "- ALL images from selected source (can be slow)";
    private static final String ALL_MODERN_IMAGES = "- MODERN images (can be slow)";
    private static final String ALL_STANDARD_IMAGES = "- STANDARD images";
    private static final String ALL_TOKENS = "- TOKEN images";
    private static final String ALL_BASICS = "- BASIC LAND images";
    private static final String SELECTED_DECK_CARDS = "- SELECTED deck cards";
    private static final String USED_MISSING_CARDS = "- USED missing cards";
    private static final String STOPPING_DOWNLOAD_MESSAGE = "Stopping download, please wait...";
    private static final String STOPPING_LOAD_MESSAGE = "Stopping, please wait...";

    private static final List<String> basicList = Arrays.asList("Plains", "Island", "Swamp", "Mountain", "Forest");

    private static final int MAX_ERRORS_COUNT_BEFORE_CANCEL = 50;
    private static final int MAX_NETWORK_ERRORS_IN_ROW_BEFORE_CANCEL = 300; // images without any successful download between them
    private static final int ARCHIVES_SAVE_PERIOD_SECS = 30;
    private static final int STATS_PROGRESS_STEP = 500; // refresh stats progress after each N cards
    private static final int DEFAULT_DOWNLOAD_THREADS = 5;

    // files smaller than this threshold are decoded during missing-cards scan to catch HTML error pages / broken stubs
    // (valid small images like Scryfall thumb WebP pass ImageFormat.decode cleanly)
    private static final int SMALL_FILE_VERIFY_THRESHOLD_BYTES = 1024 * 5;

    private final DownloadImagesDialog uiDialog;
    private ImagesToolsLock.LockHandle lockHandle;
    private volatile boolean needCancel; // set from GUI thread, read by worker threads
    private volatile boolean loadingMissing; // from background missing-cards scan/recalc start until its EDT finish
    private volatile boolean downloadRunning; // from start button until the finish GUI update (lists must not be changed)
    private boolean stoppingLoad; // user requested stop while loadingMissing is active (swing thread only)
    private boolean stoppingDownload; // user requested stop while downloadRunning is active (swing thread only)
    private boolean lastDownloadStoppedByUser; // previous download ended by user stop (swing thread only)
    private boolean ignoreRedownloadToggle; // suppress listener when programmatically updating checkbox (swing thread only)
    private boolean closeAfterLoadStop; // close dialog once initial loadingMissing worker exits (swing thread only)
    private boolean reloadAfterBusy; // dialog re-opened while a previous download or scan was finishing (swing thread only)
    private volatile CountDownLatch activeLoadLatch = new CountDownLatch(0);
    private final AtomicInteger errorCount = new AtomicInteger(); // increased by download threads
    private final AtomicInteger networkErrorsInRow = new AtomicInteger(); // failed images (http errors), reset by any good image
    private final AtomicBoolean rateLimitStop = new AtomicBoolean(); // server's rate limit error (HTTP 429), download stopped
    private final Set<String> changedContainers = ConcurrentHashMap.newKeySet(); // set/TOK keys modified by download threads (flushed per container)
    private final XmageThreadFactory scanThreadFactory = new XmageThreadFactory(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_SCAN, true);
    private int cardIndex;
    private DownloadLog downloadLog; // details of the last download (debug only)

    private final List<CardInfo> cardsAll = Collections.synchronizedList(new ArrayList<>());
    private final List<CardDownloadData> cardsMissing = Collections.synchronizedList(new ArrayList<>());
    private final List<CardDownloadData> cardsDownloadQueue = Collections.synchronizedList(new ArrayList<>());
    private final List<CardDownloadData> customDownloadCards = Collections.synchronizedList(new ArrayList<>());
    private volatile String customDownloadTitle = "";
    private volatile boolean usedMissingDownloadMode = false;
    private final UsedMissingImagesTracker.MissingCountListener missingUsedImagesListener = this::onMissingUsedImagesChanged;

    private final List<String> selectedSets = new ArrayList<>();
    private CardImageSource selectedSource;

    private final Object sync = new Object();

    enum DownloadSources {
        WIZARDS("1. wizards.com - low quality, cards only", WizardCardsImageSource.instance),
        SCRYFALL_BIG("2a. scryfall.com - BIG: high quality (~9 GB)", ScryfallImageSource.getInstance()),
        SCRYFALL_NORM("2b. scryfall.com - normal: good quality (~6 GB)", ScryfallImageSourceNormal.getInstance()),
        SCRYFALL_SMALL("2c. scryfall.com - small: low quality, unreadable text (~1 GB)", ScryfallImageSourceSmall.getInstance()),
        GRAB_BAG("3. GrabBag - unofficial STAR WARS + Arena Tutorial cards", GrabbagImageSource.instance);

        private final String text;
        private final CardImageSource source;

        DownloadSources(String text, CardImageSource sourceInstance) {
            this.text = text;
            this.source = sourceInstance;
        }

        public CardImageSource getSource() {
            return source;
        }

        @Override
        public String toString() {
            return text;
        }

    }

    public static DownloadPicturesService getInstance() {
        return instance;
    }

    public static void startDownloadForCards(List<CardDownloadData> cardsToDownload, String titleHint) {
        if (cardsToDownload == null || cardsToDownload.isEmpty()) {
            startDownload();
            return;
        }
        startDownloadInternal(cardsToDownload, titleHint, false);
    }

    /**
     * Open Download Images dialog preloaded with all missing recently used card/token images tracked in this session.
     * If Download Images is already open and idle, switches it directly into used-missing-cards mode.
     */
    public static void startDownloadForUsedCards() {
        startDownloadInternal(null, "Used cards without images", true);
    }

    public static void startDownload() {
        startDownloadInternal(null, null, false);
    }

    private static void startDownloadInternal(List<CardDownloadData> customCards, String titleHint, boolean usedMissingMode) {
        ThreadUtils.runInSwingThread(() -> startDownloadInternalOnEdt(customCards, titleHint, usedMissingMode));
    }

    private static void startDownloadInternalOnEdt(List<CardDownloadData> customCards, String titleHint, boolean usedMissingMode) {

        // If Download Images is already open, focus it (and switch to used-missing mode if requested while idle)
        if (instance != null && (instance.uiDialog.isVisible() || instance.uiDialog.isIcon())) {
            ImagesToolsLock.focusInternalFrame(instance.uiDialog);
            if (usedMissingMode && !instance.downloadRunning && !instance.loadingMissing) {
                instance.switchToUsedMissingCardsMode();
            }
            return;
        }

        // Re-opening while a previously cancelled download or scan is finishing reuses the existing DOWNLOAD_IMAGES lock
        boolean reopeningFinishingWork = instance != null && (instance.downloadRunning || instance.loadingMissing);
        if (!reopeningFinishingWork && !ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.DOWNLOAD_IMAGES)) {
            return;
        }

        // workaround to keep first db connection in main thread (not images thread) - so it will keep connection after close
        // TODO: no needs?
        CardRepository.instance.getNonLandAndNonCreatureNames();

        // load images info in background task
        if (instance == null) {
            instance = new DownloadPicturesService();
        }

        if (!reopeningFinishingWork || instance.lockHandle == null) {
            ImagesToolsLock.LockHandle handle = ImagesToolsLock.tryAcquireOrNotify(
                    ImagesToolsLock.Tool.DOWNLOAD_IMAGES,
                    instance::isDialogOrDownloadActive,
                    () -> ImagesToolsLock.focusInternalFrame(instance.uiDialog),
                    instance::getActiveLockDescription
            );
            if (handle == null) {
                return;
            }
            instance.lockHandle = handle;
        }

        instance.usedMissingDownloadMode = usedMissingMode;
        instance.setCustomDownloadList(usedMissingMode ? null : customCards, titleHint);

        // refresh ui
        instance.uiDialog.setGlobalInfo("Initializing image download...");
        instance.uiDialog.getProgressBar().setValue(0);
        instance.showInitialStorageSummary();

        // load images info in background task (or after the previous download/scan finished)
        if (instance.prepareDialogOpen()) {
            instance.loadMissingCardsInBackground();
        }

        // show control dialog
        try {
            instance.uiDialog.showDialog(() -> {
                // two-step: stop active download/scan with stats refresh first, close when idle
                doStopOrClose();
            });
        } catch (RuntimeException ex) {
            if (!instance.downloadRunning && !instance.loadingMissing) {
                instance.releaseLockHandle();
            }
            throw ex;
        }
    }

    private boolean isDialogOrDownloadActive() {
        return uiDialog.isVisible() || uiDialog.isIcon() || downloadRunning || loadingMissing;
    }

    private String getActiveLockDescription() {
        if (!uiDialog.isVisible() && !uiDialog.isIcon() && downloadRunning) {
            return ImagesToolsLock.Tool.DOWNLOAD_IMAGES.getDisplayName() + " - finishing save";
        }
        return ImagesToolsLock.Tool.DOWNLOAD_IMAGES.getDisplayName();
    }

    private void releaseLockHandle() {
        ImagesToolsLock.LockHandle handle = this.lockHandle;
        this.lockHandle = null;
        if (handle != null) {
            handle.release();
        }
    }

    private void setCustomDownloadList(List<CardDownloadData> customCards, String titleHint) {
        synchronized (customDownloadCards) {
            customDownloadCards.clear();
            if (customCards != null) {
                Set<CardDownloadData> unique = new LinkedHashSet<>();
                for (CardDownloadData data : customCards) {
                    if (data != null) {
                        unique.add(new CardDownloadData(data));
                    }
                }
                customDownloadCards.addAll(unique);
            }
        }
        this.customDownloadTitle = titleHint == null ? "" : titleHint.trim();
    }

    private boolean isCustomDownloadMode() {
        return !customDownloadCards.isEmpty();
    }

    private boolean isCustomOrUsedDownloadMode() {
        return isCustomDownloadMode() || usedMissingDownloadMode;
    }

    private void onMissingUsedImagesChanged(int count) {
        if (!downloadRunning && !loadingMissing && uiDialog.isShowingControls()) {
            uiDialog.setUsedMissingCount(count, isCustomOrUsedDownloadMode());
        }
    }

    void switchToUsedMissingCardsMode() {
        if (this.downloadRunning || this.loadingMissing) {
            return;
        }
        this.usedMissingDownloadMode = true;
        setCustomDownloadList(null, "Used cards without images");
        this.lastDownloadStoppedByUser = false;
        setNeedCancel(false);
        loadMissingCardsInBackground();
    }

    static private void doStopOrClose() {
        if (instance != null) {
            instance.stopOrClose();
        }
    }

    private void setDialogBusy(boolean busy, boolean stopping) {
        if (busy) {
            this.uiDialog.enableActionControls(false);
            this.uiDialog.getStartButton().setEnabled(false);
            this.uiDialog.getCancelButton().setEnabled(!stopping);
            this.uiDialog.getCancelButton().setText(stopping ? "Stopping..." : "Stop");
            this.uiDialog.getStopButton().setEnabled(!stopping);
            this.uiDialog.getStopButton().setText(stopping ? "Stopping..." : "Stop");
        } else {
            this.uiDialog.enableActionControls(true);
            this.uiDialog.getStartButton().setEnabled(true);
            this.uiDialog.getCancelButton().setEnabled(true);
            this.uiDialog.getCancelButton().setText("Close");
            this.uiDialog.getStopButton().setEnabled(true);
            this.uiDialog.getStopButton().setText("Close");
        }
    }

    private void setRedownloadCheckboxSilently(boolean selected) {
        this.ignoreRedownloadToggle = true;
        try {
            uiDialog.getRedownloadCheckbox().setSelected(selected);
        } finally {
            this.ignoreRedownloadToggle = false;
        }
    }

    void stopOrClose() {
        if (this.downloadRunning) {
            // Step 1: stop active download, keep dialog open to save archives and refresh stats
            setNeedCancel(true);
            this.reloadAfterBusy = false;
            if (!this.stoppingDownload) {
                this.stoppingDownload = true;
                setDialogBusy(true, true);
                if (!this.rateLimitStop.get()) {
                    updateGlobalMessage(STOPPING_DOWNLOAD_MESSAGE);
                }
            }
            return;
        }
        if (this.loadingMissing) {
            // Step 1: stop background scan/recalculation and wait for worker exit
            setNeedCancel(true);
            this.reloadAfterBusy = false;
            if (!this.uiDialog.isShowingControls()) {
                // Initial loading before main controls appeared: close once the scan worker exits
                this.closeAfterLoadStop = true;
            }
            if (!this.stoppingLoad) {
                this.stoppingLoad = true;
                setDialogBusy(true, true);
                updateGlobalMessage(STOPPING_LOAD_MESSAGE);
            }
            return;
        }
        // Step 2: no active work -> close the dialog cleanly
        setNeedCancel(false);
        this.reloadAfterBusy = false;
        uiDialog.hideDialog();
        setDialogBusy(false, false);
        releaseLockHandle();
    }

    /**
     * Dialog open (swing thread only)
     * <p>
     * If a previous download or scan is still finishing (cancel, archives save, stats), its lists must not
     * be changed or cleared, so the missing cards will be loaded after the finish (see run)
     *
     * @return true if can load missing cards now
     */
    boolean prepareDialogOpen() {
        if (this.downloadRunning || this.loadingMissing) {
            this.reloadAfterBusy = true;
            updateGlobalMessage(this.downloadRunning
                    ? "Stopping the previous download, please wait..."
                    : "Stopping the previous scan, please wait...");
            return false;
        }
        setNeedCancel(false);
        resetErrorCount();
        this.stoppingLoad = false;
        this.stoppingDownload = false;
        this.lastDownloadStoppedByUser = false;
        this.closeAfterLoadStop = false;
        setDialogBusy(false, false);
        return true;
    }

    /**
     * Find missing cards in background (tests can override it to work without cards database)
     */
    void loadMissingCardsInBackground() {
        if (this.loadingMissing || this.downloadRunning) {
            return;
        }
        this.loadingMissing = true;
        this.stoppingLoad = false;
        this.closeAfterLoadStop = false;
        final CountDownLatch latch = new CountDownLatch(1);
        this.activeLoadLatch = latch;
        setDialogBusy(true, false);

        Thread worker = scanThreadFactory.newThread(() -> {
            try {
                findMissingCards();
            } finally {
                latch.countDown();
            }
        });
        worker.start();
    }

    private void updateGlobalMessageIfActive(String text) {
        SwingUtilities.invokeLater(() -> {
            if (!isNeedCancel()) {
                this.uiDialog.setGlobalInfo(text);
            }
        });
    }

    @Override
    public boolean isNeedCancel() {
        return this.needCancel
                || (this.errorCount.get() > MAX_ERRORS_COUNT_BEFORE_CANCEL)
                || (this.networkErrorsInRow.get() > MAX_NETWORK_ERRORS_IN_ROW_BEFORE_CANCEL)
                || Thread.currentThread().isInterrupted();
    }

    void setNeedCancel(boolean needCancel) {
        this.needCancel = needCancel;
    }

    @Override
    public void incErrorCount() {
        if (this.errorCount.incrementAndGet() == MAX_ERRORS_COUNT_BEFORE_CANCEL + 1) {
            logger.warn("Too many errors (> " + MAX_ERRORS_COUNT_BEFORE_CANCEL + ") in images download. Stop.");
        }
    }

    /**
     * Network errors, safe to skip
     * Some sets or images can be missing on the server,
     * so it's not a critical error until too many errors in a row
     * (example: dead or blocked server)
     */
    private void incNetworkErrorCount() {
        if (this.networkErrorsInRow.incrementAndGet() == MAX_NETWORK_ERRORS_IN_ROW_BEFORE_CANCEL + 1) {
            logger.warn("Too many failed images in a row (> " + MAX_NETWORK_ERRORS_IN_ROW_BEFORE_CANCEL + ") in images download. Stop.");
        }
    }

    private void resetErrorCount() {
        this.errorCount.set(0);
        this.networkErrorsInRow.set(0);
    }

    @Override
    public void stopOnRateLimit(String url, String retryAfter) {
        setNeedCancel(true);

        // can be called by many download threads, so inform one time only
        if (!this.rateLimitStop.compareAndSet(false, true)) {
            return;
        }
        String host = url;
        try {
            host = new URL(url).getHost();
        } catch (MalformedURLException ignore) {
        }
        String message = "Download stopped: too many requests to " + host
                + " (HTTP 429), wait a minute and start the download again";
        logger.error("Images: " + message + ", url: " + url + ", retry after: " + (retryAfter == null ? "unknown" : retryAfter + " secs"));
        if (this.downloadLog != null) {
            this.downloadLog.add("ERROR: rate limit (HTTP 429), download stopped, url: " + url + ", retry after: " + retryAfter);
        }
        updateGlobalMessage(message);
    }

    public DownloadPicturesService() {
        ThreadUtils.ensureRunInGUISwingThread();

        // init service and dialog
        uiDialog = createDialog();

        // SOURCES - scryfall normal is default source
        DownloadSources defaultSource = DownloadSources.SCRYFALL_NORM;
        uiDialog.getSourcesCombo().setModel(new DefaultComboBoxModel(DownloadSources.values()));
        uiDialog.getSourcesCombo().setSelectedItem(defaultSource);
        selectedSource = defaultSource.getSource();
        uiDialog.getSourcesCombo().addItemListener((ItemEvent event) -> {
            if (event.getStateChange() == ItemEvent.SELECTED) {
                comboboxSourceSelected(event);
            }
        });

        // LANGUAGES
        uiDialog.getLaunguagesCombo().setModel(new DefaultComboBoxModel(CardLanguage.values()));
        uiDialog.getLaunguagesCombo().setSelectedItem(PreferencesDialog.getPrefImagesLanguage());
        reloadLanguagesForSelectedSource();

        // DOWNLOAD THREADS
        uiDialog.getDownloadThreadsCombo().setModel(new DefaultComboBoxModel<>(new String[]{"10", "9", "8", "7", "6", "5", "4", "3", "2", "1"}));
        uiDialog.getDownloadThreadsCombo().setSelectedItem(String.valueOf(DEFAULT_DOWNLOAD_THREADS));

        // REDOWNLOAD
        uiDialog.getRedownloadCheckbox().setSelected(false);
        uiDialog.getRedownloadCheckbox().addItemListener(this::checkboxRedowloadChanged);

        // SETS (fills after source and language select)
        //uiDialog.getSetsCombo().setModel(new DefaultComboBoxModel(DownloadSources.values()));
        uiDialog.getSetsCombo().addItemListener((ItemEvent event) -> {
            if (event.getStateChange() == ItemEvent.SELECTED) {
                comboboxSetSelected(event);
            }
        });

        // BUTTON START
        uiDialog.getStartButton().addActionListener(e -> {
            if (downloadRunning || loadingMissing) {
                return;
            }
            // selected language setup
            if (selectedSource != null) {
                if (selectedSource.isLanguagesSupport()) {
                    selectedSource.setCurrentLanguage((CardLanguage) uiDialog.getLaunguagesCombo().getSelectedItem());
                }
            }

            // run
            this.stoppingDownload = false;
            this.lastDownloadStoppedByUser = false;
            setDialogBusy(true, false);
            setNeedCancel(false); // a new start after a stop by errors (rate limit, storage) in the same dialog
            downloadRunning = true;
            new Thread(DownloadPicturesService.this).start();
        });

        // BUTTON STOP / CLOSE (dialog, loading, and Esc key)
        uiDialog.setCancelAction(this::stopOrClose);
        uiDialog.getCancelButton().addActionListener(e -> stopOrClose());
        uiDialog.getStopButton().addActionListener(e -> stopOrClose());
        uiDialog.setUsedMissingAction(this::switchToUsedMissingCardsMode);
        UsedMissingImagesTracker.registerListener(missingUsedImagesListener);

        // STORAGE STRIP NAVIGATION (100% offline wizard & deck image checker)
        uiDialog.setNavigationActions(
                () -> {
                    if (!downloadRunning && !loadingMissing) {
                        stopOrClose();
                        ImagesStorageWizardDialog.showDiagnosticsDialog();
                    }
                },
                () -> {
                    if (!downloadRunning && !loadingMissing) {
                        stopOrClose();
                        ImagesStorageWizardDialog.showWizardDialog();
                    }
                },
                () -> {
                    if (!downloadRunning && !loadingMissing) {
                        stopOrClose();
                        CheckDeckImagesDialog.showDialog();
                    }
                }
        );
    }

    private void showInitialStorageSummary() {
        String activeDir = CardImageUtils.getImagesDir();
        String storageModeLabel = ImageStorageType.fromSaveToZipFlag(PreferencesDialog.isSaveImagesToZip()).getShortDisplayName();
        String policyLabel = formatPolicyShortLabel(ImageStorageConfig.getFormatPolicy());
        String initialSummary = "Storage: " + truncatePathForStrip(activeDir) + "  |  " + storageModeLabel + "  |  Format: " + policyLabel;
        ThreadUtils.runInSwingThread(() -> {
            uiDialog.setStorageSummary(initialSummary, activeDir);
            uiDialog.setStorageWarning(null);
        });
    }

    private static final class StorageStatusSnapshot {
        final String summary;
        final String tooltip;
        final String warning;

        StorageStatusSnapshot(String summary, String tooltip, String warning) {
            this.summary = summary;
            this.tooltip = tooltip;
            this.warning = warning;
        }
    }

    private StorageStatusSnapshot captureStorageStatus(BooleanSupplier cancelCheck) {
        try {
            if (cancelCheck != null && cancelCheck.getAsBoolean()) {
                return null;
            }
            ImageCollectionSnapshot snapshot = ImagesStorageWizardDialog.captureActiveSnapshot();
            if (cancelCheck != null && cancelCheck.getAsBoolean()) {
                return null;
            }
            ImageDiagnosticsReport quickReport = new ImageDiagnosticsRunner().run(
                    snapshot, ImageDiagnosticsMode.QUICK,
                    cancelCheck != null ? cancelCheck : () -> false,
                    null
            );
            if (cancelCheck != null && cancelCheck.getAsBoolean()) {
                return null;
            }
            return new StorageStatusSnapshot(
                    formatStorageSummary(snapshot),
                    snapshot.getRootPath().toString(),
                    formatStorageWarning(quickReport)
            );
        } catch (Throwable t) {
            logger.warn("Images: failed to capture storage status strip - " + t.getMessage(), t);
            return null;
        }
    }

    private void applyStorageStatus(StorageStatusSnapshot status) {
        if (status != null) {
            uiDialog.setStorageSummary(status.summary, status.tooltip);
            uiDialog.setStorageWarning(status.warning);
        }
    }

    public static String formatStorageSummary(ImageCollectionSnapshot snapshot) {
        if (snapshot == null) {
            return "Storage: unavailable";
        }
        String path = truncatePathForStrip(snapshot.getRootPath().toString());
        String mode = snapshot.getConfiguredStorageType().getShortDisplayName();
        ImageStorageScanResult scan = snapshot.getScanResult();
        String stats;
        if (scan == null || scan.getTotalImageFiles() == 0) {
            stats = "empty";
        } else {
            stats = ImageCollectionUtilityFiles.formatBytes(scan.getTotalBytes())
                    + ", " + String.format(Locale.ENGLISH, "%,d", scan.getTotalImageFiles()) + " images";
        }
        String policy = formatPolicyShortLabel(snapshot.getConfiguredFormatPolicy());
        return "Storage: " + path + "  |  " + mode + " (" + stats + ")  |  Format: " + policy;
    }

    public static String formatStorageWarning(ImageDiagnosticsReport report) {
        if (report == null || !report.hasErrorsOrWarnings()) {
            return null;
        }
        List<ImageHealthIssue> actionable = new ArrayList<>();
        for (ImageHealthIssue issue : report.getIssues()) {
            if (issue.getSeverity() != ImageHealthSeverity.INFO) {
                actionable.add(issue);
            }
        }
        if (actionable.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Found ").append(actionable.size()).append(" collection issue(s): ");
        int shown = Math.min(2, actionable.size());
        for (int i = 0; i < shown; i++) {
            if (i > 0) {
                sb.append("; ");
            }
            sb.append(actionable.get(i).getSummary());
        }
        if (actionable.size() > shown) {
            sb.append(" (+").append(actionable.size() - shown).append(" more)");
        }
        sb.append(" - click 'Check / Fix...' to review.");
        return sb.toString();
    }

    private static String formatPolicyShortLabel(ImageFormatPolicy policy) {
        return policy == ImageFormatPolicy.JPG ? "JPG" : "Auto";
    }

    private static String truncatePathForStrip(String path) {
        if (path == null) {
            return "";
        }
        if (path.length() <= 38) {
            return path;
        }
        return "..." + path.substring(path.length() - 35);
    }

    public void findMissingCards() {
        this.loadingMissing = true;
        final boolean customMode = isCustomDownloadMode();
        final boolean usedMissingMode = !customMode && this.usedMissingDownloadMode;
        final boolean targetedMode = customMode || usedMissingMode;
        final boolean redownloadSelected = !targetedMode && uiDialog.getRedownloadCheckbox().isSelected();
        final List<CardInfo> loadedAll = new ArrayList<>();
        final List<CardDownloadData> loadedMissing = new ArrayList<>();
        String storageError = null;
        StorageStatusSnapshot storageStatus = null;
        Throwable failure = null;
        boolean completed = false;
        try {
            if (isNeedCancel()) {
                return;
            }
            updateGlobalMessageIfActive("Loading...");

            if (targetedMode) {
                if (!downloadRunning) {
                    updateGlobalMessageIfActive("Checking images storage...");
                    storageError = CardImageUtils.checkImagesFolderWritable();
                    if (storageError != null) {
                        logger.error(storageError);
                    }
                    if (!isNeedCancel()) {
                        storageStatus = captureStorageStatus(this::isNeedCancel);
                    }
                }
                if (isNeedCancel()) {
                    return;
                }
                if (usedMissingMode) {
                    updateGlobalMessageIfActive("Resolving missing used cards...");
                    loadedMissing.addAll(UsedMissingImagesTracker.resolveMissingDownloadData(ImageStorageManager.getActiveStorage()));
                } else {
                    synchronized (customDownloadCards) {
                        loadedMissing.addAll(customDownloadCards);
                    }
                }
                completed = true;
                return;
            }

            updateGlobalMessageIfActive("Loading cards list...");
            loadedAll.addAll(CardRepository.instance.findCards(
                    new CardCriteria().nightCard(null) // meld cards need to be in the target cards, so we allow for night cards
            ));
            if (isNeedCancel()) {
                return;
            }

            // storage check before missing search (e.g. delete broken archives, so a download will save to a new file)
            // (dialog loads lists after the previous download finished only, see prepareDialogOpen)
            if (!downloadRunning && !ImageStorageManager.isWriteLocked()) {
                updateGlobalMessageIfActive("Checking images storage...");
                storageError = CardImageUtils.checkImagesFolderWritable();
                if (storageError != null) {
                    logger.error(storageError);
                }
                CardImageUtils.checkAndFixImageFiles();
                if (!isNeedCancel()) {
                    storageStatus = captureStorageStatus(this::isNeedCancel);
                }
            }
            if (isNeedCancel()) {
                return;
            }

            updateGlobalMessageIfActive("Finding missing images...");
            loadedMissing.addAll(computeMissingCardsForService(loadedAll, redownloadSelected, this::isNeedCancel));
            if (isNeedCancel()) {
                return;
            }

            updateGlobalMessageIfActive("Finding available sets from selected source...");
            completed = true;
        } catch (Throwable t) {
            logger.error("Images: failed to load missing cards - " + t.getMessage(), t);
            failure = t;
        } finally {
            final String finalStorageError = storageError;
            final StorageStatusSnapshot finalStorageStatus = storageStatus;
            final Throwable finalFailure = failure;
            final boolean finalCompleted = completed;
            final boolean wasCancelled = isNeedCancel();
            SwingUtilities.invokeLater(() -> finishLoadingOnEdt(() -> {
                if (finalCompleted && !wasCancelled) {
                    this.cardsAll.clear();
                    this.cardsAll.addAll(loadedAll);
                    this.cardsMissing.clear();
                    this.cardsMissing.addAll(loadedMissing);
                    this.cardsDownloadQueue.clear();
                    if (targetedMode) {
                        setRedownloadCheckboxSilently(false);
                        this.uiDialog.getRedownloadCheckbox().setEnabled(false);
                    } else {
                        this.uiDialog.getRedownloadCheckbox().setEnabled(true);
                    }
                    this.uiDialog.getSetsCombo().setModel(new DefaultComboBoxModel<>(getSetsForCurrentImageSource()));
                    reloadCardsToDownload(this.uiDialog.getSetsCombo().getSelectedItem().toString());
                    applyStorageStatus(finalStorageStatus);
                    this.uiDialog.setUsedMissingCount(UsedMissingImagesTracker.getMissingCount(), targetedMode);
                    updateGlobalMessage(finalStorageError == null ? "" : finalStorageError);
                    this.uiDialog.showDownloadControls(true);
                } else if (finalFailure != null) {
                    updateGlobalMessage("Failed to load missing images: " + finalFailure.getMessage());
                    this.uiDialog.showDownloadControls(true);
                }
            }));
        }
    }

    private void finishLoadingOnEdt(Runnable onComplete) {
        this.loadingMissing = false;
        this.stoppingLoad = false;
        boolean shouldClose = this.closeAfterLoadStop;
        this.closeAfterLoadStop = false;
        boolean shouldReload = this.reloadAfterBusy;
        this.reloadAfterBusy = false;

        if (!this.downloadRunning) {
            if (!shouldReload) {
                setNeedCancel(false);
            }
            setDialogBusy(false, false);
        }
        if (shouldClose) {
            updateGlobalMessage("");
            uiDialog.hideDialog();
            if (!this.downloadRunning) {
                releaseLockHandle();
            }
            return;
        }
        if (shouldReload) {
            if (prepareDialogOpen()) {
                loadMissingCardsInBackground();
            }
            return;
        }
        if (onComplete != null) {
            onComplete.run();
        }
    }

    DownloadImagesDialog createDialog() {
        return new DownloadImagesDialog();
    }

    /**
     * Prepare download data without cards database and dialog (for tests, see findMissingCards)
     */
    void prepareDownloadForTests(CardImageSource source, List<CardDownloadData> missingCards, int downloadThreads) {
        this.usedMissingDownloadMode = false;
        setCustomDownloadList(null, null);
        this.selectedSource = source;
        this.cardsMissing.clear();
        this.cardsMissing.addAll(missingCards);
        this.uiDialog.getDownloadThreadsCombo().setSelectedItem(String.valueOf(downloadThreads));
        this.uiDialog.getSetsCombo().setModel(new DefaultComboBoxModel<>(getSetsForCurrentImageSource()));
        reloadCardsToDownload(this.uiDialog.getSetsCombo().getSelectedItem().toString());
    }

    void prepareCustomDownloadForTests(CardImageSource source, List<CardDownloadData> targetCards, String titleHint, int downloadThreads) {
        this.usedMissingDownloadMode = false;
        setCustomDownloadList(targetCards, titleHint);
        this.selectedSource = source;
        this.cardsMissing.clear();
        synchronized (customDownloadCards) {
            this.cardsMissing.addAll(customDownloadCards);
        }
        this.uiDialog.getDownloadThreadsCombo().setSelectedItem(String.valueOf(downloadThreads));
        this.uiDialog.getSetsCombo().setModel(new DefaultComboBoxModel<>(getSetsForCurrentImageSource()));
        reloadCardsToDownload(this.uiDialog.getSetsCombo().getSelectedItem().toString());
    }

    List<CardDownloadData> getDownloadQueueForTests() {
        return new ArrayList<>(this.cardsDownloadQueue);
    }

    List<CardDownloadData> getCardsMissingForTests() {
        return this.cardsMissing;
    }

    String getGlobalMessageForTests() {
        return this.uiDialog.getGlobalInfo();
    }

    String getCurrentInfoForTests() {
        return this.uiDialog.getCurrentInfo();
    }

    boolean isStartButtonEnabledForTests() {
        return this.uiDialog.getStartButton().isEnabled();
    }

    DownloadImagesDialog getDialogForTests() {
        return this.uiDialog;
    }

    void setCardsAllForTests(List<CardInfo> allCards) {
        this.cardsAll.clear();
        if (allCards != null) {
            this.cardsAll.addAll(allCards);
        }
    }

    boolean isLoadingMissingForTests() {
        return this.loadingMissing;
    }

    boolean awaitActiveLoadForTests(long timeoutMillis) throws InterruptedException {
        CountDownLatch latch = this.activeLoadLatch;
        return latch == null || latch.await(timeoutMillis, TimeUnit.MILLISECONDS);
    }

    List<CardDownloadData> computeMissingCardsForService(List<CardInfo> allCards, boolean redownloadMode, BooleanSupplier cancelCheck) {
        return prepareMissingCards(allCards, redownloadMode, cancelCheck);
    }

    File getDownloadLogFileForTests() {
        return this.downloadLog == null ? null : this.downloadLog.getFile();
    }

    CardImageSource getSelectedSourceForTests() {
        return this.selectedSource;
    }

    DownloadSources getSelectedSourceInDialogForTests() {
        return (DownloadSources) this.uiDialog.getSourcesCombo().getSelectedItem();
    }

    private void reloadLanguagesForSelectedSource() {
        this.uiDialog.showLanguagesSupport(selectedSource != null && selectedSource.isLanguagesSupport());
    }

    private void reloadSetsForSelectedSource() {
        // update the available sets / token combobox
        Object oldSelection = this.uiDialog.getSetsCombo().getSelectedItem();
        this.uiDialog.getSetsCombo().setModel(new DefaultComboBoxModel<>(getSetsForCurrentImageSource()));
        if (oldSelection != null) {
            this.uiDialog.getSetsCombo().setSelectedItem(oldSelection);
        }
        reloadCardsToDownload(this.uiDialog.getSetsCombo().getSelectedItem().toString());
    }

    private void comboboxSourceSelected(ItemEvent evt) {
        if (!this.downloadRunning && !this.loadingMissing && this.uiDialog.getSourcesCombo().isEnabled()) {
            this.lastDownloadStoppedByUser = false;
            selectedSource = ((DownloadSources) evt.getItem()).getSource();
            reloadSetsForSelectedSource();
            reloadLanguagesForSelectedSource();
        }
    }

    @Override
    public void updateGlobalMessage(String text) {
        ThreadUtils.runInSwingThread(() -> this.uiDialog.setGlobalInfo(text));
    }

    @Override
    public void updateProgressMessage(String text) {
        updateProgressMessage(text, 0, 0);
    }

    @Override
    public void updateProgressMessage(String text, int progressCurrent, int progressNeed) {
        ThreadUtils.runInSwingThread(() -> {
            this.uiDialog.getProgressBar().setString(text);

            // set values to 0 to disable progress bar
            this.uiDialog.getProgressBar().setMaximum(progressNeed);
            this.uiDialog.getProgressBar().setValue(progressCurrent);
        });
    }

    private String getSetNameWithYear(ExpansionSet exp) {
        return exp.getName() + " (" + exp.getCode() + ", " + exp.getReleaseYear() + ")";
    }

    private ExpansionSet findSetByNameWithYear(String name) {
        return Sets.getInstance().values().stream()
                .filter(exp -> getSetNameWithYear(exp).equals(name))
                .findFirst()
                .orElse(null);
    }

    private Object[] getSetsForCurrentImageSource() {
        if (isCustomDownloadMode()) {
            return new Object[]{SELECTED_DECK_CARDS};
        }
        if (this.usedMissingDownloadMode) {
            return new Object[]{USED_MISSING_CARDS};
        }
        // Set the available sets to the combo box
        List<String> supportedSets = selectedSource.getSupportedSets();
        List<String> setNames = new ArrayList<>();

        // multiple sets selection
        if (selectedSource.isCardSource()) {
            setNames.add(ALL_IMAGES);
            setNames.add(ALL_MODERN_IMAGES);
            setNames.add(ALL_STANDARD_IMAGES);
            setNames.add(ALL_BASICS);
        }
        if (selectedSource.isTokenSource()) {
            setNames.add(ALL_TOKENS);
        }

        // single set selection
        Collection<ExpansionSet> dbSets = Sets.getInstance().values();
        Collection<String> comboSets = dbSets.stream()
                .filter(exp -> supportedSets.contains(exp.getCode()))
                .sorted(Comparator.comparing(ExpansionSet::getReleaseDate).reversed())
                .map(this::getSetNameWithYear)
                .collect(Collectors.toList());
        setNames.addAll(comboSets);

        if (setNames.isEmpty()) {
            logger.error("Source " + selectedSource.getSourceName() + " creates no selectable items.");
            setNames.add("not available");
        }
        return setNames.toArray(new String[0]);
    }

    private void reloadCardsToDownload(String selectedItem) {
        // find selected sets
        selectedSets.clear();
        boolean onlyTokens = false;
        boolean onlyBasics = false;
        List<String> formatSets;
        List<String> sourceSets = selectedSource.getSupportedSets();
        switch (selectedItem) {

            case SELECTED_DECK_CARDS:
            case USED_MISSING_CARDS:
            case ALL_IMAGES:
                selectedSets.addAll(selectedSource.getSupportedSets());
                break;

            case ALL_STANDARD_IMAGES:
                formatSets = ConstructedFormats.getSetsByFormat(ConstructedFormats.STANDARD);
                formatSets.stream()
                        .filter(sourceSets::contains)
                        .forEachOrdered(selectedSets::add);
                break;

            case ALL_MODERN_IMAGES:
                formatSets = ConstructedFormats.getSetsByFormat(ConstructedFormats.MODERN);
                formatSets.stream()
                        .filter(sourceSets::contains)
                        .forEachOrdered(selectedSets::add);
                break;

            case ALL_BASICS:
                selectedSets.addAll(selectedSource.getSupportedSets());
                onlyBasics = true;
                break;

            case ALL_TOKENS:
                selectedSets.addAll(selectedSource.getSupportedSets());
                onlyTokens = true;
                break;

            default:
                // selects one set
                ExpansionSet selectedExp = findSetByNameWithYear(selectedItem);
                if (selectedExp != null) {
                    selectedSets.add(selectedExp.getCode());
                }
                break;
        }

        // find missing cards to download
        cardsDownloadQueue.clear();
        int numberTokenImagesAvailable = 0;
        int numberCardImagesAvailable = 0;
        for (CardDownloadData data : cardsMissing) {
            if (data.isToken()) {
                if (!onlyBasics
                        && selectedSource.isTokenSource()
                        && selectedSource.isTokenImageProvided(data.getSet(), data.getName(), data.getImageNumber())
                        && selectedSets.contains(data.getSet())) {
                    numberTokenImagesAvailable++;
                    cardsDownloadQueue.add(data);
                }
            } else {
                if (!onlyTokens
                        && selectedSource.isCardSource()
                        && selectedSource.isCardImageProvided(data.getSet(), data.getName())
                        && selectedSets.contains(data.getSet())) {
                    if (!onlyBasics
                            || basicList.contains(data.getName())) {
                        numberCardImagesAvailable++;
                        cardsDownloadQueue.add(data);
                    }
                }
            }
        }
        updateProgressText(numberCardImagesAvailable, numberTokenImagesAvailable);
    }

    private void comboboxSetSelected(ItemEvent event) {
        if (this.downloadRunning || this.loadingMissing || !this.uiDialog.getSetsCombo().isEnabled()) {
            return;
        }
        // Update the cards to download related to the selected set
        this.lastDownloadStoppedByUser = false;
        reloadCardsToDownload(event.getItem().toString());
    }

    private void checkboxRedowloadChanged(ItemEvent event) {
        // Recompute missing cards off the Swing EDT so toggling the checkbox never freezes the dialog
        if (this.ignoreRedownloadToggle || this.downloadRunning || this.loadingMissing || this.cardsAll.isEmpty()) {
            return;
        }
        final boolean redownload = uiDialog.getRedownloadCheckbox().isSelected();
        final boolean previousRedownload = !redownload;
        final List<CardInfo> allCardsSnapshot = new ArrayList<>(this.cardsAll);
        this.loadingMissing = true;
        this.stoppingLoad = false;
        this.closeAfterLoadStop = false;
        setNeedCancel(false);
        final CountDownLatch latch = new CountDownLatch(1);
        this.activeLoadLatch = latch;

        setDialogBusy(true, false);
        updateGlobalMessage("Finding missing images...");

        Thread worker = scanThreadFactory.newThread(() -> {
            List<CardDownloadData> recalculated = null;
            try {
                recalculated = computeMissingCardsForService(allCardsSnapshot, redownload, this::isNeedCancel);
            } catch (Throwable t) {
                logger.error("Images: failed to recalculate missing cards - " + t.getMessage(), t);
            } finally {
                final List<CardDownloadData> finalList = recalculated;
                final boolean wasCancelled = isNeedCancel();
                SwingUtilities.invokeLater(() -> finishLoadingOnEdt(() -> {
                    if (!wasCancelled && finalList != null) {
                        this.cardsMissing.clear();
                        this.cardsMissing.addAll(finalList);
                        Object selectedSet = uiDialog.getSetsCombo().getSelectedItem();
                        if (selectedSet != null) {
                            this.lastDownloadStoppedByUser = false;
                            reloadCardsToDownload(selectedSet.toString());
                        }
                    } else if (wasCancelled) {
                        setRedownloadCheckboxSilently(previousRedownload);
                    }
                    updateGlobalMessage("");
                }));
                latch.countDown();
            }
        });
        worker.start();
    }

    private void updateProgressText(int cardCount, int tokenCount) {
        int missingTokensCount = 0;
        for (CardDownloadData card : cardsMissing) {
            if (card.isToken()) {
                missingTokensCount++;
            }
        }
        int missingCardsCount = cardsMissing.size() - missingTokensCount;

        String missingNote = (missingCardsCount > 0 || missingTokensCount > 0)
                ? " (some missing images may be added to Scryfall or other sources later)"
                : "";
        if (this.usedMissingDownloadMode) {
            uiDialog.setCurrentInfo("Used cards without images - " + missingCardsCount + " card image(s) / " + missingTokensCount + " token image(s) queued" + missingNote);
        } else if (isCustomDownloadMode()) {
            String label = customDownloadTitle.isEmpty() ? "Selected deck cards" : "Deck check: " + customDownloadTitle;
            uiDialog.setCurrentInfo(label + " - " + missingCardsCount + " card image(s) / " + missingTokensCount + " token image(s) queued" + missingNote);
        } else {
            uiDialog.setCurrentInfo("Missing: " + missingCardsCount + " card images / " + missingTokensCount + " token images" + missingNote);
        }
        int imageSum = cardCount + tokenCount;
        float mb = (imageSum * selectedSource.getAverageSizeKb()) / 1024;
        String statusEnd;
        if (imageSum == 0) {
            statusEnd = "you have all images. Please close.";
        } else if (this.lastDownloadStoppedByUser) {
            statusEnd = String.format("image download STOPPED. Press Start to continue or Close [%.1f MB left].", mb);
        } else {
            statusEnd = "image download NOT STARTED. Please start.";
        }
        updateProgressMessage(String.format("%d of %d (%d cards and %d tokens) %s",
                0, imageSum, cardCount, tokenCount, statusEnd
        ), 0, imageSum);
    }

    private static String createDownloadName(CardInfo card) {
        String className = card.getClassName();
        return className.substring(className.lastIndexOf('.') + 1);
    }

    /**
     * Build the full logical download catalog (all cards, DFC/flip/meld faces, and tokens) from local repositories.
     */
    public static List<CardDownloadData> buildFullDownloadCatalog() {
        List<CardInfo> allCards = CardRepository.instance.findCards(
                new CardCriteria().nightCard(null) // meld cards need to be in the target cards, so we allow for night cards
        );
        return buildDownloadCatalog(allCards, true);
    }

    /**
     * Expand the provided CardInfo records (plus optionally all tokens from TokenRepository) into CardDownloadData entries.
     */
    public static List<CardDownloadData> buildDownloadCatalog(List<CardInfo> allCards, boolean includeTokens) {
        List<CardDownloadData> allCardsUrls = new ArrayList<>();
        try {
            if (allCards != null) {
                allCards.forEach(card -> {
                    if (!card.getCardNumber().isEmpty()
                            && !"0".equals(card.getCardNumber())
                            && !card.getSetCode().isEmpty()) {

                        // main side for non-night cards, plus meld cards (their melded face is stored as its own card entry)
                        if (!card.isNightCard() || card.isMeldCard()) {
                            String cardName = card.getName();
                            CardDownloadData url = new CardDownloadData(
                                    cardName,
                                    card.getSetCode(),
                                    card.getCardNumber(),
                                    card.usesVariousArt(),
                                    0);

                            // variations must have diff file names with additional postfix
                            if (url.getUsesVariousArt()) {
                                url.setDownloadName(createDownloadName(card));
                            }

                            url.setSplitCard(card.isSplitCard());
                            allCardsUrls.add(url);
                        }
                        // second side for cards whose other side is not stored as a separate database entry (flip and double-faced cards)
                        if (card.isFlipCard()) {
                            if (card.getFlipCardName() == null || card.getFlipCardName().trim().isEmpty()) {
                                throw new IllegalStateException("Flipped card can't have empty name.");
                            }
                            CardDownloadData cardDownloadData = new CardDownloadData(
                                    card.getFlipCardName(),
                                    card.getSetCode(),
                                    card.getCardNumber(),
                                    card.usesVariousArt(),
                                    0
                            );
                            cardDownloadData.setFlippedSide(true);
                            // meld cards urls are on their own
                            cardDownloadData.setSecondSide(card.isNightCard() && !card.isMeldCard());
                            allCardsUrls.add(cardDownloadData);
                        }
                        if (card.isDoubleFacedCard()) {
                            if (card.getDoubleFacedSecondSideName() == null || card.getDoubleFacedSecondSideName().trim().isEmpty()) {
                                throw new IllegalStateException("Double-faced card second side can't have empty name.");
                            }
                            CardDownloadData cardDownloadData = new CardDownloadData(
                                    card.getDoubleFacedSecondSideName(),
                                    card.getSetCode(),
                                    card.getCardNumber(),
                                    card.usesVariousArt(),
                                    0
                            );
                            cardDownloadData.setSecondSide(true);
                            allCardsUrls.add(cardDownloadData);
                        }
                    } else if (card.getCardNumber().isEmpty() || "0".equals(card.getCardNumber())) {
                        logger.error("Card has no collector ID and won't be sent to client: " + card.getName());
                    } else if (card.getSetCode().isEmpty()) {
                        logger.error("Card has no set name and won't be sent to client:" + card.getName());
                    } else {
                        logger.info("Card was not selected: " + card.getName());
                    }
                });
            }

            // tokens
            if (includeTokens) {
                TokenRepository.instance.getAll().forEach(token -> {
                    CardDownloadData card = new CardDownloadData(
                            token.getName(),
                            token.getSetCode(),
                            "0",
                            false,
                            token.getImageNumber());
                    card.setToken(true);
                    allCardsUrls.add(card);
                });
            }
        } catch (Exception e) {
            logger.error("Error on prepare images list: " + e, e);
        }
        return allCardsUrls;
    }

    static List<CardDownloadData> prepareMissingCards(List<CardInfo> allCards, boolean redownloadMode) {
        return prepareMissingCards(allCards, redownloadMode, null);
    }

    static List<CardDownloadData> prepareMissingCards(List<CardInfo> allCards, boolean redownloadMode, BooleanSupplier cancelCheck) {
        // prepare checking list
        List<CardDownloadData> allCardsUrls = buildDownloadCatalog(allCards, true);

        // find missing files using indexed ImageStorage (avoids per-card TrueVFS exists() overhead)
        ImageStorage storage = ImageStorageManager.getActiveStorage();
        storage.invalidateIndex();
        List<CardDownloadData> cardsToDownload = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger badContentChecks = new AtomicInteger();
        allCardsUrls.parallelStream().forEach(card -> {
            if (cancelCheck != null && cancelCheck.getAsBoolean()) {
                return;
            }
            if (redownloadMode) {
                // need all cards
                cardsToDownload.add(card);
            } else {
                // need missing cards
                long fileSize = storage.getEntrySize(card);
                if (fileSize <= 0) {
                    cardsToDownload.add(card);
                } else if (fileSize < SMALL_FILE_VERIFY_THRESHOLD_BYTES) {
                    // verify small files via real image decoding (accepts valid small thumb WebP, rejects HTML/corrupt stubs)
                    badContentChecks.incrementAndGet();
                    if (!isValidExistingSmallImage(storage, card)) {
                        logger.error("Found broken file (bad format): " + storage.resolveExistingPath(card));
                        cardsToDownload.add(card);
                    }
                }
            }
        });

        if (badContentChecks.get() > 1000) {
            // how-to fix: download full small images and run checks -- make sure it finds fewer files to check
            logger.warn("Wrong code usage: too many file content checks (" + badContentChecks.get() + ") - try to decrease min file size");
        }

        return Collections.synchronizedList(new ArrayList<>(cardsToDownload));
    }

    private static boolean isValidExistingSmallImage(ImageStorage storage, CardDownloadData card) {
        try {
            byte[] bytes = storage.readBytes(card);
            if (bytes == null || bytes.length == 0) {
                return false;
            }
            ImageFormat.decode(bytes);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void run() {
        this.cardIndex = 0;
        this.resetErrorCount();
        this.rateLimitStop.set(false);
        this.changedContainers.clear();
        this.downloadRunning = true;
        List<String> problems = new ArrayList<>(); // storage problems found and fixed on finish

        ImageStorage storage = ImageStorageManager.getActiveStorage();
        ImageFormatPolicy formatPolicy = ImageStorageConfig.getFormatPolicy();
        ImageStorageManager.WriteLockGuard writeLock = null;
        try {
            File base = new File(getImagesDir());
            if (!base.exists()) {
                base.mkdirs();
            }

            int downloadThreadsAmount = Math.max(1, Integer.parseInt((String) uiDialog.getDownloadThreadsCombo().getSelectedItem()));

            String info = "Started download of " + cardsDownloadQueue.size() + " images"
                    + " from source: " + selectedSource.getSourceName()
                    + ", language: " + selectedSource.getCurrentLanguage().getCode()
                    + ", threads: " + downloadThreadsAmount;
            logger.info(info);
            this.downloadLog = new DownloadLog(new File(getImagesDir() + File.separator + CardImageUtils.DOWNLOADING_FOLDER));
            this.downloadLog.start();
            this.downloadLog.add(info + ", storage: " + storage.getType().getCode()
                    + ", format: " + formatPolicy.getCode() + ", " + getImagesDir());

            // Coordinate exclusive write access across download and migration tools
            writeLock = ImageStorageManager.tryLockForWrite("Images Download");
            String storageError = null;
            if (writeLock == null) {
                String busyOwner = ImageStorageManager.getActiveWriterOwner();
                storageError = "Images storage is currently busy ("
                        + (busyOwner != null ? busyOwner : "another operation")
                        + "). Please wait and try again.";
            } else {
                // nothing to download if images can't be saved (e.g. Program Files on Windows)
                storageError = storage.checkWritable();
            }

            if (storageError != null) {
                logger.error(storageError);
                downloadLog.add("ERROR: " + storageError);
                updateGlobalMessage(storageError);
                setNeedCancel(true);
            } else {
                updateGlobalMessage("");
                updateProgressMessage("Preparing download list...");
            }

            if (storageError == null && selectedSource.prepareDownloadList(this, cardsDownloadQueue)) {
                update(0, cardsDownloadQueue.size());
                ExecutorService executor = Executors.newFixedThreadPool(
                        downloadThreadsAmount,
                        new XmageThreadFactory(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_DOWNLOADER, false)
                );
                for (int i = 0; i < cardsDownloadQueue.size() && !this.isNeedCancel(); i++) {
                    try {
                        CardDownloadData card = cardsDownloadQueue.get(i);

                        logger.debug("Downloading image: " + card.getName() + " (" + card.getSet() + ')');

                        CardImageUrls urls;
                        if (card.isToken()) {
                            if (!"0".equals(card.getCollectorId())) {
                                continue;
                            }
                            urls = selectedSource.generateTokenUrl(card);
                        } else {
                            urls = selectedSource.generateCardUrl(card);
                        }

                        if (urls == null) {
                            logger.info("Image not available on " + selectedSource.getSourceName() + ": " + card.getName() + " (" + card.getSet() + ')');
                            synchronized (sync) {
                                update(cardIndex + 1, cardsDownloadQueue.size());
                            }
                        } else {
                            Runnable task = new DownloadTask(card, urls, cardsDownloadQueue.size(), storage, formatPolicy);
                            executor.execute(task);
                        }
                    } catch (Exception ex) {
                        logger.error(ex, ex);
                    }
                }

                // all download threads must finish before flushing final archives and checking broken files
                executor.shutdown();
                downloadLog.add("all images queued, waiting download threads");
                waitDownloadThreads(executor, storage, problems);
                downloadLog.add("download threads finished, cancel: " + isNeedCancel() + ", errors: " + errorCount.get()
                        + ", failed images in a row: " + networkErrorsInRow.get());

                // ARCHIVES SAVE (one by one with progress, see issue #14014)
                saveChangedArchives(storage, problems);

                // IMAGES CHECK (download process can leave stray temp files, so fix it here too)
                updateProgressMessage((isNeedCancel() ? "Download stopped" : "Image download DONE") + ", checking files... Please wait.");
                logger.info("Images: search broken files...");
                problems.addAll(CardImageUtils.checkAndFixImageFiles());
            }
        } catch (Throwable e) {
            logger.error("Catch unknown error while downloading: " + e, e);
            downloadLog.add("ERROR: unknown error while downloading: " + e);
            MageFrame.getInstance().showErrorDialog("Catch unknown error while downloading " + e, e);
        } finally {
            // flush any remaining staged archive writes and release exclusive write lock
            try {
                if (writeLock != null) {
                    storage.flush();
                    downloadLog.add("archives saved");
                }
            } catch (IOException e) {
                logger.error("Couldn't flush image storage archives (file may be open in another program): " + e, e);
                downloadLog.add("ERROR: archives save failed: " + e);
                problems.add("can't save archives (close open files/archives and retry): " + e.getMessage());
                // discard uncommitted staging so missing-card scan and ImageCache reflect actual disk state
                storage.discardPending();
            } finally {
                if (writeLock != null) {
                    writeLock.close();
                }
            }
        }

        try {
            // cleanup resources
            Arrays.stream(DownloadSources.values()).forEach(resource -> {
                resource.source.onFinished();
            });

            // refresh missing list (after archives close, so it can read saved zip files without re-sync)
            removeDownloadedFromMissing();
            UsedMissingImagesTracker.pruneExisting(ImageStorageManager.getActiveStorage());
            problems.forEach(problem -> downloadLog.add("PROBLEM: " + problem));
            downloadLog.add("finished, errors: " + errorCount.get() + ", problems: " + problems.size() + ", missing images: " + cardsMissing.size());
            if (errorCount.get() > 0 || !problems.isEmpty()) {
                logger.warn("Images: download finished with " + errorCount.get() + " errors and " + problems.size()
                        + " storage problems, see details in " + downloadLog.getFile());
            }
        } catch (Throwable e) {
            // dialog must be workable after any errors
            logger.error("Images: can't finish download: " + e, e);
            downloadLog.add("ERROR: can't finish download: " + e);
        } finally {
            downloadLog.close();
            final StorageStatusSnapshot finalStorageStatus = (this.uiDialog.isVisible() || this.uiDialog.isIcon())
                    ? captureStorageStatus(null)
                    : null;

            // stop: refresh dialog's controls and whole GUI (reset caches and use new images)
            // GUI changes must be done in the Swing thread only (see #13503)
            SwingUtilities.invokeLater(() -> finishDownloadInSwingThread(finalStorageStatus));
        }
    }

    private void finishDownloadInSwingThread(StorageStatusSnapshot storageStatus) {
        boolean stoppedByUser = this.stoppingDownload;
        try {
            this.cardIndex = 0;
            this.lastDownloadStoppedByUser = stoppedByUser;
            reloadCardsToDownload(uiDialog.getSetsCombo().getSelectedItem().toString());
            GUISizeHelper.refreshGUIAndCards(false);
        } catch (Throwable e) {
            logger.error("Images: can't refresh GUI after download: " + e, e);
        } finally {
            this.stoppingDownload = false;
            if (stoppedByUser && STOPPING_DOWNLOAD_MESSAGE.equals(uiDialog.getGlobalInfo())) {
                updateGlobalMessage("");
            }
            if (stoppedByUser && !this.reloadAfterBusy) {
                setNeedCancel(false);
            }
            enableDialogButtons();
            this.downloadRunning = false;
            if (this.uiDialog.isVisible() || this.uiDialog.isIcon()) {
                if (!this.reloadAfterBusy) {
                    applyStorageStatus(storageStatus);
                    this.uiDialog.setUsedMissingCount(UsedMissingImagesTracker.getMissingCount(), isCustomOrUsedDownloadMode());
                }
            } else {
                releaseLockHandle();
            }

            // dialog was opened again while the download was finishing - now it can load missing cards
            if (this.reloadAfterBusy) {
                this.reloadAfterBusy = false;
                if (prepareDialogOpen()) {
                    loadMissingCardsInBackground();
                }
            }
        }
    }

    /**
     * Wait all download threads and periodically flush staged archives so downloaded data survives crashes.
     */
    private void waitDownloadThreads(ExecutorService executor, ImageStorage storage, List<String> problems) {
        boolean interrupted = false;
        while (true) {
            try {
                if (executor.awaitTermination(ARCHIVES_SAVE_PERIOD_SECS, TimeUnit.SECONDS)) {
                    break;
                }
                if (storage.requiresBatchFlush()) {
                    logger.info("Images: waiting for download threads, saving archives...");
                    List<String> keys = new ArrayList<>(this.changedContainers);
                    Collections.sort(keys);
                    boolean hadError = false;
                    for (String containerKey : keys) {
                        try {
                            storage.flushSet(containerKey);
                        } catch (IOException e) {
                            hadError = true;
                            logger.error("Couldn't save zip archive for " + containerKey + ": " + e, e);
                            downloadLog.add("ERROR: periodic archive save failed (" + containerKey + "): " + e);
                            problems.add("can't save archive " + containerKey + ": " + e.getMessage());
                        }
                    }
                    if (!hadError) {
                        downloadLog.add("archives saved (periodic)");
                    }
                }
            } catch (InterruptedException e) {
                // stop all downloads, but keep waiting for the threads
                interrupted = true;
                executor.shutdownNow();
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Flush all changed archives one by one with progress (see issue #14014).
     * Must be called after all download threads have finished.
     */
    private void saveChangedArchives(ImageStorage storage, List<String> problems) {
        if (!storage.requiresBatchFlush()) {
            downloadLog.add("archives saved: 0");
            return;
        }
        List<String> containers = new ArrayList<>(this.changedContainers);
        Collections.sort(containers);
        int total = containers.size();
        int done = 0;
        List<String> failedContainers = new ArrayList<>();
        for (String containerKey : containers) {
            String prefix = isNeedCancel() ? "Download stopped" : "Image download DONE";
            updateProgressMessage(String.format("%s, saving archives... %d of %d", prefix, done, total), done, total);
            try {
                storage.flushSet(containerKey);
            } catch (IOException e) {
                failedContainers.add(containerKey);
                logger.error("Couldn't save zip file for " + containerKey + " (archive may be open in another program) - " + e, e);
                downloadLog.add("ERROR: archive save failed (" + containerKey + "): " + e);
                problems.add("can't save archive " + containerKey + " (may be open in another program): " + e.getMessage());
                // discard uncommitted staging for this locked archive so cards remain missing and disk archive stays intact
                storage.discardPendingSet(containerKey);
            }
            done++;
        }
        if (!failedContainers.isEmpty() && !rateLimitStop.get()) {
            updateGlobalMessage("Couldn't save archive(s): " + String.join(", ", failedContainers)
                    + " (may be open in another program). Close them and start download again.");
        }
        downloadLog.add("archives saved: " + (total - failedContainers.size()));
    }

    private void removeDownloadedFromMissing() {
        int total = this.cardsMissing.size();
        AtomicInteger checked = new AtomicInteger();
        updateStatsProgress(0, total);

        ImageStorage storage = ImageStorageManager.getActiveStorage();
        storage.invalidateIndex();
        List<CardDownloadData> downloadedCards = Collections.synchronizedList(new ArrayList<>());
        this.cardsMissing.parallelStream().forEach(card -> {
            Objects.requireNonNull(card, "card");
            long fileSize = storage.getEntrySize(card);
            if (fileSize >= SMALL_FILE_VERIFY_THRESHOLD_BYTES
                    || (fileSize > 0 && isValidExistingSmallImage(storage, card))) {
                downloadedCards.add(card);
            }

            int done = checked.incrementAndGet();
            if (done % STATS_PROGRESS_STEP == 0) {
                synchronized (sync) {
                    updateStatsProgress(done, total);
                }
            }
        });
        updateStatsProgress(total, total);

        // workaround for fast remove (mutate in place without reallocating or replacing cardsMissing)
        Set<CardDownloadData> finished = new HashSet<>(downloadedCards);
        if (!finished.isEmpty()) {
            this.cardsMissing.removeIf(finished::contains);
        }
    }

    private final class DownloadTask implements Runnable {

        private final CardDownloadData card;
        private final CardImageUrls urls;
        private final int count;
        private final ImageStorage storage;
        private final ImageFormatPolicy formatPolicy;

        DownloadTask(CardDownloadData card, CardImageUrls urls, int count, ImageStorage storage, ImageFormatPolicy formatPolicy) {
            this.card = card;
            this.urls = urls;
            this.count = count;
            this.storage = storage;
            this.formatPolicy = formatPolicy;
        }

        @Override
        public void run() {
            if (isNeedCancel()) {
                synchronized (sync) {
                    update(cardIndex + 1, count);
                }
                return;
            }

            try {
                if (card == null) {
                    synchronized (sync) {
                        update(cardIndex + 1, count);
                    }
                    return;
                }

                // can download images from many alternative urls
                List<String> downloadUrls;
                if (this.urls != null) {
                    downloadUrls = this.urls.getDownloadList();
                } else {
                    downloadUrls = new ArrayList<>();
                }

                // if workable link found then validate, optionally convert, and save via ImageTransferService
                List<String> errorsList = new ArrayList<>();
                InputStream imageStream = openImageStream(card, downloadUrls, errorsList);
                if (imageStream != null) {
                    ImageTransferService.CardTransferOutcome outcome;
                    try (InputStream in = new BufferedInputStream(imageStream)) {
                        outcome = ImageTransferService.readValidateAndWrite(
                                card, in, storage, formatPolicy, DownloadPicturesService.this::isNeedCancel
                        );
                    }
                    if (outcome.isCancelled()) {
                        downloadLog.add("CANCELLED: " + card);
                        return;
                    }
                    if (outcome.isSaved()) {
                        if (storage.requiresBatchFlush()) {
                            changedContainers.add(ImageStorage.getContainerKey(card));
                        }
                        downloadLog.add("SAVED: " + card + " - " + outcome.getSavedBytes() + " bytes - " + outcome.getSavedPath());
                        for (String replacedPath : outcome.getReplacedPaths()) {
                            downloadLog.add("REPLACED: " + card + " - " + replacedPath);
                        }
                    }
                } else {
                    // download errors
                    for (String err : errorsList) {
                        logger.warn(err);
                    }
                    downloadLog.add((isNeedCancel() ? "CANCELLED: " : "FAILED: ") + card + " - " + String.join("; ", errorsList));
                }
            } catch (AccessDeniedException e) {
                incErrorCount();
                logger.error("Can't access to files: " + card.getName() + "(" + card.getSet() + "). Check the images folder permissions (e.g. Program Files on Windows) or try rebooting your system to remove the file lock.");
                downloadLog.add("ERROR: " + card + " - can't access to files: " + e.getMessage());
            } catch (Exception e) {
                incErrorCount();
                String sampleUrl = (urls == null ? "null" : urls.getDownloadList().stream().findFirst().orElse(null));
                logger.error("Unknown error: " + e.getMessage() + ", sample url: " + sampleUrl, e);
                downloadLog.add("ERROR: " + card + " - " + e + ", sample url: " + sampleUrl);
            }

            synchronized (sync) {
                update(cardIndex + 1, count);
            }
        }
    }

    /**
     * Try to find first workable link and open image data from it (tests can override it to work without network)
     *
     * @return null on fail or cancel, see errorsList for details
     */
    InputStream openImageStream(CardDownloadData card, List<String> downloadUrls, List<String> errorsList) throws IOException {
        for (String currentUrl : downloadUrls) {

            // fast stop on cancel
            if (isNeedCancel()) {
                return null;
            }

            // timeout before each request
            selectedSource.doPause(currentUrl);

            XmageURLConnection connection = createConnection(currentUrl);
            connection.startConnection();
            if (!connection.isConnected()) {
                continue;
            }

            // custom headers
            connection.setRequestHeaders(selectedSource.getHttpRequestHeaders(currentUrl));

            try {
                connection.connect();
            } catch (SocketException e) {
                incErrorCount();
                errorsList.add("Wrong image URL or java app is not allowed to use network. Check your firewall or proxy settings. Error: " + e.getMessage() + ". Image URL: " + currentUrl);
                return null;
            } catch (UnknownHostException e) {
                incErrorCount();
                errorsList.add("Unknown site. Check your DNS settings. Error: " + e.getMessage() + ". Image URL: " + currentUrl);
                return null;
            }
            int responseCode = connection.getResponseCode();

            // rate limit: stop whole download at once (the server blocks all requests for some time, so
            // any new request - including alternative urls - makes it worse and can lead to a ban)
            if (responseCode == XmageURLConnection.HTTP_TOO_MANY_REQUESTS) {
                errorsList.add(String.format("Image download stopped by rate limit for %s - %s, http code: %d, url: %s",
                        card.getSet(),
                        card.getName(),
                        responseCode,
                        currentUrl
                ));
                stopOnRateLimit(currentUrl, connection.getHeaderField("Retry-After"));
                return null;
            }

            // check result
            if (responseCode != 200) {
                // show errors only on full fail (all urls were not work)
                errorsList.add(String.format("Image download failed for %s - %s, http code: %d, url: %s",
                        card.getSet(),
                        card.getName(),
                        responseCode,
                        currentUrl
                ));

                if (logger.isDebugEnabled()) {
                    // Shows the returned html from the request to the web server
                    logger.debug("Returned HTML ERROR:\n" + connection.getErrorResponseAsString());
                }

                // go to next try
                continue;
            }

            // all fine
            this.networkErrorsInRow.set(0);
            return connection.getGoodResponseAsStream();
        }

        // full fail (all urls): missing image or server problems, download stops after too many fails in a row
        if (!isNeedCancel()) {
            incNetworkErrorCount();
        }
        return null;
    }

    /**
     * Create http connection (tests can override it to work without network)
     */
    XmageURLConnection createConnection(String url) {
        return new XmageURLConnection(url);
    }

    private void update(int lastCardIndex, int needDownloadCount) {
        this.cardIndex = lastCardIndex;

        // download stats only, the finish work is in run()
        float mb = ((needDownloadCount - lastCardIndex) * selectedSource.getAverageSizeKb()) / 1024;
        updateProgressMessage(String.format("%d of %d image downloading... Please wait [%.1f MB left].",
                lastCardIndex, needDownloadCount, mb), lastCardIndex, needDownloadCount);
    }

    private void updateStatsProgress(int done, int total) {
        String prefix = isNeedCancel() ? "Download stopped" : "Image download DONE";
        updateProgressMessage(String.format("%s, refreshing stats... %d of %d", prefix, done, total), done, total);
    }

    private static final long serialVersionUID = 1L;

    private void enableDialogButtons() {
        setRedownloadCheckboxSilently(false); // reset re-download button after finished
        setDialogBusy(false, false);
    }

    @Override
    public Object getSync() {
        return sync;
    }
}
