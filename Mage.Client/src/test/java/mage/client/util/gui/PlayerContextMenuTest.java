package mage.client.util.gui;

import mage.client.dialog.PreferencesDialog;
import mage.client.preference.MagePreferences;
import mage.client.themes.ThemeType;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.IgnoreList;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Component;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * @author JayDi85
 */
public class PlayerContextMenuTest {

    private static final String TEST_SERVER = "test.contextmenu.xx";
    private static final String SELF_USER = "SelfPlayer";

    private ThemeType savedTheme;

    @Before
    public void setUp() throws Exception {
        savedTheme = PreferencesDialog.getCurrentTheme();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        GUISizeHelper.calculateGUISizes();
    }

    @After
    public void tearDown() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        if (savedTheme != null) {
            PreferencesDialog.setCurrentTheme(savedTheme);
        }
    }

    @Test
    public void test_SinglePlayerMenuToggleActionsAndNoWhisperItem() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel host = new JPanel();
            AtomicInteger localChanged = new AtomicInteger();
            AtomicInteger manageOpened = new AtomicInteger();

            // 1. Neutral player -> Add to Friends, Add to Ignore, Manage Lists (never private message / whisper)
            JPopupMenu neutralMenu = UserListUiHelper.createPlayerContextMenu(
                    host, TEST_SERVER, SELF_USER, "Alice", localChanged::incrementAndGet, manageOpened::incrementAndGet);
            assertNotNull(neutralMenu);
            assertNoWhisperOrMessageItems(neutralMenu);

            JMenuItem header = firstMenuItem(neutralMenu);
            assertEquals("Alice", header.getText());
            assertFalse(header.isEnabled());

            JMenuItem addFriend = findMenuItem(neutralMenu, "Add to Friends");
            assertNotNull(addFriend);
            assertNotNull(findMenuItem(neutralMenu, "Add to Ignore"));
            assertNull(findMenuItem(neutralMenu, "Remove from Friends"));
            assertNull(findMenuItem(neutralMenu, "Remove from Ignore"));

            // Click Add to Friends -> updates FriendsList and fires local callback
            addFriend.doClick();
            assertTrue(FriendsList.isFriend(TEST_SERVER, "Alice"));
            assertEquals(1, localChanged.get());

            // 2. Friend player -> header shows (Friend), offers Remove from Friends + Add to Ignore
            JPopupMenu friendMenu = UserListUiHelper.createPlayerContextMenu(
                    host, TEST_SERVER, SELF_USER, "Alice", localChanged::incrementAndGet, manageOpened::incrementAndGet);
            assertEquals("Alice (Friend)", firstMenuItem(friendMenu).getText());
            assertNotNull(findMenuItem(friendMenu, "Remove from Friends"));
            JMenuItem addIgnore = findMenuItem(friendMenu, "Add to Ignore");
            assertNotNull(addIgnore);

            // Click Add to Ignore -> Ignored takes precedence over Friend in header, both Remove actions available
            addIgnore.doClick();
            assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "Alice"));
            assertEquals(2, localChanged.get());

            JPopupMenu dualMenu = UserListUiHelper.createPlayerContextMenu(
                    host, TEST_SERVER, SELF_USER, "Alice", localChanged::incrementAndGet, manageOpened::incrementAndGet);
            assertEquals("Alice (Ignored)", firstMenuItem(dualMenu).getText());
            JMenuItem removeFriend = findMenuItem(dualMenu, "Remove from Friends");
            JMenuItem removeIgnore = findMenuItem(dualMenu, "Remove from Ignore");
            assertNotNull(removeFriend);
            assertNotNull(removeIgnore);

            // Click both Remove actions -> returns cleanly to neutral
            removeFriend.doClick();
            removeIgnore.doClick();
            assertFalse(FriendsList.isFriend(TEST_SERVER, "Alice"));
            assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, "Alice"));
            assertEquals(4, localChanged.get());

            // Click Manage Friends & Ignore Lists... -> invokes openManageListsAction
            JMenuItem manage = findMenuItem(dualMenu, "Manage Friends & Ignore Lists...");
            assertNotNull(manage);
            manage.doClick();
            assertEquals(1, manageOpened.get());
        });
    }

    @Test
    public void test_SelfAndDisconnectedMenus() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel host = new JPanel();
            AtomicInteger manageOpened = new AtomicInteger();

            // Self player -> (You) header and Manage Lists only, never Add/Ignore self
            JPopupMenu selfMenu = UserListUiHelper.createPlayerContextMenu(
                    host, TEST_SERVER, SELF_USER, SELF_USER, null, manageOpened::incrementAndGet);
            assertNotNull(selfMenu);
            assertEquals(SELF_USER + " (You)", firstMenuItem(selfMenu).getText());
            assertNull(findMenuItem(selfMenu, "Add to Friends"));
            assertNull(findMenuItem(selfMenu, "Add to Ignore"));
            assertNull(findMenuItem(selfMenu, "Remove from Friends"));
            assertNull(findMenuItem(selfMenu, "Remove from Ignore"));
            JMenuItem manage = findMenuItem(selfMenu, "Manage Friends & Ignore Lists...");
            assertNotNull(manage);
            manage.doClick();
            assertEquals(1, manageOpened.get());

            // Negative cases: disconnected (null/empty server) or empty username -> no menu
            assertNull(UserListUiHelper.createPlayerContextMenu(host, null, SELF_USER, "Alice", null, null));
            assertNull(UserListUiHelper.createPlayerContextMenu(host, "", SELF_USER, "Alice", null, null));
            assertNull(UserListUiHelper.createPlayerContextMenu(host, TEST_SERVER, SELF_USER, "", null, null));
            assertNull(UserListUiHelper.createPlayerContextMenu(host, TEST_SERVER, SELF_USER, null, null, null));
        });
    }

    @Test
    public void test_MultiPlayerGroupMenuUsesFlatForOneOtherAndSubmenusForMultiple() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Collections.singletonList("DragonMaster"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Collections.singletonList("SaltLord"));

        SwingUtilities.invokeAndWait(() -> {
            JPanel host = new JPanel();
            AtomicInteger localChanged = new AtomicInteger();

            // 1. Table with Self + 1 other player -> flat menu directly for that player
            JPopupMenu flat = UserListUiHelper.createPlayersGroupContextMenu(
                    host, TEST_SERVER, SELF_USER,
                    Arrays.asList(SELF_USER, "DragonMaster"),
                    localChanged::incrementAndGet, null);
            assertNotNull(flat);
            assertEquals("DragonMaster (Friend)", firstMenuItem(flat).getText());
            assertNotNull(findMenuItem(flat, "Remove from Friends"));

            // 2. Table with Self + multiple other players -> Table Players header + per-player submenus
            JPopupMenu grouped = UserListUiHelper.createPlayersGroupContextMenu(
                    host, TEST_SERVER, SELF_USER,
                    Arrays.asList(SELF_USER, "DragonMaster", "SaltLord", "NeutralUser"),
                    localChanged::incrementAndGet, null);
            assertNotNull(grouped);
            assertNoWhisperOrMessageItems(grouped);
            assertEquals("Table Players", firstMenuItem(grouped).getText());

            JMenu friendSub = findSubMenu(grouped, "DragonMaster (Friend)");
            JMenu ignoredSub = findSubMenu(grouped, "SaltLord (Ignored)");
            JMenu neutralSub = findSubMenu(grouped, "NeutralUser");
            assertNotNull(friendSub);
            assertNotNull(ignoredSub);
            assertNotNull(neutralSub);
            assertNull("Self must not appear as a submenu target", findSubMenu(grouped, SELF_USER));

            // Click Remove from Friends inside submenu -> updates list
            JMenuItem subRemove = findMenuItem(friendSub.getPopupMenu(), "Remove from Friends");
            assertNotNull(subRemove);
            subRemove.doClick();
            assertFalse(FriendsList.isFriend(TEST_SERVER, "DragonMaster"));
            assertEquals(1, localChanged.get());

            // 3. Table with only Self -> self menu (no Add/Ignore)
            JPopupMenu onlySelf = UserListUiHelper.createPlayersGroupContextMenu(
                    host, TEST_SERVER, SELF_USER,
                    Collections.singletonList(SELF_USER), null, null);
            assertNotNull(onlySelf);
            assertEquals(SELF_USER + " (You)", firstMenuItem(onlySelf).getText());
            assertNull(findMenuItem(onlySelf, "Add to Friends"));
        });
    }

    @Test
    public void test_DarkThemeMenuUsesReadableLightForeground() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Collections.singletonList("DragonMaster"));
        SwingUtilities.invokeAndWait(() -> {
            PreferencesDialog.setCurrentTheme(ThemeType.CARBON_FIBER);
            GuiDisplayUtil.refreshThemeSettings();

            JPanel host = new JPanel();
            JPopupMenu grouped = UserListUiHelper.createPlayersGroupContextMenu(
                    host, TEST_SERVER, SELF_USER,
                    Arrays.asList("DragonMaster", "NeutralUser"), null, null);
            assertNotNull(grouped);
            assertEnabledMenuItemsHaveLightForeground(grouped);
        });
    }

    private static void assertEnabledMenuItemsHaveLightForeground(JPopupMenu menu) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenuItem && c.isEnabled()) {
                Color fg = c.getForeground();
                assertNotNull(fg);
                assertFalse("Carbon Fiber enabled menu item must have bright foreground: " + ((JMenuItem) c).getText(),
                        UserListUiHelper.isDarkSurface(fg));
                if (c instanceof JMenu) {
                    assertEnabledMenuItemsHaveLightForeground(((JMenu) c).getPopupMenu());
                }
            }
        }
    }

    private static void assertNoWhisperOrMessageItems(JPopupMenu menu) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenuItem) {
                String lower = ((JMenuItem) c).getText().toLowerCase(Locale.ROOT);
                assertFalse("Context menu must not expose whisper action: " + lower, lower.contains("whisper"));
                assertFalse("Context menu must not expose private message action: " + lower, lower.contains("message"));
                if (c instanceof JMenu) {
                    assertNoWhisperOrMessageItems(((JMenu) c).getPopupMenu());
                }
            }
        }
    }

    private static JMenuItem firstMenuItem(JPopupMenu menu) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenuItem) {
                return (JMenuItem) c;
            }
        }
        return null;
    }

    private static JMenuItem findMenuItem(JPopupMenu menu, String text) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenuItem && !(c instanceof JMenu) && text.equals(((JMenuItem) c).getText())) {
                return (JMenuItem) c;
            }
        }
        return null;
    }

    private static JMenu findSubMenu(JPopupMenu menu, String text) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenu && text.equals(((JMenu) c).getText())) {
                return (JMenu) c;
            }
        }
        return null;
    }
}
