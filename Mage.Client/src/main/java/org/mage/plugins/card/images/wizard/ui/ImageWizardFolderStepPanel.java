package org.mage.plugins.card.images.wizard.ui;

import mage.client.themes.ThemeStyle;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.actions.ImageWizardAction;
import org.mage.plugins.card.images.wizard.actions.ImageWizardActionInput;
import org.mage.plugins.card.images.wizard.actions.ImageWizardInputType;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.images.wizard.plans.MoveOrCopyCollectionPlanTask;
import org.mage.plugins.card.utils.CardImageUtils;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Images: Step 2 folder picker panel for Move / Copy (PICK_TARGET_FOLDER) and Merge / Import (PICK_SOURCE_FOLDER)
 * <p>
 * Features:
 * - live validation via ImageCollectionPathGuard (blocks drive roots, Program Files, and foreign folders immediately)
 * - live free disk space check for Move/Copy and fast disk probe (ZIP vs Folders) for Merge source
 * - safe defaults: Move on target picker, Add missing images only (source read-only) on merge picker
 *
 * @author JayDi85
 */
public final class ImageWizardFolderStepPanel extends JPanel {

    private final ThemeStyle theme;
    private final Function<Path, Path> directoryChooser;
    private final Consumer<ImageWizardActionInput> onContinue;
    private final Runnable onBack;
    private final Runnable onClose;

    private final JLabel titleLabel;
    private final JLabel descriptionLabel;
    private final JTextField pathField;
    private final JButton browseButton;
    private final JButton useDefaultPresetButton;

    // Target-mode controls (Move / Copy)
    private final JPanel targetOptionsPanel;
    private final JRadioButton moveRadio;
    private final JRadioButton copyRadio;
    private final JCheckBox switchActiveCheckBox;

    // Source-mode controls (Merge / Import)
    private final JPanel sourceOptionsPanel;
    private final JRadioButton keepExistingRadio;
    private final JRadioButton overwriteExistingRadio;
    private final JPanel mixedSourceTypeRow;
    private final JComboBox<ImageStorageType> sourceTypeCombo;

    private final JTextArea probeStatusArea;
    private final JButton backButton;
    private final JButton continueButton;
    private final JButton closeButton;

    private ImageCollectionSnapshot currentSnapshot;
    private ImageWizardInputType currentInputType = ImageWizardInputType.PICK_TARGET_FOLDER;
    private Path lastProbedMixedSourcePath;
    private boolean updatingMixedCombo;

    public ImageWizardFolderStepPanel(ThemeStyle theme,
                                      Function<Path, Path> directoryChooser,
                                      Consumer<ImageWizardActionInput> onContinue,
                                      Runnable onBack,
                                      Runnable onClose) {
        super(new BorderLayout(0, theme.scale(10)));
        this.theme = theme;
        this.directoryChooser = directoryChooser;
        this.onContinue = onContinue;
        this.onBack = onBack;
        this.onClose = onClose;

        setOpaque(false);

        JPanel card = new JPanel();
        card.setOpaque(true);
        card.setBackground(theme.getCardBg());
        card.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 14, 16));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        this.titleLabel = new JLabel("Choose folder");
        this.titleLabel.setFont(theme.sectionTitleFont());
        this.titleLabel.setForeground(theme.getTextPrimary());
        this.titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        this.descriptionLabel = new JLabel(" ");
        this.descriptionLabel.setFont(theme.smallFont());
        this.descriptionLabel.setForeground(theme.getTextMuted());
        this.descriptionLabel.setAlignmentX(LEFT_ALIGNMENT);

        JPanel pathRow = new JPanel(new BorderLayout(theme.scale(6), 0));
        pathRow.setOpaque(false);
        pathRow.setAlignmentX(LEFT_ALIGNMENT);

        this.pathField = new JTextField();
        this.pathField.setFont(theme.baseFont());
        this.pathField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshLiveValidation();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshLiveValidation();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshLiveValidation();
            }
        });

        JPanel pathButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(6), 0));
        pathButtons.setOpaque(false);

        this.browseButton = new JButton("Browse...");
        this.browseButton.setFont(theme.baseFont());
        this.browseButton.addActionListener(e -> chooseDirectory());

        this.useDefaultPresetButton = new JButton("Use default folder");
        this.useDefaultPresetButton.setFont(theme.smallFont());
        this.useDefaultPresetButton.addActionListener(e -> {
            if (currentSnapshot != null) {
                pathField.setText(currentSnapshot.getDefaultImagesDir().toString());
            }
        });

        pathButtons.add(browseButton);
        pathButtons.add(useDefaultPresetButton);

        pathRow.add(pathField, BorderLayout.CENTER);
        pathRow.add(pathButtons, BorderLayout.EAST);

        // Target options (Move vs Copy)
        this.targetOptionsPanel = new JPanel();
        this.targetOptionsPanel.setOpaque(false);
        this.targetOptionsPanel.setLayout(new BoxLayout(targetOptionsPanel, BoxLayout.Y_AXIS));
        this.targetOptionsPanel.setAlignmentX(LEFT_ALIGNMENT);

        this.moveRadio = new JRadioButton("Move collection to the target folder (instant on the same drive)");
        this.copyRadio = new JRadioButton("Copy collection to the target folder (keeps original folder untouched)");
        this.moveRadio.setOpaque(false);
        this.copyRadio.setOpaque(false);
        this.moveRadio.setFont(theme.baseFont());
        this.copyRadio.setFont(theme.baseFont());
        this.moveRadio.setForeground(theme.getTextPrimary());
        this.copyRadio.setForeground(theme.getTextPrimary());
        ButtonGroup targetGroup = new ButtonGroup();
        targetGroup.add(moveRadio);
        targetGroup.add(copyRadio);
        this.moveRadio.setSelected(true);

        this.switchActiveCheckBox = new JCheckBox("Switch XMage to use the target folder after completion");
        this.switchActiveCheckBox.setOpaque(false);
        this.switchActiveCheckBox.setFont(theme.smallFont());
        this.switchActiveCheckBox.setForeground(theme.getTextPrimary());
        this.switchActiveCheckBox.setSelected(true);
        this.switchActiveCheckBox.setEnabled(false);

        this.moveRadio.addActionListener(e -> {
            switchActiveCheckBox.setSelected(true);
            switchActiveCheckBox.setEnabled(false);
            refreshLiveValidation();
        });
        this.copyRadio.addActionListener(e -> {
            switchActiveCheckBox.setEnabled(true);
            refreshLiveValidation();
        });

        targetOptionsPanel.add(moveRadio);
        targetOptionsPanel.add(Box.createVerticalStrut(theme.scale(4)));
        targetOptionsPanel.add(copyRadio);
        targetOptionsPanel.add(Box.createVerticalStrut(theme.scale(6)));
        targetOptionsPanel.add(switchActiveCheckBox);

        // Source options (Merge / Copy existing)
        this.sourceOptionsPanel = new JPanel();
        this.sourceOptionsPanel.setOpaque(false);
        this.sourceOptionsPanel.setLayout(new BoxLayout(sourceOptionsPanel, BoxLayout.Y_AXIS));
        this.sourceOptionsPanel.setAlignmentX(LEFT_ALIGNMENT);

        this.keepExistingRadio = new JRadioButton("Add missing images only (keep existing target images - recommended)");
        this.overwriteExistingRadio = new JRadioButton("Overwrite existing images with files from the source folder");
        this.keepExistingRadio.setOpaque(false);
        this.overwriteExistingRadio.setOpaque(false);
        this.keepExistingRadio.setFont(theme.baseFont());
        this.overwriteExistingRadio.setFont(theme.baseFont());
        this.keepExistingRadio.setForeground(theme.getTextPrimary());
        this.overwriteExistingRadio.setForeground(theme.getTextPrimary());
        ButtonGroup mergeGroup = new ButtonGroup();
        mergeGroup.add(keepExistingRadio);
        mergeGroup.add(overwriteExistingRadio);
        this.keepExistingRadio.setSelected(true);

        this.mixedSourceTypeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, theme.scale(6), 0));
        this.mixedSourceTypeRow.setOpaque(false);
        this.mixedSourceTypeRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel mixedLabel = new JLabel("Source contains both ZIP archives and set folders - read from:");
        mixedLabel.setFont(theme.smallFont());
        mixedLabel.setForeground(theme.getTextPrimary());
        this.sourceTypeCombo = new JComboBox<>(ImageStorageType.values());
        this.sourceTypeCombo.setFont(theme.smallFont());
        this.sourceTypeCombo.addActionListener(e -> {
            if (!updatingMixedCombo) {
                refreshLiveValidation();
            }
        });
        mixedSourceTypeRow.add(mixedLabel);
        mixedSourceTypeRow.add(sourceTypeCombo);
        mixedSourceTypeRow.setVisible(false);

        JLabel sourceReadOnlyNote = new JLabel("Note: source folder is strictly read-only - XMage never modifies or deletes source files.");
        sourceReadOnlyNote.setFont(theme.smallFont());
        sourceReadOnlyNote.setForeground(theme.getTextMuted());
        sourceReadOnlyNote.setAlignmentX(LEFT_ALIGNMENT);

        sourceOptionsPanel.add(keepExistingRadio);
        sourceOptionsPanel.add(Box.createVerticalStrut(theme.scale(4)));
        sourceOptionsPanel.add(overwriteExistingRadio);
        sourceOptionsPanel.add(Box.createVerticalStrut(theme.scale(6)));
        sourceOptionsPanel.add(mixedSourceTypeRow);
        sourceOptionsPanel.add(Box.createVerticalStrut(theme.scale(4)));
        sourceOptionsPanel.add(sourceReadOnlyNote);

        // Live probe / validation status banner (wrapping JTextArea so multi-line errors never clip)
        this.probeStatusArea = theme.createBannerArea(
                "Select a folder to validate.",
                theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText(), theme.smallFont()
        );
        this.probeStatusArea.setAlignmentX(LEFT_ALIGNMENT);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(theme.scale(4)));
        card.add(descriptionLabel);
        card.add(Box.createVerticalStrut(theme.scale(10)));
        card.add(pathRow);
        card.add(Box.createVerticalStrut(theme.scale(12)));
        card.add(targetOptionsPanel);
        card.add(sourceOptionsPanel);
        card.add(Box.createVerticalStrut(theme.scale(12)));
        card.add(probeStatusArea);

        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.add(card, BorderLayout.NORTH);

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

        this.continueButton = new JButton("Continue to Review >");
        this.continueButton.setFont(theme.boldFont());
        this.continueButton.setEnabled(false);
        this.continueButton.addActionListener(e -> {
            ImageWizardActionInput input = buildCurrentInput();
            if (input != null && this.onContinue != null) {
                this.onContinue.accept(input);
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

        footer.add(backButton, BorderLayout.WEST);
        footer.add(rightButtons, BorderLayout.EAST);

        add(centerWrapper, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public JTextField getPathField() {
        return pathField;
    }

    public JButton getBrowseButton() {
        return browseButton;
    }

    public JButton getContinueButton() {
        return continueButton;
    }

    public String getProbeStatusText() {
        return probeStatusArea.getText();
    }

    public void configure(ImageCollectionSnapshot snapshot, ImageWizardAction action) {
        this.currentSnapshot = snapshot;
        this.currentInputType = action != null ? action.getInputType() : ImageWizardInputType.PICK_TARGET_FOLDER;
        this.lastProbedMixedSourcePath = null;
        this.pathField.setText("");

        boolean isTarget = currentInputType == ImageWizardInputType.PICK_TARGET_FOLDER;
        targetOptionsPanel.setVisible(isTarget);
        sourceOptionsPanel.setVisible(!isTarget);
        mixedSourceTypeRow.setVisible(false);

        if (isTarget) {
            titleLabel.setText("Choose target folder for Move / Copy");
            descriptionLabel.setText("Pick an empty folder (or a new folder to create) outside Program Files and system folders.");
            moveRadio.setSelected(true);
            switchActiveCheckBox.setSelected(true);
            switchActiveCheckBox.setEnabled(false);
            boolean showDefaultPreset = snapshot != null && !snapshot.getRootPath().equals(snapshot.getDefaultImagesDir());
            useDefaultPresetButton.setVisible(showDefaultPreset);
        } else {
            boolean emptyTarget = snapshot != null && snapshot.isEmptyCollection();
            titleLabel.setText(emptyTarget ? "Choose existing XMage collection to copy here" : "Choose another XMage collection to merge");
            descriptionLabel.setText("Select a folder containing XMage set ZIP archives or set folders. Nothing in that folder will be modified.");
            keepExistingRadio.setSelected(true);
            useDefaultPresetButton.setVisible(false);
        }

        refreshLiveValidation();
        revalidate();
        repaint();
    }

    public ImageWizardActionInput buildCurrentInput() {
        Path chosen = parsePathField();
        if (chosen == null) {
            return null;
        }
        if (currentInputType == ImageWizardInputType.PICK_TARGET_FOLDER) {
            return ImageWizardActionInput.builder()
                    .selectedFolder(chosen)
                    .moveMode(moveRadio.isSelected())
                    .switchActiveToTarget(moveRadio.isSelected() || switchActiveCheckBox.isSelected())
                    .build();
        }
        ImageStorageType explicitSourceType = mixedSourceTypeRow.isVisible()
                ? (ImageStorageType) sourceTypeCombo.getSelectedItem()
                : null;
        return ImageWizardActionInput.builder()
                .selectedFolder(chosen)
                .overwriteExisting(overwriteExistingRadio.isSelected())
                .storageTypeOverride(explicitSourceType)
                .build();
    }

    private void chooseDirectory() {
        if (directoryChooser == null) {
            return;
        }
        Path seed = parsePathField();
        if (seed == null && currentSnapshot != null) {
            seed = currentSnapshot.getRootPath().getParent();
        }
        Path chosen = directoryChooser.apply(seed);
        if (chosen != null) {
            Path resolved = currentInputType == ImageWizardInputType.PICK_SOURCE_FOLDER
                    ? ImageCollectionPathGuard.resolveExistingCollectionSourcePath(chosen)
                    : chosen.toAbsolutePath().normalize();
            pathField.setText(resolved.toString());
        }
    }

    private Path parsePathField() {
        String raw = pathField.getText();
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return Paths.get(raw.trim()).toAbsolutePath().normalize();
        } catch (Exception e) {
            return null;
        }
    }

    private void refreshLiveValidation() {
        if (currentSnapshot == null) {
            continueButton.setEnabled(false);
            return;
        }
        String raw = pathField.getText();
        if (raw == null || raw.trim().isEmpty()) {
            continueButton.setEnabled(false);
            mixedSourceTypeRow.setVisible(false);
            probeStatusArea.setText("Select or type a folder path to validate.");
            applyProbeStyle(theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText());
            return;
        }

        Path chosen = parsePathField();
        if (chosen == null) {
            continueButton.setEnabled(false);
            mixedSourceTypeRow.setVisible(false);
            probeStatusArea.setText("Invalid path syntax.");
            applyProbeStyle(theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
            return;
        }

        if (currentInputType == ImageWizardInputType.PICK_TARGET_FOLDER) {
            validateTargetSelection(chosen);
        } else {
            validateSourceSelection(chosen);
        }
    }

    private void validateTargetSelection(Path chosen) {
        MoveOrCopyCollectionPlanTask probeTask = new MoveOrCopyCollectionPlanTask(
                currentSnapshot.getRootPath(),
                chosen,
                currentSnapshot.getConfiguredStorageType(),
                moveRadio.isSelected(),
                currentSnapshot.getTotalCollectionBytes()
        );
        String err = probeTask.validate(null);
        if (err != null) {
            continueButton.setEnabled(false);
            probeStatusArea.setText(err);
            applyProbeStyle(theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
            return;
        }

        long required = probeTask.estimateRequiredFreeBytes();
        long usable = ImageCollectionUtilityFiles.estimateUsableSpace(chosen);
        String spaceSummary = usable >= 0L
                ? "Free space: " + ImageCollectionUtilityFiles.formatBytes(usable)
                + (required > 0L ? " (need ~" + ImageCollectionUtilityFiles.formatBytes(required) + ")" : "")
                : "Folder is writable";
        String modeSummary = moveRadio.isSelected() && ImageCollectionUtilityFiles.isSameFileStore(currentSnapshot.getRootPath(), chosen)
                ? "Same drive detected - fast atomic move."
                : (moveRadio.isSelected() ? "Cross-drive move (copy + verify)." : "Copy only (original folder untouched).");

        continueButton.setEnabled(true);
        probeStatusArea.setText("Ready: " + modeSummary + " " + spaceSummary);
        applyProbeStyle(theme.getOkBg(), theme.getOkBorder(), theme.getOkText());
    }

    private void validateSourceSelection(Path chosen) {
        if (!Files.isDirectory(chosen)) {
            continueButton.setEnabled(false);
            mixedSourceTypeRow.setVisible(false);
            probeStatusArea.setText("Source folder does not exist yet: " + chosen);
            applyProbeStyle(theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
            return;
        }
        String guardErr = ImageCollectionPathGuard.validateSourceCollectionPath(chosen);
        if (guardErr != null) {
            continueButton.setEnabled(false);
            mixedSourceTypeRow.setVisible(false);
            probeStatusArea.setText(guardErr);
            applyProbeStyle(theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
            return;
        }
        ImageStorageConfig.DiskProbeResult probe = ImageStorageConfig.probeImagesDir(chosen);
        if (probe.getState() == ImageStorageConfig.DiskContainerState.EMPTY) {
            continueButton.setEnabled(false);
            mixedSourceTypeRow.setVisible(false);
            probeStatusArea.setText("Selected folder contains no card image sets or ZIP archives to import.");
            applyProbeStyle(theme.getWarnBg(), theme.getWarnBorder(), theme.getWarnText());
            return;
        }

        boolean isMixed = probe.getState() == ImageStorageConfig.DiskContainerState.MIXED;
        mixedSourceTypeRow.setVisible(isMixed);
        if (isMixed && !chosen.equals(lastProbedMixedSourcePath)) {
            lastProbedMixedSourcePath = chosen;
            updatingMixedCombo = true;
            try {
                sourceTypeCombo.setSelectedItem(ImageStorageConfig.resolveRecommendedMixedStorageType(probe));
            } finally {
                updatingMixedCombo = false;
            }
        } else if (!isMixed) {
            lastProbedMixedSourcePath = null;
        }
        if (chosen.equals(currentSnapshot.getRootPath())) {
            ImageStorageType effectiveSourceType = probe.getState() == ImageStorageConfig.DiskContainerState.ZIP_ONLY
                    ? ImageStorageType.ZIP
                    : (probe.getState() == ImageStorageConfig.DiskContainerState.FOLDER_ONLY
                    ? ImageStorageType.FOLDER
                    : (ImageStorageType) sourceTypeCombo.getSelectedItem());
            if (effectiveSourceType == currentSnapshot.getConfiguredStorageType()) {
                continueButton.setEnabled(false);
                probeStatusArea.setText("Source and target point to the same folder and storage type.");
                applyProbeStyle(theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
                return;
            }
        }

        String writeErr = CardImageUtils.checkImagesFolderWritable(currentSnapshot.getRootPath());
        if (writeErr != null) {
            continueButton.setEnabled(false);
            probeStatusArea.setText(writeErr);
            applyProbeStyle(theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
            return;
        }

        String detectedSummary;
        if (probe.getState() == ImageStorageConfig.DiskContainerState.ZIP_ONLY) {
            detectedSummary = "Detected " + probe.getSetZipArchivesCount() + " ZIP archive(s).";
        } else if (probe.getState() == ImageStorageConfig.DiskContainerState.FOLDER_ONLY) {
            detectedSummary = "Detected " + probe.getSetFoldersCount() + " set folder(s).";
        } else {
            detectedSummary = "Detected mixed collection (" + probe.getSetZipArchivesCount()
                    + " ZIPs, " + probe.getSetFoldersCount() + " folders).";
        }

        continueButton.setEnabled(true);
        probeStatusArea.setText("Ready: " + detectedSummary + " Source files will not be modified.");
        applyProbeStyle(theme.getOkBg(), theme.getOkBorder(), theme.getOkText());
    }

    private void applyProbeStyle(java.awt.Color bg, java.awt.Color border, java.awt.Color fg) {
        probeStatusArea.setBackground(bg);
        probeStatusArea.setForeground(fg);
        probeStatusArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1),
                BorderFactory.createEmptyBorder(theme.scale(8), theme.scale(10), theme.scale(8), theme.scale(10))
        ));
    }
}
