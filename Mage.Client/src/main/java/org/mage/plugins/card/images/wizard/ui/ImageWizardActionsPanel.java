package org.mage.plugins.card.images.wizard.ui;

import mage.client.themes.ThemeStyle;
import org.mage.plugins.card.images.wizard.actions.ImageWizardAction;
import org.mage.plugins.card.images.wizard.actions.ImageWizardActionEvaluation;
import org.mage.plugins.card.images.wizard.actions.ImageWizardActionRegistry;
import org.mage.plugins.card.images.wizard.actions.ImageWizardSection;
import org.mage.plugins.card.images.wizard.diag.ImageCollectionSnapshot;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Images: Step 1 panel dynamically rendering modular ImageWizardAction cards grouped by section
 * <p>
 * Layout:
 * - iterates ImageWizardActionRegistry.evaluateVisibleBySection() with zero hardcoded card panels
 * - Normal mode hides inapplicable/disabled cards, Expert tasks, and [Configure manually >]
 * - Expert mode reveals all sections, shows ineligible cards grayed-out with their exact reasons,
 *   and reveals [Configure manually >]
 *
 * @author JayDi85
 */
public final class ImageWizardActionsPanel extends JPanel {

    private final ThemeStyle theme;
    private final ImageWizardActionRegistry registry;
    private final Consumer<ImageWizardAction> onActionChosen;
    private final Consumer<Boolean> onExpertModeChanged;
    private final Runnable onConfigureManually;
    private final Runnable onClose;

    private final JPanel sectionsContainer;
    private final JCheckBox expertModeCheckBox;
    private final JButton configureManuallyButton;
    private final JButton closeButton;

    private Map<String, ImageWizardActionEvaluation> lastEvaluationsByActionId = Collections.emptyMap();
    private ImageCollectionSnapshot currentSnapshot;
    private ImageDiagnosticsReport currentQuickReport;
    private boolean busy;

    public ImageWizardActionsPanel(ThemeStyle theme,
                                   ImageWizardActionRegistry registry,
                                   Consumer<ImageWizardAction> onActionChosen,
                                   Consumer<Boolean> onExpertModeChanged,
                                   Runnable onConfigureManually,
                                   Runnable onClose) {
        super(new BorderLayout(0, theme.scale(8)));
        this.theme = theme;
        this.registry = registry;
        this.onActionChosen = onActionChosen;
        this.onExpertModeChanged = onExpertModeChanged;
        this.onConfigureManually = onConfigureManually;
        this.onClose = onClose;

        setOpaque(false);

        this.sectionsContainer = new JPanel();
        this.sectionsContainer.setOpaque(false);
        this.sectionsContainer.setLayout(new BoxLayout(sectionsContainer, BoxLayout.Y_AXIS));

        JPanel scrollWrapper = new ThemeStyle.WidthTrackingPanel(new BorderLayout());
        scrollWrapper.setOpaque(true);
        scrollWrapper.setBackground(theme.getPanelBg());
        scrollWrapper.add(sectionsContainer, BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(
                scrollWrapper,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setViewportBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(true);
        scrollPane.setBackground(theme.getPanelBg());
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(theme.getPanelBg());
        scrollPane.getVerticalScrollBar().setUnitIncrement(theme.scale(16));

        // Footer bar: [ ] Expert mode on left; [Configure manually >] (Expert only) + [Close] on right
        JPanel footer = new JPanel(new BorderLayout(theme.scale(8), 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(theme.scale(4), 0, 0, 0));

        this.expertModeCheckBox = new JCheckBox("Expert mode (show all storage options and disabled tasks)");
        this.expertModeCheckBox.setFont(theme.baseFont());
        this.expertModeCheckBox.setOpaque(false);
        this.expertModeCheckBox.setForeground(theme.getTextPrimary());
        this.expertModeCheckBox.addActionListener(e -> {
            boolean expert = expertModeCheckBox.isSelected();
            rebuildCards();
            if (this.onExpertModeChanged != null) {
                this.onExpertModeChanged.accept(expert);
            }
        });

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, theme.scale(8), 0));
        rightButtons.setOpaque(false);

        this.configureManuallyButton = new JButton("Configure manually >");
        this.configureManuallyButton.setFont(theme.baseFont());
        this.configureManuallyButton.setVisible(false);
        this.configureManuallyButton.setToolTipText("Jump straight to Final Review with all local storage settings unlocked");
        this.configureManuallyButton.addActionListener(e -> {
            if (this.onConfigureManually != null) {
                this.onConfigureManually.run();
            }
        });

        this.closeButton = new JButton("Close");
        this.closeButton.setFont(theme.baseFont());
        this.closeButton.addActionListener(e -> {
            if (this.onClose != null) {
                this.onClose.run();
            }
        });

        rightButtons.add(configureManuallyButton);
        rightButtons.add(closeButton);

        footer.add(expertModeCheckBox, BorderLayout.WEST);
        footer.add(rightButtons, BorderLayout.EAST);

        add(scrollPane, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public boolean isExpertMode() {
        return expertModeCheckBox.isSelected();
    }

    public void setExpertMode(boolean expertMode) {
        if (expertModeCheckBox.isSelected() != expertMode) {
            expertModeCheckBox.setSelected(expertMode);
        }
        rebuildCards();
    }

    public JCheckBox getExpertModeCheckBox() {
        return expertModeCheckBox;
    }

    public JButton getConfigureManuallyButton() {
        return configureManuallyButton;
    }

    public Map<String, ImageWizardActionEvaluation> getVisibleEvaluationsByActionId() {
        return lastEvaluationsByActionId;
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        expertModeCheckBox.setEnabled(!busy);
        configureManuallyButton.setEnabled(!busy);
        closeButton.setEnabled(!busy);
    }

    public void updateState(ImageCollectionSnapshot snapshot, ImageDiagnosticsReport quickReport) {
        this.currentSnapshot = snapshot;
        this.currentQuickReport = quickReport;
        rebuildCards();
    }

    private void rebuildCards() {
        sectionsContainer.removeAll();
        boolean expertMode = expertModeCheckBox.isSelected();
        configureManuallyButton.setVisible(expertMode && currentSnapshot != null);

        if (currentSnapshot == null) {
            JLabel loading = new JLabel("Inspecting image collection...");
            loading.setFont(theme.baseFont());
            loading.setForeground(theme.getTextMuted());
            loading.setBorder(BorderFactory.createEmptyBorder(theme.scale(16), theme.scale(6), theme.scale(16), theme.scale(6)));
            sectionsContainer.add(loading);
            lastEvaluationsByActionId = Collections.emptyMap();
            revalidate();
            repaint();
            return;
        }

        Map<ImageWizardSection, List<ImageWizardActionRegistry.EvaluatedAction>> grouped =
                registry.evaluateVisibleBySection(currentSnapshot, currentQuickReport, expertMode);

        Map<String, ImageWizardActionEvaluation> visibleMap = new LinkedHashMap<>();
        boolean firstSection = true;
        for (Map.Entry<ImageWizardSection, List<ImageWizardActionRegistry.EvaluatedAction>> entry : grouped.entrySet()) {
            List<ImageWizardActionRegistry.EvaluatedAction> items = entry.getValue();
            if (items == null || items.isEmpty()) {
                continue;
            }
            if (!firstSection) {
                sectionsContainer.add(Box.createVerticalStrut(theme.scale(10)));
            }
            firstSection = false;

            sectionsContainer.add(createSectionHeader(entry.getKey().getTitle()));
            sectionsContainer.add(Box.createVerticalStrut(theme.scale(6)));

            int cols = 2;
            int rows = (items.size() + 1) / 2;
            JPanel grid = new JPanel(new GridLayout(rows, cols, theme.scale(10), theme.scale(10)));
            grid.setOpaque(false);
            grid.setAlignmentX(LEFT_ALIGNMENT);

            for (ImageWizardActionRegistry.EvaluatedAction evaluated : items) {
                visibleMap.put(evaluated.getAction().getId(), evaluated.getEvaluation());
                grid.add(createActionCard(evaluated.getAction(), evaluated.getEvaluation()));
            }
            if (items.size() % 2 != 0) {
                JPanel spacer = new JPanel();
                spacer.setOpaque(false);
                grid.add(spacer);
            }
            sectionsContainer.add(grid);
        }

        lastEvaluationsByActionId = Collections.unmodifiableMap(visibleMap);
        revalidate();
        repaint();
    }

    private JPanel createSectionHeader(String title) {
        JPanel header = new JPanel(new GridBagLayout());
        header.setOpaque(false);
        header.setAlignmentX(LEFT_ALIGNMENT);

        JLabel label = new JLabel(title);
        label.setFont(theme.sectionTitleFont());
        label.setForeground(theme.getTextPrimary());

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(0, 0, 0, theme.scale(8));
        header.add(label, gc);

        gc.gridx = 1;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, 0, 0, 0);
        header.add(new JSeparator(), gc);

        return header;
    }

    private JPanel createActionCard(ImageWizardAction action, ImageWizardActionEvaluation eval) {
        ImageWizardActionEvaluation.State state = eval.getState();
        final Color baseBg;
        final Color baseBorder;
        final int borderThickness;
        final Color titleFg;
        final Color subtitleFg;

        if (state == ImageWizardActionEvaluation.State.RECOMMENDED) {
            baseBg = theme.getInfoBg();
            baseBorder = theme.getInfoBorder();
            borderThickness = 2;
            titleFg = theme.getInfoText();
            subtitleFg = theme.getTextPrimary();
        } else if (state == ImageWizardActionEvaluation.State.WARNING) {
            baseBg = theme.getWarnBg();
            baseBorder = theme.getWarnBorder();
            borderThickness = 2;
            titleFg = theme.getWarnText();
            subtitleFg = theme.getTextPrimary();
        } else if (state == ImageWizardActionEvaluation.State.DISABLED) {
            baseBg = theme.getCardDisabledBg();
            baseBorder = theme.getCardBorder();
            borderThickness = 1;
            titleFg = theme.getTextMuted();
            subtitleFg = theme.getTextMuted();
        } else {
            baseBg = theme.getCardBg();
            baseBorder = theme.getCardBorder();
            borderThickness = 1;
            titleFg = theme.getTextPrimary();
            subtitleFg = theme.getTextMuted();
        }

        JPanel card = new JPanel(new BorderLayout(theme.scale(4), theme.scale(6)));
        card.setOpaque(true);
        card.setBackground(baseBg);
        card.setBorder(theme.createCardBorder(baseBorder, borderThickness, 10, 12));
        card.setName("wizard-card-" + action.getId());

        JPanel topRow = new JPanel(new BorderLayout(theme.scale(6), 0));
        topRow.setOpaque(false);

        JLabel titleLabel = new JLabel(eval.getTitle());
        titleLabel.setFont(theme.boldFont());
        titleLabel.setForeground(titleFg);
        topRow.add(titleLabel, BorderLayout.CENTER);

        if (!eval.getBadgeText().isEmpty()) {
            Color pillBg = state == ImageWizardActionEvaluation.State.WARNING ? theme.getWarnBorder() : theme.getInfoBorder();
            Color pillFg = Color.WHITE;
            topRow.add(theme.createPillBadge(eval.getBadgeText(), pillBg, pillBg, pillFg), BorderLayout.EAST);
        } else if (action.isExpertOnly() && state != ImageWizardActionEvaluation.State.DISABLED) {
            topRow.add(theme.createPillBadge("Expert", theme.getCardDisabledBg(), theme.getCardBorder(), theme.getTextMuted()),
                    BorderLayout.EAST);
        } else if (state == ImageWizardActionEvaluation.State.DISABLED) {
            topRow.add(theme.createPillBadge("Unavailable", theme.getCardDisabledBg(), theme.getCardBorder(), theme.getTextMuted()),
                    BorderLayout.EAST);
        }

        JTextArea subtitleArea = theme.createWrappingTextArea(eval.getSubtitle(), theme.smallFont(), subtitleFg, null);
        subtitleArea.setRows(2);

        card.add(topRow, BorderLayout.NORTH);
        card.add(subtitleArea, BorderLayout.CENTER);

        JTextArea reasonArea = null;
        if (state == ImageWizardActionEvaluation.State.DISABLED && !eval.getDisabledReason().isEmpty()) {
            reasonArea = theme.createWrappingTextArea("Reason: " + eval.getDisabledReason(), theme.smallBoldFont(), theme.getTextMuted(), null);
            card.add(reasonArea, BorderLayout.SOUTH);
        }

        if (eval.isClickable()) {
            Cursor hand = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
            card.setCursor(hand);
            subtitleArea.setCursor(hand);
            MouseAdapter hoverAndClick = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    card.setBackground(theme.getCardHoverBg());
                    card.setBorder(theme.createCardBorder(theme.getCardSelectedBorder(), 2, 10, 12));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    card.setBackground(baseBg);
                    card.setBorder(theme.createCardBorder(baseBorder, borderThickness, 10, 12));
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!busy && onActionChosen != null) {
                        onActionChosen.accept(action);
                    }
                }
            };
            card.addMouseListener(hoverAndClick);
            subtitleArea.addMouseListener(hoverAndClick);
            titleLabel.addMouseListener(hoverAndClick);
        }

        return card;
    }
}
