package mage.client.dialog;

import mage.client.MageFrame;
import mage.client.util.GUISizeHelper;
import mage.client.util.gui.FastSearchUtil;
import mage.client.themes.ThemeStyle;
import mage.util.ThreadUtils;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Images: tabless control dialog for card images downloader service with storage status strip and quick navigation
 * <p>
 * Layout:
 * - pure Java MageDialog (no NetBeans .form), scaled via GUISizeHelper and styled via ThemeStyle
 * - top Storage Status Strip showing active collection path, storage mode, size/count, format policy,
 *   and quick buttons [Check / Fix...], [Storage / Migrate...], and [Check decks...]
 * - conditional amber warning banner shown only when quick diagnostics finds collection issues
 * - direct download controls (Source, Language, Threads, Sets + search, Re-download, progress bar, Start / Stop / Close)
 *
 * @author JayDi85
 */
public class DownloadImagesDialog extends MageDialog {

    private static final Dimension BASE_SIZE_MESSAGE_AND_CONTROLS = new Dimension(820, 420);
    private static final Dimension BASE_SIZE_MESSAGE_ONLY = new Dimension(460, 125);

    private final ThemeStyle theme;
    private Dimension sizeModeMessageOnly;
    private Dimension sizeModeMessageAndControls;
    private final Map<Component, Boolean> actionsControlStates = new HashMap<>();
    private DownloadImagesCallback callback = null;

    private final JPanel panelGlobal;
    private final JLabel labelGlobal;
    private final JButton buttonStop;

    private final JPanel mainContentPanel;
    private final JLabel storageSummaryLabel;
    private final JButton checkFixButton;
    private final JButton storageMigrateButton;
    private final JButton checkDecksButton;
    private final JTextArea storageWarningArea;
    private final JPanel usedMissingBannerPanel;
    private final JTextArea usedMissingBannerArea;
    private final JButton downloadUsedOnlyButton;

    private final JTextArea labelInfo;
    private final JLabel labelSource;
    private final JComboBox<Object> comboSource;
    private final JLabel labelLanguage;
    private final JComboBox<Object> comboLanguage;
    private final JLabel labelDownloadThreads;
    private final JComboBox<String> comboDownloadThreads;
    private final JLabel labelMode;
    private final JComboBox<Object> comboSets;
    private final JButton buttonSearchSet;
    private final JCheckBox checkboxRedownload;
    private final JProgressBar progress;

    private final JPanel panelCommands;
    private final JButton buttonOK;
    private final JButton buttonCancel;

    private Runnable onCheckAndFixAction;
    private Runnable onStorageMigrateAction;
    private Runnable onCheckDecksAction;
    private Runnable onDownloadUsedOnlyAction;
    private Runnable onCancelAction;
    private boolean showingControls = false;

    public DownloadImagesDialog() {
        super();
        ThreadUtils.ensureRunInGUISwingThread();
        this.theme = ThemeStyle.fromCurrentTheme();

        setTitle("Downloading images");
        setModal(true);
        setResizable(true);

        this.sizeModeMessageAndControls = GUISizeHelper.dialogGuiScaleSize(BASE_SIZE_MESSAGE_AND_CONTROLS);
        this.sizeModeMessageOnly = GUISizeHelper.dialogGuiScaleSize(BASE_SIZE_MESSAGE_ONLY);

        // Top global message panel (used while initializing/loading or displaying global errors such as HTTP 429)
        this.panelGlobal = new JPanel();
        this.panelGlobal.setLayout(new BoxLayout(panelGlobal, BoxLayout.Y_AXIS));
        this.panelGlobal.setOpaque(false);
        this.panelGlobal.setBorder(BorderFactory.createEmptyBorder(theme.scale(6), theme.scale(12), theme.scale(4), theme.scale(12)));

        this.labelGlobal = new JLabel("Initializing image download...", SwingConstants.CENTER);
        this.labelGlobal.setFont(theme.boldFont());
        this.labelGlobal.setForeground(theme.getTextPrimary());
        this.labelGlobal.setAlignmentX(CENTER_ALIGNMENT);

        this.buttonStop = new JButton("Stop");
        this.buttonStop.setFont(theme.baseFont());
        this.buttonStop.setAlignmentX(CENTER_ALIGNMENT);

        this.panelGlobal.add(labelGlobal);
        this.panelGlobal.add(Box.createVerticalStrut(theme.scale(6)));
        this.panelGlobal.add(buttonStop);

        // Storage status strip card
        JPanel storageCard = new JPanel();
        storageCard.setLayout(new BoxLayout(storageCard, BoxLayout.Y_AXIS));
        storageCard.setOpaque(true);
        storageCard.setBackground(theme.getCardBg());
        storageCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 8, 10));

        JPanel storageTopRow = new JPanel(new BorderLayout(theme.scale(8), 0));
        storageTopRow.setOpaque(false);
        storageTopRow.setAlignmentX(LEFT_ALIGNMENT);

        this.storageSummaryLabel = new JLabel("Storage: loading collection info...");
        this.storageSummaryLabel.setFont(theme.smallBoldFont());
        this.storageSummaryLabel.setForeground(theme.getTextPrimary());
        Icon storageIcon = loadIconOrNull("/menu/images.png");
        if (storageIcon != null) {
            this.storageSummaryLabel.setIcon(storageIcon);
            this.storageSummaryLabel.setIconTextGap(theme.scale(6));
        }
        storageTopRow.add(storageSummaryLabel, BorderLayout.CENTER);

        JPanel storageActionsRow = new JPanel(new BorderLayout(theme.scale(8), 0));
        storageActionsRow.setOpaque(false);
        storageActionsRow.setAlignmentX(LEFT_ALIGNMENT);
        storageActionsRow.setBorder(BorderFactory.createEmptyBorder(theme.scale(6), 0, 0, 0));

        JLabel storageHintLabel = new JLabel("Manage collection or check decks:");
        storageHintLabel.setFont(theme.smallFont());
        storageHintLabel.setForeground(theme.getTextMuted());

        JPanel storageButtonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(6), 0));
        storageButtonsPanel.setOpaque(false);

        this.checkFixButton = createStripButton("Check / Fix...", "/buttons/card_panel.png",
                "Check image collection for missing, corrupt, or duplicate files");
        this.checkFixButton.addActionListener(e -> {
            if (onCheckAndFixAction != null) {
                onCheckAndFixAction.run();
            }
        });

        this.storageMigrateButton = createStripButton("Storage / Migrate...", "/menu/preferences.png",
                "Move, copy, merge, or change collection storage mode offline");
        this.storageMigrateButton.addActionListener(e -> {
            if (onStorageMigrateAction != null) {
                onStorageMigrateAction.run();
            }
        });

        this.checkDecksButton = createStripButton("Check decks...", "/buttons/list_panel.png",
                "Check missing or broken card images for specific deck files");
        this.checkDecksButton.addActionListener(e -> {
            if (onCheckDecksAction != null) {
                onCheckDecksAction.run();
            }
        });

        storageButtonsPanel.add(checkFixButton);
        storageButtonsPanel.add(storageMigrateButton);
        storageButtonsPanel.add(checkDecksButton);

        storageActionsRow.add(storageHintLabel, BorderLayout.CENTER);
        storageActionsRow.add(storageButtonsPanel, BorderLayout.EAST);

        storageCard.add(storageTopRow);
        storageCard.add(storageActionsRow);

        // Conditional amber warning banner (hidden when collection is healthy)
        this.storageWarningArea = theme.createBannerArea(
                "",
                theme.getWarnBg(), theme.getWarnBorder(), theme.getWarnText(), theme.smallBoldFont()
        );
        this.storageWarningArea.setVisible(false);

        // Conditional amber banner offering direct switch to recently used missing card/token images
        this.usedMissingBannerPanel = new JPanel(new BorderLayout(theme.scale(10), 0));
        this.usedMissingBannerPanel.setOpaque(true);
        this.usedMissingBannerPanel.setBackground(theme.getWarnBg());
        this.usedMissingBannerPanel.setBorder(theme.createCardBorder(theme.getWarnBorder(), 1, 6, 10));

        this.usedMissingBannerArea = theme.createWrappingTextArea(
                "",
                theme.smallBoldFont(), theme.getWarnText(), null
        );
        this.downloadUsedOnlyButton = new JButton("Download used only");
        this.downloadUsedOnlyButton.setFont(theme.smallBoldFont());
        this.downloadUsedOnlyButton.setToolTipText("Switch to downloading only the missing card and token images encountered during this session");
        this.downloadUsedOnlyButton.addActionListener(e -> {
            if (onDownloadUsedOnlyAction != null) {
                onDownloadUsedOnlyAction.run();
            }
        });

        JPanel usedBtnWrapper = new JPanel(new GridBagLayout());
        usedBtnWrapper.setOpaque(false);
        usedBtnWrapper.add(downloadUsedOnlyButton);

        this.usedMissingBannerPanel.add(usedMissingBannerArea, BorderLayout.CENTER);
        this.usedMissingBannerPanel.add(usedBtnWrapper, BorderLayout.EAST);
        this.usedMissingBannerPanel.setVisible(false);

        // Main download controls card (tabless)
        JPanel controlsCard = new JPanel(new GridBagLayout());
        controlsCard.setOpaque(true);
        controlsCard.setBackground(theme.getCardBg());
        controlsCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 10, 12));

        this.labelInfo = theme.createWrappingTextArea("Missing stats: loading...", theme.boldFont(), theme.getTextPrimary(), null);
        this.labelInfo.setBorder(BorderFactory.createEmptyBorder(0, 0, theme.scale(4), 0));

        this.labelSource = new JLabel("Images source to download:");
        this.labelSource.setFont(theme.smallFont());
        this.labelSource.setForeground(theme.getTextPrimary());

        this.comboSource = new JComboBox<>(new DefaultComboBoxModel<>(new Object[]{"Item 1"}));
        this.comboSource.setMaximumRowCount(15);
        this.comboSource.setFont(theme.smallFont());

        this.labelLanguage = new JLabel("Language:");
        this.labelLanguage.setFont(theme.smallFont());
        this.labelLanguage.setForeground(theme.getTextPrimary());

        this.comboLanguage = new JComboBox<>(new DefaultComboBoxModel<>(new Object[]{"English"}));
        this.comboLanguage.setMaximumRowCount(15);
        this.comboLanguage.setFont(theme.smallFont());

        this.labelDownloadThreads = new JLabel("Download threads:");
        this.labelDownloadThreads.setFont(theme.smallFont());
        this.labelDownloadThreads.setForeground(theme.getTextPrimary());

        this.comboDownloadThreads = new JComboBox<>(new DefaultComboBoxModel<>(new String[]{"5"}));
        this.comboDownloadThreads.setMaximumRowCount(15);
        this.comboDownloadThreads.setFont(theme.smallFont());

        this.labelMode = new JLabel("Sets to download:");
        this.labelMode.setFont(theme.smallFont());
        this.labelMode.setForeground(theme.getTextPrimary());

        this.comboSets = new JComboBox<>(new DefaultComboBoxModel<>(new Object[]{"Item 1"}));
        this.comboSets.setMaximumRowCount(15);
        this.comboSets.setFont(theme.smallFont());

        this.buttonSearchSet = new JButton();
        Icon searchIcon = loadIconOrNull("/buttons/search_24.png");
        if (searchIcon != null) {
            this.buttonSearchSet.setIcon(searchIcon);
        } else {
            this.buttonSearchSet.setText("...");
        }
        this.buttonSearchSet.setToolTipText("Search set to download");
        this.buttonSearchSet.addActionListener(e ->
                FastSearchUtil.showFastSearchForStringComboBox(comboSets, FastSearchUtil.DEFAULT_EXPANSION_SEARCH_MESSAGE, 400, 500));

        JPanel setComboRow = new JPanel(new BorderLayout(theme.scale(4), 0));
        setComboRow.setOpaque(false);
        setComboRow.add(comboSets, BorderLayout.CENTER);
        setComboRow.add(buttonSearchSet, BorderLayout.EAST);

        this.checkboxRedownload = new JCheckBox("Re-download all selected images");
        this.checkboxRedownload.setOpaque(false);
        this.checkboxRedownload.setFont(theme.smallFont());
        this.checkboxRedownload.setForeground(theme.getTextPrimary());

        this.progress = new JProgressBar();
        this.progress.setStringPainted(true);
        this.progress.setFont(theme.smallFont());
        applyScaledControlSizes();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // Row 0: missing / queued info summary (spans all 3 columns)
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, theme.scale(8), 0);
        controlsCard.add(labelInfo, gbc);

        // Row 1: labels for Source / Language / Threads
        gbc.gridwidth = 1;
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, theme.scale(3), theme.scale(10));
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        controlsCard.add(labelSource, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.0;
        controlsCard.add(labelLanguage, gbc);

        gbc.gridx = 2;
        gbc.insets = new Insets(0, 0, theme.scale(3), 0);
        controlsCard.add(labelDownloadThreads, gbc);

        // Row 2: Source / Language / Threads combos
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, theme.scale(10), theme.scale(10));
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        controlsCard.add(comboSource, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.0;
        controlsCard.add(comboLanguage, gbc);

        gbc.gridx = 2;
        gbc.insets = new Insets(0, 0, theme.scale(10), 0);
        controlsCard.add(comboDownloadThreads, gbc);

        // Row 3: Sets label
        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, theme.scale(3), theme.scale(10));
        controlsCard.add(labelMode, gbc);

        // Row 4: Sets combo + search button (col 0) and Re-download checkbox (cols 1-2)
        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, theme.scale(12), theme.scale(10));
        controlsCard.add(setComboRow, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 0.0;
        gbc.insets = new Insets(0, 0, theme.scale(12), 0);
        controlsCard.add(checkboxRedownload, gbc);

        // Row 5: Progress bar (spans all 3 columns)
        gbc.gridy = 5;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, 0, 0);
        controlsCard.add(progress, gbc);

        // Assemble tabless center container (GridBagLayout ensures multi-line amber banners never clip vertically)
        JPanel topBlocks = new JPanel(new GridBagLayout());
        topBlocks.setOpaque(false);
        GridBagConstraints topGbc = new GridBagConstraints();
        topGbc.gridx = 0;
        topGbc.weightx = 1.0;
        topGbc.fill = GridBagConstraints.HORIZONTAL;
        topGbc.gridy = 0;
        topGbc.insets = new Insets(0, 0, 0, 0);
        topBlocks.add(storageCard, topGbc);
        topGbc.gridy = 1;
        topGbc.insets = new Insets(theme.scale(6), 0, 0, 0);
        topBlocks.add(storageWarningArea, topGbc);
        topGbc.gridy = 2;
        topGbc.insets = new Insets(theme.scale(6), 0, 0, 0);
        topBlocks.add(usedMissingBannerPanel, topGbc);

        this.mainContentPanel = new JPanel(new BorderLayout(0, theme.scale(8)));
        this.mainContentPanel.setOpaque(false);
        this.mainContentPanel.setBorder(BorderFactory.createEmptyBorder(theme.scale(8), theme.scale(12), theme.scale(4), theme.scale(12)));
        this.mainContentPanel.add(topBlocks, BorderLayout.NORTH);
        this.mainContentPanel.add(controlsCard, BorderLayout.CENTER);

        // Bottom command buttons
        this.panelCommands = new JPanel(new FlowLayout(FlowLayout.TRAILING, theme.scale(8), theme.scale(6)));
        this.panelCommands.setOpaque(false);
        this.panelCommands.setBorder(BorderFactory.createEmptyBorder(0, theme.scale(6), theme.scale(4), theme.scale(6)));

        this.buttonOK = new JButton("Start download");
        this.buttonOK.setFont(theme.boldFont());
        this.panelCommands.add(buttonOK);
        getRootPane().setDefaultButton(buttonOK);

        this.buttonCancel = new JButton("Close");
        this.buttonCancel.setFont(theme.baseFont());
        this.panelCommands.add(buttonCancel);

        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(true);
        root.setBackground(theme.getPanelBg());
        root.add(panelGlobal, BorderLayout.NORTH);
        root.add(mainContentPanel, BorderLayout.CENTER);
        root.add(panelCommands, BorderLayout.SOUTH);
        setContentPane(root);

        // Close the dialog when Esc is pressed
        String cancelName = "cancel";
        InputMap inputMap = getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), cancelName);
        ActionMap actionMap = getRootPane().getActionMap();
        actionMap.put(cancelName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onCancel();
            }
        });

        pack();
    }

    private JButton createStripButton(String text, String iconResource, String tooltip) {
        JButton btn = new JButton(text);
        btn.setFont(theme.smallFont());
        btn.setToolTipText(tooltip);
        Icon icon = loadIconOrNull(iconResource);
        if (icon != null) {
            btn.setIcon(icon);
            btn.setIconTextGap(theme.scale(5));
        }
        return btn;
    }

    private Icon loadIconOrNull(String resourcePath) {
        if (resourcePath == null || resourcePath.isEmpty()) {
            return null;
        }
        URL url = getClass().getResource(resourcePath);
        return url != null ? new ImageIcon(url) : null;
    }

    public void setWindowSize(int width, int height) {
        this.setSize(new Dimension(width, height));
    }

    public interface DownloadImagesCallback {
        void onDownloadDone();
    }

    public void showDialog(DownloadImagesCallback callback) {
        this.callback = callback;
        MageFrame.getDesktop().remove(this);
        MageFrame.getDesktop().add(this, this.isModal() ? JLayeredPane.MODAL_LAYER : JLayeredPane.PALETTE_LAYER);
        showDownloadControls(false); // call to change window size and view mode

        this.setVisible(true);
    }

    public void setNavigationActions(Runnable onCheckAndFix, Runnable onStorageMigrate, Runnable onCheckDecks) {
        this.onCheckAndFixAction = onCheckAndFix;
        this.onStorageMigrateAction = onStorageMigrate;
        this.onCheckDecksAction = onCheckDecks;
    }

    public void setCancelAction(Runnable onCancelAction) {
        this.onCancelAction = onCancelAction;
    }

    public void setUsedMissingAction(Runnable onDownloadUsedOnly) {
        this.onDownloadUsedOnlyAction = onDownloadUsedOnly;
    }

    public void setUsedMissingCount(int missingCount, boolean alreadyInUsedMode) {
        int count = Math.max(0, missingCount);
        boolean show = count > 0 && !alreadyInUsedMode;
        if (show) {
            this.usedMissingBannerArea.setText(
                    count + " recently used card/token image(s) are missing - switch to download only those images."
            );
            this.downloadUsedOnlyButton.setText("Download used only (" + count + ")");
        }
        this.usedMissingBannerPanel.setVisible(show);
        if (this.showingControls) {
            updateDialogHeightForCurrentState();
        }
        this.mainContentPanel.revalidate();
        this.mainContentPanel.repaint();
    }

    public boolean isShowingControls() {
        return this.showingControls;
    }

    public void setStorageSummary(String summaryText, String fullPathTooltip) {
        this.storageSummaryLabel.setText(summaryText == null ? "" : summaryText);
        this.storageSummaryLabel.setToolTipText(fullPathTooltip == null || fullPathTooltip.isEmpty() ? null : fullPathTooltip);
    }

    public void setStorageWarning(String warningText) {
        boolean hasWarning = warningText != null && !warningText.trim().isEmpty();
        String trimmed = hasWarning ? warningText.trim() : "";
        this.storageWarningArea.setText(trimmed);
        this.storageWarningArea.setRows(trimmed.length() > 95 ? 2 : 1);
        this.storageWarningArea.setVisible(hasWarning);
        if (this.showingControls) {
            updateDialogHeightForCurrentState();
        }
        this.mainContentPanel.revalidate();
        this.mainContentPanel.repaint();
    }

    public void setGlobalInfo(String info) {
        String text = info == null ? "" : info;
        this.labelGlobal.setText(text);
        if (this.showingControls) {
            this.panelGlobal.setVisible(!text.trim().isEmpty());
            updateDialogHeightForCurrentState();
        } else {
            this.panelGlobal.setVisible(true);
        }
        this.panelGlobal.revalidate();
    }

    public String getGlobalInfo() {
        return this.labelGlobal.getText();
    }

    public void setCurrentInfo(String info) {
        this.labelInfo.setText(info == null ? "" : info);
    }

    public String getCurrentInfo() {
        return this.labelInfo.getText();
    }

    public JComboBox getSourcesCombo() {
        return this.comboSource;
    }

    public JComboBox getLaunguagesCombo() {
        return this.comboLanguage;
    }

    public JComboBox getDownloadThreadsCombo() {
        return this.comboDownloadThreads;
    }

    public JComboBox getSetsCombo() {
        return this.comboSets;
    }

    public JButton getStartButton() {
        return this.buttonOK;
    }

    public JButton getCancelButton() {
        return this.buttonCancel;
    }

    public JButton getStopButton() {
        return this.buttonStop;
    }

    public JProgressBar getProgressBar() {
        return this.progress;
    }

    public JCheckBox getRedownloadCheckbox() {
        return this.checkboxRedownload;
    }

    public JLabel getStorageSummaryLabel() {
        return this.storageSummaryLabel;
    }

    public JTextArea getStorageWarningArea() {
        return this.storageWarningArea;
    }

    public JPanel getUsedMissingBannerPanel() {
        return this.usedMissingBannerPanel;
    }

    public JButton getDownloadUsedOnlyButton() {
        return this.downloadUsedOnlyButton;
    }

    public JButton getCheckFixButton() {
        return this.checkFixButton;
    }

    public JButton getStorageMigrateButton() {
        return this.storageMigrateButton;
    }

    public JButton getCheckDecksButton() {
        return this.checkDecksButton;
    }

    public void showLanguagesSupport(boolean haveSupport) {
        labelLanguage.setEnabled(haveSupport);
        comboLanguage.setEnabled(haveSupport);
    }

    private void enableActionControl(boolean enable, Component comp) {
        if (enable) {
            comp.setEnabled(actionsControlStates.getOrDefault(comp, true));
        } else {
            actionsControlStates.putIfAbsent(comp, comp.isEnabled());
            comp.setEnabled(false);
        }
    }

    public void enableActionControls(boolean enable) {
        // Restrict user actions while downloading/processing (all buttons, comboboxes, and collection navigation)
        enableActionControl(enable, checkFixButton);
        enableActionControl(enable, storageMigrateButton);
        enableActionControl(enable, checkDecksButton);
        enableActionControl(enable, downloadUsedOnlyButton);
        enableActionControl(enable, comboSource);
        enableActionControl(enable, comboSets);
        enableActionControl(enable, buttonSearchSet);
        enableActionControl(enable, comboLanguage);
        enableActionControl(enable, comboDownloadThreads);
        enableActionControl(enable, checkboxRedownload);
        if (enable) {
            actionsControlStates.clear();
        }
    }

    public void showDownloadControls(boolean needToShow) {
        this.showingControls = needToShow;
        boolean hasGlobalMsg = labelGlobal.getText() != null && !labelGlobal.getText().trim().isEmpty();
        this.panelGlobal.setVisible(!needToShow || hasGlobalMsg);
        this.buttonStop.setVisible(!needToShow); // stop button only for loading mode
        this.mainContentPanel.setVisible(needToShow);
        this.panelCommands.setVisible(needToShow);

        if (needToShow) {
            updateDialogHeightForCurrentState();
        } else {
            this.setWindowSize(this.sizeModeMessageOnly.width, this.sizeModeMessageOnly.height);
        }
        this.makeWindowCentered();
        this.revalidate();
        this.repaint();
    }

    private void applyScaledControlSizes() {
        this.comboLanguage.setPreferredSize(new Dimension(theme.scale(130), theme.scale(26)));
        this.comboDownloadThreads.setPreferredSize(new Dimension(theme.scale(115), theme.scale(26)));
        this.buttonSearchSet.setPreferredSize(new Dimension(theme.scale(28), theme.scale(26)));
        this.progress.setPreferredSize(new Dimension(theme.scale(560), theme.scale(26)));
        this.progress.setMinimumSize(new Dimension(theme.scale(200), theme.scale(24)));
    }

    @Override
    public void changeGUISize() {
        super.changeGUISize();
        this.sizeModeMessageAndControls = theme.computeScaledDialogSize(BASE_SIZE_MESSAGE_AND_CONTROLS, this);
        this.sizeModeMessageOnly = theme.computeScaledDialogSize(BASE_SIZE_MESSAGE_ONLY, this);
        applyScaledControlSizes();
        theme.applyGuiSizeRecursive(getContentPane());
        if (this.showingControls) {
            updateDialogHeightForCurrentState();
        } else {
            this.setWindowSize(this.sizeModeMessageOnly.width, this.sizeModeMessageOnly.height);
        }
        this.revalidate();
        this.repaint();
    }

    private void updateDialogHeightForCurrentState() {
        int extraHeight = 0;
        if (this.storageWarningArea.isVisible()) {
            extraHeight += theme.scale(this.storageWarningArea.getRows() > 1 ? 64 : 44);
        }
        if (this.usedMissingBannerPanel.isVisible()) {
            extraHeight += theme.scale(52);
        }
        if (this.panelGlobal.isVisible()) {
            extraHeight += theme.scale(28);
        }
        this.setWindowSize(this.sizeModeMessageAndControls.width, this.sizeModeMessageAndControls.height + extraHeight);
    }

    private void onCancel() {
        // Delegate to DownloadPicturesService so active downloads/scans stop cleanly before closing
        if (this.callback != null) {
            this.callback.onDownloadDone();
        } else if (this.onCancelAction != null) {
            this.onCancelAction.run();
        } else {
            hideDialog();
        }
    }
}
