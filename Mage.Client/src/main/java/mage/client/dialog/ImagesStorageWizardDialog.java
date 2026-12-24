package mage.client.dialog;

import mage.client.MageFrame;
import mage.client.util.GUISizeHelper;
import mage.util.ThreadUtils;
import mage.util.XmageThreadFactory;
import org.apache.log4j.Logger;
import org.mage.card.arcane.ManaSymbols;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.DownloadPicturesService;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.ImagesToolsLock;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.actions.DiagnosticsWizardAction;
import org.mage.plugins.card.images.wizard.actions.ImageWizardAction;
import org.mage.plugins.card.images.wizard.actions.ImageWizardActionInput;
import org.mage.plugins.card.images.wizard.actions.ImageWizardActionRegistry;
import org.mage.plugins.card.images.wizard.actions.ImageWizardInputType;
import org.mage.plugins.card.images.wizard.actions.ImageWizardPlanFactory;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsRunner;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.ImagePlanContext;
import org.mage.plugins.card.images.wizard.plans.ImagePlanExecutionResult;
import org.mage.plugins.card.images.wizard.plans.ImagePlanProgressListener;
import org.mage.plugins.card.images.wizard.plans.ImagePlanTask;
import org.mage.plugins.card.images.wizard.plans.ImagePlanTaskResult;
import org.mage.plugins.card.images.wizard.ui.ImageWizardActionsPanel;
import org.mage.plugins.card.images.wizard.ui.ImageWizardDiagnosticsPanel;
import org.mage.plugins.card.images.wizard.ui.ImageWizardFinalPanel;
import org.mage.plugins.card.images.wizard.ui.ImageWizardFolderStepPanel;
import org.mage.plugins.card.images.wizard.ui.ImageWizardHeaderPanel;
import org.mage.plugins.card.images.wizard.ui.ImageWizardTheme;
import org.mage.plugins.card.utils.CardImageUtils;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDesktopPane;
import javax.swing.JFileChooser;
import javax.swing.JInternalFrame;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Images: 100% offline Swing wizard for managing, checking, moving, merging, and converting the image collection
 * <p>
 * Architecture:
 * - pure Java MageDialog (no NetBeans .form), scaled via GUISizeHelper and styled via ImageWizardTheme
 * - Step 1 dynamically renders modular ImageWizardAction cards from ImageWizardActionRegistry
 * - Step 2 displays either Collection Diagnostics JTable (Style B) or Move/Copy/Merge folder picker
 * - Final Screen executes any ImagePlan offline on a non-daemon XmageThreadFactory worker with safe Stop support
 * - zero network / Scryfall download controls; offers [Open Download Images...] handoff when broken files are removed
 *
 * @author JayDi85
 */
public class ImagesStorageWizardDialog extends MageDialog {

    private static final Logger LOGGER = Logger.getLogger(ImagesStorageWizardDialog.class);

    public static final String STEP_ACTIONS = "actions";
    public static final String STEP_DIAGNOSTICS = "diagnostics";
    public static final String STEP_FOLDER = "folder";
    public static final String STEP_FINAL = "final";

    /**
     * Images: initial wizard screen when opening ImagesStorageWizardDialog
     */
    public enum StartStep {
        ACTIONS,
        DIAGNOSTICS
    }

    /**
     * Images: injectable environment hooks for production client execution and headless unit testing
     */
    public static final class WizardEnvironment {
        private final Supplier<ImageCollectionSnapshot> snapshotSupplier;
        private final Function<Path, Path> directoryChooser;
        private final Supplier<List<CardDownloadData>> catalogSupplier;
        private final ImagePlanContext.StorageSettingsApplier settingsApplier;
        private final Runnable onOpenDownloadImages;
        private final Runnable onOpenFullWizard;
        private final Predicate<String> confirmDiscardHandler;
        private final Runnable onCompleted;
        private final boolean refreshClientCaches;
        private final ImageWizardActionRegistry actionRegistry;
        private final ImageDiagnosticsRunner diagnosticsRunner;

        private WizardEnvironment(Builder builder) {
            this.snapshotSupplier = builder.snapshotSupplier;
            this.directoryChooser = builder.directoryChooser;
            this.catalogSupplier = builder.catalogSupplier;
            this.settingsApplier = builder.settingsApplier;
            this.onOpenDownloadImages = builder.onOpenDownloadImages;
            this.onOpenFullWizard = builder.onOpenFullWizard;
            this.confirmDiscardHandler = builder.confirmDiscardHandler;
            this.onCompleted = builder.onCompleted;
            this.refreshClientCaches = builder.refreshClientCaches;
            this.actionRegistry = builder.actionRegistry;
            this.diagnosticsRunner = builder.diagnosticsRunner;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static WizardEnvironment createProduction(Runnable onCompleted) {
            return builder().onCompleted(onCompleted).build();
        }

        public static final class Builder {
            private Supplier<ImageCollectionSnapshot> snapshotSupplier = ImagesStorageWizardDialog::captureActiveSnapshot;
            private Function<Path, Path> directoryChooser;
            private Supplier<List<CardDownloadData>> catalogSupplier = DownloadPicturesService::buildFullDownloadCatalog;
            private ImagePlanContext.StorageSettingsApplier settingsApplier = (useDefault, targetRoot, type, policy) ->
                    ImageStorageConfig.saveStorageSettings(
                            useDefault,
                            useDefault ? null : targetRoot.toString(),
                            type,
                            policy
                    );
            private Runnable onOpenDownloadImages = DownloadPicturesService::startDownload;
            private Runnable onOpenFullWizard = ImagesStorageWizardDialog::showWizardDialog;
            private Predicate<String> confirmDiscardHandler;
            private Runnable onCompleted;
            private boolean refreshClientCaches = true;
            private ImageWizardActionRegistry actionRegistry = new ImageWizardActionRegistry();
            private ImageDiagnosticsRunner diagnosticsRunner = new ImageDiagnosticsRunner();

            public Builder snapshotSupplier(Supplier<ImageCollectionSnapshot> snapshotSupplier) {
                if (snapshotSupplier != null) {
                    this.snapshotSupplier = snapshotSupplier;
                }
                return this;
            }

            public Builder directoryChooser(Function<Path, Path> directoryChooser) {
                this.directoryChooser = directoryChooser;
                return this;
            }

            public Builder catalogSupplier(Supplier<List<CardDownloadData>> catalogSupplier) {
                if (catalogSupplier != null) {
                    this.catalogSupplier = catalogSupplier;
                }
                return this;
            }

            public Builder settingsApplier(ImagePlanContext.StorageSettingsApplier settingsApplier) {
                if (settingsApplier != null) {
                    this.settingsApplier = settingsApplier;
                }
                return this;
            }

            public Builder onOpenDownloadImages(Runnable onOpenDownloadImages) {
                if (onOpenDownloadImages != null) {
                    this.onOpenDownloadImages = onOpenDownloadImages;
                }
                return this;
            }

            public Builder onOpenFullWizard(Runnable onOpenFullWizard) {
                if (onOpenFullWizard != null) {
                    this.onOpenFullWizard = onOpenFullWizard;
                }
                return this;
            }

            public Builder confirmDiscardHandler(Predicate<String> confirmDiscardHandler) {
                this.confirmDiscardHandler = confirmDiscardHandler;
                return this;
            }

            public Builder onCompleted(Runnable onCompleted) {
                this.onCompleted = onCompleted;
                return this;
            }

            public Builder refreshClientCaches(boolean refreshClientCaches) {
                this.refreshClientCaches = refreshClientCaches;
                return this;
            }

            public Builder actionRegistry(ImageWizardActionRegistry actionRegistry) {
                if (actionRegistry != null) {
                    this.actionRegistry = actionRegistry;
                }
                return this;
            }

            public Builder diagnosticsRunner(ImageDiagnosticsRunner diagnosticsRunner) {
                if (diagnosticsRunner != null) {
                    this.diagnosticsRunner = diagnosticsRunner;
                }
                return this;
            }

            public WizardEnvironment build() {
                return new WizardEnvironment(this);
            }
        }
    }

    private final WizardEnvironment env;
    private final ImageWizardTheme theme;
    private final XmageThreadFactory scanThreadFactory = new XmageThreadFactory(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_SCAN, true);
    private final XmageThreadFactory planThreadFactory = new XmageThreadFactory(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_WIZARD, false);

    private final ImageWizardHeaderPanel headerPanel;
    private final CardLayout stepCardsLayout;
    private final JPanel stepCardsContainer;
    private final ImageWizardActionsPanel actionsPanel;
    private final ImageWizardDiagnosticsPanel diagnosticsPanel;
    private final ImageWizardFolderStepPanel folderStepPanel;
    private final ImageWizardFinalPanel finalPanel;

    private String currentStep = STEP_ACTIONS;
    private String previousStepBeforeFinal = STEP_ACTIONS;
    private ImageCollectionSnapshot currentSnapshot;
    private ImageDiagnosticsReport latestQuickReport;
    private ImageWizardAction selectedFolderAction;

    private final AtomicInteger scanGeneration = new AtomicInteger();
    private final AtomicInteger targetScanGeneration = new AtomicInteger();
    private volatile AtomicBoolean activeScanCancel = new AtomicBoolean(false);
    private volatile AtomicBoolean activePlanCancel = new AtomicBoolean(false);
    private volatile CountDownLatch activeWorkerLatch = new CountDownLatch(0);
    private Path lastChosenSwitchFolder;
    private ImagesToolsLock.LockHandle lockHandle;

    public ImagesStorageWizardDialog() {
        this(WizardEnvironment.createProduction(null));
    }

    public ImagesStorageWizardDialog(WizardEnvironment environment) {
        super();
        this.env = environment != null ? environment : WizardEnvironment.createProduction(null);
        this.theme = ImageWizardTheme.fromCurrentTheme();

        setTitle("Image Collection Storage & Diagnostics");
        setResizable(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        Function<Path, Path> chooser = env.directoryChooser != null ? env.directoryChooser : this::showDefaultDirectoryChooser;

        this.headerPanel = new ImageWizardHeaderPanel(theme, this::onTopBarChangeFolder);
        this.stepCardsLayout = new CardLayout();
        this.stepCardsContainer = new JPanel(stepCardsLayout);
        this.stepCardsContainer.setOpaque(false);

        this.actionsPanel = new ImageWizardActionsPanel(
                theme,
                env.actionRegistry,
                this::onActionCardSelected,
                null,
                this::onConfigureManually,
                this::onSafeClose
        );

        this.diagnosticsPanel = new ImageWizardDiagnosticsPanel(
                theme,
                this::runDiagnosticsScanAsync,
                this::cancelActiveScan,
                this::onDiagnosticsContinueToReview,
                () -> showStep(STEP_ACTIONS),
                this::onSafeClose
        );

        this.folderStepPanel = new ImageWizardFolderStepPanel(
                theme,
                chooser,
                this::onFolderInputConfirmed,
                () -> showStep(STEP_ACTIONS),
                this::onSafeClose
        );

        this.finalPanel = new ImageWizardFinalPanel(
                theme,
                chooser,
                this::validatePlanForPreview,
                this::startPlanExecution,
                this::cancelActivePlan,
                this::onOpenDownloadImagesClicked,
                this::onOpenFullWizardClicked,
                this::onFinalBack,
                this::onSafeClose
        );

        stepCardsContainer.add(actionsPanel, STEP_ACTIONS);
        stepCardsContainer.add(diagnosticsPanel, STEP_DIAGNOSTICS);
        stepCardsContainer.add(folderStepPanel, STEP_FOLDER);
        stepCardsContainer.add(finalPanel, STEP_FINAL);

        JPanel root = new JPanel(new BorderLayout(0, theme.scale(10)));
        root.setOpaque(true);
        root.setBackground(theme.getPanelBg());
        root.setBorder(BorderFactory.createEmptyBorder(theme.scale(10), theme.scale(12), theme.scale(10), theme.scale(12)));
        root.add(headerPanel, BorderLayout.NORTH);
        root.add(stepCardsContainer, BorderLayout.CENTER);

        setContentPane(root);
        setSize(GUISizeHelper.dialogGuiScaleSize(new Dimension(920, 640)));

        registerKeyboardAction(
                e -> onSafeClose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT
        );
    }

    public static void showWizardDialog() {
        showWizardDialog(null);
    }

    public static void showWizardDialog(Runnable onCompleted) {
        openOnDesktop(StartStep.ACTIONS, WizardEnvironment.createProduction(onCompleted));
    }

    public static void showDiagnosticsDialog() {
        showDiagnosticsDialog(null);
    }

    public static void showDiagnosticsDialog(Runnable onCompleted) {
        openOnDesktop(StartStep.DIAGNOSTICS, WizardEnvironment.createProduction(onCompleted));
    }

    private static void openOnDesktop(StartStep startStep, WizardEnvironment environment) {
        Runnable opener = () -> {
            ImagesStorageWizardDialog existing = findVisibleDialog(MageFrame.getDesktop());
            if (existing != null) {
                ImagesToolsLock.focusInternalFrame(existing);
                return;
            }
            if (!ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.STORAGE_WIZARD)) {
                return;
            }
            ImagesStorageWizardDialog dialog = new ImagesStorageWizardDialog(environment);
            ImagesToolsLock.LockHandle handle = ImagesToolsLock.tryAcquireOrNotify(
                    ImagesToolsLock.Tool.STORAGE_WIZARD,
                    () -> dialog.isVisible() || dialog.isIcon() || dialog.finalPanel.isRunning(),
                    () -> ImagesToolsLock.focusInternalFrame(dialog)
            );
            if (handle == null) {
                return;
            }
            dialog.lockHandle = handle;
            try {
                dialog.showDialog(startStep);
            } catch (RuntimeException ex) {
                dialog.releaseLockHandle();
                throw ex;
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            opener.run();
        } else {
            SwingUtilities.invokeLater(opener);
        }
    }

    static ImagesStorageWizardDialog findVisibleDialog(JDesktopPane desktop) {
        if (desktop == null) {
            return null;
        }
        for (JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof ImagesStorageWizardDialog && (frame.isVisible() || frame.isIcon())) {
                return (ImagesStorageWizardDialog) frame;
            }
        }
        return null;
    }

    public void showDialog(StartStep startStep) {
        setModal(true);
        setSize(GUISizeHelper.dialogGuiScaleSize(new Dimension(920, 640)));

        MageFrame.getDesktop().remove(this);
        MageFrame.getDesktop().add(this, this.isModal() ? JLayeredPane.MODAL_LAYER : JLayeredPane.PALETTE_LAYER);
        makeWindowCentered();

        beginInitialLoad(startStep);
        setVisible(true);
    }

    /**
     * Start capturing the collection snapshot and running quick diagnostics on a background daemon thread.
     */
    public void beginInitialLoad(StartStep startStep) {
        StartStep target = startStep != null ? startStep : StartStep.ACTIONS;
        showStep(target == StartStep.DIAGNOSTICS ? STEP_DIAGNOSTICS : STEP_ACTIONS);
        headerPanel.setLoadingState();
        if (target == StartStep.DIAGNOSTICS) {
            diagnosticsPanel.setScanning(true, ImageDiagnosticsMode.QUICK);
        }
        runSnapshotAndQuickScanAsync(target == StartStep.DIAGNOSTICS);
    }

    public String getCurrentStep() {
        return currentStep;
    }

    public ImageWizardHeaderPanel getHeaderPanel() {
        return headerPanel;
    }

    public ImageWizardActionsPanel getActionsPanel() {
        return actionsPanel;
    }

    public ImageWizardDiagnosticsPanel getDiagnosticsPanel() {
        return diagnosticsPanel;
    }

    public ImageWizardFolderStepPanel getFolderStepPanel() {
        return folderStepPanel;
    }

    public ImageWizardFinalPanel getFinalPanel() {
        return finalPanel;
    }

    public ImageCollectionSnapshot getCurrentSnapshot() {
        return currentSnapshot;
    }

    public void triggerActionById(String actionId) {
        ImageWizardAction action = env.actionRegistry.findById(actionId);
        if (action != null) {
            onActionCardSelected(action);
        }
    }

    public boolean awaitActiveWorker(long timeoutMillis) throws InterruptedException {
        CountDownLatch latch = activeWorkerLatch;
        return latch == null || latch.await(timeoutMillis, TimeUnit.MILLISECONDS);
    }

    private void showStep(String stepName) {
        this.currentStep = stepName;
        this.stepCardsLayout.show(stepCardsContainer, stepName);
        boolean canSwitchFolder = !finalPanel.isRunning() && currentSnapshot != null;
        headerPanel.setChangeFolderEnabled(canSwitchFolder);
    }

    private void onTopBarChangeFolder() {
        if (currentSnapshot == null || finalPanel.isRunning()) {
            return;
        }
        Function<Path, Path> chooser = env.directoryChooser != null ? env.directoryChooser : this::showDefaultDirectoryChooser;
        Path seed = lastChosenSwitchFolder != null ? lastChosenSwitchFolder : currentSnapshot.getRootPath();
        Path chosen = chooser.apply(seed);
        if (chosen == null) {
            return;
        }
        Path normChosen = ImageCollectionPathGuard.resolveExistingCollectionTargetPath(chosen);
        this.lastChosenSwitchFolder = normChosen;

        ImagePlan switchPlan = ImageWizardPlanFactory.buildSwitchFolderPlan(currentSnapshot, normChosen);
        if (!STEP_FINAL.equals(currentStep)) {
            this.previousStepBeforeFinal = currentStep;
        }
        finalPanel.showFolderSwitchPlan(currentSnapshot, switchPlan, actionsPanel.isExpertMode());
        showStep(STEP_FINAL);
        scanTargetFolderForPreviewAsync(normChosen, switchPlan);
    }

    private void scanTargetFolderForPreviewAsync(Path targetDir, ImagePlan switchPlan) {
        final int gen = targetScanGeneration.incrementAndGet();
        final ImageCollectionSnapshot baseSnapshot = currentSnapshot;
        final ImageStorageType targetType = switchPlan.getTargetStorageType() != null
                ? switchPlan.getTargetStorageType()
                : baseSnapshot.getConfiguredStorageType();
        final ImageFormatPolicy targetPolicy = switchPlan.getTargetFormatPolicy() != null
                ? switchPlan.getTargetFormatPolicy()
                : baseSnapshot.getConfiguredFormatPolicy();
        final boolean isDefault = targetDir.equals(baseSnapshot.getDefaultImagesDir());

        final CountDownLatch latch = new CountDownLatch(1);
        this.activeWorkerLatch = latch;

        Thread worker = scanThreadFactory.newThread(() -> {
            ImageCollectionSnapshot targetSnapshot = null;
            try {
                targetSnapshot = ImageCollectionSnapshot.capture(
                        targetDir,
                        isDefault,
                        targetType,
                        targetPolicy,
                        baseSnapshot.getDefaultImagesDir(),
                        false
                );
            } catch (Throwable t) {
                LOGGER.warn("Images wizard: failed to scan target folder " + targetDir + " - " + t.getMessage(), t);
            } finally {
                final ImageCollectionSnapshot captured = targetSnapshot;
                SwingUtilities.invokeLater(() -> {
                    if (targetScanGeneration.get() == gen && STEP_FINAL.equals(currentStep)) {
                        finalPanel.updateTargetFolderSnapshot(captured);
                    }
                });
                latch.countDown();
            }
        });
        worker.start();
    }

    private void onActionCardSelected(ImageWizardAction action) {
        if (action == null || currentSnapshot == null || finalPanel.isRunning()) {
            return;
        }
        ImageWizardInputType inputType = action.getInputType();
        if (inputType == ImageWizardInputType.DIAGNOSTICS) {
            diagnosticsPanel.updateReport(currentSnapshot, latestQuickReport);
            showStep(STEP_DIAGNOSTICS);
            if (latestQuickReport == null) {
                runDiagnosticsScanAsync(ImageDiagnosticsMode.QUICK);
            }
            return;
        }
        if (inputType == ImageWizardInputType.PICK_TARGET_FOLDER || inputType == ImageWizardInputType.PICK_SOURCE_FOLDER) {
            this.selectedFolderAction = action;
            folderStepPanel.configure(currentSnapshot, action);
            showStep(STEP_FOLDER);
            return;
        }

        ImagePlan plan = action.buildPlan(currentSnapshot, ImageWizardActionInput.EMPTY);
        this.previousStepBeforeFinal = STEP_ACTIONS;
        finalPanel.showPlan(currentSnapshot, plan, actionsPanel.isExpertMode(), false, "Start");
        showStep(STEP_FINAL);
    }

    private void onConfigureManually() {
        if (currentSnapshot == null || !actionsPanel.isExpertMode() || finalPanel.isRunning()) {
            return;
        }
        ImagePlan plan = ImageWizardPlanFactory.buildManualConfigPlan(
                currentSnapshot,
                currentSnapshot.getRootPath(),
                currentSnapshot.getConfiguredStorageType(),
                currentSnapshot.getConfiguredFormatPolicy(),
                ImageWizardPlanFactory.PathChangeMode.USE_EXISTING_AT_TARGET,
                true
        );
        this.previousStepBeforeFinal = STEP_ACTIONS;
        finalPanel.showPlan(currentSnapshot, plan, true, true, "Apply");
        showStep(STEP_FINAL);
    }

    private void onDiagnosticsContinueToReview(ImageDiagnosticsReport report, List<ImageHealthIssue> selectedIssues) {
        if (currentSnapshot == null || report == null) {
            return;
        }
        ImageWizardAction diagAction = env.actionRegistry.findById(DiagnosticsWizardAction.ACTION_ID);
        ImagePlan plan = diagAction != null
                ? diagAction.buildPlan(currentSnapshot, ImageWizardActionInput.builder()
                        .diagnosticsSelection(report, selectedIssues)
                        .build())
                : report.buildFixPlan(selectedIssues);
        this.previousStepBeforeFinal = STEP_DIAGNOSTICS;
        finalPanel.showPlan(currentSnapshot, plan, actionsPanel.isExpertMode(), false, "Start");
        showStep(STEP_FINAL);
    }

    private void onFolderInputConfirmed(ImageWizardActionInput input) {
        if (currentSnapshot == null || selectedFolderAction == null || input == null) {
            return;
        }
        ImagePlan plan = selectedFolderAction.buildPlan(currentSnapshot, input);
        this.previousStepBeforeFinal = STEP_FOLDER;
        finalPanel.showPlan(currentSnapshot, plan, actionsPanel.isExpertMode(), false, "Start");
        showStep(STEP_FINAL);
    }

    private void onFinalBack() {
        if (finalPanel.isRunning()) {
            return;
        }
        if (finalPanel.isFinished()) {
            showStep(STEP_ACTIONS);
            runSnapshotAndQuickScanAsync(false);
            return;
        }
        showStep(previousStepBeforeFinal != null ? previousStepBeforeFinal : STEP_ACTIONS);
    }

    private List<String> validatePlanForPreview(ImagePlan plan) {
        if (plan == null || currentSnapshot == null) {
            return java.util.Collections.emptyList();
        }
        ImagePlanContext previewCtx = createPlanContext(currentSnapshot, () -> false, ImagePlanProgressListener.NOOP);
        return plan.validateAll(previewCtx);
    }

    private void runSnapshotAndQuickScanAsync(boolean updateDiagnosticsTable) {
        cancelActiveScan();
        final int gen = scanGeneration.incrementAndGet();
        final AtomicBoolean cancelFlag = new AtomicBoolean(false);
        this.activeScanCancel = cancelFlag;
        final CountDownLatch latch = new CountDownLatch(1);
        this.activeWorkerLatch = latch;

        Thread worker = scanThreadFactory.newThread(() -> {
            try {
                ImageCollectionSnapshot snapshot = env.snapshotSupplier.get();
                ImageDiagnosticsReport quickReport = env.diagnosticsRunner.run(
                        snapshot,
                        ImageDiagnosticsMode.QUICK,
                        cancelFlag::get,
                        updateDiagnosticsTable ? createDiagnosticsProgressListener(gen) : null
                );
                SwingUtilities.invokeLater(() -> {
                    if (scanGeneration.get() != gen) {
                        return;
                    }
                    this.currentSnapshot = snapshot;
                    this.latestQuickReport = quickReport;
                    headerPanel.updateState(snapshot, quickReport);
                    headerPanel.setChangeFolderEnabled(!finalPanel.isRunning());
                    actionsPanel.updateState(snapshot, quickReport);
                    if (updateDiagnosticsTable || STEP_DIAGNOSTICS.equals(currentStep)) {
                        diagnosticsPanel.setScanning(false, ImageDiagnosticsMode.QUICK);
                        diagnosticsPanel.updateReport(snapshot, quickReport);
                    }
                });
            } catch (Throwable t) {
                LOGGER.error("Images wizard: initial snapshot/scan failed - " + t.getMessage(), t);
                SwingUtilities.invokeLater(() -> {
                    if (scanGeneration.get() == gen) {
                        diagnosticsPanel.setScanning(false, ImageDiagnosticsMode.QUICK);
                    }
                });
            } finally {
                latch.countDown();
            }
        });
        worker.start();
    }

    private void runDiagnosticsScanAsync(ImageDiagnosticsMode mode) {
        final ImageDiagnosticsMode effectiveMode = mode != null ? mode : ImageDiagnosticsMode.QUICK;
        cancelActiveScan();
        final int gen = scanGeneration.incrementAndGet();
        final AtomicBoolean cancelFlag = new AtomicBoolean(false);
        this.activeScanCancel = cancelFlag;
        final CountDownLatch latch = new CountDownLatch(1);
        this.activeWorkerLatch = latch;

        diagnosticsPanel.setScanning(true, effectiveMode);
        Thread worker = scanThreadFactory.newThread(() -> {
            try {
                ImageCollectionSnapshot snapshot = env.snapshotSupplier.get();
                ImageDiagnosticsReport report = env.diagnosticsRunner.run(
                        snapshot,
                        effectiveMode,
                        cancelFlag::get,
                        createDiagnosticsProgressListener(gen)
                );
                SwingUtilities.invokeLater(() -> {
                    if (scanGeneration.get() != gen) {
                        return;
                    }
                    this.currentSnapshot = snapshot;
                    if (effectiveMode == ImageDiagnosticsMode.QUICK) {
                        this.latestQuickReport = report;
                    }
                    headerPanel.updateState(snapshot, report);
                    actionsPanel.updateState(snapshot, report);
                    diagnosticsPanel.setScanning(false, effectiveMode);
                    diagnosticsPanel.updateReport(snapshot, report);
                });
            } catch (Throwable t) {
                LOGGER.error("Images wizard: diagnostics scan failed - " + t.getMessage(), t);
                SwingUtilities.invokeLater(() -> {
                    if (scanGeneration.get() == gen) {
                        diagnosticsPanel.setScanning(false, effectiveMode);
                    }
                });
            } finally {
                latch.countDown();
            }
        });
        worker.start();
    }

    private void startPlanExecution(ImagePlan plan) {
        if (plan == null || plan.isEmpty() || currentSnapshot == null || finalPanel.isRunning()) {
            return;
        }
        cancelActiveScan();
        final AtomicBoolean cancelFlag = new AtomicBoolean(false);
        this.activePlanCancel = cancelFlag;
        final CountDownLatch latch = new CountDownLatch(1);
        this.activeWorkerLatch = latch;

        headerPanel.setChangeFolderEnabled(false);
        finalPanel.markExecutionStarted();

        final ImageCollectionSnapshot startSnapshot = currentSnapshot;
        ImagePlanProgressListener uiListener = new ImagePlanProgressListener() {
            @Override
            public void onTaskStarted(int taskIndex, int totalTasks, ImagePlanTask task) {
                SwingUtilities.invokeLater(() -> finalPanel.appendTaskStarted(taskIndex, totalTasks, task));
            }

            @Override
            public void onTaskProgress(int taskIndex, int totalTasks, int currentItem, int totalItems, String detail) {
                SwingUtilities.invokeLater(() -> finalPanel.updateTaskProgress(taskIndex, totalTasks, currentItem, totalItems, detail));
            }

            @Override
            public void onTaskFinished(int taskIndex, int totalTasks, ImagePlanTask task, ImagePlanTaskResult result) {
                SwingUtilities.invokeLater(() -> finalPanel.appendTaskFinished(taskIndex, totalTasks, task, result));
            }
        };

        ImagePlanContext ctx = createPlanContext(startSnapshot, cancelFlag::get, uiListener);
        Thread worker = planThreadFactory.newThread(() -> {
            ImagePlanExecutionResult result = null;
            ImageCollectionSnapshot refreshedSnapshot = null;
            ImageDiagnosticsReport refreshedQuick = null;
            try {
                result = plan.execute(ctx);
                refreshedSnapshot = env.snapshotSupplier.get();
                refreshedQuick = env.diagnosticsRunner.run(refreshedSnapshot, ImageDiagnosticsMode.QUICK);
                if (env.refreshClientCaches
                        && refreshedSnapshot != null
                        && !Objects.equals(startSnapshot.getRootPath(), refreshedSnapshot.getRootPath())) {
                    ManaSymbols.loadImages();
                }
            } catch (Throwable t) {
                LOGGER.error("Images wizard: plan execution failed - " + t.getMessage(), t);
            } finally {
                final ImagePlanExecutionResult finalResult = result;
                final ImageCollectionSnapshot finalSnapshot = refreshedSnapshot;
                final ImageDiagnosticsReport finalQuick = refreshedQuick;
                SwingUtilities.invokeLater(() -> {
                    if (finalSnapshot != null) {
                        this.currentSnapshot = finalSnapshot;
                        this.latestQuickReport = finalQuick;
                        headerPanel.updateState(finalSnapshot, finalQuick);
                        actionsPanel.updateState(finalSnapshot, finalQuick);
                    }
                    headerPanel.setChangeFolderEnabled(true);
                    if (finalResult != null) {
                        finalPanel.markExecutionFinished(finalResult);
                        boolean rootChanged = finalSnapshot != null
                                && !Objects.equals(startSnapshot.getRootPath(), finalSnapshot.getRootPath());
                        if (env.refreshClientCaches
                                && (finalResult.getTotalChangedCount() > 0 || rootChanged)
                                && MageFrame.getInstance() != null) {
                            GUISizeHelper.refreshGUIAndCards(false);
                        }
                        if (env.onCompleted != null) {
                            env.onCompleted.run();
                        }
                    }
                });
                latch.countDown();
            }
        });
        worker.start();
    }

    private ImagePlanContext createPlanContext(ImageCollectionSnapshot snapshot,
                                               java.util.function.BooleanSupplier cancelCheck,
                                               ImagePlanProgressListener progressListener) {
        return ImagePlanContext.builder(
                        snapshot.getRootPath(),
                        snapshot.getConfiguredStorageType(),
                        snapshot.getConfiguredFormatPolicy()
                )
                .catalogSupplier(env.catalogSupplier)
                .settingsApplier(env.settingsApplier)
                .cancelCheck(cancelCheck)
                .progressListener(progressListener)
                .refreshClientCaches(env.refreshClientCaches)
                .build();
    }

    private ImageDiagnosticsRunner.DiagnosticsProgressListener createDiagnosticsProgressListener(int gen) {
        return new ImageDiagnosticsRunner.DiagnosticsProgressListener() {
            @Override
            public void onCheckProgress(int completedChecks, int totalChecks, String currentCategory) {
                SwingUtilities.invokeLater(() -> {
                    if (scanGeneration.get() == gen) {
                        diagnosticsPanel.updateScanProgress(completedChecks, totalChecks, currentCategory);
                    }
                });
            }

            @Override
            public void onDetailProgress(int completedChecks, int totalChecks, String currentCategory,
                                         int doneItems, int totalItems, String detailText) {
                SwingUtilities.invokeLater(() -> {
                    if (scanGeneration.get() == gen) {
                        diagnosticsPanel.updateScanDetailProgress(
                                completedChecks, totalChecks, currentCategory, doneItems, totalItems, detailText);
                    }
                });
            }
        };
    }

    private void cancelActiveScan() {
        AtomicBoolean flag = activeScanCancel;
        if (flag != null) {
            flag.set(true);
        }
    }

    private void cancelActivePlan() {
        AtomicBoolean flag = activePlanCancel;
        if (flag != null) {
            flag.set(true);
        }
    }

    private void onOpenDownloadImagesClicked() {
        if (finalPanel.isRunning()) {
            return;
        }
        closeDialogCleanly();
        if (env.onOpenDownloadImages != null) {
            env.onOpenDownloadImages.run();
        }
    }

    private void onOpenFullWizardClicked() {
        if (finalPanel.isRunning()) {
            return;
        }
        if (STEP_FINAL.equals(currentStep) && finalPanel.hasPendingUnappliedFolderSwitch()) {
            if (!confirmDiscardPendingFolderSwitch(
                    "You selected a new image collection folder, but have not applied the change yet.\n"
                            + "Are you sure you want to leave and open the full wizard without applying it?")) {
                return;
            }
        }
        cancelActiveScan();
        targetScanGeneration.incrementAndGet();
        closeDialogCleanly();
        if (env.onOpenFullWizard != null) {
            env.onOpenFullWizard.run();
        }
    }

    private void onSafeClose() {
        if (finalPanel.isRunning()) {
            // Protect in-flight archive writes: require clicking Stop first
            return;
        }
        if (STEP_FINAL.equals(currentStep) && finalPanel.hasPendingUnappliedFolderSwitch()) {
            if (!confirmDiscardPendingFolderSwitch(
                    "You selected a new image collection folder, but have not applied the change yet.\n"
                            + "Are you sure you want to close without applying it?")) {
                return;
            }
        }
        cancelActiveScan();
        targetScanGeneration.incrementAndGet();
        closeDialogCleanly();
    }

    private boolean confirmDiscardPendingFolderSwitch(String message) {
        if (env.confirmDiscardHandler != null) {
            return env.confirmDiscardHandler.test(message);
        }
        int answer = JOptionPane.showConfirmDialog(
                this,
                message,
                "Unapplied Folder Change",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        return answer == JOptionPane.YES_OPTION;
    }

    private void closeDialogCleanly() {
        hideDialog();
        releaseLockHandle();
        if (MageFrame.getInstance() != null && MageFrame.getDesktop() != null) {
            removeDialog();
        }
    }

    private void releaseLockHandle() {
        ImagesToolsLock.LockHandle handle = this.lockHandle;
        this.lockHandle = null;
        if (handle != null) {
            handle.release();
        }
    }

    private Path showDefaultDirectoryChooser(Path initialDir) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Image Collection Folder");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);
        if (initialDir != null) {
            File f = initialDir.toFile();
            if (f.exists()) {
                chooser.setCurrentDirectory(f);
            } else if (f.getParentFile() != null && f.getParentFile().exists()) {
                chooser.setCurrentDirectory(f.getParentFile());
            }
        }
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            return chooser.getSelectedFile().toPath().toAbsolutePath().normalize();
        }
        return null;
    }

    public static ImageCollectionSnapshot captureActiveSnapshot() {
        boolean useDefault = "true".equals(PreferencesDialog.getCachedValue(PreferencesDialog.KEY_CARD_IMAGES_USE_DEFAULT, "true"));
        Path rootPath = Paths.get(CardImageUtils.getImagesDir()).toAbsolutePath().normalize();
        ImageStorageType storageType = PreferencesDialog.isSaveImagesToZip()
                ? ImageStorageType.ZIP
                : ImageStorageType.FOLDER;
        ImageFormatPolicy formatPolicy = ImageStorageConfig.getFormatPolicy();
        return ImageCollectionSnapshot.capture(rootPath, useDefault, storageType, formatPolicy);
    }
}
