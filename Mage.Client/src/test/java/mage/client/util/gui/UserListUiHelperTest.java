package mage.client.util.gui;

import mage.cards.decks.Deck;
import mage.cards.decks.DeckValidator;
import mage.client.preference.MagePreferences;
import mage.client.util.FriendsList;
import mage.client.util.IgnoreList;
import mage.client.util.gui.UserListUiHelper.TableUsersRelation;
import mage.client.util.gui.UserListUiHelper.UserRelation;
import mage.constants.RangeOfInfluence;
import mage.constants.SkillLevel;
import mage.constants.TableState;
import mage.game.Table;
import mage.game.match.MatchImpl;
import mage.game.match.MatchOptions;
import mage.players.PlayerType;
import mage.players.StubPlayer;
import mage.view.TableView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

/**
 * @author JayDi85
 */
public class UserListUiHelperTest {

    private static final String TEST_SERVER = "test.uihelper.xx";
    private static final String OTHER_SERVER = "other.uihelper.xx";
    private static final String CURRENT_USER = "SelfPlayer";

    @Before
    public void setUp() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        MagePreferences.clearFriendsList(OTHER_SERVER);
        MagePreferences.clearIgnoreList(OTHER_SERVER);
    }

    @After
    public void tearDown() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        MagePreferences.clearFriendsList(OTHER_SERVER);
        MagePreferences.clearIgnoreList(OTHER_SERVER);
    }

    @Test
    public void test_RelationPriorityAndSelfExclusion() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "OverlapUser", CURRENT_USER));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("Troll", "OverlapUser", CURRENT_USER));

        assertEquals(UserRelation.FRIEND, UserListUiHelper.getRelation(TEST_SERVER, CURRENT_USER, "Alice"));
        assertEquals(UserRelation.IGNORED, UserListUiHelper.getRelation(TEST_SERVER, CURRENT_USER, "Troll"));
        // Ignore must take precedence over Friends when a user appears in both lists
        assertEquals(UserRelation.IGNORED, UserListUiHelper.getRelation(TEST_SERVER, CURRENT_USER, "OverlapUser"));
        // Current user is never highlighted
        assertEquals(UserRelation.NONE, UserListUiHelper.getRelation(TEST_SERVER, CURRENT_USER, CURRENT_USER));
        // Neutral user, other server, and null/empty inputs
        assertEquals(UserRelation.NONE, UserListUiHelper.getRelation(TEST_SERVER, CURRENT_USER, "Neutral"));
        assertEquals(UserRelation.NONE, UserListUiHelper.getRelation(OTHER_SERVER, CURRENT_USER, "Alice"));
        assertEquals(UserRelation.NONE, UserListUiHelper.getRelation(null, CURRENT_USER, "Alice"));
        assertEquals(UserRelation.NONE, UserListUiHelper.getRelation(TEST_SERVER, CURRENT_USER, ""));
        assertEquals(UserRelation.NONE, UserListUiHelper.getRelation(TEST_SERVER, CURRENT_USER, null));
    }

    @Test
    public void test_TableRelationAndMultiPlayerOwnerDetection() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "Teferi", "OverlapUser"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("BadHost", "TrollGuest", "Doe, John", "OverlapUser"));

        // 1. Neutral table
        TableView neutral = makeTable("NeutralHost", Arrays.asList("NeutralHost", "Neutral2"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN));
        TableUsersRelation neutralRel = UserListUiHelper.getTableRelation(neutral, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.NONE, neutralRel.getRelation());
        assertTrue(neutralRel.getFriends().isEmpty());
        assertTrue(neutralRel.getIgnored().isEmpty());

        // 2. Neutral host + Friend guest
        TableView withFriend = makeTable("NeutralHost", Arrays.asList("NeutralHost", "Alice"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN));
        TableUsersRelation friendRel = UserListUiHelper.getTableRelation(withFriend, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.FRIEND, friendRel.getRelation());
        assertEquals(Collections.singletonList("Alice"), friendRel.getFriends());
        assertTrue(friendRel.getIgnored().isEmpty());

        // 3. Neutral host + Ignored guest
        TableView withIgnoredGuest = makeTable("NeutralHost", Arrays.asList("NeutralHost", "TrollGuest"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN));
        TableUsersRelation ignoredGuestRel = UserListUiHelper.getTableRelation(withIgnoredGuest, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.IGNORED, ignoredGuestRel.getRelation());
        assertEquals(Collections.singletonList("TrollGuest"), ignoredGuestRel.getIgnored());

        // 4. Mixed Friend + Ignored guests -> MIXED (purple), both recorded for tooltip
        TableView mixed = makeTable("NeutralHost", Arrays.asList("NeutralHost", "Teferi", "TrollGuest"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN));
        TableUsersRelation mixedRel = UserListUiHelper.getTableRelation(mixed, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.MIXED, mixedRel.getRelation());
        assertEquals(Collections.singletonList("Teferi"), mixedRel.getFriends());
        assertEquals(Collections.singletonList("TrollGuest"), mixedRel.getIgnored());

        // 4b. Single dual-listed player (both lists) -> IGNORED only (not MIXED)
        TableView dualOnly = makeTable("NeutralHost", Arrays.asList("NeutralHost", "OverlapUser"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN));
        TableUsersRelation dualOnlyRel = UserListUiHelper.getTableRelation(dualOnly, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.IGNORED, dualOnlyRel.getRelation());
        assertTrue(dualOnlyRel.getFriends().isEmpty());
        assertEquals(Collections.singletonList("OverlapUser"), dualOnlyRel.getIgnored());

        // 4c. Separate Friend + dual-listed player -> MIXED
        TableView friendAndDual = makeTable("NeutralHost", Arrays.asList("NeutralHost", "Alice", "OverlapUser"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN));
        TableUsersRelation friendAndDualRel = UserListUiHelper.getTableRelation(friendAndDual, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.MIXED, friendAndDualRel.getRelation());
        assertEquals(Collections.singletonList("Alice"), friendAndDualRel.getFriends());
        assertEquals(Collections.singletonList("OverlapUser"), friendAndDualRel.getIgnored());

        // 5. Ignored host with a second player joined ("BadHost, Innocent")
        TableView ignoredHostMulti = makeTable("BadHost", Arrays.asList("BadHost", "Innocent"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.HUMAN));
        assertEquals("BadHost, Innocent", ignoredHostMulti.getControllerName());
        assertEquals("BadHost", UserListUiHelper.extractTableOwnerName(ignoredHostMulti));
        TableUsersRelation ignoredHostRel = UserListUiHelper.getTableRelation(ignoredHostMulti, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.IGNORED, ignoredHostRel.getRelation());
        assertEquals(Collections.singletonList("BadHost"), ignoredHostRel.getIgnored());

        // 6. Owner username containing a comma matched accurately via human seats
        TableView commaHost = makeTable("Doe, John", Arrays.asList("Doe, John", "Innocent"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN));
        assertEquals("Doe, John", UserListUiHelper.extractTableOwnerName(commaHost));
        assertEquals(UserRelation.IGNORED, UserListUiHelper.getTableRelation(commaHost, TEST_SERVER, CURRENT_USER).getRelation());

        // 7. AI seat using a friend's name must NOT trigger highlighting (or turn an ignored table mixed)
        TableView aiSeat = makeTable("NeutralHost", Arrays.asList("NeutralHost", "Alice"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.COMPUTER_MAD));
        TableUsersRelation aiRel = UserListUiHelper.getTableRelation(aiSeat, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.NONE, aiRel.getRelation());
        assertTrue(aiRel.getFriends().isEmpty());

        TableView aiFriendWithIgnored = makeTable("NeutralHost", Arrays.asList("NeutralHost", "Alice", "TrollGuest"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.COMPUTER_MAD, PlayerType.HUMAN));
        TableUsersRelation aiFriendIgnoredRel = UserListUiHelper.getTableRelation(aiFriendWithIgnored, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.IGNORED, aiFriendIgnoredRel.getRelation());
        assertTrue(aiFriendIgnoredRel.getFriends().isEmpty());
        assertEquals(Collections.singletonList("TrollGuest"), aiFriendIgnoredRel.getIgnored());
    }

    @Test
    public void test_MatchPlayersRelationAndHyphenatedUsernames() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "Teferi", "Pro - Player", "OverlapUser", CURRENT_USER));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("Troll", "OverlapUser", CURRENT_USER));
        List<String> knownPlayers = Arrays.asList(
                CURRENT_USER, "Alice", "Teferi", "Pro - Player", "OverlapUser", "Troll", "Neutral1", "Neutral2"
        );

        // 1. Neutral match
        TableUsersRelation neutral = UserListUiHelper.getMatchPlayersRelation(
                "Neutral1 - Neutral2", knownPlayers, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.NONE, neutral.getRelation());
        assertTrue(neutral.getFriends().isEmpty());
        assertTrue(neutral.getIgnored().isEmpty());

        // 2. Self vs neutral (self stays excluded even when present in both lists)
        TableUsersRelation selfNeutral = UserListUiHelper.getMatchPlayersRelation(
                CURRENT_USER + " - Neutral1", knownPlayers, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.NONE, selfNeutral.getRelation());
        assertTrue(selfNeutral.getFriends().isEmpty());
        assertTrue(selfNeutral.getIgnored().isEmpty());

        // 3. Self vs friend -> friend highlighted, self excluded
        TableUsersRelation selfFriend = UserListUiHelper.getMatchPlayersRelation(
                CURRENT_USER + " - Alice", knownPlayers, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.FRIEND, selfFriend.getRelation());
        assertEquals(Collections.singletonList("Alice"), selfFriend.getFriends());
        assertTrue(selfFriend.getIgnored().isEmpty());

        // 4. Mixed friend + ignored -> MIXED and both names are preserved for tooltip
        TableUsersRelation mixed = UserListUiHelper.getMatchPlayersRelation(
                "Alice - Troll", knownPlayers, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.MIXED, mixed.getRelation());
        assertEquals(Collections.singletonList("Alice"), mixed.getFriends());
        assertEquals(Collections.singletonList("Troll"), mixed.getIgnored());

        // 5. Dual-listed player -> ignored takes precedence over friend (stays IGNORED, not MIXED)
        TableUsersRelation dual = UserListUiHelper.getMatchPlayersRelation(
                "Neutral1 - OverlapUser", knownPlayers, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.IGNORED, dual.getRelation());
        assertTrue(dual.getFriends().isEmpty());
        assertEquals(Collections.singletonList("OverlapUser"), dual.getIgnored());

        // 6. Multiplayer match with multiple friends and an ignored player -> MIXED
        TableUsersRelation multi = UserListUiHelper.getMatchPlayersRelation(
                "Neutral1 - Alice - Teferi - Troll", knownPlayers, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.MIXED, multi.getRelation());
        assertEquals(Arrays.asList("Alice", "Teferi"), multi.getFriends());
        assertEquals(Collections.singletonList("Troll"), multi.getIgnored());

        // 7. Username containing the " - " separator matched accurately using known tournament players
        TableUsersRelation hyphenated = UserListUiHelper.getMatchPlayersRelation(
                "Pro - Player - Neutral1", knownPlayers, TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.FRIEND, hyphenated.getRelation());
        assertEquals(Collections.singletonList("Pro - Player"), hyphenated.getFriends());
        assertTrue(hyphenated.getIgnored().isEmpty());

        // 8. Fallback parsing when knownPlayerNames is empty
        TableUsersRelation fallback = UserListUiHelper.getMatchPlayersRelation(
                "Alice - Troll", Collections.emptyList(), TEST_SERVER, CURRENT_USER);
        assertEquals(UserRelation.MIXED, fallback.getRelation());
        assertEquals(Collections.singletonList("Alice"), fallback.getFriends());
        assertEquals(Collections.singletonList("Troll"), fallback.getIgnored());

        // 9. Empty / null / other server
        assertEquals(UserRelation.NONE,
                UserListUiHelper.getMatchPlayersRelation("", knownPlayers, TEST_SERVER, CURRENT_USER).getRelation());
        assertEquals(UserRelation.NONE,
                UserListUiHelper.getMatchPlayersRelation("Alice - Neutral1", knownPlayers, OTHER_SERVER, CURRENT_USER).getRelation());
        assertEquals(UserRelation.NONE,
                UserListUiHelper.getMatchPlayersRelation("Alice - Neutral1", knownPlayers, null, CURRENT_USER).getRelation());
    }

    @Test
    public void test_TooltipsAndHtmlEscaping() {
        assertEquals("Alice (Friend)", UserListUiHelper.formatUserTooltip("Alice", UserRelation.FRIEND));
        assertEquals("Troll (Ignored)", UserListUiHelper.formatUserTooltip("Troll", UserRelation.IGNORED));
        assertEquals("Pod (Friend & Ignored)", UserListUiHelper.formatUserTooltip("Pod", UserRelation.MIXED));
        assertEquals("Neutral", UserListUiHelper.formatUserTooltip("Neutral", UserRelation.NONE));

        TableUsersRelation mixed = new TableUsersRelation(
                UserRelation.MIXED,
                Collections.singletonList("Alice<1>"),
                Collections.singletonList("Troll&Bad"),
                "Host"
        );
        String tip = UserListUiHelper.formatTablePlayersTooltip("Host, Alice<1>, Troll&Bad", mixed);
        assertEquals(
                "Host, Alice&lt;1&gt;, Troll&amp;Bad<br><b>Friends:</b> Alice&lt;1&gt;<br><b>Ignored:</b> Troll&amp;Bad",
                tip
        );
        assertEquals("Host", UserListUiHelper.formatTablePlayersTooltip("Host", TableUsersRelation.EMPTY));
    }

    @Test
    public void test_ThemeAwareHighlightColors() {
        assertNull(UserListUiHelper.getHighlightBackground(UserRelation.NONE, false, false, Color.BLUE));
        assertNull(UserListUiHelper.getHighlightForeground(UserRelation.NONE, true, false, Color.BLACK));

        // Light surface
        assertEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                UserListUiHelper.getHighlightBackground(UserRelation.FRIEND, false, false, Color.BLUE));
        assertEquals(UserListUiHelper.LIGHT_IGNORED_BG,
                UserListUiHelper.getHighlightBackground(UserRelation.IGNORED, false, false, Color.BLUE));
        assertEquals(UserListUiHelper.LIGHT_MIXED_BG,
                UserListUiHelper.getHighlightBackground(UserRelation.MIXED, false, false, Color.BLUE));
        assertEquals(Color.BLACK,
                UserListUiHelper.getHighlightForeground(UserRelation.FRIEND, false, false, UserListUiHelper.LIGHT_FRIEND_BG));
        assertEquals(Color.BLACK,
                UserListUiHelper.getHighlightForeground(UserRelation.MIXED, false, false, UserListUiHelper.LIGHT_MIXED_BG));

        // Dark surface (Carbon Fiber / PlayersChatPanel)
        assertEquals(UserListUiHelper.DARK_FRIEND_BG,
                UserListUiHelper.getHighlightBackground(UserRelation.FRIEND, true, false, Color.BLUE));
        assertEquals(UserListUiHelper.DARK_IGNORED_BG,
                UserListUiHelper.getHighlightBackground(UserRelation.IGNORED, true, false, Color.BLUE));
        assertEquals(UserListUiHelper.DARK_MIXED_BG,
                UserListUiHelper.getHighlightBackground(UserRelation.MIXED, true, false, Color.BLUE));
        Color darkFg = UserListUiHelper.getHighlightForeground(UserRelation.FRIEND, true, false, UserListUiHelper.DARK_FRIEND_BG);
        assertNotNull(darkFg);
        assertFalse("Dark surface foreground must be bright for readability", UserListUiHelper.isDarkSurface(darkFg));
        Color darkMixedFg = UserListUiHelper.getHighlightForeground(UserRelation.MIXED, true, false, UserListUiHelper.DARK_MIXED_BG);
        assertNotNull(darkMixedFg);
        assertFalse("Dark surface mixed foreground must be bright for readability", UserListUiHelper.isDarkSurface(darkMixedFg));

        // Selected state differs from unselected
        Color selBg = UserListUiHelper.getHighlightBackground(UserRelation.FRIEND, false, true, new Color(57, 105, 138));
        assertNotEquals(UserListUiHelper.LIGHT_FRIEND_BG, selBg);
        Color selMixedBg = UserListUiHelper.getHighlightBackground(UserRelation.MIXED, false, true, new Color(57, 105, 138));
        assertNotEquals(UserListUiHelper.LIGHT_MIXED_BG, selMixedBg);
        Color darkSelMixedBg = UserListUiHelper.getHighlightBackground(UserRelation.MIXED, true, true, new Color(57, 105, 138));
        assertNotEquals(UserListUiHelper.DARK_MIXED_BG, darkSelMixedBg);
    }

    @Test
    public void test_ChatUserIndicatorFormattingAndFallback() {
        Font chatFont = new Font("Arial", Font.PLAIN, 14);
        assertEquals("", UserListUiHelper.formatChatUserIndicator(UserRelation.NONE, chatFont));
        assertEquals("", UserListUiHelper.formatChatUserIndicator(null, chatFont));

        String friendHtml = UserListUiHelper.formatChatUserIndicator(UserRelation.FRIEND, chatFont);
        assertTrue(friendHtml.contains(UserListUiHelper.CHAT_FRIEND_COLOR));
        assertTrue(friendHtml.contains(UserListUiHelper.CHAT_FRIEND_SYMBOL_HTML) || friendHtml.contains(">*<"));
        assertTrue(friendHtml.endsWith(" "));

        String ignoredHtml = UserListUiHelper.formatChatUserIndicator(UserRelation.IGNORED, chatFont);
        assertTrue(ignoredHtml.contains(UserListUiHelper.CHAT_IGNORED_COLOR));
        assertTrue(ignoredHtml.contains(UserListUiHelper.CHAT_IGNORED_SYMBOL_HTML) || ignoredHtml.contains(">x<"));
        assertTrue(ignoredHtml.endsWith(" "));

        // Unmapped private-use character falls back cleanly to escaped ASCII
        String fallbackHtml = UserListUiHelper.formatChatSymbol('\uE000', "&#57344;", "<A>", "#FACC15", chatFont);
        assertEquals("<font color='#FACC15'>&lt;A&gt;</font> ", fallbackHtml);

        // Extensible helper supports future Unicode role icons
        String customHtml = UserListUiHelper.formatChatSymbol(
                UserListUiHelper.CHAT_FRIEND_SYMBOL, UserListUiHelper.CHAT_FRIEND_SYMBOL_HTML, "[M]", "#FACC15", chatFont);
        assertTrue(customHtml.contains("#FACC15"));
        assertTrue(customHtml.contains(UserListUiHelper.CHAT_FRIEND_SYMBOL_HTML) || customHtml.contains("[M]"));
    }

    private static TableView makeTable(String host, List<String> seatedPlayers, List<PlayerType> seatTypes) throws Exception {
        MatchOptions opts = new MatchOptions("Test table", "Commander Free For All", false);
        opts.setDeckType("Commander - Free For All");
        opts.setSkillLevel(SkillLevel.CASUAL);
        MatchImpl match = new MatchImpl(opts) {
            @Override
            public void startGame() {
            }
        };
        DeckValidator validator = new DeckValidator("Commander - Free For All", "EDH") {
            @Override
            public boolean validate(Deck deck) {
                return true;
            }

            @Override
            public int getDeckMinSize() {
                return 100;
            }

            @Override
            public int getSideboardMinSize() {
                return 0;
            }
        };
        Table table = new Table(
                UUID.randomUUID(), "Commander Free For All", "Test table", host, validator,
                new ArrayList<>(seatTypes), null, match, false
        );
        for (int i = 0; i < seatedPlayers.size(); i++) {
            StubPlayer player = new StubPlayer(seatedPlayers.get(i), RangeOfInfluence.ALL);
            table.joinTable(player, table.getSeats()[i]);
            match.addPlayer(player, new Deck());
        }
        table.setState(TableState.WAITING);
        return new TableView(table);
    }
}
