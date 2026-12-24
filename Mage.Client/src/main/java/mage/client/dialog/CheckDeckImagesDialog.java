package mage.client.dialog;

import mage.cards.decks.Deck;
import mage.cards.decks.DeckCardLists;
import mage.client.MageFrame;
import mage.client.util.GUISizeHelper;
import mage.components.table.MageTable;
import mage.components.table.TableModelWithTooltip;
import mage.util.ThreadUtils;
import mage.util.XmageThreadFactory;
import org.apache.log4j.Logger;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.DownloadPicturesService;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.ImagesToolsLock;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.wizard.diag.DeckImageCheckEntry;
import org.mage.plugins.card.images.wizard.diag.DeckImageCheckReport;
import org.mage.plugins.card.images.wizard.diag.DeckImagesChecker;
import org.mage.plugins.card.images.wizard.ui.ImageWizardTheme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDesktopPane;
import javax.swing.JFileChooser;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Images: standalone reusable dialog checking one or more decks against CardRepository and active ImageStorage
 * <p>
 * Architecture:
 * - pure Java MageDialog (no NetBeans .form), scaled via GUISizeHelper and styled via ImageWizardTheme
 * - accepts all Deck Editor deck formats (.dck, .dck_info, .txt, .dec, .mwdeck, .dek, .cod, .o8d, .json, .draft, .mtga)
 *   or an in-memory Deck (e.g. from Deck Editor), displaying unrecognized deck files as table rows
 * - checks mainboard, sideboard, DFC back faces, flip faces, and meld results on a daemon background thread
 * - renders sortable MageTable with TableModelWithTooltip full-row hover tooltips, status pills, and live case-insensitive search across all columns
 * - hands user-selected missing/broken cards directly to DownloadPicturesService.startDownloadForCards(...)
 *
 * @author JayDi85
 */
public class CheckDeckImagesDialog extends MageDialog {

    private static final Logger LOGGER = Logger.getLogger(CheckDeckImagesDialog.class);
    private static final String PREF_LAST_DECK_FOLDER = "lastDeckFolder";
    private static final Dimension BASE_DIALOG_SIZE = new Dimension(900, 600);

    /**
     * Images: injectable environment hooks for production client execution and headless Swing testing
     */
    public static final class Environment {
        private final Supplier<ImageStorage> storageSupplier;
        private final Supplier<DeckImagesChecker> checkerSupplier;
        private final Supplier<List<Path>> deckFilesChooser;
        private final BiConsumer<List<CardDownloadData>, String> onDownloadCards;

        private Environment(Builder builder) {
            this.storageSupplier = builder.storageSupplier;
            this.checkerSupplier = builder.checkerSupplier;
            this.deckFilesChooser = builder.deckFilesChooser;
            this.onDownloadCards = builder.onDownloadCards;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static Environment createProduction() {
            return builder().build();
        }

        public static final class Builder {
            private Supplier<ImageStorage> storageSupplier = ImageStorageManager::getActiveStorage;
            private Supplier<DeckImagesChecker> checkerSupplier = DeckImagesChecker::new;
            private Supplier<List<Path>> deckFilesChooser;
            private BiConsumer<List<CardDownloadData>, String> onDownloadCards = DownloadPicturesService::startDownloadForCards;

            public Builder storageSupplier(Supplier<ImageStorage> storageSupplier) {
                if (storageSupplier != null) {
                    this.storageSupplier = storageSupplier;
                }
                return this;
            }

            public Builder checkerSupplier(Supplier<DeckImagesChecker> checkerSupplier) {
                if (checkerSupplier != null) {
                    this.checkerSupplier = checkerSupplier;
                }
                return this;
            }

            public Builder deckFilesChooser(Supplier<List<Path>> deckFilesChooser) {
                this.deckFilesChooser = deckFilesChooser;
                return this;
            }

            public Builder onDownloadCards(BiConsumer<List<CardDownloadData>, String> onDownloadCards) {
                if (onDownloadCards != null) {
                    this.onDownloadCards = onDownloadCards;
                }
                return this;
            }

            public Environment build() {
                return new Environment(this);
            }
        }
    }

    private final Environment env;
    private final ImageWizardTheme theme;
    private final XmageThreadFactory scanThreadFactory = new XmageThreadFactory(ThreadUtils.THREAD_PREFIX_CLIENT_IMAGES_SCAN, true);

    private final Set<Path> loadedDeckFiles = new LinkedHashSet<>();
    private final Map<String, DeckCardLists> loadedInMemoryDecks = new LinkedHashMap<>();

    private final JLabel decksSummaryLabel;
    private final JButton addDecksButton;
    private final JButton clearDecksButton;
    private final JButton recheckButton;

    private final JLabel deckErrBadge;
    private final JLabel brokenBadge;
    private final JLabel missingBadge;
    private final JLabel notInDbBadge;
    private final JLabel okBadge;
    private final JCheckBox onlyProblemsCheckBox;
    private final JTextField searchField;
    private final JButton clearSearchButton;
    private final JPanel progressRow;
    private final JProgressBar scanProgressBar;
    private final JButton cancelScanButton;
    private final JLabel statusLabel;

    private final JTextArea healthyBannerArea;
    private final JTextArea warningsBannerArea;
    private final DeckEntriesTableModel tableModel;
    private final MageTable cardsTable;
    private final TableRowSorter<DeckEntriesTableModel> rowSorter;
    private final JTextArea detailTextArea;

    private final JButton selectAllButton;
    private final JButton selectNoneButton;
    private final JButton downloadButton;
    private final JButton closeButton;

    private volatile AtomicBoolean activeCancel = new AtomicBoolean(false);
    private volatile CountDownLatch activeWorkerLatch = new CountDownLatch(0);
    private ImagesToolsLock.LockHandle lockHandle;

    private DeckImageCheckReport currentReport;
    private boolean scanning;
    private boolean stopping;
    private boolean closeAfterStop;
    private boolean closing;

    public CheckDeckImagesDialog() {
        this(Environment.createProduction());
    }

    public CheckDeckImagesDialog(Environment env) {
        super();
        this.env = env != null ? env : Environment.createProduction();
        this.theme = ImageWizardTheme.fromCurrentTheme();

        setTitle("Check Decks & Missing Card Images");
        setClosable(true);
        setResizable(true);
        setMaximizable(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addInternalFrameListener(new InternalFrameAdapter() {
            @Override
            public void internalFrameClosing(InternalFrameEvent e) {
                closeDialogCleanly();
            }
        });

        // Top controls card
        JPanel topCard = new JPanel();
        topCard.setLayout(new BoxLayout(topCard, BoxLayout.Y_AXIS));
        topCard.setOpaque(true);
        topCard.setBackground(theme.getCardBg());
        topCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 8, 10));

        JPanel decksRow = new JPanel(new BorderLayout(theme.scale(10), 0));
        decksRow.setOpaque(false);
        decksRow.setAlignmentX(LEFT_ALIGNMENT);

        this.decksSummaryLabel = new JLabel("No deck selected. Click 'Add deck files...' to begin.");
        this.decksSummaryLabel.setFont(theme.boldFont());
        this.decksSummaryLabel.setForeground(theme.getTextPrimary());

        JPanel deckButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(6), 0));
        deckButtons.setOpaque(false);

        this.addDecksButton = new JButton("Add deck files...");
        this.addDecksButton.setFont(theme.smallFont());
        this.addDecksButton.addActionListener(e -> onAddDeckFilesClicked());

        this.clearDecksButton = new JButton("Clear decks");
        this.clearDecksButton.setFont(theme.smallFont());
        this.clearDecksButton.setEnabled(false);
        this.clearDecksButton.addActionListener(e -> onClearDecksClicked());

        this.recheckButton = new JButton("Re-check");
        this.recheckButton.setFont(theme.smallFont());
        this.recheckButton.setEnabled(false);
        this.recheckButton.addActionListener(e -> runCheckAsync());

        deckButtons.add(addDecksButton);
        deckButtons.add(clearDecksButton);
        deckButtons.add(recheckButton);

        decksRow.add(decksSummaryLabel, BorderLayout.CENTER);
        decksRow.add(deckButtons, BorderLayout.EAST);

        // Summary pills + filter row
        JPanel summaryRow = new JPanel(new BorderLayout(theme.scale(8), 0));
        summaryRow.setOpaque(false);
        summaryRow.setAlignmentX(LEFT_ALIGNMENT);
        summaryRow.setBorder(BorderFactory.createEmptyBorder(theme.scale(6), 0, 0, 0));

        JPanel badgesPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, theme.scale(6), 0));
        badgesPanel.setOpaque(false);
        this.deckErrBadge = theme.createPillBadge("0 deck err", theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
        this.brokenBadge = theme.createPillBadge("0 broken", theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
        this.missingBadge = theme.createPillBadge("0 missing", theme.getWarnBg(), theme.getWarnBorder(), theme.getWarnText());
        this.notInDbBadge = theme.createPillBadge("0 not in DB", theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText());
        this.okBadge = theme.createPillBadge("0 OK", theme.getOkBg(), theme.getOkBorder(), theme.getOkText());
        this.deckErrBadge.setVisible(false);
        this.brokenBadge.setVisible(false);
        this.missingBadge.setVisible(false);
        this.notInDbBadge.setVisible(false);
        this.okBadge.setVisible(false);
        badgesPanel.add(deckErrBadge);
        badgesPanel.add(brokenBadge);
        badgesPanel.add(missingBadge);
        badgesPanel.add(notInDbBadge);
        badgesPanel.add(okBadge);

        this.onlyProblemsCheckBox = new JCheckBox("Show only problems (missing / broken / errors)", true);
        this.onlyProblemsCheckBox.setOpaque(false);
        this.onlyProblemsCheckBox.setFont(theme.smallFont());
        this.onlyProblemsCheckBox.setForeground(theme.getTextPrimary());
        this.onlyProblemsCheckBox.addActionListener(e -> {
            applyTableFilter();
            updateButtons();
        });

        summaryRow.add(badgesPanel, BorderLayout.WEST);
        summaryRow.add(onlyProblemsCheckBox, BorderLayout.EAST);

        // Incremental live search row across all columns
        JPanel searchRow = new JPanel(new BorderLayout(theme.scale(6), 0));
        searchRow.setOpaque(false);
        searchRow.setAlignmentX(LEFT_ALIGNMENT);
        searchRow.setBorder(BorderFactory.createEmptyBorder(theme.scale(6), 0, 0, 0));

        JLabel searchLabel = new JLabel("Filter:");
        searchLabel.setFont(theme.smallBoldFont());
        searchLabel.setForeground(theme.getTextPrimary());

        this.searchField = new PlaceholderTextField("Search by card, set, #, status, face, or deck...", theme);
        this.searchField.setFont(theme.smallFont());
        this.searchField.setToolTipText("Filter rows live across all columns (card name, set, collector number, status, face, deck name, details). Case-insensitive.");
        this.searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onSearchTextChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onSearchTextChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onSearchTextChanged();
            }
        });

        this.clearSearchButton = new JButton("Clear filter");
        this.clearSearchButton.setFont(theme.smallFont());
        this.clearSearchButton.setEnabled(false);
        this.clearSearchButton.addActionListener(e -> {
            searchField.setText("");
            searchField.requestFocusInWindow();
        });

        searchRow.add(searchLabel, BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);
        searchRow.add(clearSearchButton, BorderLayout.EAST);

        // Live progress bar + Cancel button (shown only while scanning)
        this.progressRow = new JPanel(new BorderLayout(theme.scale(6), 0));
        this.progressRow.setOpaque(false);
        this.progressRow.setAlignmentX(LEFT_ALIGNMENT);
        this.progressRow.setBorder(BorderFactory.createEmptyBorder(theme.scale(6), 0, 0, 0));

        this.scanProgressBar = new JProgressBar(0, 100);
        this.scanProgressBar.setStringPainted(true);
        this.scanProgressBar.setFont(theme.smallFont());
        this.scanProgressBar.setString("Checking decks...");

        this.cancelScanButton = new JButton("Cancel");
        this.cancelScanButton.setFont(theme.smallFont());
        this.cancelScanButton.addActionListener(e -> onCancelScanClicked());

        this.progressRow.add(scanProgressBar, BorderLayout.CENTER);
        this.progressRow.add(cancelScanButton, BorderLayout.EAST);
        this.scanProgressBar.setVisible(false);
        this.cancelScanButton.setVisible(false);
        this.progressRow.setVisible(false);

        this.statusLabel = new JLabel(buildEmptyPromptText());
        this.statusLabel.setFont(theme.smallFont());
        this.statusLabel.setForeground(theme.getTextMuted());
        this.statusLabel.setAlignmentX(LEFT_ALIGNMENT);
        this.statusLabel.setBorder(BorderFactory.createEmptyBorder(theme.scale(4), 0, 0, 0));

        topCard.add(decksRow);
        topCard.add(summaryRow);
        topCard.add(searchRow);
        topCard.add(progressRow);
        topCard.add(statusLabel);

        // Center area: banners + sortable MageTable + selected row details
        JPanel centerPanel = new JPanel(new BorderLayout(0, theme.scale(6)));
        centerPanel.setOpaque(false);

        this.healthyBannerArea = theme.createBannerArea(
                "All card images for the selected deck(s) are present and valid.",
                theme.getOkBg(), theme.getOkBorder(), theme.getOkText(), theme.boldFont()
        );
        this.healthyBannerArea.setVisible(false);

        this.warningsBannerArea = theme.createBannerArea(
                "",
                theme.getWarnBg(), theme.getWarnBorder(), theme.getWarnText(), theme.smallFont()
        );
        this.warningsBannerArea.setVisible(false);

        JPanel bannersPanel = new JPanel(new BorderLayout(0, theme.scale(4)));
        bannersPanel.setOpaque(false);
        bannersPanel.add(healthyBannerArea, BorderLayout.NORTH);
        bannersPanel.add(warningsBannerArea, BorderLayout.SOUTH);

        this.tableModel = new DeckEntriesTableModel(theme, this::updateButtons);
        this.cardsTable = new MageTable();
        this.cardsTable.setModel(tableModel);
        this.cardsTable.setFont(theme.smallFont());
        this.cardsTable.setRowHeight(Math.max(theme.scale(24), theme.smallFont().getSize() + theme.scale(10)));
        this.cardsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.cardsTable.setFillsViewportHeight(true);
        if (theme.isDark()) {
            this.cardsTable.setSelectionForeground(Color.WHITE);
        }
        this.cardsTable.getTableHeader().setFont(theme.smallBoldFont());
        this.cardsTable.getTableHeader().setReorderingAllowed(false);
        this.cardsTable.getTableHeader().setPreferredSize(new Dimension(0, Math.max(theme.scale(26), theme.smallBoldFont().getSize() + theme.scale(10))));

        this.rowSorter = new TableRowSorter<>(tableModel);
        this.cardsTable.setRowSorter(rowSorter);
        configureTableColumns();

        this.cardsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectedRowDetails();
            }
        });

        JScrollPane tableScroll = new JScrollPane(cardsTable);
        tableScroll.setColumnHeaderView(cardsTable.getTableHeader());
        tableScroll.setBorder(BorderFactory.createLineBorder(theme.getCardBorder(), 1));

        this.detailTextArea = new JTextArea(2, 40);
        this.detailTextArea.setEditable(false);
        this.detailTextArea.setLineWrap(true);
        this.detailTextArea.setWrapStyleWord(true);
        this.detailTextArea.setFont(theme.smallFont());
        this.detailTextArea.setBackground(theme.getCardBg());
        this.detailTextArea.setForeground(theme.getTextPrimary());
        this.detailTextArea.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 6, 8));
        this.detailTextArea.setText("Select or hover over a row to inspect full card details and local file path.");

        centerPanel.add(bannersPanel, BorderLayout.NORTH);
        centerPanel.add(tableScroll, BorderLayout.CENTER);
        centerPanel.add(detailTextArea, BorderLayout.SOUTH);

        // Footer bar
        JPanel footer = new JPanel(new BorderLayout(theme.scale(8), 0));
        footer.setOpaque(false);

        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, theme.scale(6), 0));
        leftButtons.setOpaque(false);

        this.selectAllButton = new JButton("Select all missing/broken");
        this.selectAllButton.setFont(theme.smallFont());
        this.selectAllButton.setEnabled(false);
        this.selectAllButton.addActionListener(e -> onSelectAllClicked());

        this.selectNoneButton = new JButton("Select none");
        this.selectNoneButton.setFont(theme.smallFont());
        this.selectNoneButton.setEnabled(false);
        this.selectNoneButton.addActionListener(e -> tableModel.selectNone());

        leftButtons.add(selectAllButton);
        leftButtons.add(selectNoneButton);

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(8), 0));
        rightButtons.setOpaque(false);

        this.downloadButton = new JButton("Download missing/broken...");
        this.downloadButton.setFont(theme.boldFont());
        this.downloadButton.setEnabled(false);
        this.downloadButton.addActionListener(e -> onDownloadSelectedClicked());

        this.closeButton = new JButton("Close");
        this.closeButton.setFont(theme.baseFont());
        this.closeButton.addActionListener(e -> closeDialogCleanly());

        rightButtons.add(downloadButton);
        rightButtons.add(closeButton);

        footer.add(leftButtons, BorderLayout.WEST);
        footer.add(rightButtons, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout(0, theme.scale(10)));
        root.setOpaque(true);
        root.setBackground(theme.getPanelBg());
        root.setBorder(BorderFactory.createEmptyBorder(theme.scale(10), theme.scale(12), theme.scale(10), theme.scale(12)));
        root.add(topCard, BorderLayout.NORTH);
        root.add(centerPanel, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        setSize(GUISizeHelper.dialogGuiScaleSize(BASE_DIALOG_SIZE));

        registerKeyboardAction(
                e -> {
                    if (!scanning && searchField.isFocusOwner() && !searchField.getText().isEmpty()) {
                        searchField.setText("");
                    } else {
                        closeDialogCleanly();
                    }
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT
        );
    }

    public static void showDialog() {
        openOnDesktop(null, null);
    }

    public static void showForDeck(Deck deck) {
        openOnDesktop(deck, null);
    }

    public static void showForDeckFiles(List<Path> deckFiles) {
        openOnDesktop(null, deckFiles);
    }

    private static void openOnDesktop(Deck initialDeck, List<Path> initialFiles) {
        Runnable opener = () -> {
            CheckDeckImagesDialog existing = findVisibleDialog(MageFrame.getDesktop());
            if (existing != null) {
                ImagesToolsLock.focusInternalFrame(existing);
                if (!existing.scanning) {
                    if (initialDeck != null) {
                        existing.loadDeckAndCheck(initialDeck);
                    } else if (initialFiles != null && !initialFiles.isEmpty()) {
                        existing.addDeckFilesAndCheck(initialFiles);
                    }
                }
                return;
            }
            if (!ImagesToolsLock.checkAvailableOrNotify(ImagesToolsLock.Tool.CHECK_DECK_IMAGES)) {
                return;
            }
            CheckDeckImagesDialog dialog = new CheckDeckImagesDialog(Environment.createProduction());
            ImagesToolsLock.LockHandle handle = ImagesToolsLock.tryAcquireOrNotify(
                    ImagesToolsLock.Tool.CHECK_DECK_IMAGES,
                    () -> dialog.isVisible() || dialog.isIcon() || dialog.scanning,
                    () -> ImagesToolsLock.focusInternalFrame(dialog)
            );
            if (handle == null) {
                return;
            }
            dialog.lockHandle = handle;
            try {
                dialog.showOnDesktop(initialDeck, initialFiles);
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

    static CheckDeckImagesDialog findVisibleDialog(JDesktopPane desktop) {
        if (desktop == null) {
            return null;
        }
        for (JInternalFrame frame : desktop.getAllFrames()) {
            if (frame instanceof CheckDeckImagesDialog && (frame.isVisible() || frame.isIcon())) {
                return (CheckDeckImagesDialog) frame;
            }
        }
        return null;
    }

    public void showOnDesktop(Deck initialDeck, List<Path> initialFiles) {
        setModal(true);
        setSize(GUISizeHelper.dialogGuiScaleSize(new Dimension(900, 600)));

        MageFrame.getDesktop().remove(this);
        MageFrame.getDesktop().add(this, this.isModal() ? JLayeredPane.MODAL_LAYER : JLayeredPane.PALETTE_LAYER);
        makeWindowCentered();

        if (initialDeck != null) {
            loadDeckAndCheck(initialDeck);
        } else if (initialFiles != null && !initialFiles.isEmpty()) {
            addDeckFilesAndCheck(initialFiles);
        }
        setVisible(true);
    }

    public void loadDeckAndCheck(Deck deck) {
        if (deck == null || scanning) {
            return;
        }
        String label = (deck.getName() != null && !deck.getName().trim().isEmpty())
                ? deck.getName().trim()
                : "Current Deck";
        loadedInMemoryDecks.put(label, deck.prepareCardsOnlyDeck());
        updateDecksSummaryLabel();
        runCheckAsync();
    }

    public void loadDeckListsAndCheck(String deckName, DeckCardLists deckCardLists) {
        if (deckCardLists == null || scanning) {
            return;
        }
        String label = (deckName != null && !deckName.trim().isEmpty()) ? deckName.trim() : "Deck";
        loadedInMemoryDecks.put(label, deckCardLists);
        updateDecksSummaryLabel();
        runCheckAsync();
    }

    public void addDeckFilesAndCheck(List<Path> files) {
        if (files == null || files.isEmpty() || scanning) {
            return;
        }
        boolean added = false;
        for (Path p : files) {
            if (p != null) {
                loadedDeckFiles.add(p.toAbsolutePath().normalize());
                added = true;
            }
        }
        if (added) {
            updateDecksSummaryLabel();
            runCheckAsync();
        }
    }

    public boolean awaitActiveWorker(long timeoutMillis) throws InterruptedException {
        CountDownLatch latch = activeWorkerLatch;
        return latch == null || latch.await(timeoutMillis, TimeUnit.MILLISECONDS);
    }

    public JTable getCardsTable() {
        return cardsTable;
    }

    public JCheckBox getOnlyProblemsCheckBox() {
        return onlyProblemsCheckBox;
    }

    public JTextField getSearchField() {
        return searchField;
    }

    public JButton getClearSearchButton() {
        return clearSearchButton;
    }

    public JButton getSelectAllButton() {
        return selectAllButton;
    }

    public JButton getSelectNoneButton() {
        return selectNoneButton;
    }

    public JLabel getStatusLabel() {
        return statusLabel;
    }

    public JProgressBar getScanProgressBar() {
        return scanProgressBar;
    }

    public JButton getCancelScanButton() {
        return cancelScanButton;
    }

    public JButton getAddDecksButton() {
        return addDecksButton;
    }

    public JButton getDownloadButton() {
        return downloadButton;
    }

    public JButton getCloseButton() {
        return closeButton;
    }

    public DeckImageCheckReport getCurrentReport() {
        return currentReport;
    }

    public List<CardDownloadData> getSelectedCardsToDownload() {
        return tableModel.getSelectedDownloadCards();
    }

    private void onAddDeckFilesClicked() {
        if (scanning) {
            return;
        }
        List<Path> chosen = env.deckFilesChooser != null
                ? env.deckFilesChooser.get()
                : showDefaultDeckFileChooser();
        if (chosen != null && !chosen.isEmpty()) {
            addDeckFilesAndCheck(chosen);
        }
    }

    private void onClearDecksClicked() {
        if (scanning) {
            return;
        }
        loadedDeckFiles.clear();
        loadedInMemoryDecks.clear();
        currentReport = null;
        searchField.setText("");
        tableModel.setEntries(Collections.emptyList());
        healthyBannerArea.setVisible(false);
        warningsBannerArea.setVisible(false);
        deckErrBadge.setVisible(false);
        brokenBadge.setVisible(false);
        missingBadge.setVisible(false);
        notInDbBadge.setVisible(false);
        okBadge.setVisible(false);
        statusLabel.setText(buildEmptyPromptText());
        detailTextArea.setText("Select or hover over a row to inspect full card details and local file path.");
        updateDecksSummaryLabel();
        updateButtons();
    }

    private void onCancelScanClicked() {
        requestStopScan(false);
    }

    private void onSearchTextChanged() {
        boolean hasQuery = !getTrimmedSearchQuery().isEmpty();
        clearSearchButton.setEnabled(!scanning && hasQuery);
        applyTableFilter();
        updateButtons();
    }

    private void onSelectAllClicked() {
        if (getTrimmedSearchQuery().isEmpty()) {
            tableModel.selectAllDownloadable();
        } else {
            List<Integer> visibleModelRows = new ArrayList<>(cardsTable.getRowCount());
            for (int viewRow = 0; viewRow < cardsTable.getRowCount(); viewRow++) {
                visibleModelRows.add(cardsTable.convertRowIndexToModel(viewRow));
            }
            tableModel.selectDownloadableInModelRows(visibleModelRows);
        }
    }

    private void onDownloadSelectedClicked() {
        if (scanning) {
            return;
        }
        List<CardDownloadData> selected = tableModel.getSelectedDownloadCards();
        if (selected.isEmpty()) {
            return;
        }
        String titleHint = buildDownloadTitleHint();
        closeDialogCleanly();
        if (env.onDownloadCards != null) {
            env.onDownloadCards.accept(selected, titleHint);
        }
    }

    private String buildDownloadTitleHint() {
        if (currentReport != null && !currentReport.getDeckNames().isEmpty()) {
            List<String> names = currentReport.getDeckNames();
            if (names.size() == 1) {
                return names.get(0);
            }
            return names.size() + " decks (" + names.get(0) + ", ...)";
        }
        return "Selected decks";
    }

    private void runCheckAsync() {
        if (scanning || (loadedDeckFiles.isEmpty() && loadedInMemoryDecks.isEmpty())) {
            return;
        }
        final AtomicBoolean cancelFlag = new AtomicBoolean(false);
        this.activeCancel = cancelFlag;
        this.closeAfterStop = false;
        final CountDownLatch latch = new CountDownLatch(1);
        this.activeWorkerLatch = latch;

        final List<Path> filesSnapshot = new ArrayList<>(loadedDeckFiles);
        final Map<String, DeckCardLists> memorySnapshot = new LinkedHashMap<>(loadedInMemoryDecks);

        setBusyState(true, false);
        Thread worker = scanThreadFactory.newThread(() -> {
            DeckImageCheckReport report = null;
            Throwable failure = null;
            try {
                DeckImagesChecker checker = env.checkerSupplier.get();
                ImageStorage storage = env.storageSupplier.get();

                DeckImagesChecker.ProgressListener progressListener = (percent, text) -> SwingUtilities.invokeLater(() -> {
                    if (!scanning || stopping || cancelFlag.get()) {
                        return;
                    }
                    scanProgressBar.setValue(percent);
                    scanProgressBar.setString(percent + "%");
                    if (text != null && !text.isEmpty()) {
                        statusLabel.setText(text);
                    }
                });

                report = checker.checkDecks(
                        filesSnapshot, memorySnapshot, storage, cancelFlag::get, progressListener
                );
            } catch (Throwable t) {
                LOGGER.error("Images deck check: failed - " + t.getMessage(), t);
                failure = t;
            } finally {
                final DeckImageCheckReport finalReport = report;
                final Throwable finalFailure = failure;
                final boolean wasCancelled = cancelFlag.get();
                SwingUtilities.invokeLater(() -> {
                    setBusyState(false, false);
                    if (closeAfterStop) {
                        closeAfterStop = false;
                        closeDialogCleanly();
                    } else if (finalFailure != null) {
                        statusLabel.setText("Deck check failed: " + finalFailure.getMessage());
                        updateButtons();
                    } else if (wasCancelled) {
                        statusLabel.setText("Deck check cancelled.");
                        updateButtons();
                    } else {
                        applyReport(finalReport);
                    }
                });
                latch.countDown();
            }
        });
        worker.start();
    }

    private void setBusyState(boolean busy, boolean isStopping) {
        this.scanning = busy;
        this.stopping = busy && isStopping;
        addDecksButton.setEnabled(!busy);
        clearDecksButton.setEnabled(!busy && hasLoadedDecks());
        recheckButton.setEnabled(!busy && hasLoadedDecks());
        onlyProblemsCheckBox.setEnabled(!busy);
        searchField.setEnabled(!busy);
        clearSearchButton.setEnabled(!busy && !getTrimmedSearchQuery().isEmpty());
        cardsTable.setEnabled(!busy);
        closeButton.setEnabled(!busy);
        progressRow.setVisible(busy);
        scanProgressBar.setVisible(busy);
        cancelScanButton.setVisible(busy);
        cancelScanButton.setEnabled(busy && !this.stopping);
        cancelScanButton.setText(this.stopping ? "Stopping..." : "Cancel");
        if (busy && !this.stopping) {
            scanProgressBar.setValue(0);
            scanProgressBar.setString("0%");
            statusLabel.setText("Checking deck cards against local image collection...");
        }
        updateButtons();
        progressRow.revalidate();
    }

    private void applyReport(DeckImageCheckReport report) {
        this.currentReport = report;
        tableModel.setEntries(report == null ? Collections.emptyList() : report.getEntries());

        if (report == null) {
            updateButtons();
            return;
        }

        deckErrBadge.setText(report.getUnrecognizedDeckCount() + " deck err");
        deckErrBadge.setVisible(report.getUnrecognizedDeckCount() > 0);
        brokenBadge.setText(report.getBrokenCount() + " broken");
        brokenBadge.setVisible(report.getBrokenCount() > 0);
        missingBadge.setText(report.getMissingCount() + " missing");
        missingBadge.setVisible(report.getMissingCount() > 0);
        notInDbBadge.setText(report.getNotInDbCount() + " not in DB");
        notInDbBadge.setVisible(report.getNotInDbCount() > 0);
        okBadge.setText(report.getOkCount() + " OK");
        okBadge.setVisible(report.getTotalUniqueImages() > 0);

        boolean hasProblems = report.hasProblems();
        if (report.getTotalUniqueImages() > 0 && !hasProblems) {
            onlyProblemsCheckBox.setSelected(false);
        }
        applyTableFilter();

        healthyBannerArea.setVisible(report.getTotalUniqueImages() > 0 && !hasProblems && report.getImportWarnings().isEmpty());
        if (healthyBannerArea.isVisible()) {
            healthyBannerArea.setText("All " + report.getTotalUniqueImages()
                    + " card image(s) for the selected deck(s) are present and valid.");
        }

        List<String> warningLines = new ArrayList<>(report.getImportWarnings());
        if (report.getNotInDbCount() > 0) {
            warningLines.add(report.getNotInDbCount() + " card(s) were not found in XMage's card database and cannot be downloaded automatically.");
        }
        if (!warningLines.isEmpty()) {
            warningsBannerArea.setText(String.join("\n", warningLines));
            warningsBannerArea.setVisible(true);
        } else {
            warningsBannerArea.setVisible(false);
        }

        updateStatusLabel();
        updateButtons();
    }

    private void applyTableFilter() {
        final boolean onlyProblems = onlyProblemsCheckBox.isSelected();
        final String rawQuery = getTrimmedSearchQuery();
        final String[] tokens = rawQuery.isEmpty()
                ? new String[0]
                : rawQuery.toLowerCase(Locale.ENGLISH).split("\\s+");

        if (!onlyProblems && tokens.length == 0) {
            rowSorter.setRowFilter(null);
        } else {
            rowSorter.setRowFilter(new RowFilter<DeckEntriesTableModel, Integer>() {
                @Override
                public boolean include(Entry<? extends DeckEntriesTableModel, ? extends Integer> entry) {
                    DeckImageCheckEntry row = entry.getModel().getEntryAt(entry.getIdentifier());
                    if (row == null) {
                        return false;
                    }
                    if (onlyProblems && !row.isProblem()) {
                        return false;
                    }
                    if (tokens.length > 0 && !matchesAllTokens(row, tokens)) {
                        return false;
                    }
                    return true;
                }
            });
        }

        if (cardsTable.getRowCount() > 0) {
            if (cardsTable.getSelectedRow() < 0) {
                cardsTable.setRowSelectionInterval(0, 0);
            }
            updateSelectedRowDetails();
        } else if (currentReport != null) {
            detailTextArea.setText(rawQuery.isEmpty()
                    ? "No matching rows to display."
                    : "No rows match filter '" + rawQuery + "'.");
        }
        updateStatusLabel();
    }

    private static boolean matchesAllTokens(DeckImageCheckEntry row, String[] lowerTokens) {
        String haystack = row.getSearchHaystackLower();
        for (String token : lowerTokens) {
            if (!token.isEmpty() && !haystack.contains(token)) {
                return false;
            }
        }
        return true;
    }

    private String getTrimmedSearchQuery() {
        String text = searchField.getText();
        return text == null ? "" : text.trim();
    }

    private void updateStatusLabel() {
        if (scanning) {
            return;
        }
        if (currentReport == null) {
            statusLabel.setText(buildEmptyPromptText());
            return;
        }
        StringBuilder sb = new StringBuilder();
        int totalRows = tableModel.getRowCount();
        int visibleRows = cardsTable.getRowCount();
        String query = getTrimmedSearchQuery();
        if (!query.isEmpty()) {
            sb.append("Showing ").append(visibleRows).append(" of ").append(totalRows)
                    .append(" row(s) matching '").append(query).append("'  |  ");
        } else if (visibleRows < totalRows) {
            sb.append("Showing ").append(visibleRows).append(" of ").append(totalRows).append(" row(s)  |  ");
        }
        sb.append("Checked ").append(currentReport.getDeckNames().size()).append(" deck(s), ")
                .append(currentReport.getTotalUniqueImages()).append(" unique image(s)");
        if (currentReport.getUnrecognizedDeckCount() > 0) {
            sb.append(", ").append(currentReport.getUnrecognizedDeckCount()).append(" unrecognized deck(s)");
        }
        sb.append(" in ").append(currentReport.getElapsedMillis()).append(" ms.");
        statusLabel.setText(sb.toString());
    }

    private static String buildEmptyPromptText() {
        return "Choose one or more deck files (.dck, .dck_info, .txt, .dec, .mtga, ...) to check against your active image collection.";
    }

    private void updateDecksSummaryLabel() {
        List<String> labels = new ArrayList<>(loadedInMemoryDecks.keySet());
        for (Path p : loadedDeckFiles) {
            labels.add(p.getFileName() != null ? p.getFileName().toString() : p.toString());
        }
        if (labels.isEmpty()) {
            decksSummaryLabel.setText("No deck selected. Click 'Add deck files...' to begin.");
            decksSummaryLabel.setToolTipText(null);
        } else {
            String joined = String.join(", ", labels);
            String prefix = "Decks (" + labels.size() + "): ";
            String display = joined.length() > 70 ? joined.substring(0, 67) + "..." : joined;
            decksSummaryLabel.setText(prefix + display);
            decksSummaryLabel.setToolTipText(prefix + joined);
        }
        clearDecksButton.setEnabled(!scanning && !labels.isEmpty());
        recheckButton.setEnabled(!scanning && !labels.isEmpty());
    }

    private boolean hasLoadedDecks() {
        return !loadedDeckFiles.isEmpty() || !loadedInMemoryDecks.isEmpty();
    }

    private void updateSelectedRowDetails() {
        int viewRow = cardsTable.getSelectedRow();
        if (viewRow < 0) {
            detailTextArea.setText("Select or hover over a row to inspect full card details and local file path.");
            return;
        }
        int modelRow = cardsTable.convertRowIndexToModel(viewRow);
        DeckImageCheckEntry entry = tableModel.getEntryAt(modelRow);
        if (entry == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(entry.getStatus().getDisplayName()).append("] ")
                .append(entry.getCardName());
        if (!"-".equals(entry.getSetAndNumberDisplay())) {
            sb.append(" (").append(entry.getSetAndNumberDisplay()).append(")");
        }
        if (!entry.getFaceLabel().isEmpty()) {
            sb.append(" - ").append(entry.getFaceLabel()).append(" face");
        }
        sb.append("  |  Decks: ").append(entry.getDeckNamesDisplay());
        if (!entry.getDetails().isEmpty()) {
            sb.append("\n").append(entry.getDetails());
        }
        if (!entry.getImagePath().isEmpty()) {
            sb.append("  [").append(entry.getImagePath()).append("]");
        }
        detailTextArea.setText(sb.toString());
        detailTextArea.setCaretPosition(0);
    }

    private void updateButtons() {
        int selectedCount = tableModel.getSelectedDownloadCards().size();
        boolean hasDownloadable = tableModel.hasAnyDownloadable();
        boolean hasQuery = !getTrimmedSearchQuery().isEmpty();
        selectAllButton.setText(hasQuery ? "Select visible missing/broken" : "Select all missing/broken");
        selectAllButton.setEnabled(!scanning && hasDownloadable && (!hasQuery || cardsTable.getRowCount() > 0));
        selectNoneButton.setEnabled(!scanning && selectedCount > 0);
        downloadButton.setEnabled(!scanning && selectedCount > 0);
        if (selectedCount > 0) {
            downloadButton.setText("Download " + selectedCount + " missing/broken...");
        } else {
            downloadButton.setText("Download missing/broken...");
        }
    }

    private void requestStopScan(boolean closeWhenStopped) {
        if (!scanning) {
            if (closeWhenStopped) {
                closeDialogCleanly();
            }
            return;
        }
        if (closeWhenStopped) {
            this.closeAfterStop = true;
        }
        activeCancel.set(true);
        if (!stopping) {
            setBusyState(true, true);
        }
        statusLabel.setText(closeAfterStop
                ? "Stopping deck check before closing..."
                : "Stopping deck check...");
    }

    private void closeDialogCleanly() {
        if (closing) {
            return;
        }
        if (scanning) {
            requestStopScan(true);
            return;
        }
        closing = true;
        hideDialog();
        releaseLockHandle();
        removeFromDesktop();
    }

    void removeFromDesktop() {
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

    private List<Path> showDefaultDeckFileChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Deck Files to Check");
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setAcceptAllFileFilterUsed(true);
        FileNameExtensionFilter allSupportedFilter = new FileNameExtensionFilter(
                "All supported deck files (" + DeckImagesChecker.getSupportedFormatsDisplay() + ")",
                DeckImagesChecker.SUPPORTED_DECK_EXTENSIONS
        );
        chooser.addChoosableFileFilter(allSupportedFilter);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter(
                "XMage deck files (*.dck, *.dck_info)",
                "dck", "dck_info"
        ));
        chooser.setFileFilter(allSupportedFilter);
        try {
            String lastFolder = MageFrame.getPreferences().get(PREF_LAST_DECK_FOLDER, "");
            if (lastFolder != null && !lastFolder.isEmpty()) {
                File dir = new File(lastFolder);
                if (dir.isFile()) {
                    dir = dir.getParentFile();
                }
                if (dir != null && dir.isDirectory()) {
                    chooser.setCurrentDirectory(dir);
                }
            }
        } catch (Throwable ignored) {
            // isolated test environment without MageFrame preferences
        }
        int res = chooser.showOpenDialog(this);
        if (res != JFileChooser.APPROVE_OPTION) {
            return Collections.emptyList();
        }
        File[] selected = chooser.getSelectedFiles();
        if ((selected == null || selected.length == 0) && chooser.getSelectedFile() != null) {
            selected = new File[]{chooser.getSelectedFile()};
        }
        if (selected == null || selected.length == 0) {
            return Collections.emptyList();
        }
        List<Path> paths = new ArrayList<>(selected.length);
        for (File file : selected) {
            if (file != null) {
                paths.add(file.toPath().toAbsolutePath().normalize());
            }
        }
        return paths;
    }

    @Override
    public void changeGUISize() {
        super.changeGUISize();
        theme.applyGuiSizeRecursive(getContentPane());
        applyTableColumnWidths();
        setSize(theme.computeScaledDialogSize(BASE_DIALOG_SIZE, this));
        revalidate();
        repaint();
    }

    private void configureTableColumns() {
        TableColumnModel cm = cardsTable.getColumnModel();
        applyTableColumnWidths();

        cm.getColumn(0).setCellRenderer(new DownloadCheckRenderer());
        cm.getColumn(1).setCellRenderer(new StatusBadgeRenderer(theme));
    }

    private void applyTableColumnWidths() {
        TableColumnModel cm = cardsTable.getColumnModel();
        theme.setScaledColumnWidths(cm.getColumn(0), 80, 86, 98);
        theme.setScaledColumnWidths(cm.getColumn(1), 88, 96, 112);
        theme.setScaledColumnWidths(cm.getColumn(2), 0, 230, 0);
        theme.setScaledColumnWidths(cm.getColumn(3), 0, 95, 0);
        theme.setScaledColumnWidths(cm.getColumn(4), 0, 64, 82);
        theme.setScaledColumnWidths(cm.getColumn(5), 0, 235, 0);
    }

    private static final class DeckEntriesTableModel extends AbstractTableModel implements TableModelWithTooltip {
        private static final String[] COLUMNS = {"Download", "Status", "Card", "Set / #", "Face", "Deck(s)"};
        private final ImageWizardTheme theme;
        private final Runnable onSelectionChanged;
        private final List<DeckImageCheckEntry> entries = new ArrayList<>();
        private final List<Boolean> selected = new ArrayList<>();

        DeckEntriesTableModel(ImageWizardTheme theme, Runnable onSelectionChanged) {
            this.theme = theme;
            this.onSelectionChanged = onSelectionChanged;
        }

        void setEntries(List<DeckImageCheckEntry> newEntries) {
            entries.clear();
            selected.clear();
            if (newEntries != null) {
                for (DeckImageCheckEntry entry : newEntries) {
                    entries.add(entry);
                    selected.add(entry.isDownloadable());
                }
            }
            fireTableDataChanged();
        }

        DeckImageCheckEntry getEntryAt(int row) {
            if (row < 0 || row >= entries.size()) {
                return null;
            }
            return entries.get(row);
        }

        boolean hasAnyDownloadable() {
            for (DeckImageCheckEntry entry : entries) {
                if (entry.isDownloadable()) {
                    return true;
                }
            }
            return false;
        }

        void selectAllDownloadable() {
            for (int i = 0; i < entries.size(); i++) {
                selected.set(i, entries.get(i).isDownloadable());
            }
            if (!entries.isEmpty()) {
                fireTableRowsUpdated(0, entries.size() - 1);
            }
            onSelectionChanged.run();
        }

        void selectDownloadableInModelRows(List<Integer> modelRows) {
            if (modelRows == null) {
                return;
            }
            for (Integer rowIdx : modelRows) {
                if (rowIdx != null && rowIdx >= 0 && rowIdx < entries.size() && entries.get(rowIdx).isDownloadable()) {
                    selected.set(rowIdx, true);
                }
            }
            if (!entries.isEmpty()) {
                fireTableRowsUpdated(0, entries.size() - 1);
            }
            onSelectionChanged.run();
        }

        void selectNone() {
            for (int i = 0; i < selected.size(); i++) {
                selected.set(i, false);
            }
            if (!entries.isEmpty()) {
                fireTableRowsUpdated(0, entries.size() - 1);
            }
            onSelectionChanged.run();
        }

        List<CardDownloadData> getSelectedDownloadCards() {
            List<CardDownloadData> result = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) {
                if (Boolean.TRUE.equals(selected.get(i)) && entries.get(i).isDownloadable()) {
                    CardDownloadData data = entries.get(i).getDownloadData();
                    if (data != null) {
                        result.add(data);
                    }
                }
            }
            return result;
        }

        @Override
        public int getRowCount() {
            return entries.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0 && rowIndex >= 0 && rowIndex < entries.size() && entries.get(rowIndex).isDownloadable();
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            DeckImageCheckEntry entry = entries.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return entry.isDownloadable() ? selected.get(rowIndex) : null;
                case 1:
                    return entry.getStatus().getBadgeText();
                case 2:
                    return entry.getCardName();
                case 3:
                    return entry.getSetAndNumberDisplay();
                case 4:
                    return entry.getFaceLabel();
                case 5:
                    return entry.getDeckNamesDisplay();
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            if (columnIndex == 0 && isCellEditable(rowIndex, columnIndex)) {
                selected.set(rowIndex, Boolean.TRUE.equals(aValue));
                fireTableCellUpdated(rowIndex, columnIndex);
                onSelectionChanged.run();
            }
        }

        @Override
        public String getTooltipAt(int rowIndex, int columnIndex) {
            DeckImageCheckEntry entry = getEntryAt(rowIndex);
            if (entry == null) {
                return null;
            }
            String header = "[" + entry.getStatus().getDisplayName() + "] " + entry.getCardName();
            if (!"-".equals(entry.getSetAndNumberDisplay())) {
                header += " (" + entry.getSetAndNumberDisplay() + ")";
            }
            List<String> lines = new ArrayList<>();
            if (!entry.getFaceLabel().isEmpty()) {
                lines.add("Face: " + entry.getFaceLabel());
            }
            if (!entry.getDeckNames().isEmpty()) {
                lines.add("Decks: " + entry.getDeckNamesDisplay());
            }
            if (!entry.getDetails().isEmpty()) {
                lines.add("");
                lines.add(entry.getDetails());
            }
            if (!entry.getImagePath().isEmpty()) {
                lines.add("File: " + entry.getImagePath());
            }
            return theme.formatRowTooltipHtml(header, lines);
        }
    }

    private static final class DownloadCheckRenderer extends DefaultTableCellRenderer {
        private final JCheckBox checkBox = new JCheckBox();

        DownloadCheckRenderer() {
            checkBox.setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            if (value == null) {
                JLabel dash = (JLabel) super.getTableCellRendererComponent(table, "-", isSelected, hasFocus, row, column);
                dash.setHorizontalAlignment(SwingConstants.CENTER);
                return dash;
            }
            checkBox.setSelected(Boolean.TRUE.equals(value));
            checkBox.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return checkBox;
        }
    }

    private static final class StatusBadgeRenderer extends DefaultTableCellRenderer {
        private final ImageWizardTheme theme;

        StatusBadgeRenderer(ImageWizardTheme theme) {
            this.theme = theme;
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setFont(theme.smallBoldFont());
            if (!isSelected && value != null) {
                String badge = value.toString();
                if (DeckImageCheckEntry.Status.UNRECOGNIZED_DECK.getBadgeText().equals(badge)
                        || DeckImageCheckEntry.Status.BROKEN_IMAGE.getBadgeText().equals(badge)) {
                    label.setBackground(theme.getErrorBg());
                    label.setForeground(theme.getErrorText());
                } else if (DeckImageCheckEntry.Status.MISSING_IMAGE.getBadgeText().equals(badge)) {
                    label.setBackground(theme.getWarnBg());
                    label.setForeground(theme.getWarnText());
                } else if (DeckImageCheckEntry.Status.MISSING_IN_DB.getBadgeText().equals(badge)) {
                    label.setBackground(theme.getInfoBg());
                    label.setForeground(theme.getInfoText());
                } else {
                    label.setBackground(theme.getOkBg());
                    label.setForeground(theme.getOkText());
                }
            } else if (!isSelected) {
                label.setBackground(table.getBackground());
                label.setForeground(Color.GRAY);
            }
            return label;
        }
    }

    private static final class PlaceholderTextField extends JTextField {
        private final String placeholder;
        private final ImageWizardTheme theme;

        PlaceholderTextField(String placeholder, ImageWizardTheme theme) {
            super();
            this.placeholder = placeholder;
            this.theme = theme;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(theme.getTextMuted());
                    g2.setFont(getFont());
                    Insets ins = getInsets();
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, ins.left + theme.scale(2), y);
                } finally {
                    g2.dispose();
                }
            }
        }
    }
}
