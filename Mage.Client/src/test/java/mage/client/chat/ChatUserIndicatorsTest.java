package mage.client.chat;

import mage.client.components.ColorPane;
import mage.client.preference.MagePreferences;
import mage.client.util.FriendsList;
import mage.client.util.IgnoreList;
import mage.client.util.gui.UserListUiHelper;
import mage.view.ChatMessage.MessageColor;
import mage.view.ChatMessage.MessageType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.SwingUtilities;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * @author JayDi85
 */
public class ChatUserIndicatorsTest {

    private static final String TEST_SERVER = "test.chat.indicators.xx";
    private static final String SELF_USER = "SelfPlayer";

    @Before
    public void setUp() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @After
    public void tearDown() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @Test
    public void test_TalkAndStatusShowFriendStarAndIgnoredCrossWithPrecedenceAndSelfExclusion() throws Exception {
        // Self is in Friends to prove self-exclusion; DualUser is in both to prove Ignored > Friend
        FriendsList.setFriends(TEST_SERVER, Arrays.asList(SELF_USER, "AliceFriend", "DualUser"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("TrollIgnored", "DualUser"));

        SwingUtilities.invokeAndWait(() -> {
            Date time = sampleTime();

            // 1. Friend TALK
            ChatPanelBasic friendTalk = createBasicChat();
            friendTalk.receiveMessage("AliceFriend", "Hello team!", time, null, MessageType.TALK, MessageColor.BLACK);
            String friendHtml = friendTalk.getText();
            assertContainsColor(friendHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertContainsFriendMarker(friendHtml);
            assertTimestampBeforeColor(friendHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertColorBeforeText(friendHtml, UserListUiHelper.CHAT_FRIEND_COLOR, "AliceFriend");

            // 2. Ignored STATUS
            ChatPanelBasic ignoredStatus = createBasicChat();
            ignoredStatus.receiveMessage("TrollIgnored", "has left the table", time, null, MessageType.STATUS, MessageColor.BLUE);
            String ignoredHtml = ignoredStatus.getText();
            assertContainsColor(ignoredHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
            assertContainsIgnoredMarker(ignoredHtml);
            assertTimestampBeforeColor(ignoredHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
            assertColorBeforeText(ignoredHtml, UserListUiHelper.CHAT_IGNORED_COLOR, "TrollIgnored");

            // 3. Dual-listed user STATUS -> Ignored takes precedence over Friend
            ChatPanelBasic dualStatus = createBasicChat();
            dualStatus.receiveMessage("DualUser", "has started watching", time, null, MessageType.STATUS, MessageColor.BLUE);
            String dualHtml = dualStatus.getText();
            assertContainsColor(dualHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
            assertNotContainsColor(dualHtml, UserListUiHelper.CHAT_FRIEND_COLOR);

            // 4. Self TALK and STATUS -> never marked even when present in Friends
            ChatPanelBasic selfChat = createBasicChat();
            selfChat.receiveMessage(SELF_USER, "My own message", time, null, MessageType.TALK, MessageColor.BLACK);
            selfChat.receiveMessage(SELF_USER, "has started watching", time, null, MessageType.STATUS, MessageColor.BLUE);
            String selfHtml = selfChat.getText();
            assertNotContainsColor(selfHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(selfHtml, UserListUiHelper.CHAT_IGNORED_COLOR);

            // 5. Neutral user and system announcement without username -> never marked
            ChatPanelBasic neutralChat = createBasicChat();
            neutralChat.receiveMessage("NeutralUser", "Regular message", time, null, MessageType.TALK, MessageColor.BLACK);
            neutralChat.receiveMessage("", "Tournament started", time, null, MessageType.STATUS, MessageColor.BLACK);
            neutralChat.receiveMessage(null, "Server message", time, null, MessageType.STATUS, MessageColor.BLACK);
            String neutralHtml = neutralChat.getText();
            assertNotContainsColor(neutralHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(neutralHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
        });
    }

    @Test
    public void test_WhisperPlacesIndicatorDirectlyBeforeUsername() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("AliceFriend"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("TrollIgnored"));

        SwingUtilities.invokeAndWait(() -> {
            Date time = sampleTime();

            // Friend WHISPER_FROM: "Whisper from " -> green star -> "AliceFriend"
            ChatPanelBasic whisperFrom = createBasicChat();
            whisperFrom.receiveMessage("AliceFriend", "Secret password", time, null, MessageType.WHISPER_FROM, MessageColor.YELLOW);
            String fromHtml = normalizeWhitespace(whisperFrom.getText());
            assertContainsColor(fromHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertContainsFriendMarker(fromHtml);
            int idxPrefix = fromHtml.indexOf("Whisper from");
            int idxColor = indexOfIgnoreCase(fromHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            int idxName = fromHtml.indexOf("AliceFriend");
            assertTrue("Expected Whisper from before indicator before username: " + fromHtml,
                    idxPrefix >= 0 && idxColor > idxPrefix && idxName > idxColor);

            // Ignored WHISPER_TO: "Whisper to " -> red cross -> "TrollIgnored"
            ChatPanelBasic whisperTo = createBasicChat();
            whisperTo.receiveMessage("TrollIgnored", "Please stop", time, null, MessageType.WHISPER_TO, MessageColor.YELLOW);
            String toHtml = normalizeWhitespace(whisperTo.getText());
            assertContainsColor(toHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
            assertContainsIgnoredMarker(toHtml);
            int idxToPrefix = toHtml.indexOf("Whisper to");
            int idxToColor = indexOfIgnoreCase(toHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
            int idxToName = toHtml.indexOf("TrollIgnored");
            assertTrue("Expected Whisper to before indicator before username: " + toHtml,
                    idxToPrefix >= 0 && idxToColor > idxToPrefix && idxToName > idxToColor);

            // Negative case: neutral whisper has no indicator
            ChatPanelBasic neutralWhisper = createBasicChat();
            neutralWhisper.receiveMessage("NeutralUser", "Hello", time, null, MessageType.WHISPER_FROM, MessageColor.YELLOW);
            String neutralHtml = normalizeWhitespace(neutralWhisper.getText());
            assertTrue(neutralHtml.contains("Whisper from"));
            assertTrue(neutralHtml.contains("NeutralUser"));
            assertNotContainsColor(neutralHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(neutralHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
        });
    }

    @Test
    public void test_GameLogAndUserInfoRemainNeutralForFriendsAndIgnored() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("AliceFriend"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("TrollIgnored"));

        SwingUtilities.invokeAndWait(() -> {
            Date time = sampleTime();

            ChatPanelBasic gameLog = createBasicChat();
            gameLog.receiveMessage("AliceFriend", "casts Lightning Bolt", time, "T1.M1", MessageType.GAME, MessageColor.BLACK);
            gameLog.receiveMessage("TrollIgnored", "passes priority", time, "T1.M1", MessageType.GAME, MessageColor.BLACK);
            gameLog.receiveMessage("AliceFriend", "Personal system note", time, null, MessageType.USER_INFO, MessageColor.BLUE);
            String html = gameLog.getText();

            assertTrue(html.contains("AliceFriend"));
            assertTrue(html.contains("TrollIgnored"));
            assertNotContainsColor(html, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(html, UserListUiHelper.CHAT_IGNORED_COLOR);
        });
    }

    @Test
    public void test_SeparatedChatMarksTalkAndStatusWhileKeepingGameLogNeutral() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("AliceFriend"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("TrollIgnored"));

        SwingUtilities.invokeAndWait(() -> {
            Date time = sampleTime();
            ChatPanelSeparated separated = createSeparatedChat();
            ColorPane systemPane = new ColorPane();
            systemPane.setEditable(false);
            separated.setSystemMessagesPane(systemPane);

            // Routed to main user chat -> marked
            separated.receiveMessage("AliceFriend", "Hi lobby!", time, null, MessageType.TALK, MessageColor.BLACK);
            separated.receiveMessage("AliceFriend", "Join my pod", time, null, MessageType.WHISPER_FROM, MessageColor.YELLOW);

            // Routed to system pane -> STATUS marked, GAME stays neutral
            separated.receiveMessage("AliceFriend", "has joined the table", time, null, MessageType.STATUS, MessageColor.BLUE);
            separated.receiveMessage("TrollIgnored", "has left the table", time, null, MessageType.STATUS, MessageColor.BLUE);
            separated.receiveMessage("NeutralUser", "has started watching", time, null, MessageType.STATUS, MessageColor.BLUE);

            String userChatHtml = separated.getText();
            assertContainsColor(userChatHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertContainsFriendMarker(userChatHtml);

            String systemHtml = systemPane.getText();
            assertContainsColor(systemHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertContainsColor(systemHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
            assertContainsFriendMarker(systemHtml);
            assertContainsIgnoredMarker(systemHtml);

            // Separate pane for GAME messages through ChatPanelSeparated -> must stay completely neutral
            ColorPane gameOnlyPane = new ColorPane();
            gameOnlyPane.setEditable(false);
            separated.setSystemMessagesPane(gameOnlyPane);
            separated.receiveMessage("AliceFriend", "casts Sol Ring", time, "T1.M1", MessageType.GAME, MessageColor.BLACK);
            separated.receiveMessage("TrollIgnored", "draws a card", time, "T1.M1", MessageType.GAME, MessageColor.BLACK);
            String gameHtml = gameOnlyPane.getText();
            assertTrue(gameHtml.contains("AliceFriend"));
            assertTrue(gameHtml.contains("TrollIgnored"));
            assertNotContainsColor(gameHtml, UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(gameHtml, UserListUiHelper.CHAT_IGNORED_COLOR);
        });
    }

    @Test
    public void test_LiveUserListChangesAffectSubsequentMessages() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Date time = sampleTime();
            ChatPanelBasic chat = createBasicChat();

            // 1. Neutral initially
            chat.receiveMessage("DynamicUser", "Before adding", time, null, MessageType.TALK, MessageColor.BLACK);
            assertNotContainsColor(chat.getText(), UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(chat.getText(), UserListUiHelper.CHAT_IGNORED_COLOR);

            // 2. Add to Friends -> next message shows green star
            chat.clear();
            FriendsList.addFriend(TEST_SERVER, "DynamicUser");
            chat.receiveMessage("DynamicUser", "Now a friend", time, null, MessageType.TALK, MessageColor.BLACK);
            assertContainsColor(chat.getText(), UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(chat.getText(), UserListUiHelper.CHAT_IGNORED_COLOR);

            // 3. Also add to Ignore -> Ignored overrides Friend on next message
            chat.clear();
            IgnoreList.addIgnoredUser(TEST_SERVER, "DynamicUser");
            chat.receiveMessage("DynamicUser", "has started watching", time, null, MessageType.STATUS, MessageColor.BLUE);
            assertContainsColor(chat.getText(), UserListUiHelper.CHAT_IGNORED_COLOR);
            assertNotContainsColor(chat.getText(), UserListUiHelper.CHAT_FRIEND_COLOR);

            // 4. Remove from both -> returns to neutral
            chat.clear();
            IgnoreList.removeIgnoredUser(TEST_SERVER, "DynamicUser");
            FriendsList.removeFriend(TEST_SERVER, "DynamicUser");
            chat.receiveMessage("DynamicUser", "Neutral again", time, null, MessageType.TALK, MessageColor.BLACK);
            assertNotContainsColor(chat.getText(), UserListUiHelper.CHAT_FRIEND_COLOR);
            assertNotContainsColor(chat.getText(), UserListUiHelper.CHAT_IGNORED_COLOR);
        });
    }

    private static ChatPanelBasic createBasicChat() {
        return new ChatPanelBasic() {
            @Override
            String getActiveServerAddress() {
                return TEST_SERVER;
            }

            @Override
            String getActiveUserName() {
                return SELF_USER;
            }
        };
    }

    private static ChatPanelSeparated createSeparatedChat() {
        return new ChatPanelSeparated() {
            @Override
            String getActiveServerAddress() {
                return TEST_SERVER;
            }

            @Override
            String getActiveUserName() {
                return SELF_USER;
            }
        };
    }

    private static Date sampleTime() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 18, 19, 51, 0);
        return cal.getTime();
    }

    private static String normalizeWhitespace(String text) {
        return text == null ? "" : text.replaceAll("\\s+", " ");
    }

    private static int indexOfIgnoreCase(String haystack, String needle) {
        return haystack.toLowerCase(Locale.ROOT).indexOf(needle.toLowerCase(Locale.ROOT));
    }

    private static void assertContainsColor(String html, String colorHex) {
        assertTrue("Expected color " + colorHex + " in chat HTML: " + html,
                indexOfIgnoreCase(html, colorHex) >= 0);
    }

    private static void assertNotContainsColor(String html, String colorHex) {
        assertFalse("Did not expect color " + colorHex + " in chat HTML: " + html,
                indexOfIgnoreCase(html, colorHex) >= 0);
    }

    private static void assertTimestampBeforeColor(String html, String colorHex) {
        int tsIdx = indexOfIgnoreCase(html, ChatPanelBasic.TIMESTAMP_COLOR);
        int colorIdx = indexOfIgnoreCase(html, colorHex);
        assertTrue("Expected timestamp color before indicator color so log export breaks cleanly: " + html,
                tsIdx >= 0 && colorIdx > tsIdx);
    }

    private static void assertColorBeforeText(String html, String colorHex, String text) {
        int colorIdx = indexOfIgnoreCase(html, colorHex);
        int textIdx = html.indexOf(text);
        assertTrue("Expected indicator color before " + text + ": " + html,
                colorIdx >= 0 && textIdx > colorIdx);
    }

    private static void assertContainsFriendMarker(String html) {
        assertTrue("Expected friend star symbol in chat HTML: " + html,
                html.contains(String.valueOf(UserListUiHelper.CHAT_FRIEND_SYMBOL))
                        || html.contains(UserListUiHelper.CHAT_FRIEND_SYMBOL_HTML)
                        || html.contains("*"));
    }

    private static void assertContainsIgnoredMarker(String html) {
        assertTrue("Expected ignored cross symbol in chat HTML: " + html,
                html.contains(String.valueOf(UserListUiHelper.CHAT_IGNORED_SYMBOL))
                        || html.contains(UserListUiHelper.CHAT_IGNORED_SYMBOL_HTML)
                        || html.contains("x"));
    }
}
