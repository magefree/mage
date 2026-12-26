package org.mage.plugins.card.images.wizard.ui;

import mage.client.themes.ThemeStyle;
import mage.client.util.CardLanguage;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.ImageStorageConfig;
import org.mage.plugins.card.images.ImagesToolsLock;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Images: guarded Card images preferences panel embedded inside PreferencesDialog
 * <p>
 * Responsibilities:
 * - prevents accidental split-brain edits (toggling Save to zip or custom folder directly) when the active
 *   images directory already contains card sets/archives or when another images window holds ImagesToolsLock
 * - offers one-click entry into ImagesStorageWizardDialog ([Change / Migrate collection...] and [Check & Fix...])
 * - allows direct folder and ZIP configuration when starting on an empty folder with no active images window
 * - exposes ImageFormatPolicy (Auto vs Always JPG) and default card images language selection
 *
 * @author JayDi85
 */
public class ImagePreferencesPanel extends JPanel {

    private final Function<Path, ImageStorageConfig.DiskProbeResult> directoryProber;
    private final Supplier<Path> defaultDirSupplier;
    private final Supplier<String> activeToolDescriptionSupplier;
    private final Supplier<Path> directoryChooser;
    private final Runnable onOpenWizard;
    private final Runnable onOpenDiagnostics;

    private ThemeStyle theme;

    private final JCheckBox cbUseDefaultImageFolder;
    private final JTextField txtImageFolderPath;
    private final JButton btnBrowseImageLocation;
    private final JCheckBox cbSaveToZipFiles;

    private final JPanel guardCard;
    private final JTextArea guardMessageArea;
    private final JButton btnChangeMigrate;
    private final JButton btnCheckFix;

    private final JLabel labelFormatPolicy;
    private final JComboBox<ImageFormatPolicy> cbImageFormatPolicy;
    private final JLabel labelPreferredImageLanguage;
    private final JComboBox<String> cbPreferredImageLanguage;

    private String storedCustomPath = "";
    private boolean storageControlsLocked = false;
    private boolean formatPolicyLocked = false;

    public ImagePreferencesPanel(Runnable onOpenWizard, Runnable onOpenDiagnostics) {
        this(
                ImageStorageConfig::probeImagesDir,
                ImageStorageConfig::getDefaultImagesDir,
                ImagesToolsLock::getActiveToolDescription,
                null,
                onOpenWizard,
                onOpenDiagnostics
        );
    }

    public ImagePreferencesPanel(Function<Path, ImageStorageConfig.DiskProbeResult> directoryProber,
                                 Supplier<Path> defaultDirSupplier,
                                 Supplier<String> activeToolDescriptionSupplier,
                                 Supplier<Path> directoryChooser,
                                 Runnable onOpenWizard,
                                 Runnable onOpenDiagnostics) {
        super(new GridBagLayout());
        this.directoryProber = directoryProber != null ? directoryProber : ImageStorageConfig::probeImagesDir;
        this.defaultDirSupplier = defaultDirSupplier != null ? defaultDirSupplier : ImageStorageConfig::getDefaultImagesDir;
        this.activeToolDescriptionSupplier = activeToolDescriptionSupplier != null
                ? activeToolDescriptionSupplier
                : ImagesToolsLock::getActiveToolDescription;
        this.directoryChooser = directoryChooser;
        this.onOpenWizard = onOpenWizard;
        this.onOpenDiagnostics = onOpenDiagnostics;
        this.theme = ThemeStyle.fromCurrentTheme();

        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(theme.scale(4), theme.scale(6), theme.scale(6), theme.scale(6)));

        this.cbUseDefaultImageFolder = new JCheckBox("Use default location to save card images");
        this.cbUseDefaultImageFolder.addActionListener(e -> onUseDefaultToggled());

        this.txtImageFolderPath = new JTextField();
        this.txtImageFolderPath.setEditable(false);

        this.btnBrowseImageLocation = new JButton("Browse...");
        this.btnBrowseImageLocation.addActionListener(e -> onBrowseClicked());

        this.cbSaveToZipFiles = new JCheckBox("Store images in zip files");

        // Guard / Wizard action callout card
        this.guardCard = new JPanel(new BorderLayout(0, theme.scale(6)));
        this.guardCard.setOpaque(true);
        this.guardMessageArea = theme.createWrappingTextArea("", theme.smallFont(), theme.getTextMuted(), null);
        this.guardMessageArea.setRows(2);

        JPanel guardButtons = new JPanel();
        guardButtons.setLayout(new BoxLayout(guardButtons, BoxLayout.X_AXIS));
        guardButtons.setOpaque(false);

        this.btnChangeMigrate = new JButton("Change / Migrate collection...");
        this.btnChangeMigrate.setFont(theme.boldFont());
        this.btnChangeMigrate.setToolTipText("Open the offline Image Collection Wizard to move, copy, merge, or switch ZIP/Folders safely");
        Icon imagesIcon = loadIconOrNull("/menu/images.png");
        if (imagesIcon != null) {
            this.btnChangeMigrate.setIcon(imagesIcon);
            this.btnChangeMigrate.setIconTextGap(theme.scale(5));
        }
        this.btnChangeMigrate.addActionListener(e -> {
            if (this.onOpenWizard != null) {
                this.onOpenWizard.run();
            }
        });

        this.btnCheckFix = new JButton("Check & Fix...");
        this.btnCheckFix.setFont(theme.baseFont());
        this.btnCheckFix.setToolTipText("Scan your collection for broken files, duplicates, or mixed ZIP/Folder storage");
        this.btnCheckFix.addActionListener(e -> {
            if (this.onOpenDiagnostics != null) {
                this.onOpenDiagnostics.run();
            }
        });

        guardButtons.add(btnChangeMigrate);
        guardButtons.add(Box.createHorizontalStrut(theme.scale(8)));
        guardButtons.add(btnCheckFix);
        guardButtons.add(Box.createHorizontalGlue());

        this.guardCard.add(guardMessageArea, BorderLayout.CENTER);
        this.guardCard.add(guardButtons, BorderLayout.SOUTH);

        // Format policy & language rows
        this.labelFormatPolicy = new JLabel("Save new images format:");
        this.labelFormatPolicy.setFocusable(false);

        this.cbImageFormatPolicy = new JComboBox<>(new DefaultComboBoxModel<>(ImageFormatPolicy.values()));
        this.cbImageFormatPolicy.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof ImageFormatPolicy) {
                    setText(((ImageFormatPolicy) value).getDescription());
                }
                return this;
            }
        });
        String formatTooltip = "Controls the format used for newly downloaded images. "
                + "Existing images are always read in both WebP and JPG; use the Storage Wizard to convert existing images offline.";
        this.labelFormatPolicy.setToolTipText(formatTooltip);
        this.cbImageFormatPolicy.setToolTipText(formatTooltip);

        this.labelPreferredImageLanguage = new JLabel("Default images language:");
        this.labelPreferredImageLanguage.setFocusable(false);

        this.cbPreferredImageLanguage = new JComboBox<>(new DefaultComboBoxModel<>(CardLanguage.toList()));

        // Layout
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0: default checkbox + path + browse
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        gbc.insets = new Insets(0, 0, theme.scale(6), theme.scale(6));
        add(cbUseDefaultImageFolder, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, theme.scale(6), theme.scale(6));
        add(txtImageFolderPath, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        gbc.insets = new Insets(0, 0, theme.scale(6), 0);
        add(btnBrowseImageLocation, gbc);

        // Row 1: Save to zip checkbox
        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, theme.scale(8), 0);
        add(cbSaveToZipFiles, gbc);

        // Row 2: Guard / Wizard callout card
        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, theme.scale(10), 0);
        add(guardCard, gbc);

        // Row 3: Save new images format
        JPanel comboPanel = new JPanel(new GridBagLayout());
        comboPanel.setOpaque(false);
        GridBagConstraints cg = new GridBagConstraints();
        cg.anchor = GridBagConstraints.WEST;
        cg.insets = new Insets(0, 0, theme.scale(6), theme.scale(8));

        cg.gridy = 0;
        cg.gridx = 0;
        cg.weightx = 0.0;
        cg.fill = GridBagConstraints.NONE;
        comboPanel.add(labelFormatPolicy, cg);

        cg.gridx = 1;
        cg.weightx = 0.0;
        cg.fill = GridBagConstraints.HORIZONTAL;
        comboPanel.add(cbImageFormatPolicy, cg);

        cg.gridx = 2;
        cg.weightx = 1.0;
        comboPanel.add(new JLabel(), cg);

        // Row 4 (in comboPanel): Default images language
        cg.gridy = 1;
        cg.gridx = 0;
        cg.weightx = 0.0;
        cg.fill = GridBagConstraints.NONE;
        cg.insets = new Insets(0, 0, 0, theme.scale(8));
        comboPanel.add(labelPreferredImageLanguage, cg);

        cg.gridx = 1;
        cg.weightx = 0.0;
        cg.fill = GridBagConstraints.HORIZONTAL;
        comboPanel.add(cbPreferredImageLanguage, cg);

        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, theme.scale(4), 0, 0);
        add(comboPanel, gbc);

        applyGuardAppearance(false, null, null);
    }

    /**
     * Load current settings into the panel and re-evaluate disk & lock guards.
     */
    public void loadFromValues(boolean useDefault,
                               String customPath,
                               boolean saveToZip,
                               ImageFormatPolicy formatPolicy,
                               String languageCode) {
        this.theme = ThemeStyle.fromCurrentTheme();
        this.storedCustomPath = customPath == null ? "" : customPath;

        cbUseDefaultImageFolder.setSelected(useDefault);
        if (useDefault) {
            txtImageFolderPath.setText(defaultDirSupplier.get().toString());
        } else {
            txtImageFolderPath.setText(storedCustomPath);
        }
        cbSaveToZipFiles.setSelected(saveToZip);
        cbImageFormatPolicy.setSelectedItem(formatPolicy != null ? formatPolicy : ImageFormatPolicy.AUTO);
        cbPreferredImageLanguage.setSelectedItem(
                (languageCode == null || languageCode.trim().isEmpty())
                        ? CardLanguage.ENGLISH.getCode()
                        : languageCode
        );

        Path effectiveDir = resolveEffectiveDirectory(useDefault, storedCustomPath);
        ImageStorageConfig.DiskProbeResult probe = null;
        if (effectiveDir != null) {
            try {
                probe = directoryProber.apply(effectiveDir);
            } catch (Throwable ignored) {
                // fail open only if probe failed; keep null probe
            }
        }
        String activeTool = null;
        try {
            activeTool = activeToolDescriptionSupplier.get();
        } catch (Throwable ignored) {
            // ignore
        }

        boolean toolBusy = activeTool != null && !activeTool.trim().isEmpty();
        boolean nonEmptyCollection = probe != null && probe.hasCardCollection();

        this.storageControlsLocked = toolBusy || nonEmptyCollection;
        this.formatPolicyLocked = toolBusy;

        applyControlEnabledStates();
        applyGuardAppearance(toolBusy, activeTool, probe);
    }

    public boolean isStorageSettingsEditable() {
        return !storageControlsLocked;
    }

    public boolean isFormatPolicyEditable() {
        return !formatPolicyLocked;
    }

    public boolean isUseDefaultImageFolder() {
        return cbUseDefaultImageFolder.isSelected();
    }

    public String getCustomImagesPath() {
        return txtImageFolderPath.getText() == null ? "" : txtImageFolderPath.getText().trim();
    }

    public boolean isSaveToZipFiles() {
        return cbSaveToZipFiles.isSelected();
    }

    public ImageFormatPolicy getSelectedFormatPolicy() {
        Object item = cbImageFormatPolicy.getSelectedItem();
        return item instanceof ImageFormatPolicy ? (ImageFormatPolicy) item : ImageFormatPolicy.AUTO;
    }

    public String getSelectedLanguageCode() {
        Object item = cbPreferredImageLanguage.getSelectedItem();
        return item != null ? item.toString() : CardLanguage.ENGLISH.getCode();
    }

    public JCheckBox getUseDefaultCheckBox() {
        return cbUseDefaultImageFolder;
    }

    public JTextField getImageFolderPathField() {
        return txtImageFolderPath;
    }

    public JButton getBrowseButton() {
        return btnBrowseImageLocation;
    }

    public JCheckBox getSaveToZipCheckBox() {
        return cbSaveToZipFiles;
    }

    public JComboBox<ImageFormatPolicy> getFormatPolicyCombo() {
        return cbImageFormatPolicy;
    }

    public JComboBox<String> getPreferredLanguageCombo() {
        return cbPreferredImageLanguage;
    }

    public JTextArea getGuardMessageArea() {
        return guardMessageArea;
    }

    public JButton getChangeMigrateButton() {
        return btnChangeMigrate;
    }

    public JButton getCheckFixButton() {
        return btnCheckFix;
    }

    private void onUseDefaultToggled() {
        if (storageControlsLocked) {
            return;
        }
        if (cbUseDefaultImageFolder.isSelected()) {
            txtImageFolderPath.setText(defaultDirSupplier.get().toString());
        } else {
            txtImageFolderPath.setText(storedCustomPath);
        }
        applyControlEnabledStates();
    }

    private void onBrowseClicked() {
        if (storageControlsLocked || cbUseDefaultImageFolder.isSelected()) {
            return;
        }
        Path chosen;
        if (directoryChooser != null) {
            chosen = directoryChooser.get();
        } else {
            chosen = showDefaultDirectoryChooser();
        }
        if (chosen != null) {
            Path resolved = ImageCollectionPathGuard.resolveExistingCollectionTargetPath(chosen);
            storedCustomPath = resolved.toString();
            txtImageFolderPath.setText(storedCustomPath);
        }
    }

    private Path showDefaultDirectoryChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        String currentText = txtImageFolderPath.getText();
        if (currentText != null && !currentText.trim().isEmpty()) {
            File dir = new File(currentText.trim());
            if (dir.exists()) {
                chooser.setCurrentDirectory(dir);
            }
        }
        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            return chooser.getSelectedFile().toPath();
        }
        return null;
    }

    private void applyControlEnabledStates() {
        boolean editable = !storageControlsLocked;
        boolean customPathActive = editable && !cbUseDefaultImageFolder.isSelected();
        cbUseDefaultImageFolder.setEnabled(editable);
        txtImageFolderPath.setEnabled(customPathActive);
        btnBrowseImageLocation.setEnabled(customPathActive);
        cbSaveToZipFiles.setEnabled(editable);
        cbImageFormatPolicy.setEnabled(!formatPolicyLocked);
        cbPreferredImageLanguage.setEnabled(true);
    }

    private void applyGuardAppearance(boolean toolBusy,
                                      String activeToolDescription,
                                      ImageStorageConfig.DiskProbeResult probe) {
        if (toolBusy) {
            guardCard.setBackground(theme.getWarnBg());
            guardCard.setBorder(theme.createCardBorder(theme.getWarnBorder(), 1, 8, 10));
            guardMessageArea.setForeground(theme.getWarnText());
            guardMessageArea.setText("Storage settings are locked while '" + activeToolDescription.trim()
                    + "' is open. Close that window first to change image collection location, ZIP mode, or format policy.");
        } else if (probe != null && probe.hasCardCollection()) {
            guardCard.setBackground(theme.getInfoBg());
            guardCard.setBorder(theme.createCardBorder(theme.getInfoBorder(), 1, 8, 10));
            guardMessageArea.setForeground(theme.getInfoText());
            guardMessageArea.setText("Active collection already contains " + describeProbeSummary(probe)
                    + ". Location and ZIP mode are protected to prevent accidental re-downloads - use the Storage Wizard to move, switch ZIP/Folders, or convert safely.");
        } else {
            guardCard.setBackground(theme.getCardBg());
            guardCard.setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 8, 10));
            guardMessageArea.setForeground(theme.getTextMuted());
            guardMessageArea.setText("No card images found in this folder yet. You can change location or ZIP mode directly above, "
                    + "or use the Storage Wizard to link or copy an existing image collection.");
        }
        guardCard.revalidate();
        guardCard.repaint();
    }

    private static String describeProbeSummary(ImageStorageConfig.DiskProbeResult probe) {
        int folders = probe.getSetFoldersCount();
        int zips = probe.getSetZipArchivesCount();
        if (folders > 0 && zips > 0) {
            return zips + " ZIP archive(s) and " + folders + " set folder(s)";
        }
        if (zips > 0) {
            return zips + " ZIP archive(s)";
        }
        return folders + " set folder(s)";
    }

    private Path resolveEffectiveDirectory(boolean useDefault, String customPath) {
        if (!useDefault && customPath != null && !customPath.trim().isEmpty()) {
            try {
                return Paths.get(customPath.trim());
            } catch (Exception ignored) {
                return null;
            }
        }
        return defaultDirSupplier.get();
    }

    private Icon loadIconOrNull(String resourcePath) {
        if (resourcePath == null || resourcePath.isEmpty()) {
            return null;
        }
        URL url = getClass().getResource(resourcePath);
        return url != null ? new ImageIcon(url) : null;
    }
}
