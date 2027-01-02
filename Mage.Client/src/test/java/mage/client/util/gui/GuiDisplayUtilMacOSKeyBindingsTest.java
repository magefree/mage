package mage.client.util.gui;

import mage.client.components.ColorPane;
import mage.client.components.MageEditorPane;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import javax.swing.*;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.JTextComponent;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.List;

/**
 * Verifies macOS keyboard shortcuts installed on top of NimbusLookAndFeel without affecting Windows or Linux.
 *
 * @author JayDi85
 */
public class GuiDisplayUtilMacOSKeyBindingsTest {

    private String originalOsName;

    @Before
    public void setUp() {
        originalOsName = System.getProperty("os.name");
    }

    @After
    public void tearDown() throws Exception {
        if (originalOsName == null) {
            System.clearProperty("os.name");
        } else {
            System.setProperty("os.name", originalOsName);
        }
        SwingUtilities.invokeAndWait(GuiDisplayUtil::refreshThemeSettings);
    }

    private static void refreshThemeAs(String osName) throws Exception {
        System.setProperty("os.name", osName);
        SwingUtilities.invokeAndWait(GuiDisplayUtil::refreshThemeSettings);
    }

    private static void assertActionBound(JComponent component, int condition, KeyStroke keyStroke, String expectedActionName) {
        Object actionKey = component.getInputMap(condition).get(keyStroke);
        Assert.assertEquals(
                component.getClass().getSimpleName() + " binding for " + keyStroke,
                expectedActionName,
                actionKey
        );
        Assert.assertNotNull(
                component.getClass().getSimpleName() + " missing Action for " + expectedActionName,
                component.getActionMap().get(actionKey)
        );
    }

    private static void assertUnbound(JComponent component, int condition, KeyStroke keyStroke) {
        Object actionKey = component.getInputMap(condition).get(keyStroke);
        Assert.assertNull(
                component.getClass().getSimpleName() + " must not bind " + keyStroke,
                actionKey
        );
    }

    private static void triggerKeyBinding(JComponent component, int condition, KeyStroke keyStroke) {
        Object actionKey = component.getInputMap(condition).get(keyStroke);
        Assert.assertNotNull(
                component.getClass().getSimpleName() + " missing binding for " + keyStroke,
                actionKey
        );
        Action action = component.getActionMap().get(actionKey);
        Assert.assertNotNull(
                component.getClass().getSimpleName() + " missing Action for " + actionKey,
                action
        );
        action.actionPerformed(new ActionEvent(component, ActionEvent.ACTION_PERFORMED, String.valueOf(actionKey)));
    }

    @Test
    public void test_WindowsAndLinux_NoMacOSShortcutsAdded() throws Exception {
        for (String osName : Arrays.asList("Windows 11", "Linux")) {
            refreshThemeAs(osName);
            SwingUtilities.invokeAndWait(() -> {
                List<JTextComponent> textComponents = Arrays.asList(
                        new JTextField(),
                        new JFormattedTextField(),
                        new JPasswordField(),
                        new JTextArea(),
                        new JTextPane(),
                        new JEditorPane(),
                        new MageEditorPane(),
                        new ColorPane()
                );

                for (JTextComponent component : textComponents) {
                    // existing Ctrl shortcuts remain intact
                    assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.copyAction);
                    assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.pasteAction);
                    assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.cutAction);
                    assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.selectAllAction);

                    // macOS Meta and Option shortcuts must NOT be added on Windows/Linux
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.META_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.ALT_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.ALT_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, InputEvent.ALT_DOWN_MASK));
                    assertUnbound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, InputEvent.ALT_DOWN_MASK));
                }

                JTable table = new JTable();
                assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copy");
                assertUnbound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK));
                assertUnbound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK));

                JList<String> list = new JList<>();
                assertActionBound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copy");
                assertUnbound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK));
                assertUnbound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK));

                JTree tree = new JTree();
                assertActionBound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copy");
                assertUnbound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK));
                assertUnbound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK));
            });
        }
    }

    @Test
    public void test_MacOS_TextComponents_ClipboardAndSelectAllCoexistWithCtrl() throws Exception {
        refreshThemeAs("Mac OS X");
        SwingUtilities.invokeAndWait(() -> {
            ColorPane chatPane = new ColorPane();
            chatPane.setEditable(false);
            chatPane.enableHyperlinksAndCardPopups();
            chatPane.setText("PlayerA casts Lightning Bolt");

            List<JTextComponent> textComponents = Arrays.asList(
                    new JTextField(),
                    new JFormattedTextField(),
                    new JPasswordField(),
                    new JTextArea(),
                    new JTextPane(),
                    new JEditorPane(),
                    new MageEditorPane(),
                    chatPane
            );

            for (JTextComponent component : textComponents) {
                // Command shortcuts added
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), DefaultEditorKit.copyAction);
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.META_DOWN_MASK), DefaultEditorKit.pasteAction);
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.META_DOWN_MASK), DefaultEditorKit.cutAction);
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), DefaultEditorKit.selectAllAction);

                // Control shortcuts preserved alongside Command
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.copyAction);
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.pasteAction);
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.cutAction);
                assertActionBound(component, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.selectAllAction);
            }

            // Verify real chat ColorPane responds to Command+A
            triggerKeyBinding(chatPane, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK));
            Assert.assertNotNull(chatPane.getSelectedText());
            Assert.assertTrue(chatPane.getSelectedText().contains("Lightning Bolt"));
        });
    }

    @Test
    public void test_MacOS_TextNavigationAndWordDeletion() throws Exception {
        refreshThemeAs("Mac OS X");
        SwingUtilities.invokeAndWait(() -> {
            // Single-line field: line navigation, word navigation, and word deletion
            JTextField field = new JTextField("alpha beta gamma");
            field.setSize(400, 40);
            field.doLayout();
            field.setCaretPosition(field.getText().length());

            // Option+Left moves to start of previous word
            triggerKeyBinding(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.ALT_DOWN_MASK));
            Assert.assertEquals("alpha beta ".length(), field.getCaretPosition());

            // Option+Backspace deletes previous word ("beta ")
            triggerKeyBinding(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, InputEvent.ALT_DOWN_MASK));
            Assert.assertEquals("alpha gamma", field.getText());

            // Command+Left jumps to line start
            triggerKeyBinding(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.META_DOWN_MASK));
            Assert.assertEquals(0, field.getCaretPosition());

            // Option+Delete deletes next word ("alpha ")
            triggerKeyBinding(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, InputEvent.ALT_DOWN_MASK));
            Assert.assertEquals("gamma", field.getText());

            // Shift+Command+Right selects to end of line
            triggerKeyBinding(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.SHIFT_DOWN_MASK | InputEvent.META_DOWN_MASK));
            Assert.assertEquals("gamma", field.getSelectedText());

            // Single-line field keeps keypad arrow bindings too
            assertActionBound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_LEFT, InputEvent.META_DOWN_MASK), DefaultEditorKit.beginLineAction);
            assertActionBound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_RIGHT, InputEvent.META_DOWN_MASK), DefaultEditorKit.endLineAction);
            assertActionBound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_LEFT, InputEvent.ALT_DOWN_MASK), DefaultEditorKit.previousWordAction);
            assertActionBound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_RIGHT, InputEvent.ALT_DOWN_MASK), DefaultEditorKit.nextWordAction);
            assertUnbound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.META_DOWN_MASK));
            assertUnbound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.META_DOWN_MASK));

            // Multiline text area: Command+Up/Down and Shift+Command+Up/Down document navigation
            JTextArea area = new JTextArea("line1\nline2\nline3");
            area.setSize(400, 200);
            area.doLayout();
            area.setCaretPosition("line1\nli".length());

            triggerKeyBinding(area, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.META_DOWN_MASK));
            Assert.assertEquals(0, area.getCaretPosition());

            triggerKeyBinding(area, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK | InputEvent.META_DOWN_MASK));
            Assert.assertEquals("line1\nline2\nline3", area.getSelectedText());

            // Multiline components also keep keypad up/down bindings
            for (JTextComponent multiline : Arrays.asList(area, new JTextPane(), new JEditorPane(), new ColorPane())) {
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.META_DOWN_MASK), DefaultEditorKit.beginAction);
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_UP, InputEvent.META_DOWN_MASK), DefaultEditorKit.beginAction);
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.META_DOWN_MASK), DefaultEditorKit.endAction);
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_DOWN, InputEvent.META_DOWN_MASK), DefaultEditorKit.endAction);
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK | InputEvent.META_DOWN_MASK), DefaultEditorKit.selectionBeginAction);
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_UP, InputEvent.SHIFT_DOWN_MASK | InputEvent.META_DOWN_MASK), DefaultEditorKit.selectionBeginAction);
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK | InputEvent.META_DOWN_MASK), DefaultEditorKit.selectionEndAction);
                assertActionBound(multiline, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_KP_DOWN, InputEvent.SHIFT_DOWN_MASK | InputEvent.META_DOWN_MASK), DefaultEditorKit.selectionEndAction);
            }
        });
    }

    @Test
    public void test_MacOS_PasswordField_AvoidsWordBoundaryNavigationAndDeletion() throws Exception {
        refreshThemeAs("Mac OS X");
        SwingUtilities.invokeAndWait(() -> {
            JPasswordField passwordField = new JPasswordField("secret pass");
            passwordField.setSize(400, 40);
            passwordField.doLayout();
            passwordField.setCaretPosition(passwordField.getPassword().length);

            assertActionBound(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.META_DOWN_MASK), DefaultEditorKit.beginLineAction);
            assertActionBound(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.META_DOWN_MASK), DefaultEditorKit.endLineAction);
            assertActionBound(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.ALT_DOWN_MASK), DefaultEditorKit.beginLineAction);
            assertActionBound(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.ALT_DOWN_MASK), DefaultEditorKit.endLineAction);
            assertUnbound(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, InputEvent.ALT_DOWN_MASK));
            assertUnbound(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, InputEvent.ALT_DOWN_MASK));

            // Option+Left jumps to line start instead of revealing word boundary
            triggerKeyBinding(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.ALT_DOWN_MASK));
            Assert.assertEquals(0, passwordField.getCaretPosition());
        });
    }

    @Test
    public void test_MacOS_TablesListsTrees_ClipboardAndSelectAllCoexistWithCtrl() throws Exception {
        refreshThemeAs("Mac OS X");
        SwingUtilities.invokeAndWait(() -> {
            JTable table = new JTable(new Object[][]{{"Row1"}, {"Row2"}}, new Object[]{"Col"});
            assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), "copy");
            assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.META_DOWN_MASK), "paste");
            assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.META_DOWN_MASK), "cut");
            assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), "selectAll");
            assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copy");
            assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), "selectAll");

            triggerKeyBinding(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK));
            Assert.assertEquals(2, table.getSelectedRowCount());

            JList<String> list = new JList<>(new String[]{"One", "Two", "Three"});
            assertActionBound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), "copy");
            assertActionBound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.META_DOWN_MASK), "paste");
            assertActionBound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.META_DOWN_MASK), "cut");
            assertActionBound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), "selectAll");
            assertActionBound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copy");

            triggerKeyBinding(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK));
            Assert.assertEquals(3, list.getSelectedIndices().length);

            JTree tree = new JTree();
            assertActionBound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), "copy");
            assertActionBound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.META_DOWN_MASK), "paste");
            assertActionBound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.META_DOWN_MASK), "cut");
            assertActionBound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), "selectAll");
            assertActionBound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copy");
        });
    }

    @Test
    public void test_MacOS_ShortcutsSurviveThemeRefresh() throws Exception {
        refreshThemeAs("Mac OS X");
        ColorPane[] paneHolder = new ColorPane[1];
        SwingUtilities.invokeAndWait(() -> paneHolder[0] = new ColorPane());

        // Simulate a live theme change in preferences
        refreshThemeAs("Mac OS X");
        SwingUtilities.invokeAndWait(() -> {
            SwingUtilities.updateComponentTreeUI(paneHolder[0]);
            assertActionBound(paneHolder[0], JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), DefaultEditorKit.copyAction);
            assertActionBound(paneHolder[0], JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.copyAction);

            JTextField newField = new JTextField();
            assertActionBound(newField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.META_DOWN_MASK), DefaultEditorKit.pasteAction);
            assertActionBound(newField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK), DefaultEditorKit.pasteAction);
        });
    }

    @Test
    public void test_MacOS_ShortcutsSurviveThemeRefreshWithExistingTitledBorder() throws Exception {
        refreshThemeAs("Linux");
        JPanel[] titledPanelHolder = new JPanel[1];
        ColorPane[] paneHolder = new ColorPane[1];
        SwingUtilities.invokeAndWait(() -> {
            // TitledBorder installs a UIManager defaults listener that populates Nimbus compiledDefaults
            // during UIManager.setLookAndFeel(...); keybindings must be applied before setLookAndFeel.
            JPanel panel = new JPanel();
            panel.setBorder(BorderFactory.createTitledBorder("Section"));
            titledPanelHolder[0] = panel;
            paneHolder[0] = new ColorPane();
        });

        refreshThemeAs("Mac OS X");
        SwingUtilities.invokeAndWait(() -> {
            Assert.assertNotNull(titledPanelHolder[0].getBorder());
            SwingUtilities.updateComponentTreeUI(paneHolder[0]);
            assertActionBound(paneHolder[0], JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), DefaultEditorKit.copyAction);

            JTextField field = new JTextField();
            assertActionBound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), DefaultEditorKit.copyAction);
            assertActionBound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.ALT_DOWN_MASK), DefaultEditorKit.previousWordAction);

            JPasswordField passwordField = new JPasswordField();
            assertActionBound(passwordField, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.META_DOWN_MASK), DefaultEditorKit.beginLineAction);

            JTable table = new JTable();
            assertActionBound(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), "copy");
            JList<String> list = new JList<>();
            assertActionBound(list, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), "selectAll");
            JTree tree = new JTree();
            assertActionBound(tree, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK), "copy");
        });

        // Switching back to Linux must still leave macOS shortcuts unbound
        refreshThemeAs("Linux");
        SwingUtilities.invokeAndWait(() -> {
            JTextField field = new JTextField();
            assertUnbound(field, JComponent.WHEN_FOCUSED, KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.META_DOWN_MASK));
        });
    }
}
