package org.mage.plugins.card.images.wizard.ui;

import mage.client.MageFrame;
import mage.client.dialog.MageDialog;
import mage.client.util.GUISizeHelper;
import mage.components.table.MageTable;
import mage.components.table.TableModelWithTooltip;
import org.mage.plugins.card.images.storage.ImageStorageScanResult;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.diag.ImageHealthSeverity;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDesktopPane;
import javax.swing.JDialog;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Images: Step 2 Collection Diagnostics panel displaying health issues in a sortable JTable (Style B)
 * <p>
 * Strictly offline collection health check (no .dck deck checking):
 * - storage usage strip (formats breakdown, utility size, free space)
 * - scan depth selector (Quick / Deep header check / Full decode) with [Re-scan] / [Cancel scan]
 * - sortable JTable: Fix | Sev | Category | Details | ... | Impact | Planned Local Task
 * - compact '...' button column next to Details opening a full-text memo dialog with all affected files/items
 * - detail preview area showing issue description and example file path for the selected row
 *
 * @author JayDi85
 */
public final class ImageWizardDiagnosticsPanel extends JPanel {

    public static final int COL_FIX = 0;
    public static final int COL_SEVERITY = 1;
    public static final int COL_CATEGORY = 2;
    public static final int COL_DETAILS = 3;
    public static final int COL_VIEW_FULL = 4;
    public static final int COL_IMPACT = 5;
    public static final int COL_PLANNED_TASK = 6;

    private final ImageWizardTheme theme;
    private final Consumer<ImageDiagnosticsMode> onRescanRequested;
    private final Runnable onCancelScanRequested;
    private final BiConsumer<ImageDiagnosticsReport, List<ImageHealthIssue>> onContinueToReview;
    private final Runnable onBack;
    private final Runnable onClose;

    private final JLabel usageSummaryLabel;
    private final JComboBox<ImageDiagnosticsMode> modeCombo;
    private final JButton rescanButton;
    private final JButton cancelScanButton;
    private final JProgressBar scanProgressBar;
    private final JLabel scanStatusLabel;
    private final JTextArea healthyBannerArea;
    private final JTextArea symbolsTipArea;

    private final IssuesTableModel tableModel;
    private final MageTable issuesTable;
    private final JScrollPane tableScrollPane;
    private final JTextArea detailTextArea;

    private final JButton selectRecommendedButton;
    private final JButton selectNoneButton;
    private final JButton backButton;
    private final JButton continueButton;
    private final JButton closeButton;

    private ImageDiagnosticsReport currentReport;
    private boolean scanning;
    private boolean stopping;
    private ViewDetailsButtonColumn viewButtonColumn;
    private MageDialog openMageDetailsDialog;
    private JDialog openWindowDetailsDialog;
    private ImageHealthIssue lastOpenedDetailsIssue;

    public ImageWizardDiagnosticsPanel(ImageWizardTheme theme,
                                       Consumer<ImageDiagnosticsMode> onRescanRequested,
                                       Runnable onCancelScanRequested,
                                       BiConsumer<ImageDiagnosticsReport, List<ImageHealthIssue>> onContinueToReview,
                                       Runnable onBack,
                                       Runnable onClose) {
        super(new BorderLayout(0, theme.scale(8)));
        this.theme = theme;
        this.onRescanRequested = onRescanRequested;
        this.onCancelScanRequested = onCancelScanRequested;
        this.onContinueToReview = onContinueToReview;
        this.onBack = onBack;
        this.onClose = onClose;

        setOpaque(false);

        // Top controls card: Row 1 usage summary, Row 2 scan mode + [Re-scan] + status/progress
        JPanel topCard = new JPanel();
        topCard.setOpaque(true);
        topCard.setBackground(theme.getCardBg());
        topCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 8, 10));
        topCard.setLayout(new BoxLayout(topCard, BoxLayout.Y_AXIS));

        this.usageSummaryLabel = new JLabel("Collection summary...");
        this.usageSummaryLabel.setFont(theme.smallBoldFont());
        this.usageSummaryLabel.setForeground(theme.getTextPrimary());
        this.usageSummaryLabel.setAlignmentX(LEFT_ALIGNMENT);
        topCard.add(usageSummaryLabel);

        JPanel controlsRow = new JPanel(new BorderLayout(theme.scale(8), 0));
        controlsRow.setOpaque(false);
        controlsRow.setAlignmentX(LEFT_ALIGNMENT);
        controlsRow.setBorder(BorderFactory.createEmptyBorder(theme.scale(6), 0, 0, 0));

        JPanel modeControls = new JPanel(new FlowLayout(FlowLayout.LEFT, theme.scale(6), 0));
        modeControls.setOpaque(false);

        JLabel modeLabel = new JLabel("Scan mode:");
        modeLabel.setFont(theme.smallFont());
        modeLabel.setForeground(theme.getTextMuted());
        modeControls.add(modeLabel);

        this.modeCombo = new JComboBox<>(ImageDiagnosticsMode.values());
        this.modeCombo.setFont(theme.smallFont());
        this.modeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof ImageDiagnosticsMode) {
                    setText(((ImageDiagnosticsMode) value).getDescription());
                }
                return this;
            }
        });
        modeControls.add(modeCombo);

        this.rescanButton = new JButton("Re-scan");
        this.rescanButton.setFont(theme.smallFont());
        this.rescanButton.addActionListener(e -> {
            if (this.onRescanRequested != null) {
                this.onRescanRequested.accept((ImageDiagnosticsMode) modeCombo.getSelectedItem());
            }
        });
        modeControls.add(rescanButton);

        this.cancelScanButton = new JButton("Cancel scan");
        this.cancelScanButton.setFont(theme.smallFont());
        this.cancelScanButton.setVisible(false);
        this.cancelScanButton.addActionListener(e -> {
            if (this.onCancelScanRequested != null) {
                this.onCancelScanRequested.run();
            }
        });
        modeControls.add(cancelScanButton);

        this.scanProgressBar = new JProgressBar(0, 100);
        this.scanProgressBar.setPreferredSize(new Dimension(theme.scale(190), theme.scale(18)));
        this.scanProgressBar.setFont(theme.smallFont());
        this.scanProgressBar.setStringPainted(true);
        this.scanProgressBar.setVisible(false);

        controlsRow.add(modeControls, BorderLayout.WEST);
        controlsRow.add(scanProgressBar, BorderLayout.EAST);
        topCard.add(controlsRow);

        this.scanStatusLabel = new JLabel(" ");
        this.scanStatusLabel.setFont(theme.smallFont());
        this.scanStatusLabel.setForeground(theme.getTextMuted());
        this.scanStatusLabel.setAlignmentX(LEFT_ALIGNMENT);
        this.scanStatusLabel.setBorder(BorderFactory.createEmptyBorder(theme.scale(4), 0, 0, 0));
        topCard.add(scanStatusLabel);

        // Center area: healthy banner + sortable JTable + selected row details
        JPanel centerPanel = new JPanel(new BorderLayout(0, theme.scale(6)));
        centerPanel.setOpaque(false);

        this.healthyBannerArea = theme.createBannerArea(
                "Your image collection is healthy - no problems were found.",
                theme.getOkBg(), theme.getOkBorder(), theme.getOkText(), theme.boldFont()
        );
        this.healthyBannerArea.setVisible(false);

        this.symbolsTipArea = theme.createBannerArea(
                "Tip: run 'Download Images -> Download mana symbols' from the main menu to restore missing mana icons.",
                theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText(), theme.smallFont()
        );
        this.symbolsTipArea.setVisible(false);

        JPanel bannersPanel = new JPanel(new BorderLayout(0, theme.scale(4)));
        bannersPanel.setOpaque(false);
        bannersPanel.add(healthyBannerArea, BorderLayout.NORTH);
        bannersPanel.add(symbolsTipArea, BorderLayout.SOUTH);

        this.tableModel = new IssuesTableModel(theme, this::updateActionButtons);
        this.issuesTable = new MageTable();
        this.issuesTable.setModel(tableModel);
        this.issuesTable.setFont(theme.smallFont());
        this.issuesTable.setRowHeight(Math.max(theme.scale(24), theme.smallFont().getSize() + theme.scale(10)));
        this.issuesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.issuesTable.setAutoCreateRowSorter(true);
        this.issuesTable.setFillsViewportHeight(true);
        this.issuesTable.getTableHeader().setFont(theme.smallBoldFont());
        this.issuesTable.getTableHeader().setReorderingAllowed(false);
        this.issuesTable.getTableHeader().setPreferredSize(new Dimension(0, Math.max(theme.scale(26), theme.smallBoldFont().getSize() + theme.scale(10))));
        configureTableColumns();

        this.issuesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectedRowDetails();
            }
        });

        this.tableScrollPane = new JScrollPane(issuesTable);
        this.tableScrollPane.setColumnHeaderView(issuesTable.getTableHeader());
        this.tableScrollPane.setBorder(BorderFactory.createLineBorder(theme.getCardBorder(), 1));

        this.detailTextArea = new JTextArea(3, 40);
        this.detailTextArea.setEditable(false);
        this.detailTextArea.setLineWrap(true);
        this.detailTextArea.setWrapStyleWord(true);
        this.detailTextArea.setFont(theme.smallFont());
        this.detailTextArea.setBackground(theme.getCardBg());
        this.detailTextArea.setForeground(theme.getTextPrimary());
        this.detailTextArea.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 6, 8));
        this.detailTextArea.setText("Select a diagnostic row to inspect details and example file path.");

        centerPanel.add(bannersPanel, BorderLayout.NORTH);
        centerPanel.add(tableScrollPane, BorderLayout.CENTER);
        centerPanel.add(detailTextArea, BorderLayout.SOUTH);

        // Footer bar: [< Back] [Select recommended] [Select none]  ...  [Continue to Review >] [Close]
        JPanel footer = new JPanel(new BorderLayout(theme.scale(8), 0));
        footer.setOpaque(false);

        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, theme.scale(6), 0));
        leftButtons.setOpaque(false);

        this.backButton = new JButton("< Back");
        this.backButton.setFont(theme.baseFont());
        this.backButton.addActionListener(e -> {
            if (this.onBack != null) {
                this.onBack.run();
            }
        });

        this.selectRecommendedButton = new JButton("Select recommended");
        this.selectRecommendedButton.setFont(theme.smallFont());
        this.selectRecommendedButton.addActionListener(e -> tableModel.selectRecommended());

        this.selectNoneButton = new JButton("Select none");
        this.selectNoneButton.setFont(theme.smallFont());
        this.selectNoneButton.addActionListener(e -> tableModel.selectNone());

        leftButtons.add(backButton);
        leftButtons.add(Box.createHorizontalStrut(theme.scale(8)));
        leftButtons.add(selectRecommendedButton);
        leftButtons.add(selectNoneButton);

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(8), 0));
        rightButtons.setOpaque(false);

        this.continueButton = new JButton("Continue to Review >");
        this.continueButton.setFont(theme.boldFont());
        this.continueButton.setEnabled(false);
        this.continueButton.addActionListener(e -> {
            if (currentReport != null && this.onContinueToReview != null) {
                this.onContinueToReview.accept(currentReport, tableModel.getSelectedFixIssues());
            }
        });

        this.closeButton = new JButton("Close");
        this.closeButton.setFont(theme.baseFont());
        this.closeButton.addActionListener(e -> {
            if (this.onClose != null) {
                this.onClose.run();
            }
        });

        rightButtons.add(continueButton);
        rightButtons.add(closeButton);

        footer.add(leftButtons, BorderLayout.WEST);
        footer.add(rightButtons, BorderLayout.EAST);

        add(topCard, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public JTable getIssuesTable() {
        return issuesTable;
    }

    public JComboBox<ImageDiagnosticsMode> getModeCombo() {
        return modeCombo;
    }

    public JButton getContinueButton() {
        return continueButton;
    }

    public JButton getRescanButton() {
        return rescanButton;
    }

    public JButton getCancelScanButton() {
        return cancelScanButton;
    }

    public JButton getBackButton() {
        return backButton;
    }

    public JButton getCloseButton() {
        return closeButton;
    }

    public List<ImageHealthIssue> getSelectedFixIssues() {
        return tableModel.getSelectedFixIssues();
    }

    public void setBusy(boolean scanning, boolean stopping, ImageDiagnosticsMode mode) {
        this.scanning = scanning;
        this.stopping = scanning && stopping;
        if (scanning) {
            closeIssueDetailsDialog();
        }
        modeCombo.setEnabled(!scanning);
        rescanButton.setEnabled(!scanning);
        cancelScanButton.setVisible(scanning);
        cancelScanButton.setEnabled(scanning && !this.stopping);
        cancelScanButton.setText(this.stopping ? "Stopping..." : "Cancel scan");
        scanProgressBar.setVisible(scanning);
        issuesTable.setEnabled(!scanning);
        backButton.setEnabled(!scanning);
        closeButton.setEnabled(!scanning);
        if (scanning && !this.stopping) {
            scanProgressBar.setIndeterminate(true);
            scanProgressBar.setString("");
            scanStatusLabel.setText("Running " + (mode != null ? mode.getDescription() : "diagnostics") + "...");
        } else if (scanning) {
            scanStatusLabel.setText("Stopping scan...");
        } else {
            scanProgressBar.setIndeterminate(false);
            scanProgressBar.setString("");
        }
        updateActionButtons();
    }

    public void setScanStatusText(String text) {
        scanStatusLabel.setText(text == null ? "" : text);
    }

    public void updateScanProgress(int completed, int total, String category) {
        if (stopping) {
            return;
        }
        if (total > 0) {
            int clamped = Math.max(0, Math.min(completed, total));
            int pct = (int) Math.min(100L, (clamped * 100L) / total);
            scanProgressBar.setIndeterminate(false);
            scanProgressBar.setMaximum(total);
            scanProgressBar.setValue(clamped);
            scanProgressBar.setString(pct + "%");
        }
        scanStatusLabel.setText("Checking " + (category != null ? category : "...") + " (" + completed + "/" + total + ")");
    }

    public void updateScanDetailProgress(int completedChecks, int totalChecks, String category,
                                         int doneItems, int totalItems, String detailText) {
        if (stopping) {
            return;
        }
        if (totalItems > 0) {
            int clamped = Math.max(0, Math.min(doneItems, totalItems));
            int pct = (int) Math.min(100L, (clamped * 100L) / totalItems);
            scanProgressBar.setIndeterminate(false);
            scanProgressBar.setMaximum(totalItems);
            scanProgressBar.setValue(clamped);
            scanProgressBar.setString(pct + "%");
        } else if (totalChecks > 0) {
            int clamped = Math.max(0, Math.min(completedChecks, totalChecks));
            int pct = (int) Math.min(100L, (clamped * 100L) / totalChecks);
            scanProgressBar.setIndeterminate(false);
            scanProgressBar.setMaximum(totalChecks);
            scanProgressBar.setValue(clamped);
            scanProgressBar.setString(pct + "%");
        }
        if (detailText != null && !detailText.isEmpty()) {
            scanStatusLabel.setText(detailText);
        } else {
            scanStatusLabel.setText("Checking " + (category != null ? category : "...") + " (" + completedChecks + "/" + totalChecks + ")");
        }
    }

    public String getScanStatusText() {
        return scanStatusLabel.getText();
    }

    public void updateReport(ImageCollectionSnapshot snapshot, ImageDiagnosticsReport report) {
        this.currentReport = report;
        updateUsageSummary(snapshot);

        if (report == null) {
            tableModel.setIssues(Collections.emptyList());
            healthyBannerArea.setVisible(false);
            symbolsTipArea.setVisible(false);
            updateActionButtons();
            return;
        }

        modeCombo.setSelectedItem(report.getMode());
        tableModel.setIssues(report.getIssues());

        boolean hasIssues = !report.getIssues().isEmpty();
        boolean healthy = report.isHealthy() && !report.isCancelled();
        if (healthy) {
            healthyBannerArea.setText(hasIssues
                    ? "Your image collection is healthy - no errors or warnings were found (optional info items listed below)."
                    : "Your image collection is healthy - no problems were found.");
        }
        healthyBannerArea.setVisible(healthy);
        tableScrollPane.setVisible(hasIssues);
        detailTextArea.setVisible(hasIssues);

        boolean missingSymbols = false;
        for (ImageHealthIssue issue : report.getIssues()) {
            if (issue.isSuggestsDownloadSymbols()) {
                missingSymbols = true;
                break;
            }
        }
        symbolsTipArea.setVisible(missingSymbols);

        if (report.isCancelled()) {
            scanStatusLabel.setText("Scan cancelled (" + report.getIssues().size() + " partial item(s) found).");
        } else if (!hasIssues) {
            scanStatusLabel.setText(report.getMode().getDescription() + " finished in "
                    + report.getElapsedMillis() + " ms - 0 issues found.");
        } else {
            scanStatusLabel.setText(report.getMode().getDescription() + " finished in " + report.getElapsedMillis() + " ms - "
                    + report.getErrorCount() + " error(s), "
                    + report.getWarningCount() + " warning(s), "
                    + report.getInfoCount() + " info.");
            issuesTable.setRowSelectionInterval(0, 0);
            updateSelectedRowDetails();
        }
        updateActionButtons();
        revalidate();
        repaint();
    }

    private void updateUsageSummary(ImageCollectionSnapshot snapshot) {
        if (snapshot == null) {
            usageSummaryLabel.setText("Collection summary unavailable");
            return;
        }
        ImageStorageScanResult scan = snapshot.getScanResult();
        String freeStr = snapshot.getUsableDiskSpaceBytes() >= 0L
                ? ImageCollectionUtilityFiles.formatBytes(snapshot.getUsableDiskSpaceBytes()) + " free"
                : "unknown free";
        usageSummaryLabel.setText("Images: " + ImageCollectionUtilityFiles.formatBytes(scan.getTotalBytes())
                + " (WebP: " + scan.getWebpCount() + ", JPG: " + scan.getJpgCount() + ", PNG: " + scan.getPngCount() + ")"
                + "  |  Symbols/Cache: " + ImageCollectionUtilityFiles.formatBytes(snapshot.getUtilityFilesBytes())
                + "  |  Disk: " + freeStr);
    }

    private void updateSelectedRowDetails() {
        int viewRow = issuesTable.getSelectedRow();
        if (viewRow < 0) {
            detailTextArea.setText("Select a diagnostic row to inspect details and example file path.");
            return;
        }
        int modelRow = issuesTable.convertRowIndexToModel(viewRow);
        ImageHealthIssue issue = tableModel.getIssueAt(modelRow);
        if (issue == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(issue.getSeverity().name()).append("] ").append(issue.getSummary());
        if (issue.getPlannedActionText() != null && !issue.getPlannedActionText().isEmpty()) {
            sb.append("\nPlanned task: ").append(issue.getPlannedActionText());
        }
        if (!issue.getDetails().isEmpty()) {
            sb.append("\n").append(issue.getDetails());
        }
        if (issue.getSamplePath() != null && !issue.getSamplePath().isEmpty()) {
            sb.append("\nExample: ").append(issue.getSamplePath());
            int totalItems = Math.max(issue.getAffectedCount(), issue.getAffectedItems().size());
            if (issue.getAffectedItems().size() > 1) {
                sb.append("  (click '...' to view all ").append(totalItems).append(" items)");
            }
        }
        detailTextArea.setText(sb.toString());
        detailTextArea.setCaretPosition(0);
    }

    public ImageHealthIssue getLastOpenedDetailsIssue() {
        return lastOpenedDetailsIssue;
    }

    public void openIssueDetailsForModelRow(int modelRow) {
        ImageHealthIssue issue = tableModel.getIssueAt(modelRow);
        if (issue != null) {
            openIssueDetailsDialog(issue);
        }
    }

    public void openIssueDetailsDialog(ImageHealthIssue issue) {
        if (issue == null) {
            return;
        }
        closeIssueDetailsDialog();
        this.lastOpenedDetailsIssue = issue;

        String title = "Diagnostics Details - " + issue.getCategory();
        Dimension baseMemoSize = new Dimension(760, 480);

        if (MageFrame.getInstance() != null && MageFrame.getDesktop() != null) {
            JDesktopPane desktop = MageFrame.getDesktop();
            MageDialog detailsDialog = new MageDialog() {
                @Override
                public void changeGUISize() {
                    super.changeGUISize();
                    theme.applyGuiSizeRecursive(getContentPane());
                    setSize(theme.computeScaledDialogSize(baseMemoSize, this));
                    revalidate();
                    repaint();
                }
            };
            detailsDialog.setTitle(title);
            detailsDialog.setModal(false);
            detailsDialog.setResizable(true);
            detailsDialog.setClosable(true);
            detailsDialog.setDefaultCloseOperation(JInternalFrame.DO_NOTHING_ON_CLOSE);
            detailsDialog.addInternalFrameListener(new InternalFrameAdapter() {
                @Override
                public void internalFrameClosing(InternalFrameEvent e) {
                    closeIssueDetailsDialog();
                }
            });
            JPanel content = createIssueDetailsContentPanel(issue, this::closeIssueDetailsDialog);
            content.registerKeyboardAction(
                    e -> closeIssueDetailsDialog(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW
            );
            detailsDialog.setContentPane(content);
            desktop.add(detailsDialog, JLayeredPane.PALETTE_LAYER);
            Dimension size = theme.computeScaledDialogSize(baseMemoSize, detailsDialog);
            detailsDialog.setSize(size);
            int x = Math.max(20, (desktop.getWidth() - size.width) / 2);
            int y = Math.max(20, (desktop.getHeight() - size.height) / 2);
            detailsDialog.setLocation(x, y);
            this.openMageDetailsDialog = detailsDialog;
            detailsDialog.setVisible(true);
            detailsDialog.toFront();
        } else if (!GraphicsEnvironment.isHeadless()) {
            Window owner = SwingUtilities.getWindowAncestor(this);
            JDialog detailsDialog = new JDialog(owner, title, Dialog.ModalityType.MODELESS);
            detailsDialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            detailsDialog.setResizable(true);
            JPanel content = createIssueDetailsContentPanel(issue, this::closeIssueDetailsDialog);
            content.registerKeyboardAction(
                    e -> closeIssueDetailsDialog(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW
            );
            detailsDialog.setContentPane(content);
            Dimension size = GUISizeHelper.dialogGuiScaleSize(baseMemoSize);
            detailsDialog.setSize(size);
            detailsDialog.setLocationRelativeTo(this);
            this.openWindowDetailsDialog = detailsDialog;
            detailsDialog.setVisible(true);
        }
    }

    public void closeIssueDetailsDialog() {
        MageDialog mageDlg = this.openMageDetailsDialog;
        this.openMageDetailsDialog = null;
        if (mageDlg != null) {
            mageDlg.hideDialog();
            if (MageFrame.getInstance() != null && MageFrame.getDesktop() != null) {
                mageDlg.removeDialog();
            }
        }
        JDialog winDlg = this.openWindowDetailsDialog;
        this.openWindowDetailsDialog = null;
        if (winDlg != null) {
            winDlg.dispose();
        }
    }

    /**
     * Build the full-text memo panel displaying complete details and every affected file/item for an issue.
     */
    public JPanel createIssueDetailsContentPanel(ImageHealthIssue issue, Runnable onCloseAction) {
        JPanel root = new JPanel(new BorderLayout(0, theme.scale(8)));
        theme.markGuiSizeRoot(root);
        root.setOpaque(true);
        root.setBackground(theme.getPanelBg());
        root.setBorder(BorderFactory.createEmptyBorder(theme.scale(10), theme.scale(12), theme.scale(10), theme.scale(12)));

        // Top summary card with severity badge + category + summary
        JPanel headerCard = new JPanel(new BorderLayout(theme.scale(8), 0));
        headerCard.setOpaque(true);
        headerCard.setBackground(theme.getCardBg());
        headerCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 8, 10));

        JLabel sevBadge = new JLabel(
                issue.getSeverity() == ImageHealthSeverity.WARNING ? "WARN" : issue.getSeverity().name(),
                SwingConstants.CENTER
        );
        sevBadge.setOpaque(true);
        sevBadge.setFont(theme.smallBoldFont());
        sevBadge.setBorder(BorderFactory.createEmptyBorder(theme.scale(3), theme.scale(8), theme.scale(3), theme.scale(8)));
        if (issue.getSeverity() == ImageHealthSeverity.ERROR) {
            sevBadge.setBackground(theme.getErrorBg());
            sevBadge.setForeground(theme.getErrorText());
        } else if (issue.getSeverity() == ImageHealthSeverity.WARNING) {
            sevBadge.setBackground(theme.getWarnBg());
            sevBadge.setForeground(theme.getWarnText());
        } else {
            sevBadge.setBackground(theme.getInfoBg());
            sevBadge.setForeground(theme.getInfoText());
        }

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(issue.getCategory());
        titleLabel.setFont(theme.boldFont());
        titleLabel.setForeground(theme.getTextPrimary());

        JLabel summaryLabel = new JLabel(issue.getSummary());
        summaryLabel.setFont(theme.smallFont());
        summaryLabel.setForeground(theme.getTextMuted());

        titleStack.add(titleLabel);
        titleStack.add(Box.createVerticalStrut(theme.scale(2)));
        titleStack.add(summaryLabel);

        headerCard.add(sevBadge, BorderLayout.WEST);
        headerCard.add(titleStack, BorderLayout.CENTER);
        root.add(headerCard, BorderLayout.NORTH);

        // Center full-text memo area (details + full affected files list)
        JTextArea memoArea = new JTextArea(issue.buildFullReportText());
        memoArea.setEditable(false);
        memoArea.setLineWrap(true);
        memoArea.setWrapStyleWord(true);
        memoArea.setFont(theme.smallFont());
        memoArea.setBackground(theme.getCardBg());
        memoArea.setForeground(theme.getTextPrimary());
        memoArea.setCaretColor(theme.getTextPrimary());
        memoArea.setBorder(BorderFactory.createEmptyBorder(theme.scale(8), theme.scale(10), theme.scale(8), theme.scale(10)));
        memoArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(memoArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(theme.getCardBorder(), 1));
        root.add(scrollPane, BorderLayout.CENTER);

        // Footer bar: status on left, [Copy All] + [Close] on right
        JPanel footer = new JPanel(new BorderLayout(theme.scale(8), 0));
        footer.setOpaque(false);

        JLabel copyStatusLabel = new JLabel(" ");
        copyStatusLabel.setFont(theme.smallFont());
        copyStatusLabel.setForeground(theme.getOkText());
        footer.add(copyStatusLabel, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(8), 0));
        buttons.setOpaque(false);

        JButton copyButton = new JButton("Copy All");
        copyButton.setFont(theme.baseFont());
        copyButton.addActionListener(e -> {
            try {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(memoArea.getText()), null);
                copyStatusLabel.setText("Copied full details to clipboard.");
            } catch (Exception ex) {
                copyStatusLabel.setText("Clipboard unavailable.");
            }
        });

        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(theme.baseFont());
        closeBtn.addActionListener(e -> {
            if (onCloseAction != null) {
                onCloseAction.run();
            }
        });

        buttons.add(copyButton);
        buttons.add(closeBtn);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        return root;
    }

    private void updateActionButtons() {
        int selectedFixCount = tableModel.getSelectedFixIssues().size();
        boolean hasFixable = tableModel.hasAnyFixableIssue();
        selectRecommendedButton.setEnabled(!scanning && hasFixable);
        selectNoneButton.setEnabled(!scanning && selectedFixCount > 0);
        continueButton.setEnabled(!scanning && currentReport != null && selectedFixCount > 0);
        if (selectedFixCount > 0) {
            continueButton.setText("Continue to Review (" + selectedFixCount + ") >");
        } else {
            continueButton.setText("Continue to Review >");
        }
    }

    public void changeGUISize() {
        scanProgressBar.setPreferredSize(new Dimension(theme.scale(190), theme.scale(18)));
        applyTableColumnWidths();
        if (viewButtonColumn != null) {
            viewButtonColumn.updateFonts(theme);
        }
        MageDialog mageDlg = this.openMageDetailsDialog;
        if (mageDlg != null && mageDlg.isVisible()) {
            mageDlg.changeGUISize();
        }
        JDialog winDlg = this.openWindowDetailsDialog;
        if (winDlg != null && winDlg.isDisplayable()) {
            theme.applyGuiSizeRecursive(winDlg.getContentPane());
            winDlg.setSize(GUISizeHelper.dialogGuiScaleSize(new Dimension(760, 480)));
            winDlg.revalidate();
            winDlg.repaint();
        }
    }

    private void configureTableColumns() {
        TableColumnModel cm = issuesTable.getColumnModel();
        applyTableColumnWidths();

        cm.getColumn(COL_FIX).setCellRenderer(new FixCheckRenderer());
        cm.getColumn(COL_SEVERITY).setCellRenderer(new SeverityCellRenderer(theme));

        this.viewButtonColumn = new ViewDetailsButtonColumn(
                issuesTable, theme, this::openIssueDetailsForModelRow
        );
        cm.getColumn(COL_VIEW_FULL).setCellRenderer(viewButtonColumn);
        cm.getColumn(COL_VIEW_FULL).setCellEditor(viewButtonColumn);

        if (issuesTable.getRowSorter() instanceof TableRowSorter) {
            ((TableRowSorter<?>) issuesTable.getRowSorter()).setSortable(COL_VIEW_FULL, false);
        }
    }

    private void applyTableColumnWidths() {
        TableColumnModel cm = issuesTable.getColumnModel();
        theme.setScaledColumnWidths(cm.getColumn(COL_FIX), 0, 42, 54);
        theme.setScaledColumnWidths(cm.getColumn(COL_SEVERITY), 68, 72, 88);
        theme.setScaledColumnWidths(cm.getColumn(COL_CATEGORY), 0, 145, 0);
        theme.setScaledColumnWidths(cm.getColumn(COL_DETAILS), 0, 225, 0);
        theme.setScaledColumnWidths(cm.getColumn(COL_VIEW_FULL), 34, 38, 46);
        theme.setScaledColumnWidths(cm.getColumn(COL_IMPACT), 0, 105, 0);
        theme.setScaledColumnWidths(cm.getColumn(COL_PLANNED_TASK), 0, 170, 0);
    }

    private static final class IssuesTableModel extends AbstractTableModel implements TableModelWithTooltip {
        private static final String[] COLUMNS = {"Fix", "Sev", "Category", "Details", "", "Impact", "Planned Local Task"};
        private final ImageWizardTheme theme;
        private final Runnable onSelectionChanged;
        private final List<ImageHealthIssue> issues = new ArrayList<>();
        private final List<Boolean> selected = new ArrayList<>();

        IssuesTableModel(ImageWizardTheme theme, Runnable onSelectionChanged) {
            this.theme = theme;
            this.onSelectionChanged = onSelectionChanged;
        }

        void setIssues(List<ImageHealthIssue> newIssues) {
            issues.clear();
            selected.clear();
            if (newIssues != null) {
                for (ImageHealthIssue issue : newIssues) {
                    issues.add(issue);
                    selected.add(issue.hasFix() && issue.isFixSelectedByDefault());
                }
            }
            fireTableDataChanged();
        }

        ImageHealthIssue getIssueAt(int row) {
            if (row < 0 || row >= issues.size()) {
                return null;
            }
            return issues.get(row);
        }

        boolean hasAnyFixableIssue() {
            for (ImageHealthIssue issue : issues) {
                if (issue.hasFix()) {
                    return true;
                }
            }
            return false;
        }

        void selectRecommended() {
            for (int i = 0; i < issues.size(); i++) {
                ImageHealthIssue issue = issues.get(i);
                selected.set(i, issue.hasFix() && issue.isFixSelectedByDefault());
            }
            fireTableDataChanged();
            onSelectionChanged.run();
        }

        void selectNone() {
            for (int i = 0; i < selected.size(); i++) {
                selected.set(i, false);
            }
            fireTableDataChanged();
            onSelectionChanged.run();
        }

        List<ImageHealthIssue> getSelectedFixIssues() {
            List<ImageHealthIssue> result = new ArrayList<>();
            for (int i = 0; i < issues.size(); i++) {
                if (Boolean.TRUE.equals(selected.get(i)) && issues.get(i).hasFix()) {
                    result.add(issues.get(i));
                }
            }
            return result;
        }

        @Override
        public int getRowCount() {
            return issues.size();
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
            return columnIndex == COL_FIX ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            if (rowIndex < 0 || rowIndex >= issues.size()) {
                return false;
            }
            if (columnIndex == COL_VIEW_FULL) {
                return true;
            }
            return columnIndex == COL_FIX && issues.get(rowIndex).hasFix();
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ImageHealthIssue issue = issues.get(rowIndex);
            switch (columnIndex) {
                case COL_FIX:
                    return issue.hasFix() ? selected.get(rowIndex) : null;
                case COL_SEVERITY:
                    return issue.getSeverity().name();
                case COL_CATEGORY:
                    return issue.getCategory();
                case COL_DETAILS:
                    return issue.getSummary();
                case COL_VIEW_FULL:
                    return "...";
                case COL_IMPACT:
                    return issue.getImpactText();
                case COL_PLANNED_TASK:
                    return issue.getPlannedActionText();
                default:
                    return "";
            }
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            if (columnIndex == COL_FIX && isCellEditable(rowIndex, columnIndex)) {
                selected.set(rowIndex, Boolean.TRUE.equals(aValue));
                fireTableCellUpdated(rowIndex, columnIndex);
                onSelectionChanged.run();
            }
        }

        @Override
        public String getTooltipAt(int rowIndex, int columnIndex) {
            ImageHealthIssue issue = getIssueAt(rowIndex);
            if (issue == null) {
                return null;
            }
            if (columnIndex == COL_VIEW_FULL) {
                int itemCount = Math.max(issue.getAffectedCount(), issue.getAffectedItems().size());
                return issue.getAffectedItems().isEmpty()
                        ? "Open full details window"
                        : "Open full details and file list (" + itemCount + " item(s))";
            }
            String sevLabel = issue.getSeverity() == ImageHealthSeverity.WARNING
                    ? "WARN"
                    : issue.getSeverity().name();
            String header = "[" + sevLabel + "] " + issue.getCategory();
            List<String> lines = new ArrayList<>();
            if (issue.getSummary() != null && !issue.getSummary().isEmpty()) {
                lines.add(issue.getSummary());
            }
            if (issue.getImpactText() != null && !issue.getImpactText().isEmpty()) {
                lines.add("Impact: " + issue.getImpactText());
            }
            if (issue.getPlannedActionText() != null && !issue.getPlannedActionText().isEmpty()) {
                lines.add("Planned task: " + issue.getPlannedActionText());
            }
            if (issue.getDetails() != null && !issue.getDetails().isEmpty()) {
                lines.add("");
                lines.add(issue.getDetails());
            }
            if (issue.getSamplePath() != null && !issue.getSamplePath().isEmpty()) {
                lines.add("Example: " + issue.getSamplePath());
            }
            return theme.formatRowTooltipHtml(header, lines);
        }
    }

    private static final class FixCheckRenderer extends DefaultTableCellRenderer {
        private final javax.swing.JCheckBox checkBox = new javax.swing.JCheckBox();

        FixCheckRenderer() {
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

    private static final class SeverityCellRenderer extends DefaultTableCellRenderer {
        private final ImageWizardTheme theme;

        SeverityCellRenderer(ImageWizardTheme theme) {
            this.theme = theme;
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setFont(theme.smallBoldFont());
            if (value != null && ImageHealthSeverity.WARNING.name().equals(value.toString())) {
                label.setText("WARN");
            }
            if (!isSelected && value != null) {
                String sev = value.toString();
                if (ImageHealthSeverity.ERROR.name().equals(sev)) {
                    label.setBackground(theme.getErrorBg());
                    label.setForeground(theme.getErrorText());
                } else if (ImageHealthSeverity.WARNING.name().equals(sev)) {
                    label.setBackground(theme.getWarnBg());
                    label.setForeground(theme.getWarnText());
                } else {
                    label.setBackground(theme.getInfoBg());
                    label.setForeground(theme.getInfoText());
                }
            } else if (!isSelected) {
                label.setBackground(table.getBackground());
                label.setForeground(Color.GRAY);
            }
            return label;
        }
    }

    private static final class ViewDetailsButtonColumn extends AbstractCellEditor
            implements TableCellRenderer, TableCellEditor, ActionListener {
        private final JTable table;
        private final Consumer<Integer> onModelRowClicked;
        private final JButton renderButton;
        private final JButton editButton;
        private int editingModelRow = -1;

        ViewDetailsButtonColumn(JTable table, ImageWizardTheme theme, Consumer<Integer> onModelRowClicked) {
            this.table = table;
            this.onModelRowClicked = onModelRowClicked;
            this.renderButton = createCompactButton(theme);
            this.editButton = createCompactButton(theme);
            this.editButton.addActionListener(this);
        }

        private static JButton createCompactButton(ImageWizardTheme theme) {
            JButton btn = new JButton("...");
            btn.setFont(theme.smallBoldFont());
            btn.setMargin(new Insets(0, 4, 0, 4));
            btn.setFocusPainted(false);
            return btn;
        }

        void updateFonts(ImageWizardTheme theme) {
            renderButton.setFont(theme.smallBoldFont());
            editButton.setFont(theme.smallBoldFont());
        }

        @Override
        public Object getCellEditorValue() {
            return "...";
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            renderButton.setText(value == null ? "..." : value.toString());
            renderButton.setEnabled(table.isEnabled());
            return renderButton;
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                                                     int row, int column) {
            editingModelRow = row >= 0 && row < table.getRowCount()
                    ? table.convertRowIndexToModel(row)
                    : -1;
            editButton.setText(value == null ? "..." : value.toString());
            editButton.setEnabled(table.isEnabled());
            return editButton;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            int rowToOpen = editingModelRow;
            fireEditingStopped();
            if (rowToOpen >= 0 && onModelRowClicked != null) {
                onModelRowClicked.accept(rowToOpen);
            }
        }
    }
}
