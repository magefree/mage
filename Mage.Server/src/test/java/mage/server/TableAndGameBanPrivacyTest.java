package mage.server;

import mage.cards.decks.DeckCardLists;
import mage.constants.MultiplayerAttackOption;
import mage.constants.RangeOfInfluence;
import mage.constants.TableState;
import mage.game.Game;
import mage.game.GameOptions;
import mage.game.Table;
import mage.game.TwoPlayerDuel;
import mage.game.match.MatchOptions;
import mage.game.mulligan.MulliganType;
import mage.game.tournament.TournamentOptions;
import mage.interfaces.callback.ClientCallbackMethod;
import mage.players.PlayerType;
import mage.server.TestManagerFactory.RecordingUser;
import mage.server.game.GameController;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests that ignore-list enforcement on table join and game/table watch:
 * - never reveals ban status in game chat or user refusal messages;
 * - returns the same generic watch refusal for banned users and disabled spectators;
 * - validates the authenticated session user's name on join to block name-spoofing bypasses;
 * - logs every rejected attempt to server logs.
 *
 * @author JayDi85
 */
public class TableAndGameBanPrivacyTest {

    @BeforeAll
    static void loadPlugins() {
        TestManagerFactory.ensurePluginsLoaded();
    }

    private static MatchOptions createMatchOptions(boolean spectatorsAllowed, String... bannedNames) {
        MatchOptions options = new MatchOptions("Test Match", "Two Player Duel", false);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.setDeckType("Constructed - Freeform Unlimited");
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setEdhPowerLevel(0);
        options.setSpectatorsAllowed(spectatorsAllowed);
        options.setBannedUsers(Collections.unmodifiableSet(new java.util.HashSet<>(Arrays.asList(bannedNames))));
        return options;
    }

    private static TournamentOptions createTournamentOptions(boolean watchingAllowed, String... bannedNames) {
        TournamentOptions options = new TournamentOptions("Test Tourney", "Constructed Elimination", false);
        options.setTournamentType("Constructed Elimination");
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setPassword("");
        options.setWatchingAllowed(watchingAllowed);
        options.getMatchOptions().setGameType("Two Player Duel");
        options.getMatchOptions().setDeckType("Constructed - Freeform Unlimited");
        options.getMatchOptions().setBannedUsers(Collections.unmodifiableSet(new java.util.HashSet<>(Arrays.asList(bannedNames))));
        return options;
    }

    private static Game createGame() {
        Game game = new TwoPlayerDuel(
                MultiplayerAttackOption.LEFT,
                RangeOfInfluence.ALL,
                MulliganType.GAME_DEFAULT.getMulligan(0),
                60, 20, 7
        );
        game.setGameOptions(new GameOptions());
        return game;
    }

    private static LogCapture attachLogCapture(Class<?> loggerClass) {
        LogCapture capture = new LogCapture(Logger.getLogger(loggerClass));
        return capture;
    }

    @Test
    void test_WatchGame_BannedUserGetsGenericMessageNoChatBroadcastAndServerLog() {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addRecordingUser("HostPlayer");
        RecordingUser bannedWatcher = managers.addRecordingUser("BannedWatcher");
        RecordingUser allowedWatcher = managers.addRecordingUser("AllowedWatcher");

        Table table = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), createMatchOptions(true, "BannedWatcher"));
        GameController controller = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                table.getId(),
                null,
                Collections.singleton("BannedWatcher")
        );
        try (LogCapture logs = attachLogCapture(GameController.class)) {
            managers.chatManager().joinChat(controller.getChatId(), host.getId());
            host.clearCallbacks();

            // Banned watcher: rejected with generic message, zero chat leak to host, logged on server
            assertThat(controller.watch(bannedWatcher.getId())).isFalse();
            assertThat(host.getChatMessages()).isEmpty();
            assertThat(bannedWatcher.getUserMessages())
                    .containsExactly("Watch Game: Unable to watch this game.");
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Watch game rejected (banned user)") && msg.contains("BannedWatcher"));

            // Positive case: non-banned watcher succeeds and triggers normal watching status message
            assertThat(controller.watch(allowedWatcher.getId())).isTrue();
            assertThat(host.getChatMessages())
                    .anyMatch(msg -> "AllowedWatcher".equals(msg.getUsername()) && msg.getMessage().contains("started watching"));
        } finally {
            controller.cleanUp();
        }
    }

    @Test
    void test_WatchGame_SpectatorsDisabledProducesSameMessageAsBan() {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addRecordingUser("HostPlayer");
        RecordingUser bannedWatcher = managers.addRecordingUser("BannedWatcher");
        RecordingUser normalWatcher = managers.addRecordingUser("NormalWatcher");

        Table privateTable = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), createMatchOptions(false));
        Table openTableWithBan = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), createMatchOptions(true, "BannedWatcher"));

        GameController privateController = new GameController(
                managers, createGame(), new ConcurrentHashMap<>(), privateTable.getId(), null, Collections.emptySet()
        );
        GameController bannedController = new GameController(
                managers, createGame(), new ConcurrentHashMap<>(), openTableWithBan.getId(), null, Collections.singleton("BannedWatcher")
        );
        try (LogCapture logs = attachLogCapture(GameController.class)) {
            assertThat(privateController.watch(normalWatcher.getId())).isFalse();
            assertThat(bannedController.watch(bannedWatcher.getId())).isFalse();

            assertThat(normalWatcher.getUserMessages()).isEqualTo(bannedWatcher.getUserMessages());
            assertThat(normalWatcher.getUserMessages())
                    .containsExactly("Watch Game: Unable to watch this game.");
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Watch game rejected (spectators disabled)") && msg.contains("NormalWatcher"));
        } finally {
            privateController.cleanUp();
            bannedController.cleanUp();
        }
    }

    @Test
    void test_JoinTable_BlocksBannedUserAndNameSpoofingWithGenericMessageAndServerLog() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addRecordingUser("HostPlayer");
        RecordingUser bannedUser = managers.addRecordingUser("BannedUser");
        RecordingUser allowedUser = managers.addRecordingUser("AllowedUser");

        Table table = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), createMatchOptions(true, "BannedUser"));
        TableController controller = managers.tableManager().getController(table.getId()).orElseThrow(AssertionError::new);

        try (LogCapture logs = attachLogCapture(TableController.class)) {
            // Direct join attempt by banned user
            boolean directJoin = controller.joinTable(bannedUser.getId(), "BannedUser", PlayerType.HUMAN, 1, new DeckCardLists(), "");
            assertThat(directJoin).isFalse();
            assertThat(bannedUser.getUserMessages())
                    .containsExactly("Join Table: Unable to join the table.");
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Join table rejected (banned user)") && msg.contains("user=BannedUser"));

            // Name-spoofing bypass attempt: banned session sends a different player name
            bannedUser.clearCallbacks();
            logs.clear();
            boolean spoofedJoin = controller.joinTable(bannedUser.getId(), "InnocentName", PlayerType.HUMAN, 1, new DeckCardLists(), "");
            assertThat(spoofedJoin).isFalse();
            assertThat(bannedUser.getUserMessages())
                    .containsExactly("Join Table: Unable to join the table.");
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Join table rejected (banned user)")
                            && msg.contains("user=BannedUser")
                            && msg.contains("requestedName=InnocentName"));

            // Positive case: non-banned user joins cleanly
            boolean allowedJoin = controller.joinTable(allowedUser.getId(), "AllowedUser", PlayerType.HUMAN, 1, new DeckCardLists(), "");
            assertThat(allowedJoin).isTrue();
            assertThat(allowedUser.hasCallback(ClientCallbackMethod.JOINED_TABLE)).isTrue();
        }
    }

    @Test
    void test_JoinTournament_BlocksBannedUserAndNameSpoofingWithGenericMessageAndServerLog() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addRecordingUser("HostPlayer");
        RecordingUser bannedUser = managers.addRecordingUser("BannedUser");
        RecordingUser allowedUser = managers.addRecordingUser("AllowedUser");

        Table table = managers.tableManager().createTournamentTable(UUID.randomUUID(), host.getId(), createTournamentOptions(true, "BannedUser"));
        TableController controller = managers.tableManager().getController(table.getId()).orElseThrow(AssertionError::new);

        try (LogCapture logs = attachLogCapture(TableController.class)) {
            // Banned session attempting to spoof a different player name on tournament join
            boolean spoofedJoin = controller.joinTournament(bannedUser.getId(), "InnocentName", PlayerType.HUMAN, 1, new DeckCardLists(), "");
            assertThat(spoofedJoin).isFalse();
            assertThat(bannedUser.getUserMessages())
                    .containsExactly("Join Table: Unable to join the table.");
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Join tournament rejected (banned user)")
                            && msg.contains("user=BannedUser")
                            && msg.contains("requestedName=InnocentName"));

            // Positive case: non-banned user joins cleanly
            boolean allowedJoin = controller.joinTournament(allowedUser.getId(), "AllowedUser", PlayerType.HUMAN, 1, new DeckCardLists(), "");
            assertThat(allowedJoin).isTrue();
            assertThat(allowedUser.hasCallback(ClientCallbackMethod.JOINED_TABLE)).isTrue();
        }
    }

    @Test
    void test_WatchTable_BlocksBannedUserAndSpectatorsDisabledBeforeOpeningClientWindow() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addRecordingUser("HostPlayer");
        RecordingUser opponent = managers.addRecordingUser("Opponent");
        RecordingUser bannedUser = managers.addRecordingUser("BannedUser");
        RecordingUser allowedUser = managers.addRecordingUser("AllowedUser");

        // Open match table with ban
        Table openTable = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), createMatchOptions(true, "BannedUser"));
        TableController openController = managers.tableManager().getController(openTable.getId()).orElseThrow(AssertionError::new);
        assertThat(openController.joinTable(host.getId(), "HostPlayer", PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        assertThat(openController.joinTable(opponent.getId(), "Opponent", PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        openTable.getMatch().startMatch();
        openTable.getMatch().startGame();
        openTable.initGame();
        openTable.setState(TableState.DUELING);

        // Private match table (spectatorsAllowed = false)
        Table privateTable = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), createMatchOptions(false));
        TableController privateController = managers.tableManager().getController(privateTable.getId()).orElseThrow(AssertionError::new);
        assertThat(privateController.joinTable(host.getId(), "HostPlayer", PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        assertThat(privateController.joinTable(opponent.getId(), "Opponent", PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        privateTable.getMatch().startMatch();
        privateTable.getMatch().startGame();
        privateTable.initGame();
        privateTable.setState(TableState.DUELING);

        // Tournament table with ban
        Table tourneyTable = managers.tableManager().createTournamentTable(UUID.randomUUID(), host.getId(), createTournamentOptions(true, "BannedUser"));
        TableController tourneyController = managers.tableManager().getController(tourneyTable.getId()).orElseThrow(AssertionError::new);

        try (LogCapture logs = attachLogCapture(TableController.class)) {
            // Banned user blocked before WATCHGAME callback is sent
            assertThat(openController.watchTable(bannedUser.getId())).isFalse();
            assertThat(bannedUser.hasCallback(ClientCallbackMethod.WATCHGAME)).isFalse();
            assertThat(bannedUser.getUserMessages())
                    .containsExactly("Watch Game: Unable to watch this game.");
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Watch table rejected (banned user)") && msg.contains("BannedUser"));

            // Spectators disabled returns identical message and no WATCHGAME callback
            assertThat(privateController.watchTable(allowedUser.getId())).isFalse();
            assertThat(allowedUser.hasCallback(ClientCallbackMethod.WATCHGAME)).isFalse();
            assertThat(allowedUser.getUserMessages()).isEqualTo(bannedUser.getUserMessages());
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Watch table rejected (spectators disabled)") && msg.contains("AllowedUser"));

            // Positive case: allowed user watches open table and receives WATCHGAME callback
            allowedUser.clearCallbacks();
            assertThat(openController.watchTable(allowedUser.getId())).isTrue();
            assertThat(allowedUser.hasCallback(ClientCallbackMethod.WATCHGAME)).isTrue();

            // Tournament table: banned user blocked without SHOW_TOURNAMENT; allowed user succeeds
            bannedUser.clearCallbacks();
            assertThat(tourneyController.watchTable(bannedUser.getId())).isFalse();
            assertThat(bannedUser.hasCallback(ClientCallbackMethod.SHOW_TOURNAMENT)).isFalse();
            assertThat(bannedUser.getUserMessages())
                    .containsExactly("Watch Game: Unable to watch this game.");
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Watch tournament rejected (banned user)") && msg.contains("BannedUser"));

            allowedUser.clearCallbacks();
            assertThat(tourneyController.watchTable(allowedUser.getId())).isTrue();
            assertThat(allowedUser.hasCallback(ClientCallbackMethod.SHOW_TOURNAMENT)).isTrue();
        }
    }

    @Test
    void test_JoinTable_NonHumanInvalidPlayerTypeKeepsPlayerTypeMessage() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addRecordingUser("HostPlayer");

        MatchOptions options = new MatchOptions("DraftBot Check", "Two Player Duel", false);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.COMPUTER_DRAFT_BOT);
        options.setDeckType("Constructed - Freeform Unlimited");
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setEdhPowerLevel(0);

        Table table = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), options);
        TableController controller = managers.tableManager().getController(table.getId()).orElseThrow(AssertionError::new);

        boolean joined = controller.joinTable(host.getId(), "Bot1", PlayerType.COMPUTER_DRAFT_BOT, 1, new DeckCardLists(), "");
        assertThat(joined).isFalse();
        assertThat(host.getUserMessages())
                .containsExactly("Join Table: A Computer - draftbot player can't join this table.");
    }

    private static final class LogCapture extends AppenderSkeleton implements AutoCloseable {

        private final Logger logger;
        private final Level previousLevel;
        private final List<String> messages = new ArrayList<>();

        private LogCapture(Logger logger) {
            this.logger = logger;
            this.previousLevel = logger.getLevel();
            logger.setLevel(Level.INFO);
            logger.addAppender(this);
        }

        @Override
        protected void append(LoggingEvent event) {
            messages.add(String.valueOf(event.getMessage()));
        }

        private List<String> messages() {
            return messages;
        }

        private void clear() {
            messages.clear();
        }

        @Override
        public void close() {
            logger.removeAppender(this);
            logger.setLevel(previousLevel);
        }

        @Override
        public boolean requiresLayout() {
            return false;
        }
    }
}
