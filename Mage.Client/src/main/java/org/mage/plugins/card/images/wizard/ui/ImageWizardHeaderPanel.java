package org.mage.plugins.card.images.wizard.ui;

import mage.client.themes.ThemeStyle;
import org.mage.plugins.card.images.storage.ImageStorageScanResult;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/**
 * Images: top [Current image collection] summary strip shared across ImagesStorageWizardDialog steps
 * <p>
 * Displays:
 * - active folder path (plus Legacy tag when still pinned to plugins/images)
 * - storage type, format policy, image counts, total size, and free disk space
 * - quick health status badge (Healthy / Warnings / Errors / Scanning)
 * - [Change folder...] button to switch directly to another existing collection via Final Screen
 *
 * @author JayDi85
 */
public final class ImageWizardHeaderPanel extends JPanel {

    private final ThemeStyle theme;
    private final JLabel titleLabel;
    private final JLabel pathLabel;
    private final JLabel statsLabel;
    private final JLabel statusBadge;
    private final JButton changeFolderButton;

    public ImageWizardHeaderPanel(ThemeStyle theme, Runnable onChangeFolder) {
        super(new BorderLayout(theme.scale(10), theme.scale(4)));
        this.theme = theme;
        setOpaque(true);
        setBackground(theme.getCardBg());
        setBorder(theme.createCardBorder(theme.getCardBorder(), 1, 8, 12));

        JPanel leftPanel = new JPanel();
        leftPanel.setOpaque(false);
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, theme.scale(6), 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(LEFT_ALIGNMENT);

        this.titleLabel = new JLabel("Current image collection");
        this.titleLabel.setFont(theme.boldFont());
        this.titleLabel.setForeground(theme.getTextPrimary());
        titleRow.add(titleLabel);

        this.statusBadge = theme.createPillBadge("Scanning...", theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText());
        titleRow.add(statusBadge);

        this.pathLabel = new JLabel("Loading...");
        this.pathLabel.setFont(theme.baseFont());
        this.pathLabel.setForeground(theme.getTextPrimary());
        this.pathLabel.setAlignmentX(LEFT_ALIGNMENT);

        this.statsLabel = new JLabel(" ");
        this.statsLabel.setFont(theme.smallFont());
        this.statsLabel.setForeground(theme.getTextMuted());
        this.statsLabel.setAlignmentX(LEFT_ALIGNMENT);

        leftPanel.add(titleRow);
        leftPanel.add(Box.createVerticalStrut(theme.scale(3)));
        leftPanel.add(pathLabel);
        leftPanel.add(Box.createVerticalStrut(theme.scale(2)));
        leftPanel.add(statsLabel);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightPanel.setOpaque(false);
        this.changeFolderButton = new JButton("Change folder...");
        this.changeFolderButton.setFont(theme.baseFont());
        this.changeFolderButton.setToolTipText("Pick another existing image collection folder and preview switching");
        this.changeFolderButton.addActionListener(e -> {
            if (onChangeFolder != null) {
                onChangeFolder.run();
            }
        });
        rightPanel.add(changeFolderButton);

        add(leftPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
    }

    public JButton getChangeFolderButton() {
        return changeFolderButton;
    }

    public String getPathSummaryText() {
        return pathLabel.getText();
    }

    public String getStatusBadgeText() {
        return statusBadge.getText();
    }

    public void setChangeFolderEnabled(boolean enabled) {
        changeFolderButton.setEnabled(enabled);
    }

    public void setLoadingState() {
        pathLabel.setText("Inspecting current image collection...");
        statsLabel.setText(" ");
        applyBadge("Scanning...", theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText());
    }

    public void updateState(ImageCollectionSnapshot snapshot, ImageDiagnosticsReport quickReport) {
        if (snapshot == null) {
            setLoadingState();
            return;
        }
        String legacyTag = snapshot.isLegacyLocation() ? "  [Legacy location]" : "";
        pathLabel.setText(snapshot.getRootPath().toString() + legacyTag);
        pathLabel.setToolTipText(snapshot.getRootPath().toString());

        ImageStorageScanResult scan = snapshot.getScanResult();
        String freeStr = snapshot.getUsableDiskSpaceBytes() >= 0L
                ? ImageCollectionUtilityFiles.formatBytes(snapshot.getUsableDiskSpaceBytes()) + " free"
                : "free space unknown";
        String totalSize = ImageCollectionUtilityFiles.formatBytes(snapshot.getTotalCollectionBytes());
        String countPart = scan.getTotalImageFiles() == 0
                ? "Empty (0 images)"
                : scan.getTotalImageFiles() + " images (" + totalSize + ")";

        statsLabel.setText("Storage: " + snapshot.getConfiguredStorageType().getDisplayName()
                + "  |  Format: " + snapshot.getConfiguredFormatPolicy().getCode().toUpperCase(java.util.Locale.ENGLISH)
                + "  |  " + countPart
                + "  |  Disk: " + freeStr);

        if (quickReport == null) {
            applyBadge("Checking...", theme.getInfoBg(), theme.getInfoBorder(), theme.getInfoText());
        } else if (quickReport.getErrorCount() > 0) {
            int e = quickReport.getErrorCount();
            int w = quickReport.getWarningCount();
            String msg = w > 0 ? (e + " error(s), " + w + " warning(s)") : (e + " error(s)");
            applyBadge(msg, theme.getErrorBg(), theme.getErrorBorder(), theme.getErrorText());
        } else if (quickReport.getWarningCount() > 0) {
            applyBadge(quickReport.getWarningCount() + " warning(s)", theme.getWarnBg(), theme.getWarnBorder(), theme.getWarnText());
        } else {
            applyBadge("Healthy", theme.getOkBg(), theme.getOkBorder(), theme.getOkText());
        }
    }

    private void applyBadge(String text, java.awt.Color bg, java.awt.Color border, java.awt.Color fg) {
        statusBadge.setText(text);
        statusBadge.setBackground(bg);
        statusBadge.setForeground(fg);
        statusBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1),
                BorderFactory.createEmptyBorder(theme.scale(1), theme.scale(6), theme.scale(1), theme.scale(6))
        ));
    }
}
