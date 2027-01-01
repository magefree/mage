package mage.client.themes;

import mage.client.ClientGuiTestBase;
import mage.client.dialog.PreferencesDialog;
import mage.client.util.GUISizeHelper;
import mage.client.util.gui.GuiDisplayUtil;
import mage.client.util.gui.UserListUiHelper;
import org.junit.Assert;
import org.junit.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;

/**
 * Tests shared ThemeType and ThemeStyle dark-surface detection, color math,
 * semantic palettes, Nimbus popup menu styling, and live GUI size scaling.
 *
 * @author JayDi85
 */
public class ThemeStyleTest extends ClientGuiTestBase {

    @Test
    public void test_ThemeTypeAndSurfaceDarkDetection() {
        Assert.assertFalse(ThemeStyle.isDarkSurface(null));
        Assert.assertTrue(ThemeStyle.isDarkSurface(Color.BLACK));
        Assert.assertFalse(ThemeStyle.isDarkSurface(Color.WHITE));
        Assert.assertTrue(ThemeStyle.isDarkSurface(new Color(49, 51, 56)));
        Assert.assertFalse(ThemeStyle.isDarkSurface(new Color(214, 217, 223)));

        for (ThemeType type : ThemeType.values()) {
            boolean expectedDark = type == ThemeType.CARBON_FIBER;
            Assert.assertEquals("Unexpected isDark() for " + type, expectedDark, type.isDark());
            Assert.assertEquals("Unexpected isDarkTableSurface() for " + type, expectedDark, type.isDarkTableSurface());
        }
    }

    @Test
    public void test_ColorMathAndHtmlEscaping() {
        Assert.assertEquals(new Color(128, 128, 128), ThemeStyle.blend(Color.BLACK, Color.WHITE, 0.5f));
        Assert.assertEquals(Color.BLACK, ThemeStyle.blend(Color.BLACK, Color.WHITE, -1.0f));
        Assert.assertEquals(Color.WHITE, ThemeStyle.blend(Color.BLACK, Color.WHITE, 2.0f));
        Assert.assertEquals(Color.RED, ThemeStyle.blend(Color.RED, null, 0.5f));
        Assert.assertEquals(Color.BLUE, ThemeStyle.blend(null, Color.BLUE, 0.5f));

        Assert.assertEquals(new Color(255, 20, 10), ThemeStyle.shift(new Color(250, 10, 0), 10));
        Assert.assertEquals(new Color(0, 5, 240), ThemeStyle.shift(new Color(5, 15, 250), -10));

        Assert.assertEquals("", ThemeStyle.escapeHtml(null));
        Assert.assertEquals("A &amp; &lt;B&gt;", ThemeStyle.escapeHtml("A & <B>"));
    }

    @Test
    public void test_SemanticPalettesMaintainContrastAcrossLightAndDarkThemes() {
        ThemeStyle light = ThemeStyle.fromTheme(ThemeType.DEFAULT);
        Assert.assertFalse(light.isDark());
        Assert.assertFalse(ThemeStyle.isDarkSurface(light.getOkBg()));
        Assert.assertTrue(ThemeStyle.isDarkSurface(light.getOkText()));
        Assert.assertFalse(ThemeStyle.isDarkSurface(light.getWarnBg()));
        Assert.assertTrue(ThemeStyle.isDarkSurface(light.getWarnText()));
        Assert.assertFalse(ThemeStyle.isDarkSurface(light.getErrorBg()));
        Assert.assertTrue(ThemeStyle.isDarkSurface(light.getErrorText()));
        Assert.assertFalse(ThemeStyle.isDarkSurface(light.getInfoBg()));
        Assert.assertTrue(ThemeStyle.isDarkSurface(light.getInfoText()));

        ThemeStyle dark = ThemeStyle.fromTheme(ThemeType.CARBON_FIBER);
        Assert.assertTrue(dark.isDark());
        Assert.assertTrue(ThemeStyle.isDarkSurface(dark.getOkBg()));
        Assert.assertFalse(ThemeStyle.isDarkSurface(dark.getOkText()));
        Assert.assertTrue(ThemeStyle.isDarkSurface(dark.getWarnBg()));
        Assert.assertFalse(ThemeStyle.isDarkSurface(dark.getWarnText()));
        Assert.assertTrue(ThemeStyle.isDarkSurface(dark.getErrorBg()));
        Assert.assertFalse(ThemeStyle.isDarkSurface(dark.getErrorText()));
        Assert.assertTrue(ThemeStyle.isDarkSurface(dark.getInfoBg()));
        Assert.assertFalse(ThemeStyle.isDarkSurface(dark.getInfoText()));

        // Shared row highlight palette matches UserListUiHelper constants
        Assert.assertEquals(ThemeStyle.LIGHT_ROW_POSITIVE_BG, UserListUiHelper.LIGHT_FRIEND_BG);
        Assert.assertEquals(ThemeStyle.LIGHT_ROW_NEGATIVE_BG, UserListUiHelper.LIGHT_IGNORED_BG);
        Assert.assertEquals(ThemeStyle.LIGHT_ROW_MIXED_BG, UserListUiHelper.LIGHT_MIXED_BG);
        Assert.assertEquals(ThemeStyle.DARK_ROW_POSITIVE_BG, UserListUiHelper.DARK_FRIEND_BG);
        Assert.assertEquals(ThemeStyle.DARK_ROW_NEGATIVE_BG, UserListUiHelper.DARK_IGNORED_BG);
        Assert.assertEquals(ThemeStyle.DARK_ROW_MIXED_BG, UserListUiHelper.DARK_MIXED_BG);

        // Mixed highlight colors stay distinct from positive and negative palettes with readable contrast
        Assert.assertNotEquals(ThemeStyle.LIGHT_ROW_POSITIVE_BG, ThemeStyle.LIGHT_ROW_MIXED_BG);
        Assert.assertNotEquals(ThemeStyle.LIGHT_ROW_NEGATIVE_BG, ThemeStyle.LIGHT_ROW_MIXED_BG);
        Assert.assertNotEquals(ThemeStyle.DARK_ROW_POSITIVE_BG, ThemeStyle.DARK_ROW_MIXED_BG);
        Assert.assertNotEquals(ThemeStyle.DARK_ROW_NEGATIVE_BG, ThemeStyle.DARK_ROW_MIXED_BG);
        Assert.assertFalse(ThemeStyle.isDarkSurface(ThemeStyle.LIGHT_ROW_MIXED_BG));
        Assert.assertTrue(ThemeStyle.isDarkSurface(ThemeStyle.DARK_ROW_MIXED_BG));
        Assert.assertFalse(ThemeStyle.isDarkSurface(ThemeStyle.DARK_ROW_MIXED_FG));

        Assert.assertNull(ThemeStyle.getRowHighlightBackground(null, false, false, Color.BLUE));
        Assert.assertNull(ThemeStyle.getRowHighlightForeground(null, true, false, Color.BLACK));
        Color lightMixedSelected = ThemeStyle.getRowHighlightBackground(
                ThemeStyle.RowHighlightType.MIXED, false, true, new Color(57, 105, 138));
        Assert.assertNotEquals(ThemeStyle.LIGHT_ROW_MIXED_BG, lightMixedSelected);
        Assert.assertEquals(
                ThemeStyle.isDarkSurface(lightMixedSelected) ? Color.WHITE : Color.BLACK,
                ThemeStyle.getRowHighlightForeground(ThemeStyle.RowHighlightType.MIXED, false, true, lightMixedSelected)
        );
        Color darkMixedSelected = ThemeStyle.getRowHighlightBackground(
                ThemeStyle.RowHighlightType.MIXED, true, true, new Color(57, 105, 138));
        Assert.assertNotEquals(ThemeStyle.DARK_ROW_MIXED_BG, darkMixedSelected);
        Assert.assertEquals(
                ThemeStyle.isDarkSurface(darkMixedSelected) ? Color.WHITE : Color.BLACK,
                ThemeStyle.getRowHighlightForeground(ThemeStyle.RowHighlightType.MIXED, true, true, darkMixedSelected)
        );
    }

    @Test
    public void test_ApplyPopupMenuTheme_UpdatesLightAndDarkThemesIncludingSubmenus() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPopupMenu menu = new JPopupMenu();
            JMenuItem disabledHeader = new JMenuItem("Header");
            disabledHeader.setEnabled(false);
            JMenuItem enabledItem = new JMenuItem("Download used cards");
            JMenu subMenu = new JMenu("More");
            JMenuItem subItem = new JMenuItem("Sub action");
            subMenu.add(subItem);
            menu.add(disabledHeader);
            menu.add(enabledItem);
            menu.add(subMenu);

            // Switch to Carbon Fiber dark theme -> enabled root and submenu items become bright
            PreferencesDialog.setCurrentTheme(ThemeType.CARBON_FIBER);
            GuiDisplayUtil.refreshThemeSettings();
            ThemeStyle.applyPopupMenuTheme(menu);
            Assert.assertFalse("Carbon Fiber menu item must use bright foreground",
                    ThemeStyle.isDarkSurface(enabledItem.getForeground()));
            Assert.assertFalse("Carbon Fiber submenu must use bright foreground",
                    ThemeStyle.isDarkSurface(subMenu.getForeground()));
            Assert.assertFalse("Carbon Fiber submenu item must use bright foreground",
                    ThemeStyle.isDarkSurface(subItem.getForeground()));

            // Switch back to Default light theme -> enabled items restore dark readable foreground
            PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
            GuiDisplayUtil.refreshThemeSettings();
            ThemeStyle.applyPopupMenuTheme(menu);
            Assert.assertTrue("Default light theme menu item must restore dark foreground",
                    ThemeStyle.isDarkSurface(enabledItem.getForeground()));
            Assert.assertTrue("Default light theme submenu item must restore dark foreground",
                    ThemeStyle.isDarkSurface(subItem.getForeground()));
        });
    }

    @Test
    public void test_LiveGuiSizeRecursive_ScalesUpAndRestoresWithoutDrift() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GUISizeHelper.dialogFont = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
            GUISizeHelper.dialogGuiScale = 1.0f;
            ThemeStyle style = ThemeStyle.fromTheme(ThemeType.DEFAULT);

            JPanel panel = new JPanel();
            JLabel title = new JLabel("Section");
            title.setFont(style.sectionTitleFont());
            JButton btn = new JButton("Action");
            btn.setFont(style.smallBoldFont());
            panel.add(title);
            panel.add(btn);

            float title14 = title.getFont().getSize2D();
            float btn14 = btn.getFont().getSize2D();

            GUISizeHelper.dialogFont = new Font(Font.SANS_SERIF, Font.PLAIN, 20);
            GUISizeHelper.dialogGuiScale = 20.0f / 14.0f;
            style.applyGuiSizeRecursive(panel);
            Assert.assertEquals(title14 + 6.0f, title.getFont().getSize2D(), 0.01f);
            Assert.assertEquals(btn14 + 6.0f, btn.getFont().getSize2D(), 0.01f);

            GUISizeHelper.dialogFont = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
            GUISizeHelper.dialogGuiScale = 1.0f;
            style.applyGuiSizeRecursive(panel);
            Assert.assertEquals(title14, title.getFont().getSize2D(), 0.01f);
            Assert.assertEquals(btn14, btn.getFont().getSize2D(), 0.01f);
        });
    }
}
