package org.mage.plugins.card.images.wizard.ui;

import mage.client.dialog.PreferencesDialog;
import mage.client.themes.ThemeType;
import mage.client.util.GUISizeHelper;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Painter;
import javax.swing.Scrollable;
import javax.swing.UIDefaults;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Images: adaptive luminance-aware color palette and font helpers for ImagesStorageWizardDialog
 * <p>
 * Derives readable card, badge, warning, error, and status colors from the active XMage ThemeType
 * (Default, Carbon Fiber, Island, Coffee, and other dark/light themes) and scales typography via GUISizeHelper.
 *
 * @author JayDi85
 */
public final class ImageWizardTheme {

    private final boolean dark;
    private final Color panelBg;
    private final Color cardBg;
    private final Color cardHoverBg;
    private final Color cardDisabledBg;
    private final Color cardBorder;
    private final Color cardSelectedBorder;
    private final Color textPrimary;
    private final Color textMuted;
    private final Color warnBg;
    private final Color warnBorder;
    private final Color warnText;
    private final Color errorBg;
    private final Color errorBorder;
    private final Color errorText;
    private final Color okBg;
    private final Color okBorder;
    private final Color okText;
    private final Color infoBg;
    private final Color infoBorder;
    private final Color infoText;

    private ImageWizardTheme(ThemeType theme) {
        ThemeType effective = theme != null ? theme : ThemeType.DEFAULT;
        Color ctrl = effective.getControl() != null ? effective.getControl() : new Color(214, 217, 223);
        Color primaryText = effective.getTextColor() != null ? effective.getTextColor() : Color.BLACK;
        Color lightBg = effective.getNimbusLightBackground() != null ? effective.getNimbusLightBackground() : Color.WHITE;

        double lum = (0.299 * ctrl.getRed() + 0.587 * ctrl.getGreen() + 0.114 * ctrl.getBlue()) / 255.0;
        this.dark = lum < 0.5;
        this.panelBg = ctrl;
        this.textPrimary = primaryText;

        if (dark) {
            this.cardBg = shift(ctrl, 14);
            this.cardHoverBg = blend(shift(ctrl, 22), new Color(64, 130, 210), 0.25f);
            this.cardDisabledBg = shift(ctrl, 4);
            this.cardBorder = shift(ctrl, 36);
            this.cardSelectedBorder = new Color(96, 165, 250);
            this.textMuted = blend(primaryText, ctrl, 0.38f);
            this.warnBg = new Color(74, 52, 18);
            this.warnBorder = new Color(217, 154, 38);
            this.warnText = new Color(253, 224, 138);
            this.errorBg = new Color(82, 28, 30);
            this.errorBorder = new Color(224, 86, 86);
            this.errorText = new Color(255, 196, 196);
            this.okBg = new Color(22, 62, 38);
            this.okBorder = new Color(52, 168, 98);
            this.okText = new Color(156, 238, 185);
            this.infoBg = new Color(24, 48, 76);
            this.infoBorder = new Color(82, 148, 220);
            this.infoText = new Color(180, 218, 255);
        } else {
            this.cardBg = blend(lightBg, ctrl, 0.18f);
            this.cardHoverBg = blend(lightBg, new Color(51, 98, 160), 0.14f);
            this.cardDisabledBg = blend(ctrl, lightBg, 0.25f);
            this.cardBorder = blend(ctrl, Color.BLACK, 0.22f);
            this.cardSelectedBorder = new Color(41, 98, 168);
            this.textMuted = blend(primaryText, ctrl, 0.42f);
            this.warnBg = new Color(255, 245, 214);
            this.warnBorder = new Color(214, 148, 24);
            this.warnText = new Color(122, 74, 0);
            this.errorBg = new Color(254, 232, 232);
            this.errorBorder = new Color(204, 58, 58);
            this.errorText = new Color(138, 24, 24);
            this.okBg = new Color(224, 246, 232);
            this.okBorder = new Color(48, 148, 86);
            this.okText = new Color(20, 94, 48);
            this.infoBg = new Color(228, 240, 252);
            this.infoBorder = new Color(64, 122, 188);
            this.infoText = new Color(24, 68, 120);
        }
    }

    public static ImageWizardTheme fromCurrentTheme() {
        ThemeType current = null;
        try {
            current = PreferencesDialog.getCurrentTheme();
        } catch (Throwable ignored) {
            // fallback in isolated unit tests
        }
        return new ImageWizardTheme(current);
    }

    public static ImageWizardTheme fromTheme(ThemeType theme) {
        return new ImageWizardTheme(theme);
    }

    public boolean isDark() {
        return dark;
    }

    public Color getPanelBg() {
        return panelBg;
    }

    public Color getCardBg() {
        return cardBg;
    }

    public Color getCardHoverBg() {
        return cardHoverBg;
    }

    public Color getCardDisabledBg() {
        return cardDisabledBg;
    }

    public Color getCardBorder() {
        return cardBorder;
    }

    public Color getCardSelectedBorder() {
        return cardSelectedBorder;
    }

    public Color getTextPrimary() {
        return textPrimary;
    }

    public Color getTextMuted() {
        return textMuted;
    }

    public Color getWarnBg() {
        return warnBg;
    }

    public Color getWarnBorder() {
        return warnBorder;
    }

    public Color getWarnText() {
        return warnText;
    }

    public Color getErrorBg() {
        return errorBg;
    }

    public Color getErrorBorder() {
        return errorBorder;
    }

    public Color getErrorText() {
        return errorText;
    }

    public Color getOkBg() {
        return okBg;
    }

    public Color getOkBorder() {
        return okBorder;
    }

    public Color getOkText() {
        return okText;
    }

    public Color getInfoBg() {
        return infoBg;
    }

    public Color getInfoBorder() {
        return infoBorder;
    }

    public Color getInfoText() {
        return infoText;
    }

    public Font baseFont() {
        Font f = GUISizeHelper.dialogFont;
        return f != null ? f : new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    }

    public Font boldFont() {
        return baseFont().deriveFont(Font.BOLD);
    }

    public Font smallFont() {
        Font f = baseFont();
        return f.deriveFont(Math.max(10f, f.getSize2D() - 1.5f));
    }

    public Font smallBoldFont() {
        return smallFont().deriveFont(Font.BOLD);
    }

    public Font sectionTitleFont() {
        Font f = baseFont();
        return f.deriveFont(Font.BOLD, f.getSize2D() + 1.0f);
    }

    public int scale(int px) {
        return GUISizeHelper.dialogGuiScaleSize(px);
    }

    public Border createCardBorder(Color borderColor, int thickness, int padV, int padH) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, Math.max(1, thickness)),
                BorderFactory.createEmptyBorder(scale(padV), scale(padH), scale(padV), scale(padH))
        );
    }

    public JLabel createPillBadge(String text, Color bg, Color border, Color fg) {
        JLabel badge = new JLabel(text);
        badge.setOpaque(true);
        badge.setBackground(bg);
        badge.setForeground(fg);
        badge.setFont(smallBoldFont());
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1),
                BorderFactory.createEmptyBorder(scale(1), scale(6), scale(1), scale(6))
        ));
        return badge;
    }

    public JTextArea createWrappingTextArea(String text, Font font, Color fg, Color bg) {
        JTextArea area = new JTextArea(text == null ? "" : text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font != null ? font : baseFont());
        area.setForeground(fg != null ? fg : textPrimary);
        UIDefaults nimbusOverrides = new UIDefaults();
        if (bg != null) {
            area.setOpaque(true);
            area.setBackground(bg);
            nimbusOverrides.put("TextArea[Enabled].backgroundPainter", (Painter<JComponent>) (g, c, w, h) -> {
                if (c.isOpaque() && c.getBackground() != null) {
                    g.setColor(c.getBackground());
                    g.fillRect(0, 0, w, h);
                }
            });
        } else {
            area.setOpaque(false);
            area.setBackground(new Color(0, 0, 0, 0));
            nimbusOverrides.put("TextArea[Enabled].backgroundPainter", (Painter<JComponent>) (g, c, w, h) -> {
                // Keep transparent under Nimbus Look & Feel
            });
        }
        area.putClientProperty("Nimbus.Overrides", nimbusOverrides);
        area.putClientProperty("Nimbus.Overrides.InheritDefaults", Boolean.TRUE);
        area.setBorder(BorderFactory.createEmptyBorder());
        return area;
    }

    public JTextArea createBannerArea(String text, Color bg, Color border, Color fg, Font font) {
        JTextArea area = createWrappingTextArea(text, font, fg, bg);
        area.setBorder(createCardBorder(border, 1, 7, 10));
        return area;
    }

    /**
     * Images: JPanel implementing Scrollable to lock width to JScrollPane viewport (no horizontal overflow)
     */
    public static final class WidthTrackingPanel extends JPanel implements Scrollable {
        public WidthTrackingPanel() {
            super();
        }

        public WidthTrackingPanel(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    public String formatRowTooltipHtml(String headerLine, List<String> bodyLines) {
        return formatRowTooltipHtml(smallFont(), 88, headerLine, bodyLines);
    }

    public static String formatRowTooltipHtml(Font font, int maxCharsPerLine, String headerLine, List<String> bodyLines) {
        int fontSize = font != null ? font.getSize() : 12;
        StringBuilder html = new StringBuilder();
        html.append("<html><div style=\"font-size: ").append(fontSize).append("pt;\">");
        boolean hasContent = false;
        if (headerLine != null && !headerLine.isEmpty()) {
            html.append("<b>").append(escapeHtml(headerLine)).append("</b>");
            hasContent = true;
        }
        if (bodyLines != null) {
            for (String rawLine : bodyLines) {
                if (rawLine == null) {
                    continue;
                }
                if (rawLine.isEmpty()) {
                    if (hasContent) {
                        html.append("<br>");
                    }
                    continue;
                }
                for (String wrapped : wrapLine(rawLine, maxCharsPerLine)) {
                    if (hasContent) {
                        html.append("<br>");
                    }
                    html.append(escapeHtml(wrapped));
                    hasContent = true;
                }
            }
        }
        if (!hasContent) {
            return null;
        }
        html.append("</div></html>");
        return html.toString();
    }

    private static List<String> wrapLine(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        int limit = Math.max(20, maxChars);
        String[] paragraphs = text.split("\n", -1);
        for (String paragraph : paragraphs) {
            String remaining = paragraph;
            while (remaining.length() > limit) {
                int splitAt = remaining.lastIndexOf(' ', limit);
                if (splitAt <= 0) {
                    // No space before limit (e.g. long filesystem path): keep intact on one line
                    break;
                }
                lines.add(remaining.substring(0, splitAt).trim());
                remaining = remaining.substring(splitAt + 1).trim();
            }
            if (!remaining.isEmpty()) {
                lines.add(remaining);
            }
        }
        return lines;
    }

    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static Color shift(Color c, int delta) {
        return new Color(
                clamp(c.getRed() + delta),
                clamp(c.getGreen() + delta),
                clamp(c.getBlue() + delta)
        );
    }

    private static Color blend(Color a, Color b, float weightB) {
        float w = Math.max(0f, Math.min(1f, weightB));
        float inv = 1f - w;
        return new Color(
                clamp(Math.round(a.getRed() * inv + b.getRed() * w)),
                clamp(Math.round(a.getGreen() * inv + b.getGreen() * w)),
                clamp(Math.round(a.getBlue() * inv + b.getBlue() * w))
        );
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
