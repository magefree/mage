package mage.server;

import mage.cards.decks.DeckCardLists;
import mage.constants.Constants;
import mage.constants.MultiplayerAttackOption;
import mage.constants.RangeOfInfluence;
import mage.game.Game;
import mage.game.GameOptions;
import mage.game.Table;
import mage.game.TwoPlayerDuel;
import mage.game.match.MatchOptions;
import mage.game.mulligan.MulliganType;
import mage.game.tournament.TournamentOptions;
import mage.players.PlayerType;
import mage.server.TestManagerFactory.RecordingUser;
import mage.server.game.GameController;
import mage.view.TableView;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests server-side validation, sanitization, limit enforcement (Constants.MAX_USER_LIST_SIZE),
 * null safety, and shared immutable storage of bannedUsers on table and tournament creation.
 *
 * @author JayDi85
 */
public class BannedUsersValidationTest {

    @BeforeAll
    static void loadPlugins() {
        TestManagerFactory.ensurePluginsLoaded();
    }

    private static MatchOptions createMatchOptions(Set<String> bannedUsers) {
        MatchOptions options = new MatchOptions("Validation Match", "Two Player Duel", false);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.setDeckType("Constructed - Freeform Unlimited");
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setEdhPowerLevel(0);
        options.setSpectatorsAllowed(true);
        options.setBannedUsers(bannedUsers);
        return options;
    }

    private static TournamentOptions createTournamentOptions(Set<String> bannedUsers) {
        TournamentOptions options = new TournamentOptions("Validation Tourney", "Constructed Elimination", false);
        options.setTournamentType("Constructed Elimination");
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setPassword("");
        options.setWatchingAllowed(true);
        options.getMatchOptions().setSpectatorsAllowed(true);
        options.getMatchOptions().setGameType("Two Player Duel");
        options.getMatchOptions().setDeckType("Constructed - Freeform Unlimited");
        options.getMatchOptions().setBannedUsers(bannedUsers);
        return options;
    }

    private static Set<String> buildUsernames(int count) {
        Set<String> names = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) {
            names.add("Banned_" + i);
        }
        return names;
    }

    private static String repeatChar(char c, int count) {
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            sb.append(c);
        }
        return sb.toString();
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

    @Test
    void test_CreateTable_RejectsBannedUsersAboveMaxLimitAndAcceptsExactLimit() throws Exception {
        assertThat(Constants.MAX_USER_LIST_SIZE).isEqualTo(999);

        TestManagerFactory managers = new TestManagerFactory();
        MageServerImpl server = new MageServerImpl(managers, "", true, false);
        UUID roomId = managers.gamesRoomManager().getMainRoomId();
        RecordingUser host = managers.addConnectedUser("HostPlayer");
        RecordingUser lastBanned = managers.addConnectedUser("Banned_998");
        RecordingUser allowed = managers.addConnectedUser("AllowedOne");

        try (LogCapture logs = new LogCapture(Logger.getLogger(MageServerImpl.class))) {
            // Over limit (1000 > 999): rejected cleanly without creating a table
            MatchOptions oversized = createMatchOptions(buildUsernames(Constants.MAX_USER_LIST_SIZE + 1));
            TableView rejected = server.roomCreateTable(host.getSessionId(), roomId, oversized);
            assertThat(rejected).isNull();
            assertThat(host.getUserMessages())
                    .anyMatch(msg -> msg.contains("Create table:") && msg.contains("max " + Constants.MAX_USER_LIST_SIZE));
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Rejected create table") && msg.contains("1000"));
            assertThat(managers.gamesRoomManager().getRoom(roomId).get().getTables()).isEmpty();

            // Exact limit (999 == 999): accepted and enforces bans
            host.clearCallbacks();
            MatchOptions atLimit = createMatchOptions(buildUsernames(Constants.MAX_USER_LIST_SIZE));
            TableView created = server.roomCreateTable(host.getSessionId(), roomId, atLimit);
            assertThat(created).isNotNull();
            assertThat(atLimit.getBannedUsers()).hasSize(Constants.MAX_USER_LIST_SIZE);
            assertThatThrownBy(() -> atLimit.getBannedUsers().add("ExtraUser"))
                    .isInstanceOf(UnsupportedOperationException.class);

            assertThat(managers.tableManager().joinTable(
                    lastBanned.getId(), created.getTableId(), lastBanned.getName(),
                    PlayerType.HUMAN, 1, new DeckCardLists(), "")).isFalse();
            assertThat(managers.tableManager().joinTable(
                    allowed.getId(), created.getTableId(), allowed.getName(),
                    PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        }
    }

    @Test
    void test_CreateTournament_RejectsBannedUsersAboveMaxLimitAndAcceptsExactLimit() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        MageServerImpl server = new MageServerImpl(managers, "", true, false);
        UUID roomId = managers.gamesRoomManager().getMainRoomId();
        RecordingUser host = managers.addConnectedUser("TourneyHost");
        RecordingUser banned = managers.addConnectedUser("Banned_0");
        RecordingUser allowed = managers.addConnectedUser("AllowedTwo");

        try (LogCapture logs = new LogCapture(Logger.getLogger(MageServerImpl.class))) {
            // Over limit (1000 > 999): rejected cleanly without creating a tournament table
            TournamentOptions oversized = createTournamentOptions(buildUsernames(Constants.MAX_USER_LIST_SIZE + 1));
            TableView rejected = server.roomCreateTournament(host.getSessionId(), roomId, oversized);
            assertThat(rejected).isNull();
            assertThat(host.getUserMessages())
                    .anyMatch(msg -> msg.contains("Create tournament:") && msg.contains("max " + Constants.MAX_USER_LIST_SIZE));
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Rejected create tournament") && msg.contains("1000"));
            assertThat(managers.gamesRoomManager().getRoom(roomId).get().getTables()).isEmpty();

            // Exact limit (999 == 999): accepted, immutable, and enforces bans
            host.clearCallbacks();
            TournamentOptions atLimit = createTournamentOptions(buildUsernames(Constants.MAX_USER_LIST_SIZE));
            TableView created = server.roomCreateTournament(host.getSessionId(), roomId, atLimit);
            assertThat(created).isNotNull();
            assertThat(atLimit.getMatchOptions().getBannedUsers()).hasSize(Constants.MAX_USER_LIST_SIZE);
            assertThatThrownBy(() -> atLimit.getMatchOptions().getBannedUsers().add("ExtraUser"))
                    .isInstanceOf(UnsupportedOperationException.class);

            assertThat(managers.tableManager().joinTournament(
                    banned.getId(), created.getTableId(), banned.getName(),
                    PlayerType.HUMAN, 1, new DeckCardLists(), "")).isFalse();
            assertThat(managers.tableManager().joinTournament(
                    allowed.getId(), created.getTableId(), allowed.getName(),
                    PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        }
    }

    @Test
    void test_CreateTable_HandlesNullAndSanitizesInvalidBannedUserEntries() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        MageServerImpl server = new MageServerImpl(managers, "", true, false);
        UUID roomId = managers.gamesRoomManager().getMainRoomId();
        RecordingUser host = managers.addConnectedUser("SanitizeHost");
        RecordingUser blocked = managers.addConnectedUser("BlockedUser");
        RecordingUser allowed = managers.addConnectedUser("CleanPlayer");

        // Null bannedUsers must not throw NPE and creates a normal table
        MatchOptions nullBanned = createMatchOptions(null);
        TableView nullCreated = server.roomCreateTable(host.getSessionId(), roomId, nullBanned);
        assertThat(nullCreated).isNotNull();
        assertThat(nullBanned.getBannedUsers()).isEmpty();

        // Mixed valid and malformed entries: drop null, empty, NUL-char, and overlong (>80 chars)
        String maxLenValid = repeatChar('a', Constants.MAX_USER_LIST_NAME_LENGTH);
        String overlong = repeatChar('x', Constants.MAX_USER_LIST_NAME_LENGTH + 1);
        Set<String> raw = new HashSet<>(Arrays.asList(null, "", "bad\0name", overlong, maxLenValid, "BlockedUser"));
        MatchOptions mixed = createMatchOptions(raw);

        try (LogCapture logs = new LogCapture(Logger.getLogger(MageServerImpl.class))) {
            TableView created = server.roomCreateTable(host.getSessionId(), roomId, mixed);
            assertThat(created).isNotNull();
            assertThat(mixed.getBannedUsers()).containsExactlyInAnyOrder("blockeduser", maxLenValid);
            assertThat(logs.messages())
                    .anyMatch(msg -> msg.contains("Sanitized bannedUsers") && msg.contains("dropped 4 invalid entries"));

            assertThat(managers.tableManager().joinTable(
                    blocked.getId(), created.getTableId(), blocked.getName(),
                    PlayerType.HUMAN, 1, new DeckCardLists(), "")).isFalse();
            assertThat(managers.tableManager().joinTable(
                    allowed.getId(), created.getTableId(), allowed.getName(),
                    PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        }
    }

    @Test
    void test_CreateTournament_SanitizesAndSharesImmutableBannedUsersAcrossSubTablesAndGame() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        MageServerImpl server = new MageServerImpl(managers, "", true, false);
        UUID roomId = managers.gamesRoomManager().getMainRoomId();
        RecordingUser host = managers.addConnectedUser("SubHost");
        RecordingUser bannedWatcher = managers.addConnectedUser("BannedSpy");
        RecordingUser okWatcher = managers.addConnectedUser("GoodViewer");

        Set<String> raw = new HashSet<>(Arrays.asList(null, "", "bad\0nick", "BannedSpy"));
        TournamentOptions tourneyOptions = createTournamentOptions(raw);

        TableView tourneyTableView = server.roomCreateTournament(host.getSessionId(), roomId, tourneyOptions);
        assertThat(tourneyTableView).isNotNull();
        Set<String> normalized = tourneyOptions.getMatchOptions().getBannedUsers();
        assertThat(normalized).containsExactly("bannedspy");
        assertThatThrownBy(() -> normalized.add("Another"))
                .isInstanceOf(UnsupportedOperationException.class);

        // Tournament sub-table and game controller reuse the sanitized set cleanly
        Table subTable = managers.tableManager().createTable(roomId, tourneyOptions.getMatchOptions());
        assertThat(subTable.userIsBanned("BannedSpy")).isTrue();
        assertThat(subTable.userIsBanned("GoodViewer")).isFalse();
        assertThat(subTable.userIsBanned(null)).isFalse();

        GameController gameController = new GameController(
                managers, createGame(), new ConcurrentHashMap<>(), subTable.getId(), null
        );
        try {
            assertThat(gameController.watch(bannedWatcher.getId())).isFalse();
            assertThat(gameController.watch(okWatcher.getId())).isTrue();
        } finally {
            gameController.cleanUp();
        }
    }

    @Test
    void test_TableAndGameController_NullBannedUsersIsSafe() {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addRecordingUser("DirectHost");
        RecordingUser viewer = managers.addRecordingUser("OpenViewer");

        // Direct Table creation with null bannedUsers must not NPE
        MatchOptions nullOptions = createMatchOptions(null);
        Table nullTable = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), nullOptions);
        assertThat(nullTable.userIsBanned("Anyone")).isFalse();
        assertThat(nullTable.userIsBanned(null)).isFalse();

        GameController controller = new GameController(
                managers, createGame(), new ConcurrentHashMap<>(), nullTable.getId(), null
        );
        try {
            assertThat(controller.watch(viewer.getId())).isTrue();
        } finally {
            controller.cleanUp();
        }
    }

    @Test
    void test_BannedUsers_StoredLowercaseAndMatchedCaseInsensitively() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        MageServerImpl server = new MageServerImpl(managers, "", true, false);
        UUID roomId = managers.gamesRoomManager().getMainRoomId();
        RecordingUser host = managers.addConnectedUser("CaseHost");
        RecordingUser lowerTroll = managers.addConnectedUser("trolluser");
        RecordingUser upperTroll = managers.addConnectedUser("TROLLUSER");
        RecordingUser cleanUser = managers.addConnectedUser("Friendly");

        Set<String> raw = new HashSet<>(Arrays.asList("TrollUser", "TROLLUSER"));
        MatchOptions options = createMatchOptions(raw);
        TableView created = server.roomCreateTable(host.getSessionId(), roomId, options);
        assertThat(created).isNotNull();

        // Server stores normalized lowercase entries without case-variant duplicates
        assertThat(options.getBannedUsers()).containsExactly("trolluser");

        Table table = managers.tableManager().getTable(created.getTableId());
        assertThat(table.userIsBanned("TrollUser")).isTrue();
        assertThat(table.userIsBanned("trolluser")).isTrue();
        assertThat(table.userIsBanned("TROLLUSER")).isTrue();
        assertThat(table.userIsBanned("Friendly")).isFalse();

        // Both lowercase and uppercase variants are blocked from joining
        assertThat(managers.tableManager().joinTable(
                lowerTroll.getId(), created.getTableId(), lowerTroll.getName(),
                PlayerType.HUMAN, 1, new DeckCardLists(), "")).isFalse();
        assertThat(managers.tableManager().joinTable(
                upperTroll.getId(), created.getTableId(), upperTroll.getName(),
                PlayerType.HUMAN, 1, new DeckCardLists(), "")).isFalse();
        assertThat(managers.tableManager().joinTable(
                cleanUser.getId(), created.getTableId(), cleanUser.getName(),
                PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
    }

    private static final class LogCapture extends AppenderSkeleton implements AutoCloseable {

        private final Logger targetLogger;
        private final Level previousLevel;
        private final List<String> events = new ArrayList<>();

        private LogCapture(Logger targetLogger) {
            this.targetLogger = targetLogger;
            this.previousLevel = targetLogger.getLevel();
            targetLogger.setLevel(Level.INFO);
            targetLogger.addAppender(this);
        }

        @Override
        protected void append(LoggingEvent event) {
            if (event.getMessage() != null) {
                events.add(event.getMessage().toString());
            }
        }

        List<String> messages() {
            return events;
        }

        @Override
        public void close() {
            targetLogger.removeAppender(this);
            targetLogger.setLevel(previousLevel);
        }

        @Override
        public boolean requiresLayout() {
            return false;
        }
    }
}
