package mage.client.dialog;

import mage.client.ClientGuiTestBase;
import mage.client.preference.MagePreferences;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.IgnoreList;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.prefs.Preferences;

import static org.junit.Assert.*;

/**
 * @author JayDi85
 */
public class UserListsDialogTest extends ClientGuiTestBase {

    private static final String TEST_SERVER = "test.userlists.xx";

    @Before
    public void setUp() throws Exception {
        calculateGuiSizesOnSwing();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @After
    public void tearDown() throws Exception {
        drainSwing();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @Test
    public void test_ParseAndFormatUsernames() {
        Set<String> parsed = UserListsDialog.parseUsernames("  Alice  \r\n\n  Mr. Clean \nAlice\nalice\nALICE\n\t\nbob");
        // Exact duplicate "Alice" collapses, while distinct case spellings are all preserved as entered
        assertEquals(5, parsed.size());
        assertTrue(parsed.contains("Alice"));
        assertTrue(parsed.contains("alice"));
        assertTrue(parsed.contains("ALICE"));
        assertTrue(parsed.contains("Mr. Clean"));
        assertTrue(parsed.contains("bob"));

        String formatted = UserListsDialog.formatUsernamesForEditor(parsed);
        assertEquals("ALICE\nAlice\nalice\nbob\nMr. Clean", formatted);
    }

    @Test
    public void test_CountOnlineUsers() {
        assertEquals(2, UserListsDialog.countOnlineUsers(
                Arrays.asList("Alice", "Bob", "Charlie"),
                Arrays.asList("bob", "Other", "CHARLIE")
        ));
        // Multiple saved spellings of one nick do not double-count a single online user
        assertEquals(1, UserListsDialog.countOnlineUsers(
                Arrays.asList("Alice", "alice", "ALICE"),
                Collections.singletonList("Alice")
        ));
        assertEquals(0, UserListsDialog.countOnlineUsers(
                Arrays.asList("Alice", "Bob"),
                Collections.emptySet()
        ));
    }

    @Test
    public void test_ValidateUsernames() {
        assertTrue(UserListsDialog.validateUsernames("Friends list", Arrays.asList("Alice", "Bob"), 500).valid);

        UserListsDialog.ValidationResult tooBig = UserListsDialog.validateUsernames(
                "Ignore list", Arrays.asList("a", "b", "c"), 2
        );
        assertFalse(tooBig.valid);
        assertTrue(tooBig.errorMessage.contains("max 2"));

        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i < Preferences.MAX_KEY_LENGTH + 1; i++) {
            tooLong.append('x');
        }
        UserListsDialog.ValidationResult longName = UserListsDialog.validateUsernames(
                "Friends list", Collections.singletonList(tooLong.toString()), 500
        );
        assertFalse(longName.valid);
        assertEquals(tooLong.toString(), longName.invalidEntry);

        UserListsDialog.ValidationResult nulName = UserListsDialog.validateUsernames(
                "Friends list", Collections.singletonList("bad\0name"), 500
        );
        assertFalse(nulName.valid);
        assertEquals("bad\0name", nulName.invalidEntry);
    }

    @Test
    public void test_FindMatchCaseInsensitiveFirstNextAndWrapAround() {
        String text = "alice\nBob Smith\nDragonMaster\nBOBBY\n\u00c9lodie\nbobby\nDave";

        // Lowercase query matches TitleCase, UPPERCASE, and lowercase lines
        UserListsDialog.SearchMatch first = UserListsDialog.findMatch(text, "bob", 0);
        assertNotNull(first);
        assertEquals("Bob Smith", text.substring(first.lineStart, first.lineEnd));
        assertEquals(1, first.matchIndex);
        assertEquals(3, first.totalMatches);

        UserListsDialog.SearchMatch second = UserListsDialog.findMatch(text, "bob", first.lineEnd + 1);
        assertNotNull(second);
        assertEquals("BOBBY", text.substring(second.lineStart, second.lineEnd));
        assertEquals(2, second.matchIndex);
        assertEquals(3, second.totalMatches);

        UserListsDialog.SearchMatch third = UserListsDialog.findMatch(text, "bob", second.lineEnd + 1);
        assertNotNull(third);
        assertEquals("bobby", text.substring(third.lineStart, third.lineEnd));
        assertEquals(3, third.matchIndex);
        assertEquals(3, third.totalMatches);

        UserListsDialog.SearchMatch wrapped = UserListsDialog.findMatch(text, "bob", third.lineEnd + 1);
        assertNotNull(wrapped);
        assertEquals("Bob Smith", text.substring(wrapped.lineStart, wrapped.lineEnd));
        assertEquals(1, wrapped.matchIndex);

        // UPPERCASE query matches lowercase line
        UserListsDialog.SearchMatch upperQuery = UserListsDialog.findMatch(text, "ALICE", 0);
        assertNotNull(upperQuery);
        assertEquals("alice", text.substring(upperQuery.lineStart, upperQuery.lineEnd));
        assertEquals(1, upperQuery.totalMatches);

        // Mixed-case query matches MixedCase line
        UserListsDialog.SearchMatch mixedQuery = UserListsDialog.findMatch(text, "dRaGoN", 0);
        assertNotNull(mixedQuery);
        assertEquals("DragonMaster", text.substring(mixedQuery.lineStart, mixedQuery.lineEnd));

        // Unicode case-insensitive match
        UserListsDialog.SearchMatch unicodeQuery = UserListsDialog.findMatch(text, "\u00e9lodie", 0);
        assertNotNull(unicodeQuery);
        assertEquals("\u00c9lodie", text.substring(unicodeQuery.lineStart, unicodeQuery.lineEnd));

        assertNull(UserListsDialog.findMatch(text, "not_here", 0));
        assertNull(UserListsDialog.findMatch(text, "   ", 0));
    }

    @Test
    public void test_DialogTabCountsLiveUpdateSearchAndSave() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Charlie", "Alice", "Bob"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("Troll2", "Troll1"));

        SwingUtilities.invokeAndWait(() -> {
            UserListsDialog dialog = new UserListsDialog();
            dialog.loadLists(TEST_SERVER, Arrays.asList("Alice", "Stranger"));

            // Initial tab counts
            assertEquals("Friends (3, 1 online)", dialog.getTabbedPane().getTitleAt(UserListsDialog.TAB_FRIENDS));
            assertEquals("Ignore (2)", dialog.getTabbedPane().getTitleAt(UserListsDialog.TAB_IGNORE));
            assertEquals("Alice\nBob\nCharlie", dialog.getFriendsTextArea().getText());
            assertEquals("Troll1\nTroll2", dialog.getIgnoreTextArea().getText());
            assertFalse(dialog.hasUnsavedChanges());

            // Live online users update refreshes Friends tab online count
            dialog.updateOnlineUsers(Arrays.asList("Alice", "Bob", "Charlie"));
            assertEquals("Friends (3, 3 online)", dialog.getTabbedPane().getTitleAt(UserListsDialog.TAB_FRIENDS));

            // Case-insensitive search selects first matching line in Friends tab and moves caret
            dialog.selectTab(UserListsDialog.TAB_FRIENDS);
            dialog.getSearchField().setText("LI");
            assertEquals("Alice", dialog.getFriendsTextArea().getSelectedText());
            assertEquals("1 / 2", dialog.getSearchStatusLabel().getText());

            // Find next advances to Charlie
            dialog.getFindNextButton().doClick();
            assertEquals("Charlie", dialog.getFriendsTextArea().getSelectedText());
            assertEquals("2 / 2", dialog.getSearchStatusLabel().getText());

            // Switching to Ignore tab re-runs case-insensitive search on Ignore list
            dialog.getSearchField().setText("TROLL");
            dialog.selectTab(UserListsDialog.TAB_IGNORE);
            assertEquals("Troll1", dialog.getIgnoreTextArea().getSelectedText());
            assertEquals("1 / 2", dialog.getSearchStatusLabel().getText());

            // Live editing updates counts and dirty flag
            dialog.getFriendsTextArea().setText("Alice\nDave\n\nAlice\n");
            dialog.getIgnoreTextArea().setText("Troll3");
            assertTrue(dialog.hasUnsavedChanges());
            assertEquals("Friends (2, 1 online)", dialog.getTabbedPane().getTitleAt(UserListsDialog.TAB_FRIENDS));
            assertEquals("Ignore (1)", dialog.getTabbedPane().getTitleAt(UserListsDialog.TAB_IGNORE));

            // Save persists to Preferences and normalizes editor text
            dialog.getSaveButton().doClick();
            assertFalse(dialog.hasUnsavedChanges());
            assertEquals("Alice\nDave", dialog.getFriendsTextArea().getText());
            assertEquals("Troll3", dialog.getIgnoreTextArea().getText());
            assertEquals(2, FriendsList.getFriends(TEST_SERVER).size());
            assertTrue(FriendsList.isFriend(TEST_SERVER, "Alice"));
            assertTrue(FriendsList.isFriend(TEST_SERVER, "Dave"));
            assertFalse(FriendsList.isFriend(TEST_SERVER, "Bob"));
            assertEquals(1, IgnoreList.getIgnoredUsers(TEST_SERVER).size());
            assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "Troll3"));
            assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, "Troll1"));

            // GUI size scaling applies dialogFont across controls
            Font prevFont = GUISizeHelper.dialogFont;
            float prevScale = GUISizeHelper.dialogGuiScale;
            int prevScroll = GUISizeHelper.scrollBarSize;
            try {
                GUISizeHelper.dialogFont = new Font("Arial", Font.PLAIN, 22);
                GUISizeHelper.dialogGuiScale = 22 / 14.0f;
                GUISizeHelper.scrollBarSize = 20;
                dialog.changeGUISize();
                assertEquals(22, dialog.getTabbedPane().getFont().getSize());
                assertEquals(22, dialog.getFriendsTextArea().getFont().getSize());
                assertEquals(22, dialog.getIgnoreTextArea().getFont().getSize());
                assertEquals(22, dialog.getSearchField().getFont().getSize());
                assertEquals(22, dialog.getAddFromSearchButton().getFont().getSize());
            } finally {
                GUISizeHelper.dialogFont = prevFont;
                GUISizeHelper.dialogGuiScale = prevScale;
                GUISizeHelper.scrollBarSize = prevScroll;
            }
        });
    }

    @Test
    public void test_AddFromSearchWhenNotFoundAndAutoSortOnSave() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "Bob"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Collections.singletonList("Troll1"));

        SwingUtilities.invokeAndWait(() -> {
            UserListsDialog dialog = new UserListsDialog();
            dialog.loadLists(TEST_SERVER, Arrays.asList("Alice", "NewFriend"));

            // Empty search: Add hidden, Next visible & disabled
            assertFalse(dialog.getAddFromSearchButton().isVisible());
            assertTrue(dialog.getFindNextButton().isVisible());
            assertFalse(dialog.getFindNextButton().isEnabled());

            // Matching search: Add hidden, Next visible & enabled
            dialog.selectTab(UserListsDialog.TAB_FRIENDS);
            dialog.getSearchField().setText("al");
            assertFalse(dialog.getAddFromSearchButton().isVisible());
            assertTrue(dialog.getFindNextButton().isVisible());
            assertTrue(dialog.getFindNextButton().isEnabled());
            assertEquals("1 / 1", dialog.getSearchStatusLabel().getText());

            // Not found in Friends: Add swaps into Next's slot
            dialog.getSearchField().setText("NewFriend");
            assertTrue(dialog.getAddFromSearchButton().isVisible());
            assertFalse(dialog.getFindNextButton().isVisible());
            assertEquals("Not found", dialog.getSearchStatusLabel().getText());

            // Clicking Add appends to active Friends list only, highlights it, updates counts, hides Add
            dialog.getAddFromSearchButton().doClick();
            assertEquals("Alice\nBob\nNewFriend", dialog.getFriendsTextArea().getText());
            assertEquals("Troll1", dialog.getIgnoreTextArea().getText());
            assertEquals("NewFriend", dialog.getFriendsTextArea().getSelectedText());
            assertTrue(dialog.hasUnsavedChanges());
            assertEquals("Friends (3, 2 online)", dialog.getTabbedPane().getTitleAt(UserListsDialog.TAB_FRIENDS));
            assertEquals("1 / 1", dialog.getSearchStatusLabel().getText());
            assertFalse(dialog.getAddFromSearchButton().isVisible());
            assertTrue(dialog.getFindNextButton().isEnabled());

            // Switching to Ignore tab with the same query shows Not found + Add for Ignore list
            dialog.selectTab(UserListsDialog.TAB_IGNORE);
            assertEquals("Not found", dialog.getSearchStatusLabel().getText());
            assertTrue(dialog.getAddFromSearchButton().isVisible());

            dialog.getAddFromSearchButton().doClick();
            assertEquals("Troll1\nNewFriend", dialog.getIgnoreTextArea().getText());
            assertEquals("NewFriend", dialog.getIgnoreTextArea().getSelectedText());
            assertEquals("Ignore (2)", dialog.getTabbedPane().getTitleAt(UserListsDialog.TAB_IGNORE));
            assertFalse(dialog.getAddFromSearchButton().isVisible());

            // Adding to an empty list creates no leading blank line
            dialog.getIgnoreTextArea().setText("");
            dialog.getSearchField().setText("FirstIgnored");
            assertTrue(dialog.getAddFromSearchButton().isVisible());
            dialog.getAddFromSearchButton().doClick();
            assertEquals("FirstIgnored", dialog.getIgnoreTextArea().getText());

            // Clear resets search UI
            dialog.getSearchClearButton().doClick();
            assertEquals("", dialog.getSearchField().getText());
            assertFalse(dialog.getAddFromSearchButton().isVisible());
            assertFalse(dialog.getFindNextButton().isEnabled());

            // Save auto-sorts lists alphabetically without needing a separate Sort button
            dialog.getFriendsTextArea().setText("Zed\n  alice \nBob\nalice\n");
            dialog.getSaveButton().doClick();
            assertEquals("alice\nBob\nZed", dialog.getFriendsTextArea().getText());
            assertFalse(dialog.hasUnsavedChanges());
        });
    }

    @Test
    public void test_CloseConfirmationChoicesAndCleanClose() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "Bob"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Collections.singletonList("Troll1"));

        SwingUtilities.invokeAndWait(() -> {
            UserListsDialog dialog = new UserListsDialog();
            dialog.loadLists(TEST_SERVER, Collections.emptySet());
            dialog.setVisible(true);

            // Clean state closes immediately via Close button without prompting
            dialog.getCloseButton().doClick();
            assertFalse(dialog.isVisible());

            // Edit and revert back to saved entries clears dirty state (closes cleanly without prompting)
            dialog.setVisible(true);
            dialog.getFriendsTextArea().setText("Alice\nBob\nCharlie");
            assertTrue(dialog.hasUnsavedChanges());
            dialog.getFriendsTextArea().setText("Alice\nBob");
            assertFalse(dialog.hasUnsavedChanges());
            dialog.getCloseButton().doClick();
            assertFalse(dialog.isVisible());

            // Unsaved changes: Cancel and Closed keep dialog open without saving
            dialog.setVisible(true);
            dialog.getFriendsTextArea().setText("Alice\nBob\nCharlie");
            assertTrue(dialog.hasUnsavedChanges());
            assertFalse(dialog.applyCloseConfirmationChoice(JOptionPane.CANCEL_OPTION));
            assertFalse(dialog.applyCloseConfirmationChoice(JOptionPane.CLOSED_OPTION));
            assertFalse(FriendsList.isFriend(TEST_SERVER, "Charlie"));

            // Unsaved changes: No discards edits and allows closing
            assertTrue(dialog.applyCloseConfirmationChoice(JOptionPane.NO_OPTION));
            assertFalse(FriendsList.isFriend(TEST_SERVER, "Charlie"));

            // Unsaved changes: Yes saves valid edits and allows closing
            assertTrue(dialog.applyCloseConfirmationChoice(JOptionPane.YES_OPTION));
            assertFalse(dialog.hasUnsavedChanges());
            assertTrue(FriendsList.isFriend(TEST_SERVER, "Charlie"));
        });
    }
}
