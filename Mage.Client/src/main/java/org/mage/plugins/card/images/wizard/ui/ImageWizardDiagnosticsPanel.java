package org.mage.plugins.card.images.wizard.ui;

import mage.components.table.MageTable;
import mage.components.table.TableModelWithTooltip;
import org.mage.plugins.card.images.storage.ImageStorageScanResult;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsMode;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;
import org.mage.plugins.card.images.wizard.diag.ImageHealthSeverity;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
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
 * - sortable JTable: Fix | Sev | Category | Details | Impact | Planned Local Task
 * - detail preview area showing full issue description and example file path for the selected row
 *
 * @author JayDi85
 */
public final class ImageWizardDiagnosticsPanel extends JPanel {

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
        healthyBannerArea.setVisible(!hasIssues && !report.isCancelled());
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
        }
        detailTextArea.setText(sb.toString());
        detailTextArea.setCaretPosition(0);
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

    private void configureTableColumns() {
        TableColumnModel cm = issuesTable.getColumnModel();
        cm.getColumn(0).setPreferredWidth(theme.scale(42));
        cm.getColumn(0).setMaxWidth(theme.scale(54));
        cm.getColumn(1).setPreferredWidth(theme.scale(72));
        cm.getColumn(1).setMinWidth(theme.scale(68));
        cm.getColumn(1).setMaxWidth(theme.scale(88));
        cm.getColumn(2).setPreferredWidth(theme.scale(150));
        cm.getColumn(3).setPreferredWidth(theme.scale(250));
        cm.getColumn(4).setPreferredWidth(theme.scale(105));
        cm.getColumn(5).setPreferredWidth(theme.scale(175));

        cm.getColumn(0).setCellRenderer(new FixCheckRenderer());
        cm.getColumn(1).setCellRenderer(new SeverityCellRenderer(theme));
    }

    private static final class IssuesTableModel extends AbstractTableModel implements TableModelWithTooltip {
        private static final String[] COLUMNS = {"Fix", "Sev", "Category", "Details", "Impact", "Planned Local Task"};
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
            return columnIndex == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0 && rowIndex >= 0 && rowIndex < issues.size() && issues.get(rowIndex).hasFix();
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ImageHealthIssue issue = issues.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return issue.hasFix() ? selected.get(rowIndex) : null;
                case 1:
                    return issue.getSeverity().name();
                case 2:
                    return issue.getCategory();
                case 3:
                    return issue.getSummary();
                case 4:
                    return issue.getImpactText();
                case 5:
                    return issue.getPlannedActionText();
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
            ImageHealthIssue issue = getIssueAt(rowIndex);
            if (issue == null) {
                return null;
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
}
