package mage.client.themes;

import mage.client.dialog.PreferencesDialog;
import mage.client.util.GUISizeHelper;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.Painter;
import javax.swing.Scrollable;
import javax.swing.UIDefaults;
import javax.swing.border.Border;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared client theme helper providing luminance-aware dark/light detection, color math,
 * semantic status and table-row highlight palettes, Nimbus dark-theme workarounds,
 * HTML tooltip escaping, and Hi-DPI / live GUI-size Swing helpers derived from ThemeType.
 *
 * @author JayDi85
 */
public final class ThemeStyle {

    public enum RowHighlightType {
        POSITIVE,
        NEGATIVE,
        MIXED
    }

    private static final String CLIENT_PROP_FONT_DELTA = "xmage.theme.fontDelta";
    private static final String CLIENT_PROP_LAST_BASE_FONT_SIZE = "xmage.theme.lastBaseFontSize";

    // Semantic table-row highlight colors (light surfaces, softer than open-seats badge #9CF092)
    public static final Color LIGHT_ROW_POSITIVE_BG = new Color(210, 244, 204);
    public static final Color LIGHT_ROW_NEGATIVE_BG = new Color(252, 210, 210);
    public static final Color LIGHT_ROW_MIXED_BG = new Color(230, 210, 248);
    public static final Color LIGHT_ROW_POSITIVE_SELECTED_TINT = new Color(102, 198, 108);
    public static final Color LIGHT_ROW_NEGATIVE_SELECTED_TINT = new Color(224, 96, 102);
    public static final Color LIGHT_ROW_MIXED_SELECTED_TINT = new Color(162, 110, 214);

    // Semantic table-row highlight colors (dark surfaces such as Carbon Fiber and dark translucent panels)
    public static final Color DARK_ROW_POSITIVE_BG = new Color(38, 96, 50);
    public static final Color DARK_ROW_NEGATIVE_BG = new Color(122, 42, 44);
    public static final Color DARK_ROW_MIXED_BG = new Color(92, 54, 126);
    public static final Color DARK_ROW_POSITIVE_SELECTED_TINT = new Color(56, 140, 72);
    public static final Color DARK_ROW_NEGATIVE_SELECTED_TINT = new Color(168, 58, 60);
    public static final Color DARK_ROW_MIXED_SELECTED_TINT = new Color(132, 78, 178);
    public static final Color DARK_ROW_POSITIVE_FG = new Color(240, 248, 240);
    public static final Color DARK_ROW_NEGATIVE_FG = new Color(252, 240, 240);
    public static final Color DARK_ROW_MIXED_FG = new Color(246, 240, 252);

    private final boolean dark;
    private final float initialBaseFontSize;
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

    private ThemeStyle(ThemeType theme) {
        ThemeType effective = theme != null ? theme : ThemeType.DEFAULT;
        Color ctrl = effective.getControl() != null ? effective.getControl() : new Color(214, 217, 223);
        Color primaryText = effective.getTextColor() != null ? effective.getTextColor() : Color.BLACK;
        Color lightBg = effective.getNimbusLightBackground() != null ? effective.getNimbusLightBackground() : Color.WHITE;

        this.dark = isDarkSurface(ctrl);
        this.initialBaseFontSize = baseFont().getSize2D();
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

    public static ThemeStyle fromCurrentTheme() {
        return fromTheme(resolveCurrentTheme());
    }

    public static ThemeStyle fromTheme(ThemeType theme) {
        return new ThemeStyle(theme);
    }

    public static ThemeType resolveCurrentTheme() {
        try {
            ThemeType current = PreferencesDialog.getCurrentTheme();
            return current != null ? current : ThemeType.DEFAULT;
        } catch (Throwable ignored) {
            return ThemeType.DEFAULT;
        }
    }

    /**
     * Check whether a surface color is dark using Rec. 601 perceived luminance.
     */
    public static boolean isDarkSurface(Color color) {
        if (color == null) {
            return false;
        }
        double luminance = 0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue();
        return luminance < 128.0;
    }

    public static boolean isCurrentThemeDark() {
        return resolveCurrentTheme().isDark();
    }

    public static boolean isCurrentThemeDarkTableSurface() {
        return resolveCurrentTheme().isDarkTableSurface();
    }

    /**
     * Compute a readable background color for a highlighted semantic table row
     * (positive/green, negative/red, or mixed/purple), blending smoothly with
     * the table's selection background when selected.
     */
    public static Color getRowHighlightBackground(RowHighlightType type,
                                                  boolean darkSurface,
                                                  boolean isSelected,
                                                  Color selectionBackground) {
        if (type == null) {
            return null;
        }
        Color base;
        Color tint;
        switch (type) {
            case POSITIVE:
                base = darkSurface ? DARK_ROW_POSITIVE_BG : LIGHT_ROW_POSITIVE_BG;
                tint = darkSurface ? DARK_ROW_POSITIVE_SELECTED_TINT : LIGHT_ROW_POSITIVE_SELECTED_TINT;
                break;
            case NEGATIVE:
                base = darkSurface ? DARK_ROW_NEGATIVE_BG : LIGHT_ROW_NEGATIVE_BG;
                tint = darkSurface ? DARK_ROW_NEGATIVE_SELECTED_TINT : LIGHT_ROW_NEGATIVE_SELECTED_TINT;
                break;
            case MIXED:
                base = darkSurface ? DARK_ROW_MIXED_BG : LIGHT_ROW_MIXED_BG;
                tint = darkSurface ? DARK_ROW_MIXED_SELECTED_TINT : LIGHT_ROW_MIXED_SELECTED_TINT;
                break;
            default:
                return null;
        }
        if (!isSelected) {
            return base;
        }
        if (selectionBackground == null) {
            return tint;
        }
        return blend(selectionBackground, tint, 0.50f);
    }

    /**
     * Compute a readable foreground color paired with getRowHighlightBackground(...).
     */
    public static Color getRowHighlightForeground(RowHighlightType type,
                                                  boolean darkSurface,
                                                  boolean isSelected,
                                                  Color highlightBackground) {
        if (type == null) {
            return null;
        }
        if (isSelected && highlightBackground != null) {
            return isDarkSurface(highlightBackground) ? Color.WHITE : Color.BLACK;
        }
        if (darkSurface) {
            switch (type) {
                case POSITIVE:
                    return DARK_ROW_POSITIVE_FG;
                case NEGATIVE:
                    return DARK_ROW_NEGATIVE_FG;
                case MIXED:
                    return DARK_ROW_MIXED_FG;
                default:
                    return null;
            }
        }
        return Color.BLACK;
    }

    /**
     * Apply the active theme's readable text foreground to enabled items inside a JPopupMenu and its submenus.
     * Works around Nimbus hardcoding MenuItem[Enabled].textForeground to dark charcoal even on Carbon Fiber.
     */
    public static void applyPopupMenuTheme(JPopupMenu menu) {
        if (menu == null) {
            return;
        }
        ThemeType theme = resolveCurrentTheme();
        Color textColor = theme.getTextColor();
        if (textColor == null) {
            return;
        }
        applyMenuTextForeground(menu, textColor);
    }

    private static void applyMenuTextForeground(JPopupMenu menu, Color textColor) {
        for (Component comp : menu.getComponents()) {
            if (comp instanceof JMenuItem && comp.isEnabled()) {
                comp.setForeground(textColor);
                if (comp instanceof JMenu) {
                    applyMenuTextForeground(((JMenu) comp).getPopupMenu(), textColor);
                }
            }
        }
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

    /**
     * Compute a dialog dimension scaled by GUISizeHelper and clamped cleanly to the parent desktop bounds when available.
     */
    public Dimension computeScaledDialogSize(Dimension baseSize, Component dialog) {
        Dimension scaled = GUISizeHelper.dialogGuiScaleSize(baseSize);
        Container parent = dialog != null ? dialog.getParent() : null;
        if (parent != null && parent.getWidth() > 100 && parent.getHeight() > 100) {
            int maxW = Math.max(320, parent.getWidth() - 32);
            int maxH = Math.max(240, parent.getHeight() - 32);
            return new Dimension(Math.min(scaled.width, maxW), Math.min(scaled.height, maxH));
        }
        return scaled;
    }

    /**
     * Set scaled min/preferred/max widths on a JTable column safely regardless of scaling direction.
     */
    public void setScaledColumnWidths(TableColumn col, int minPx, int prefPx, int maxPx) {
        col.setMinWidth(0);
        col.setMaxWidth(Integer.MAX_VALUE);
        if (minPx > 0) {
            col.setMinWidth(scale(minPx));
        }
        if (maxPx > 0) {
            col.setMaxWidth(scale(maxPx));
        }
        col.setPreferredWidth(scale(prefPx));
    }

    /**
     * Record the current base dialog font size on a secondary container root (such as a pop-out memo dialog)
     * created after this style was instantiated, so future live GUI size changes scale it accurately.
     */
    public void markGuiSizeRoot(JComponent root) {
        if (root != null) {
            root.putClientProperty(CLIENT_PROP_LAST_BASE_FONT_SIZE, baseFont().getSize2D());
        }
    }

    /**
     * Recursively update fonts (preserving each component's exact relative size offset from dialogFont)
     * and JTable row/header heights when GUI Size settings change live.
     */
    public void applyGuiSizeRecursive(Component root) {
        if (root == null) {
            return;
        }
        float previousBaseSize = this.initialBaseFontSize;
        if (root instanceof JComponent) {
            Float stored = (Float) ((JComponent) root).getClientProperty(CLIENT_PROP_LAST_BASE_FONT_SIZE);
            if (stored != null) {
                previousBaseSize = stored;
            }
        }
        float newBaseSize = baseFont().getSize2D();
        updateComponentFontsRecursive(root, previousBaseSize, newBaseSize);
        if (root instanceof JComponent) {
            ((JComponent) root).putClientProperty(CLIENT_PROP_LAST_BASE_FONT_SIZE, newBaseSize);
        }
        root.revalidate();
        root.repaint();
    }

    private void updateComponentFontsRecursive(Component component, float previousBaseSize, float newBaseSize) {
        if (component instanceof JComponent) {
            JComponent jc = (JComponent) component;
            if (jc instanceof JTable) {
                JTable table = (JTable) jc;
                Font tableFont = smallFont();
                table.setFont(tableFont);
                table.setRowHeight(Math.max(scale(24), tableFont.getSize() + scale(10)));
                JTableHeader header = table.getTableHeader();
                if (header != null) {
                    Font headerFont = smallBoldFont();
                    header.setFont(headerFont);
                    header.setPreferredSize(new Dimension(0, Math.max(scale(26), headerFont.getSize() + scale(10))));
                }
            } else if (jc instanceof JTableHeader) {
                Font headerFont = smallBoldFont();
                jc.setFont(headerFont);
                jc.setPreferredSize(new Dimension(0, Math.max(scale(26), headerFont.getSize() + scale(10))));
            } else {
                Font current = jc.getFont();
                if (current != null) {
                    Float delta = (Float) jc.getClientProperty(CLIENT_PROP_FONT_DELTA);
                    if (delta == null) {
                        delta = current.getSize2D() - previousBaseSize;
                        jc.putClientProperty(CLIENT_PROP_FONT_DELTA, delta);
                    }
                    float targetSize = Math.max(9f, newBaseSize + delta);
                    jc.setFont(current.deriveFont(targetSize));
                }
            }
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                updateComponentFontsRecursive(child, previousBaseSize, newBaseSize);
            }
        }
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
     * JPanel implementing Scrollable to lock width to JScrollPane viewport (no horizontal overflow).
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

    public static Color shift(Color c, int delta) {
        if (c == null) {
            return Color.BLACK;
        }
        return new Color(
                clamp(c.getRed() + delta),
                clamp(c.getGreen() + delta),
                clamp(c.getBlue() + delta)
        );
    }

    public static Color blend(Color a, Color b, float weightB) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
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
