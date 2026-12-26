package org.mage.plugins.card.images.wizard.ui;

import mage.client.themes.ThemeStyle;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.actions.ImageWizardPlanFactory;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.images.wizard.plans.ImagePlan;
import org.mage.plugins.card.images.wizard.plans.ImagePlanExecutionResult;
import org.mage.plugins.card.images.wizard.plans.ImagePlanTask;
import org.mage.plugins.card.images.wizard.plans.ImagePlanTaskResult;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Images: shared 100% offline Final Screen (Review & Start, live execution progress, and completion handoff)
 * <p>
 * Rules enforced:
 * - zero Scryfall or network controls (strictly local / offline execution)
 * - [ ] Edit settings checkbox is shown ONLY when Expert mode was enabled on Step 1
 * - when [x] Edit settings is active, local target editors live-rebuild the offline plan via ImageWizardPlanFactory
 * - shows generic numbered ImagePlanTask list, live pre-flight validation errors, disk estimates, progress bar,
 *   and completion handoff ([Open Download Images...] when broken files were deleted, plus symbols reminder)
 *
 * @author JayDi85
 */
public final class ImageWizardFinalPanel extends JPanel {

    private final ThemeStyle theme;
    private final Function<Path, Path> directoryChooser;
    private final Function<ImagePlan, List<String>> planValidator;
    private final Consumer<ImagePlan> onStartPlan;
    private final Runnable onStopExecution;
    private final Runnable onOpenDownloadImages;
    private final Runnable onOpenFullWizard;
    private final Runnable onBack;
    private final Runnable onClose;

    // Current vs Target summary cards
    private final JTextArea currentPathArea;
    private final JTextArea currentDetailsArea;
    private final JPanel targetCard;
    private final JLabel targetHeaderLabel;
    private final JCheckBox editSettingsCheckBox;
    private final JPanel targetReadOnlyPanel;
    private final JTextArea targetPathArea;
    private final JTextArea targetDetailsArea;
    private final JTextArea targetWarningArea;

    // Folder-switch mode banners (prominent apply confirmation + same-folder note + full wizard link)
    private final JPanel folderSwitchConfirmCard;
    private final Component folderSwitchConfirmGap;
    private final JTextArea folderSwitchConfirmArea;
    private final JButton confirmFolderSwitchButton;
    private final JTextArea sameFolderInfoArea;
    private final Component sameFolderInfoGap;
    private final JPanel fullWizardHandoffCard;
    private final JButton openFullWizardButton;

    // Expert inline editor panel (visible ONLY when expertMode && editSettingsCheckBox.isSelected())
    private final JPanel targetEditPanel;
    private final JTextField editPathField;
    private final JButton editBrowseButton;
    private final JComboBox<ImageStorageType> editStorageCombo;
    private final JComboBox<ImageFormatPolicy> editFormatCombo;
    private final JComboBox<ImageWizardPlanFactory.PathChangeMode> editPathModeCombo;
    private final JCheckBox editConvertExistingCheckBox;

    // Plan summary & validation
    private final JPanel planCard;
    private final Component planCardGap;
    private final JLabel planTitleLabel;
    private final JTextArea planStepsArea;
    private final JLabel diskEstimateLabel;
    private final JTextArea validationBannerArea;
    private final Component validationBannerGap;

    // Execution progress & completion
    private final JPanel progressCard;
    private final JLabel progressStatusLabel;
    private final JProgressBar progressBar;
    private final JTextArea executionLogArea;
    private final JPanel completionRow;
    private final JTextArea completionBannerArea;
    private final JTextArea symbolsReminderArea;
    private final JButton openDownloadImagesButton;

    // Footer buttons
    private final JButton backButton;
    private final JButton startButton;
    private final JButton stopButton;
    private final JButton closeButton;

    private ImageCollectionSnapshot currentSnapshot;
    private ImageCollectionSnapshot targetFolderSnapshot;
    private ImagePlan activePlan;
    private boolean folderSwitchMode;
    private boolean targetFolderScanning;
    private boolean expertModeAllowed;
    private boolean updatingEditorFields;
    private boolean running;
    private boolean finished;

    public ImageWizardFinalPanel(ThemeStyle theme,
                                 Function<Path, Path> directoryChooser,
                                 Function<ImagePlan, List<String>> planValidator,
                                 Consumer<ImagePlan> onStartPlan,
                                 Runnable onStopExecution,
                                 Runnable onOpenDownloadImages,
                                 Runnable onOpenFullWizard,
                                 Runnable onBack,
                                 Runnable onClose) {
        super(new BorderLayout(0, theme.scale(8)));
        this.theme = theme;
        this.directoryChooser = directoryChooser;
        this.planValidator = planValidator;
        this.onStartPlan = onStartPlan;
        this.onStopExecution = onStopExecution;
        this.onOpenDownloadImages = onOpenDownloadImages;
        this.onOpenFullWizard = onOpenFullWizard;
        this.onBack = onBack;
        this.onClose = onClose;

        setOpaque(false);

        JPanel content = new ThemeStyle.WidthTrackingPanel();
        content.setOpaque(true);
        content.setBackground(theme.getPanelBg());
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        // 1. Side-by-side Current vs Target cards (equal 50/50 split locked to viewport width)
        JPanel compareRow = new JPanel(new GridLayout(1, 2, theme.scale(10), 0));
        compareRow.setOpaque(false);
        compareRow.setAlignmentX(LEFT_ALIGNMENT);

        // Current card
        JPanel currentCard = new JPanel();
        currentCard.setOpaque(true);
        currentCard.setBackground(theme.getCardBg());
        currentCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 10, 12));
        currentCard.setLayout(new BoxLayout(currentCard, BoxLayout.Y_AXIS));

        JLabel curHeader = new JLabel("Current (on disk)");
        curHeader.setFont(theme.boldFont());
        curHeader.setForeground(theme.getTextPrimary());
        curHeader.setAlignmentX(LEFT_ALIGNMENT);

        this.currentPathArea = theme.createWrappingTextArea(" ", theme.smallFont(), theme.getTextPrimary(), null);
        this.currentPathArea.setColumns(28);
        this.currentPathArea.setRows(1);
        this.currentPathArea.setWrapStyleWord(false);
        this.currentPathArea.setAlignmentX(LEFT_ALIGNMENT);

        this.currentDetailsArea = theme.createWrappingTextArea(" ", theme.smallFont(), theme.getTextMuted(), null);
        this.currentDetailsArea.setColumns(28);
        this.currentDetailsArea.setRows(2);
        this.currentDetailsArea.setAlignmentX(LEFT_ALIGNMENT);

        currentCard.add(curHeader);
        currentCard.add(Box.createVerticalStrut(theme.scale(6)));
        currentCard.add(currentPathArea);
        currentCard.add(Box.createVerticalStrut(theme.scale(4)));
        currentCard.add(currentDetailsArea);

        // Target card
        this.targetCard = new JPanel(new BorderLayout(0, theme.scale(6)));
        this.targetCard.setOpaque(true);
        this.targetCard.setBackground(theme.getCardBg());
        this.targetCard.setBorder(theme.createCardBorder(theme.getInfoBorder(), 1, 10, 12));

        JPanel targetHeaderRow = new JPanel(new BorderLayout(theme.scale(6), 0));
        targetHeaderRow.setOpaque(false);

        this.targetHeaderLabel = new JLabel("Target configuration");
        this.targetHeaderLabel.setFont(theme.boldFont());
        this.targetHeaderLabel.setForeground(theme.getTextPrimary());
        targetHeaderRow.add(targetHeaderLabel, BorderLayout.WEST);

        this.editSettingsCheckBox = new JCheckBox("Edit settings");
        this.editSettingsCheckBox.setOpaque(false);
        this.editSettingsCheckBox.setFont(theme.smallBoldFont());
        this.editSettingsCheckBox.setForeground(theme.getInfoText());
        this.editSettingsCheckBox.setVisible(false);
        this.editSettingsCheckBox.addActionListener(e -> onEditToggleChanged());
        targetHeaderRow.add(editSettingsCheckBox, BorderLayout.EAST);

        this.targetReadOnlyPanel = new JPanel();
        this.targetReadOnlyPanel.setOpaque(false);
        this.targetReadOnlyPanel.setLayout(new BoxLayout(targetReadOnlyPanel, BoxLayout.Y_AXIS));

        this.targetPathArea = theme.createWrappingTextArea(" ", theme.smallFont(), theme.getTextPrimary(), null);
        this.targetPathArea.setColumns(28);
        this.targetPathArea.setRows(1);
        this.targetPathArea.setWrapStyleWord(false);
        this.targetPathArea.setAlignmentX(LEFT_ALIGNMENT);

        this.targetDetailsArea = theme.createWrappingTextArea(" ", theme.smallFont(), theme.getTextMuted(), null);
        this.targetDetailsArea.setColumns(28);
        this.targetDetailsArea.setRows(2);
        this.targetDetailsArea.setAlignmentX(LEFT_ALIGNMENT);

        this.targetWarningArea = theme.createWrappingTextArea(" ", theme.smallBoldFont(), theme.getWarnText(), null);
        this.targetWarningArea.setColumns(28);
        this.targetWarningArea.setRows(3);
        this.targetWarningArea.setAlignmentX(LEFT_ALIGNMENT);
        this.targetWarningArea.setVisible(false);

        targetReadOnlyPanel.add(targetPathArea);
        targetReadOnlyPanel.add(Box.createVerticalStrut(theme.scale(4)));
        targetReadOnlyPanel.add(targetDetailsArea);
        targetReadOnlyPanel.add(Box.createVerticalStrut(theme.scale(5)));
        targetReadOnlyPanel.add(targetWarningArea);

        // Expert inline editor
        this.targetEditPanel = new JPanel(new GridBagLayout());
        this.targetEditPanel.setOpaque(false);
        this.targetEditPanel.setVisible(false);

        this.editPathField = new JTextField(12);
        this.editPathField.setFont(theme.smallFont());
        this.editPathField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuildPlanFromManualEditor();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildPlanFromManualEditor();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildPlanFromManualEditor();
            }
        });

        this.editBrowseButton = new JButton("...");
        this.editBrowseButton.setFont(theme.smallFont());
        this.editBrowseButton.addActionListener(e -> browseManualTargetDir());

        this.editStorageCombo = new JComboBox<>(ImageStorageType.values());
        this.editStorageCombo.setFont(theme.smallFont());
        this.editStorageCombo.setPrototypeDisplayValue(ImageStorageType.ZIP);
        this.editStorageCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof ImageStorageType) {
                    setText(((ImageStorageType) value).getDisplayName());
                }
                return this;
            }
        });
        this.editStorageCombo.addActionListener(e -> rebuildPlanFromManualEditor());

        this.editFormatCombo = new JComboBox<>(ImageFormatPolicy.values());
        this.editFormatCombo.setFont(theme.smallFont());
        this.editFormatCombo.setPrototypeDisplayValue(ImageFormatPolicy.AUTO);
        this.editFormatCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof ImageFormatPolicy) {
                    setText(((ImageFormatPolicy) value).getDescription());
                }
                return this;
            }
        });
        this.editFormatCombo.addActionListener(e -> rebuildPlanFromManualEditor());

        this.editPathModeCombo = new JComboBox<>(ImageWizardPlanFactory.PathChangeMode.values());
        this.editPathModeCombo.setFont(theme.smallFont());
        this.editPathModeCombo.setPrototypeDisplayValue(ImageWizardPlanFactory.PathChangeMode.USE_EXISTING_AT_TARGET);
        this.editPathModeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value == ImageWizardPlanFactory.PathChangeMode.USE_EXISTING_AT_TARGET) {
                    setText("Use existing files at target");
                } else if (value == ImageWizardPlanFactory.PathChangeMode.MOVE_CURRENT_TO_TARGET) {
                    setText("Move current collection to target");
                } else if (value == ImageWizardPlanFactory.PathChangeMode.COPY_CURRENT_TO_TARGET) {
                    setText("Copy current collection to target");
                }
                return this;
            }
        });
        this.editPathModeCombo.addActionListener(e -> rebuildPlanFromManualEditor());

        this.editConvertExistingCheckBox = new JCheckBox("Convert existing images offline");
        this.editConvertExistingCheckBox.setOpaque(false);
        this.editConvertExistingCheckBox.setFont(theme.smallFont());
        this.editConvertExistingCheckBox.setForeground(theme.getTextPrimary());
        this.editConvertExistingCheckBox.setSelected(true);
        this.editConvertExistingCheckBox.addActionListener(e -> rebuildPlanFromManualEditor());

        layoutTargetEditor();

        JPanel targetBody = new JPanel();
        targetBody.setOpaque(false);
        targetBody.setLayout(new BoxLayout(targetBody, BoxLayout.Y_AXIS));
        targetReadOnlyPanel.setAlignmentX(LEFT_ALIGNMENT);
        targetEditPanel.setAlignmentX(LEFT_ALIGNMENT);
        targetBody.add(targetReadOnlyPanel);
        targetBody.add(targetEditPanel);

        targetCard.add(targetHeaderRow, BorderLayout.NORTH);
        targetCard.add(targetBody, BorderLayout.CENTER);

        compareRow.add(currentCard);
        compareRow.add(targetCard);

        // 1b. Prominent yellow confirmation bar for folder-switch mode
        this.folderSwitchConfirmCard = new JPanel(new BorderLayout(theme.scale(12), 0));
        this.folderSwitchConfirmCard.setOpaque(true);
        this.folderSwitchConfirmCard.setBackground(theme.getWarnBg());
        this.folderSwitchConfirmCard.setBorder(theme.createCardBorder(theme.getWarnBorder(), 1, 10, 12));
        this.folderSwitchConfirmCard.setAlignmentX(LEFT_ALIGNMENT);
        this.folderSwitchConfirmCard.setVisible(false);

        this.folderSwitchConfirmArea = theme.createWrappingTextArea(
                "Folder change is not applied yet. Confirm switching your active image collection to this new folder.",
                theme.boldFont(), theme.getWarnText(), null
        );
        this.folderSwitchConfirmArea.setColumns(44);
        this.folderSwitchConfirmArea.setRows(2);
        this.confirmFolderSwitchButton = new JButton("Apply New Folder");
        this.confirmFolderSwitchButton.setFont(theme.boldFont());
        this.confirmFolderSwitchButton.addActionListener(e -> {
            if (activePlan != null && !activePlan.isEmpty() && this.onStartPlan != null) {
                this.onStartPlan.accept(activePlan);
            }
        });
        JPanel confirmBtnWrap = new JPanel(new GridBagLayout());
        confirmBtnWrap.setOpaque(false);
        confirmBtnWrap.add(confirmFolderSwitchButton);

        this.folderSwitchConfirmCard.add(folderSwitchConfirmArea, BorderLayout.CENTER);
        this.folderSwitchConfirmCard.add(confirmBtnWrap, BorderLayout.EAST);
        this.folderSwitchConfirmGap = Box.createVerticalStrut(theme.scale(8));
        this.folderSwitchConfirmGap.setVisible(false);

        this.sameFolderInfoArea = theme.createBannerArea(
                "Selected folder is already your current active image collection. No changes are needed.",
                theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText(), theme.smallFont()
        );
        this.sameFolderInfoArea.setAlignmentX(LEFT_ALIGNMENT);
        this.sameFolderInfoArea.setVisible(false);
        this.sameFolderInfoGap = Box.createVerticalStrut(theme.scale(8));
        this.sameFolderInfoGap.setVisible(false);

        this.validationBannerArea = theme.createBannerArea(
                " ", theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText(), theme.smallBoldFont()
        );
        this.validationBannerArea.setAlignmentX(LEFT_ALIGNMENT);
        this.validationBannerArea.setVisible(false);
        this.validationBannerGap = Box.createVerticalStrut(theme.scale(8));
        this.validationBannerGap.setVisible(false);

        // 2. Execution Plan card (hidden in simplified folder-switch mode)
        this.planCard = new JPanel(new BorderLayout(0, theme.scale(6)));
        this.planCard.setOpaque(true);
        this.planCard.setBackground(theme.getCardBg());
        this.planCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 10, 12));
        this.planCard.setAlignmentX(LEFT_ALIGNMENT);
        this.planCardGap = Box.createVerticalStrut(theme.scale(8));

        this.planTitleLabel = new JLabel("Execution plan (100% offline)");
        this.planTitleLabel.setFont(theme.boldFont());
        this.planTitleLabel.setForeground(theme.getTextPrimary());

        this.planStepsArea = new JTextArea(4, 40);
        this.planStepsArea.setEditable(false);
        this.planStepsArea.setLineWrap(true);
        this.planStepsArea.setWrapStyleWord(true);
        this.planStepsArea.setFont(theme.smallFont());
        this.planStepsArea.setBackground(theme.getCardBg());
        this.planStepsArea.setForeground(theme.getTextPrimary());
        this.planStepsArea.setBorder(BorderFactory.createEmptyBorder(theme.scale(4), theme.scale(6), theme.scale(4), theme.scale(6)));
        JScrollPane planStepsScroll = new JScrollPane(
                planStepsArea,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        planStepsScroll.setBorder(BorderFactory.createLineBorder(theme.getCardBorder(), 1));

        this.diskEstimateLabel = new JLabel(" ");
        this.diskEstimateLabel.setFont(theme.smallFont());
        this.diskEstimateLabel.setForeground(theme.getTextMuted());
        this.diskEstimateLabel.setAlignmentX(LEFT_ALIGNMENT);

        this.planCard.add(planTitleLabel, BorderLayout.NORTH);
        this.planCard.add(planStepsScroll, BorderLayout.CENTER);
        this.planCard.add(diskEstimateLabel, BorderLayout.SOUTH);

        // 3. Progress & Completion card (shown once started)
        this.progressCard = new JPanel();
        this.progressCard.setOpaque(true);
        this.progressCard.setBackground(theme.getCardBg());
        this.progressCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 10, 12));
        this.progressCard.setLayout(new BoxLayout(progressCard, BoxLayout.Y_AXIS));
        this.progressCard.setAlignmentX(LEFT_ALIGNMENT);
        this.progressCard.setVisible(false);

        this.progressStatusLabel = new JLabel("Ready");
        this.progressStatusLabel.setFont(theme.smallBoldFont());
        this.progressStatusLabel.setForeground(theme.getTextPrimary());
        this.progressStatusLabel.setAlignmentX(LEFT_ALIGNMENT);

        this.progressBar = new JProgressBar(0, 100);
        this.progressBar.setStringPainted(true);
        this.progressBar.setAlignmentX(LEFT_ALIGNMENT);

        this.executionLogArea = new JTextArea(3, 40);
        this.executionLogArea.setEditable(false);
        this.executionLogArea.setLineWrap(true);
        this.executionLogArea.setWrapStyleWord(true);
        this.executionLogArea.setFont(theme.smallFont());
        JScrollPane logScroll = new JScrollPane(
                executionLogArea,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        logScroll.setAlignmentX(LEFT_ALIGNMENT);
        logScroll.setPreferredSize(new Dimension(theme.scale(200), theme.scale(74)));

        this.completionRow = new JPanel(new BorderLayout(theme.scale(8), 0));
        this.completionRow.setOpaque(false);
        this.completionRow.setAlignmentX(LEFT_ALIGNMENT);
        this.completionRow.setVisible(false);

        this.completionBannerArea = theme.createBannerArea(
                " ", theme.getOkBg(), theme.getOkBorder(), theme.getOkText(), theme.boldFont()
        );

        this.openDownloadImagesButton = new JButton("Open Download Images...");
        this.openDownloadImagesButton.setFont(theme.boldFont());
        this.openDownloadImagesButton.setVisible(false);
        this.openDownloadImagesButton.addActionListener(e -> {
            if (this.onOpenDownloadImages != null) {
                this.onOpenDownloadImages.run();
            }
        });

        completionRow.add(completionBannerArea, BorderLayout.CENTER);
        completionRow.add(openDownloadImagesButton, BorderLayout.EAST);

        this.symbolsReminderArea = theme.createBannerArea(
                "Reminder: run 'Download Images -> Download mana symbols' from the main menu to restore missing mana icons.",
                theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText(), theme.smallFont()
        );
        this.symbolsReminderArea.setAlignmentX(LEFT_ALIGNMENT);
        this.symbolsReminderArea.setVisible(false);

        progressCard.add(progressStatusLabel);
        progressCard.add(Box.createVerticalStrut(theme.scale(4)));
        progressCard.add(progressBar);
        progressCard.add(Box.createVerticalStrut(theme.scale(6)));
        progressCard.add(logScroll);
        progressCard.add(Box.createVerticalStrut(theme.scale(6)));
        progressCard.add(completionRow);
        progressCard.add(Box.createVerticalStrut(theme.scale(4)));
        progressCard.add(symbolsReminderArea);

        // 4. Gray full-wizard handoff card (shown in folder-switch mode)
        this.fullWizardHandoffCard = new JPanel(new BorderLayout(theme.scale(12), 0));
        this.fullWizardHandoffCard.setOpaque(true);
        this.fullWizardHandoffCard.setBackground(theme.getCardBg());
        this.fullWizardHandoffCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 10, 12));
        this.fullWizardHandoffCard.setAlignmentX(LEFT_ALIGNMENT);
        this.fullWizardHandoffCard.setVisible(false);

        JTextArea fullWizardText = theme.createWrappingTextArea(
                "Want to merge multiple collections, convert between ZIP and Folders, change image format, or check for broken images? "
                        + "Open the full Storage & Diagnostics Wizard (also available via 'Download Images -> Verify my images collection').",
                theme.smallFont(), theme.getTextMuted(), null
        );
        fullWizardText.setColumns(48);
        fullWizardText.setRows(3);
        this.openFullWizardButton = new JButton("Open Full Wizard...");
        this.openFullWizardButton.setFont(theme.baseFont());
        this.openFullWizardButton.addActionListener(e -> {
            if (this.onOpenFullWizard != null) {
                this.onOpenFullWizard.run();
            }
        });
        JPanel fullWizardBtnWrap = new JPanel(new GridBagLayout());
        fullWizardBtnWrap.setOpaque(false);
        fullWizardBtnWrap.add(openFullWizardButton);

        this.fullWizardHandoffCard.add(fullWizardText, BorderLayout.CENTER);
        this.fullWizardHandoffCard.add(fullWizardBtnWrap, BorderLayout.EAST);

        content.add(compareRow);
        content.add(Box.createVerticalStrut(theme.scale(8)));
        content.add(folderSwitchConfirmCard);
        content.add(folderSwitchConfirmGap);
        content.add(sameFolderInfoArea);
        content.add(sameFolderInfoGap);
        content.add(validationBannerArea);
        content.add(validationBannerGap);
        content.add(planCard);
        content.add(planCardGap);
        content.add(fullWizardHandoffCard);
        content.add(Box.createVerticalStrut(theme.scale(8)));
        content.add(progressCard);

        JScrollPane contentScroll = new JScrollPane(
                content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        contentScroll.setBorder(BorderFactory.createEmptyBorder());
        contentScroll.setViewportBorder(BorderFactory.createEmptyBorder());
        contentScroll.setOpaque(true);
        contentScroll.setBackground(theme.getPanelBg());
        contentScroll.getViewport().setOpaque(true);
        contentScroll.getViewport().setBackground(theme.getPanelBg());
        contentScroll.getVerticalScrollBar().setUnitIncrement(theme.scale(16));

        // Footer bar
        JPanel footer = new JPanel(new BorderLayout(theme.scale(8), 0));
        footer.setOpaque(false);

        this.backButton = new JButton("< Back");
        this.backButton.setFont(theme.baseFont());
        this.backButton.addActionListener(e -> {
            if (this.onBack != null) {
                this.onBack.run();
            }
        });

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(8), 0));
        rightButtons.setOpaque(false);

        this.stopButton = new JButton("Stop");
        this.stopButton.setFont(theme.baseFont());
        this.stopButton.setVisible(false);
        this.stopButton.addActionListener(e -> {
            stopButton.setEnabled(false);
            progressStatusLabel.setText("Stopping safely after current step...");
            if (this.onStopExecution != null) {
                this.onStopExecution.run();
            }
        });

        this.startButton = new JButton("Start");
        this.startButton.setFont(theme.boldFont());
        this.startButton.addActionListener(e -> {
            if (activePlan != null && !activePlan.isEmpty() && this.onStartPlan != null) {
                this.onStartPlan.accept(activePlan);
            }
        });

        this.closeButton = new JButton("Close");
        this.closeButton.setFont(theme.baseFont());
        this.closeButton.addActionListener(e -> {
            if (this.onClose != null) {
                this.onClose.run();
            }
        });

        rightButtons.add(stopButton);
        rightButtons.add(startButton);
        rightButtons.add(closeButton);

        footer.add(backButton, BorderLayout.WEST);
        footer.add(rightButtons, BorderLayout.EAST);

        add(contentScroll, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public JCheckBox getEditSettingsCheckBox() {
        return editSettingsCheckBox;
    }

    public JButton getStartButton() {
        return startButton;
    }

    public JButton getStopButton() {
        return stopButton;
    }

    public JButton getBackButton() {
        return backButton;
    }

    public JButton getCloseButton() {
        return closeButton;
    }

    public JButton getOpenDownloadImagesButton() {
        return openDownloadImagesButton;
    }

    public JButton getConfirmFolderSwitchButton() {
        return confirmFolderSwitchButton;
    }

    public boolean isFolderSwitchConfirmVisible() {
        return folderSwitchConfirmCard.isVisible();
    }

    public JButton getOpenFullWizardButton() {
        return openFullWizardButton;
    }

    public boolean isFullWizardHandoffVisible() {
        return fullWizardHandoffCard.isVisible();
    }

    public String getTargetDetailsText() {
        return targetDetailsArea.getText();
    }

    public boolean isTargetWarningVisible() {
        return targetWarningArea.isVisible();
    }

    public String getTargetWarningText() {
        return targetWarningArea.getText();
    }

    public boolean isFolderSwitchMode() {
        return folderSwitchMode;
    }

    public boolean isPlanCardVisible() {
        return planCard.isVisible();
    }

    /**
     * Return true when a new collection folder has been selected in folder-switch mode and not yet applied.
     */
    public boolean hasPendingUnappliedFolderSwitch() {
        return folderSwitchMode && !running && !finished && activePlan != null && !activePlan.isEmpty();
    }

    public boolean isSymbolsReminderVisible() {
        return symbolsReminderArea.isVisible();
    }

    public ImagePlan getActivePlan() {
        return activePlan;
    }

    public JTextField getEditPathField() {
        return editPathField;
    }

    public JComboBox<ImageStorageType> getEditStorageCombo() {
        return editStorageCombo;
    }

    public JComboBox<ImageFormatPolicy> getEditFormatCombo() {
        return editFormatCombo;
    }

    public JComboBox<ImageWizardPlanFactory.PathChangeMode> getEditPathModeCombo() {
        return editPathModeCombo;
    }

    public void showPlan(ImageCollectionSnapshot snapshot,
                         ImagePlan plan,
                         boolean expertModeAllowed,
                         boolean openEditorImmediately,
                         String primaryButtonText) {
        showPlanInternal(snapshot, plan, expertModeAllowed, openEditorImmediately, primaryButtonText, false);
    }

    public void showFolderSwitchPlan(ImageCollectionSnapshot snapshot,
                                     ImagePlan plan,
                                     boolean expertModeAllowed) {
        showPlanInternal(snapshot, plan, expertModeAllowed, false, "Apply", true);
    }

    private void showPlanInternal(ImageCollectionSnapshot snapshot,
                                  ImagePlan plan,
                                  boolean expertModeAllowed,
                                  boolean openEditorImmediately,
                                  String primaryButtonText,
                                  boolean folderSwitchMode) {
        this.currentSnapshot = snapshot;
        this.targetFolderSnapshot = null;
        this.targetFolderScanning = folderSwitchMode;
        this.activePlan = plan;
        this.folderSwitchMode = folderSwitchMode;
        this.expertModeAllowed = expertModeAllowed && !folderSwitchMode;
        this.running = false;
        this.finished = false;

        // Current snapshot card
        if (snapshot != null) {
            String curPath = snapshot.getRootPath().toString();
            currentPathArea.setText(curPath);
            currentPathArea.setRows(estimateWrappedRows(curPath, 46, 3));
            currentDetailsArea.setText(formatSnapshotDetails(
                    snapshot.getConfiguredStorageType(),
                    snapshot.getConfiguredFormatPolicy(),
                    snapshot.getScanResult().getTotalImageFiles(),
                    snapshot.getTotalCollectionBytes()
            ));
        }

        // Expert-only Edit settings toggle (hidden in focused folder-switch mode)
        editSettingsCheckBox.setVisible(this.expertModeAllowed);
        editSettingsCheckBox.setEnabled(this.expertModeAllowed);
        editSettingsCheckBox.setSelected(this.expertModeAllowed && openEditorImmediately);

        populateEditorFromPlan(snapshot, plan);
        applyEditorVisibility();

        // Reset execution panel
        progressCard.setVisible(false);
        completionRow.setVisible(false);
        symbolsReminderArea.setVisible(false);
        openDownloadImagesButton.setVisible(false);
        executionLogArea.setText("");
        progressBar.setValue(0);
        progressBar.setIndeterminate(false);

        startButton.setText(primaryButtonText != null && !primaryButtonText.isEmpty() ? primaryButtonText : "Start");
        startButton.setVisible(!folderSwitchMode);
        stopButton.setVisible(false);
        stopButton.setEnabled(true);
        backButton.setVisible(!folderSwitchMode);
        backButton.setEnabled(!folderSwitchMode);
        closeButton.setText("Close");
        closeButton.setEnabled(true);
        planCard.setVisible(!folderSwitchMode);
        planCardGap.setVisible(!folderSwitchMode);
        fullWizardHandoffCard.setVisible(folderSwitchMode);

        refreshPlanPreview();
        revalidate();
        repaint();
    }

    public void setTargetScanBusy(boolean busy) {
        if (!folderSwitchMode || running) {
            return;
        }
        this.targetFolderScanning = busy;
        openFullWizardButton.setEnabled(!busy);
        closeButton.setEnabled(!busy);
        if (busy) {
            startButton.setEnabled(false);
            confirmFolderSwitchButton.setEnabled(false);
        } else {
            refreshPlanPreview();
        }
    }

    public void updateTargetFolderSnapshot(ImageCollectionSnapshot targetSnapshot) {
        if (!folderSwitchMode) {
            return;
        }
        this.targetFolderSnapshot = targetSnapshot;
        this.targetFolderScanning = false;
        openFullWizardButton.setEnabled(!running);
        closeButton.setEnabled(!running);
        refreshPlanPreview();
        revalidate();
        repaint();
    }

    public void markExecutionStarted() {
        this.running = true;
        this.finished = false;
        editSettingsCheckBox.setEnabled(false);
        setEditorControlsEnabled(false);
        backButton.setEnabled(false);
        startButton.setEnabled(false);
        folderSwitchConfirmCard.setVisible(false);
        folderSwitchConfirmGap.setVisible(false);
        sameFolderInfoArea.setVisible(false);
        sameFolderInfoGap.setVisible(false);
        fullWizardHandoffCard.setVisible(false);
        closeButton.setEnabled(false);
        stopButton.setVisible(true);
        stopButton.setEnabled(true);

        progressCard.setVisible(true);
        completionRow.setVisible(false);
        symbolsReminderArea.setVisible(false);
        openDownloadImagesButton.setVisible(false);
        executionLogArea.setText("");
        progressBar.setValue(0);
        progressBar.setIndeterminate(true);
        progressStatusLabel.setText("Starting offline tasks...");
        revalidate();
        repaint();
    }

    public void appendTaskStarted(int taskIndex, int totalTasks, ImagePlanTask task) {
        progressStatusLabel.setText("Step " + (taskIndex + 1) + "/" + totalTasks + ": " + task.getTitle());
        executionLogArea.append("[" + (taskIndex + 1) + "/" + totalTasks + "] " + task.getSummaryLine() + "...\n");
    }

    public void updateTaskProgress(int taskIndex, int totalTasks, int currentItem, int totalItems, String detail) {
        if (totalItems > 0) {
            progressBar.setIndeterminate(false);
            int pct = Math.min(100, Math.max(0, (int) Math.round(((taskIndex + (currentItem / (double) totalItems)) / Math.max(1, totalTasks)) * 100.0)));
            progressBar.setValue(pct);
        }
        if (detail != null && !detail.isEmpty()) {
            progressStatusLabel.setText("Step " + (taskIndex + 1) + "/" + totalTasks + ": " + detail);
        }
    }

    public void appendTaskFinished(int taskIndex, int totalTasks, ImagePlanTask task, ImagePlanTaskResult result) {
        StringBuilder line = new StringBuilder();
        line.append("  -> ").append(result.getStatus().name());
        if (!result.getDetailMessage().isEmpty()) {
            line.append(": ").append(result.getDetailMessage());
        }
        if (result.getErrorCount() > 0) {
            line.append(" (errors: ").append(result.getErrorCount()).append(")");
        }
        if (result.getSampleError() != null && !result.getSampleError().isEmpty()) {
            line.append(" | ").append(result.getSampleError());
        }
        line.append("\n");
        executionLogArea.append(line.toString());
    }

    public void markExecutionFinished(ImagePlanExecutionResult result) {
        this.running = false;
        this.finished = true;
        progressBar.setIndeterminate(false);
        progressBar.setValue(result.isSuccess() ? 100 : progressBar.getValue());
        progressStatusLabel.setText("Finished in " + result.getElapsedMillis() + " ms.");

        stopButton.setVisible(false);
        startButton.setVisible(false);
        folderSwitchConfirmCard.setVisible(false);
        folderSwitchConfirmGap.setVisible(false);
        sameFolderInfoArea.setVisible(false);
        sameFolderInfoGap.setVisible(false);
        fullWizardHandoffCard.setVisible(folderSwitchMode);
        backButton.setVisible(!folderSwitchMode);
        backButton.setEnabled(!folderSwitchMode);
        closeButton.setText("Done");
        closeButton.setEnabled(true);

        if (result.getStatus() == ImagePlanExecutionResult.Status.SUCCESS) {
            completionBannerArea.setText("Completed successfully (" + result.getTotalChangedCount() + " change(s)).");
            applyBannerStyle(completionBannerArea, theme.getOkBg(), theme.getOkBorder(), theme.getOkText());
        } else if (result.getStatus() == ImagePlanExecutionResult.Status.CANCELLED) {
            completionBannerArea.setText("Operation cancelled safely (" + result.getTotalChangedCount() + " change(s) applied before stop).");
            applyBannerStyle(completionBannerArea, theme.getWarnBg(), theme.getWarnBorder(), theme.getWarnText());
        } else {
            String err = result.getErrorMessage() != null && !result.getErrorMessage().isEmpty()
                    ? " - " + result.getErrorMessage()
                    : "";
            completionBannerArea.setText(result.getStatus().name() + err);
            applyBannerStyle(completionBannerArea, theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
        }
        openDownloadImagesButton.setVisible(result.isSuggestDownloadImages());
        completionRow.setVisible(true);
        symbolsReminderArea.setVisible(result.isSuggestDownloadSymbols());
        revalidate();
        repaint();
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isFinished() {
        return finished;
    }

    private void layoutTargetEditor() {
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(theme.scale(2), theme.scale(2), theme.scale(2), theme.scale(4));
        gc.anchor = GridBagConstraints.WEST;

        // Row 0: Folder
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 0.0;
        gc.fill = GridBagConstraints.NONE;
        targetEditPanel.add(makeFieldLabel("Folder:"), gc);

        JPanel pathBox = new JPanel(new BorderLayout(theme.scale(4), 0));
        pathBox.setOpaque(false);
        pathBox.add(editPathField, BorderLayout.CENTER);
        pathBox.add(editBrowseButton, BorderLayout.EAST);
        gc.gridx = 1;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        targetEditPanel.add(pathBox, gc);

        // Row 1: Storage
        gc.gridx = 0;
        gc.gridy = 1;
        gc.weightx = 0.0;
        gc.fill = GridBagConstraints.NONE;
        targetEditPanel.add(makeFieldLabel("Storage:"), gc);

        gc.gridx = 1;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        targetEditPanel.add(editStorageCombo, gc);

        // Row 2: Format policy
        gc.gridx = 0;
        gc.gridy = 2;
        gc.weightx = 0.0;
        gc.fill = GridBagConstraints.NONE;
        targetEditPanel.add(makeFieldLabel("Format:"), gc);

        gc.gridx = 1;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        targetEditPanel.add(editFormatCombo, gc);

        // Row 3: Folder transfer mode
        gc.gridx = 0;
        gc.gridy = 3;
        gc.weightx = 0.0;
        gc.fill = GridBagConstraints.NONE;
        targetEditPanel.add(makeFieldLabel("Files:"), gc);

        gc.gridx = 1;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        targetEditPanel.add(editPathModeCombo, gc);

        // Row 4: Convert existing
        gc.gridx = 0;
        gc.gridy = 4;
        gc.gridwidth = 2;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        targetEditPanel.add(editConvertExistingCheckBox, gc);
    }

    private JLabel makeFieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(theme.smallFont());
        l.setForeground(theme.getTextMuted());
        return l;
    }

    private void populateEditorFromPlan(ImageCollectionSnapshot snapshot, ImagePlan plan) {
        updatingEditorFields = true;
        try {
            Path targetPath = plan != null && plan.getTargetRootPath() != null
                    ? plan.getTargetRootPath()
                    : (snapshot != null ? snapshot.getRootPath() : null);
            ImageStorageType targetType = plan != null && plan.getTargetStorageType() != null
                    ? plan.getTargetStorageType()
                    : (snapshot != null ? snapshot.getConfiguredStorageType() : ImageStorageType.ZIP);
            ImageFormatPolicy targetPolicy = plan != null && plan.getTargetFormatPolicy() != null
                    ? plan.getTargetFormatPolicy()
                    : (snapshot != null ? snapshot.getConfiguredFormatPolicy() : ImageFormatPolicy.AUTO);

            editPathField.setText(targetPath != null ? targetPath.toString() : "");
            editStorageCombo.setSelectedItem(targetType);
            editFormatCombo.setSelectedItem(targetPolicy);
            editPathModeCombo.setSelectedItem(ImageWizardPlanFactory.PathChangeMode.USE_EXISTING_AT_TARGET);
            editConvertExistingCheckBox.setSelected(true);
        } finally {
            updatingEditorFields = false;
        }
    }

    private void onEditToggleChanged() {
        applyEditorVisibility();
        if (editSettingsCheckBox.isSelected()) {
            rebuildPlanFromManualEditor();
        }
    }

    private void applyEditorVisibility() {
        boolean editing = expertModeAllowed && editSettingsCheckBox.isSelected();
        targetReadOnlyPanel.setVisible(!editing);
        targetEditPanel.setVisible(editing);
        setEditorControlsEnabled(editing && !running);
        revalidate();
        repaint();
    }

    private void setEditorControlsEnabled(boolean enabled) {
        editPathField.setEnabled(enabled);
        editBrowseButton.setEnabled(enabled);
        editStorageCombo.setEnabled(enabled);
        editFormatCombo.setEnabled(enabled);
        editPathModeCombo.setEnabled(enabled);
        editConvertExistingCheckBox.setEnabled(enabled);
    }

    private void browseManualTargetDir() {
        if (directoryChooser == null) {
            return;
        }
        Path seed = null;
        try {
            String raw = editPathField.getText();
            if (raw != null && !raw.trim().isEmpty()) {
                seed = Paths.get(raw.trim()).toAbsolutePath().normalize();
            }
        } catch (Exception ignored) {
            seed = currentSnapshot != null ? currentSnapshot.getRootPath() : null;
        }
        Path chosen = directoryChooser.apply(seed);
        if (chosen != null) {
            Path resolved = editPathModeCombo.getSelectedItem() == ImageWizardPlanFactory.PathChangeMode.USE_EXISTING_AT_TARGET
                    ? ImageCollectionPathGuard.resolveExistingCollectionTargetPath(chosen)
                    : chosen.toAbsolutePath().normalize();
            editPathField.setText(resolved.toString());
        }
    }

    private void rebuildPlanFromManualEditor() {
        if (updatingEditorFields || !expertModeAllowed || !editSettingsCheckBox.isSelected() || currentSnapshot == null) {
            return;
        }
        String raw = editPathField.getText();
        if (raw == null || raw.trim().isEmpty()) {
            activePlan = ImagePlan.builder("Custom image collection configuration").build();
            refreshPlanPreview();
            return;
        }
        Path chosenPath;
        try {
            chosenPath = Paths.get(raw.trim()).toAbsolutePath().normalize();
        } catch (Exception e) {
            validationBannerArea.setText("Invalid target folder path syntax.");
            validationBannerArea.setVisible(true);
            startButton.setEnabled(false);
            return;
        }

        ImageStorageType storageType = (ImageStorageType) editStorageCombo.getSelectedItem();
        ImageFormatPolicy formatPolicy = (ImageFormatPolicy) editFormatCombo.getSelectedItem();
        ImageWizardPlanFactory.PathChangeMode pathMode = (ImageWizardPlanFactory.PathChangeMode) editPathModeCombo.getSelectedItem();

        activePlan = ImageWizardPlanFactory.buildManualConfigPlan(
                currentSnapshot,
                chosenPath,
                storageType,
                formatPolicy,
                pathMode,
                editConvertExistingCheckBox.isSelected()
        );
        refreshPlanPreview();
    }

    private void refreshPlanPreview() {
        if (activePlan == null) {
            planTitleLabel.setText("Execution plan (100% offline)");
            planStepsArea.setText("No tasks planned.");
            diskEstimateLabel.setText(" ");
            validationBannerArea.setVisible(false);
            validationBannerGap.setVisible(false);
            folderSwitchConfirmCard.setVisible(false);
            folderSwitchConfirmGap.setVisible(false);
            sameFolderInfoArea.setVisible(false);
            sameFolderInfoGap.setVisible(false);
            startButton.setEnabled(false);
            return;
        }

        refreshTargetCardPresentation();

        planTitleLabel.setText("Execution plan (100% offline) - " + activePlan.getTitle());
        List<ImagePlanTask> tasks = activePlan.getTasks();
        if (tasks.isEmpty()) {
            planStepsArea.setText("No changes required (target matches current settings).");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < tasks.size(); i++) {
                if (i > 0) {
                    sb.append("\n");
                }
                sb.append(i + 1).append(". ").append(tasks.get(i).getSummaryLine());
            }
            planStepsArea.setText(sb.toString());
            planStepsArea.setCaretPosition(0);
        }

        long reqBytes = activePlan.getTotalEstimatedRequiredFreeBytes();
        long deltaBytes = activePlan.getTotalEstimatedDiskDeltaBytes();
        StringBuilder est = new StringBuilder("Estimated disk impact: ");
        if (deltaBytes == 0L) {
            est.append("no net size increase");
        } else if (deltaBytes < 0L) {
            est.append("frees ~").append(ImageCollectionUtilityFiles.formatBytes(-deltaBytes));
        } else {
            est.append("+").append(ImageCollectionUtilityFiles.formatBytes(deltaBytes));
        }
        if (reqBytes > 0L) {
            est.append("  |  Required free space: ~").append(ImageCollectionUtilityFiles.formatBytes(reqBytes));
        }
        diskEstimateLabel.setText(est.toString());

        List<String> errors = planValidator != null ? planValidator.apply(activePlan) : null;
        boolean hasErrors = errors != null && !errors.isEmpty();
        if (hasErrors) {
            validationBannerArea.setText(String.join("; ", errors));
            validationBannerArea.setVisible(true);
            validationBannerGap.setVisible(true);
            startButton.setEnabled(false);
            confirmFolderSwitchButton.setEnabled(false);
            folderSwitchConfirmCard.setVisible(false);
            folderSwitchConfirmGap.setVisible(false);
            sameFolderInfoArea.setVisible(false);
            sameFolderInfoGap.setVisible(false);
        } else {
            validationBannerArea.setVisible(false);
            validationBannerGap.setVisible(false);
            boolean canRun = !running && !finished && !targetFolderScanning && !tasks.isEmpty();
            startButton.setEnabled(canRun);
            confirmFolderSwitchButton.setEnabled(canRun);
            boolean showConfirm = folderSwitchMode && !running && !finished && !tasks.isEmpty();
            folderSwitchConfirmCard.setVisible(showConfirm);
            folderSwitchConfirmGap.setVisible(showConfirm);
            boolean showSameFolder = folderSwitchMode && !running && !finished && tasks.isEmpty();
            sameFolderInfoArea.setVisible(showSameFolder);
            sameFolderInfoGap.setVisible(showSameFolder);
        }
    }

    private void refreshTargetCardPresentation() {
        Path tgtPath = activePlan != null && activePlan.getTargetRootPath() != null
                ? activePlan.getTargetRootPath()
                : (currentSnapshot != null ? currentSnapshot.getRootPath() : null);
        ImageStorageType tgtType = activePlan != null && activePlan.getTargetStorageType() != null
                ? activePlan.getTargetStorageType()
                : (currentSnapshot != null ? currentSnapshot.getConfiguredStorageType() : ImageStorageType.ZIP);
        ImageFormatPolicy tgtPolicy = activePlan != null && activePlan.getTargetFormatPolicy() != null
                ? activePlan.getTargetFormatPolicy()
                : (currentSnapshot != null ? currentSnapshot.getConfiguredFormatPolicy() : ImageFormatPolicy.AUTO);

        String tgtPathText = tgtPath != null ? tgtPath.toString() : "Unchanged";
        targetPathArea.setText(tgtPathText);
        targetPathArea.setRows(estimateWrappedRows(tgtPathText, 46, 3));

        if (folderSwitchMode) {
            if (targetFolderSnapshot != null) {
                int targetImages = targetFolderSnapshot.getScanResult().getTotalImageFiles();
                targetDetailsArea.setText(formatSnapshotDetails(
                        tgtType, tgtPolicy, targetImages, targetFolderSnapshot.getTotalCollectionBytes()
                ));
                int currentImages = currentSnapshot != null ? currentSnapshot.getScanResult().getTotalImageFiles() : 0;
                if (targetImages < currentImages) {
                    applyTargetCardWarningStyle(true);
                    String warnMsg;
                    if (targetImages == 0) {
                        warnMsg = "Warning: This folder has 0 images (current collection has "
                                + formatCount(currentImages) + " images). The new collection may be worse than your current one.";
                    } else {
                        warnMsg = "Warning: This folder has fewer images ("
                                + formatCount(targetImages) + " vs " + formatCount(currentImages)
                                + " in current collection). The new collection may be worse than your current one.";
                    }
                    targetWarningArea.setText(warnMsg);
                    targetWarningArea.setRows(estimateWrappedRows(warnMsg, 44, 4));
                    targetWarningArea.setVisible(true);
                } else {
                    applyTargetCardWarningStyle(false);
                    targetWarningArea.setVisible(false);
                }
            } else if (targetFolderScanning) {
                applyTargetCardWarningStyle(false);
                targetDetailsArea.setText("Storage: " + tgtType.getDisplayName()
                        + "  |  Format: " + tgtPolicy.getCode().toUpperCase(Locale.ENGLISH)
                        + "\nScanning target folder...");
                targetWarningArea.setVisible(false);
            } else {
                applyTargetCardWarningStyle(false);
                targetDetailsArea.setText("Storage: " + tgtType.getDisplayName()
                        + "  |  Format: " + tgtPolicy.getCode().toUpperCase(Locale.ENGLISH));
                targetWarningArea.setVisible(false);
            }
        } else {
            applyTargetCardWarningStyle(false);
            targetDetailsArea.setText("Storage: " + tgtType.getDisplayName()
                    + "  |  Format: " + tgtPolicy.getCode().toUpperCase(Locale.ENGLISH));
            targetWarningArea.setVisible(false);
        }
    }

    private static int estimateWrappedRows(String text, int charsPerLine, int maxRows) {
        if (text == null || text.isEmpty()) {
            return 1;
        }
        int rows = (text.length() + charsPerLine - 1) / charsPerLine;
        return Math.max(1, Math.min(maxRows, rows));
    }

    private void applyTargetCardWarningStyle(boolean warn) {
        if (warn) {
            targetCard.setBackground(theme.getWarnBg());
            targetCard.setBorder(theme.createCardBorder(theme.getWarnBorder(), 1, 10, 12));
            targetHeaderLabel.setForeground(theme.getWarnText());
            targetPathArea.setForeground(theme.getWarnText());
            targetDetailsArea.setForeground(theme.getWarnText());
            targetWarningArea.setForeground(theme.getWarnText());
        } else {
            targetCard.setBackground(theme.getCardBg());
            targetCard.setBorder(theme.createCardBorder(theme.getInfoBorder(), 1, 10, 12));
            targetHeaderLabel.setForeground(theme.getTextPrimary());
            targetPathArea.setForeground(theme.getTextPrimary());
            targetDetailsArea.setForeground(theme.getTextMuted());
        }
    }

    private static String formatSnapshotDetails(ImageStorageType storageType,
                                                ImageFormatPolicy formatPolicy,
                                                int totalImages,
                                                long totalBytes) {
        String countLine = totalImages <= 0
                ? "Empty (0 images)"
                : formatCount(totalImages) + " images (" + ImageCollectionUtilityFiles.formatBytes(totalBytes) + ")";
        return "Storage: " + storageType.getDisplayName()
                + "  |  Format: " + formatPolicy.getCode().toUpperCase(Locale.ENGLISH)
                + "\n" + countLine;
    }

    private static String formatCount(int count) {
        return String.format(Locale.ENGLISH, "%,d", count);
    }

    private void applyBannerStyle(JTextArea area, java.awt.Color bg, java.awt.Color border, java.awt.Color fg) {
        area.setBackground(bg);
        area.setForeground(fg);
        area.setBorder(theme.createCardBorder(border, 1, 7, 10));
    }
}
