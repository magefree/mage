package mage.client.util.gui;

import mage.client.ClientGuiTestBase;
import org.junit.Assert;
import org.junit.Test;

import javax.swing.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/**
 * Verifies JSplitPane function keys (F2-F12, notably F6/F8) stay cleared across LookAndFeel reloads.
 *
 * @author JayDi85
 */
public class GuiDisplayUtilSplitPaneKeyBindingsTest extends ClientGuiTestBase {

    private static void assertFunctionKeysCleared(JSplitPane splitPane) {
        InputMap ancestorMap = splitPane.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        for (int vk = KeyEvent.VK_F2; vk <= KeyEvent.VK_F12; ++vk) {
            KeyStroke ks = KeyStroke.getKeyStroke(vk, 0);
            Assert.assertNull(
                    "JSplitPane must not bind " + KeyEvent.getKeyText(vk),
                    ancestorMap.get(ks)
            );
        }

        // non-function split pane bindings remain intact
        Object homeAction = ancestorMap.get(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, 0));
        Object endAction = ancestorMap.get(KeyStroke.getKeyStroke(KeyEvent.VK_END, 0));
        Object ctrlTabAction = ancestorMap.get(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.CTRL_DOWN_MASK));
        Assert.assertEquals("selectMin", homeAction);
        Assert.assertEquals("selectMax", endAction);
        Assert.assertEquals("focusOutForward", ctrlTabAction);
        Assert.assertNotNull(splitPane.getActionMap().get(homeAction));
        Assert.assertNotNull(splitPane.getActionMap().get(endAction));
        Assert.assertNotNull(splitPane.getActionMap().get(ctrlTabAction));
    }

    @Test
    public void test_RefreshThemeSettings_RemovesFunctionKeysFromNewSplitPane() throws Exception {
        onSwing(() -> {
            GuiDisplayUtil.refreshThemeSettings();
            JSplitPane splitPane = new JSplitPane();
            assertFunctionKeysCleared(splitPane);
        });
    }

    @Test
    public void test_RefreshThemeSettings_KeepsFunctionKeysRemovedAfterLiveThemeReload() throws Exception {
        JSplitPane[] existingHolder = new JSplitPane[1];
        onSwing(() -> {
            GuiDisplayUtil.refreshThemeSettings();
            existingHolder[0] = new JSplitPane();
            assertFunctionKeysCleared(existingHolder[0]);
        });

        // Simulate Preferences Save or live theme switch recreating NimbusLookAndFeel
        onSwing(() -> {
            GuiDisplayUtil.refreshThemeSettings();
            SwingUtilities.updateComponentTreeUI(existingHolder[0]);
            assertFunctionKeysCleared(existingHolder[0]);

            JSplitPane newlyCreated = new JSplitPane();
            assertFunctionKeysCleared(newlyCreated);
        });
    }

    @Test
    public void test_RefreshThemeSettings_KeepsFunctionKeysRemovedWithExistingTitledBorder() throws Exception {
        JPanel[] titledPanelHolder = new JPanel[1];
        JSplitPane[] existingHolder = new JSplitPane[1];
        onSwing(() -> {
            GuiDisplayUtil.refreshThemeSettings();
            // TitledBorder installs a UIManager defaults listener that populates Nimbus compiledDefaults
            // during UIManager.setLookAndFeel(...); SplitPane key stripping must run before setLookAndFeel.
            JPanel panel = new JPanel();
            panel.setBorder(BorderFactory.createTitledBorder("Section"));
            titledPanelHolder[0] = panel;
            existingHolder[0] = new JSplitPane();
            assertFunctionKeysCleared(existingHolder[0]);
        });

        onSwing(() -> {
            Assert.assertNotNull(titledPanelHolder[0].getBorder());
            GuiDisplayUtil.refreshThemeSettings();
            SwingUtilities.updateComponentTreeUI(existingHolder[0]);
            assertFunctionKeysCleared(existingHolder[0]);

            JSplitPane newlyCreated = new JSplitPane();
            assertFunctionKeysCleared(newlyCreated);
        });
    }
}
