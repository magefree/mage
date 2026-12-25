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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests session-based admin authentication and authorization:
 * - regular login and registration reject the Admin name in any case with a generic message;
 * - UserManager.isAdmin(UUID) checks the active session via SessionManager.isAdmin(sessionId);
 * - connectAdmin always starts from a clean slate (new User/UUID, old Admin sessions/tables cleared);
 * - admin can watch any match table, tournament, tournament sub-table, or game even when passworded,
 *   spectators are disabled, or Admin is in bannedUsers.
 *
 * @author JayDi85
 */
public class AdminSessionAndWatchTest {

    @BeforeAll
    static void loadPlugins() {
        TestManagerFactory.ensurePluginsLoaded();
    }

    private static MatchOptions createMatchOptions(boolean spectatorsAllowed, String password, String... bannedNames) {
        MatchOptions options = new MatchOptions("Private Match", "Two Player Duel", false);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.setDeckType("Constructed - Freeform Unlimited");
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setEdhPowerLevel(0);
        options.setPassword(password);
        options.setSpectatorsAllowed(spectatorsAllowed);
        options.setBannedUsers(toLowerSet(bannedNames));
        return options;
    }

    private static TournamentOptions createTournamentOptions(boolean watchingAllowed, String password, String... bannedNames) {
        TournamentOptions options = new TournamentOptions("Private Tourney", "Constructed Elimination", false);
        options.setTournamentType("Constructed Elimination");
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setPassword(password);
        options.setWatchingAllowed(watchingAllowed);
        options.getMatchOptions().setSpectatorsAllowed(watchingAllowed);
        options.getMatchOptions().setGameType("Two Player Duel");
        options.getMatchOptions().setDeckType("Constructed - Freeform Unlimited");
        options.getMatchOptions().setBannedUsers(toLowerSet(bannedNames));
        return options;
    }

    private static Set<String> toLowerSet(String... names) {
        Set<String> result = new HashSet<>();
        for (String name : names) {
            result.add(name.toLowerCase(Locale.ROOT));
        }
        return Collections.unmodifiableSet(result);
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
    void test_ReservedAdminName_BlockedCaseInsensitivelyOnLoginAndRegistration() throws Exception {
        TestManagerFactory anonManagers = new TestManagerFactory(false);
        for (String blockedName : Arrays.asList("Admin", "admin", "ADMIN", "aDmIn", " Admin ", "\tADMIN\n")) {
            String sessionId = UUID.randomUUID().toString();
            anonManagers.sessionManager().createSession(sessionId, null);
            Session session = anonManagers.sessionManager().getSession(sessionId).orElseThrow(AssertionError::new);

            String connectErr = session.connectUser(blockedName, "", "");
            assertThat(connectErr).isEqualTo(Session.MSG_USERNAME_NOT_ALLOWED);
            assertThat(connectErr.toLowerCase(Locale.ROOT)).doesNotContain("admin");
            assertThat(connectErr.toLowerCase(Locale.ROOT)).doesNotContain("reserved");
            assertThat(session.isAdmin()).isFalse();
            assertThat(session.getUserId()).isNull();

            String handlingErr = session.connectUserHandling(blockedName, "", "");
            assertThat(handlingErr).isEqualTo(Session.MSG_USERNAME_NOT_ALLOWED);
            assertThat(session.isAdmin()).isFalse();
            assertThat(session.getUserId()).isNull();
        }

        // Positive control: normal usernames (including ones starting with Admin...) still connect
        RecordingUser normal = anonManagers.addConnectedUser("AdminHelper");
        assertThat(normal.getName()).isEqualTo("AdminHelper");
        assertThat(anonManagers.userManager().isAdmin(normal.getId())).isFalse();
        assertThat(anonManagers.sessionManager().isAdmin(normal.getSessionId())).isFalse();

        // Registration path rejects Admin in any case with the same generic message
        TestManagerFactory authManagers = new TestManagerFactory(true);
        for (String blockedName : Arrays.asList("Admin", "admin", "ADMIN", " Admin ")) {
            String sessionId = UUID.randomUUID().toString();
            authManagers.sessionManager().createSession(sessionId, null);
            Session session = authManagers.sessionManager().getSession(sessionId).orElseThrow(AssertionError::new);

            String regErr = session.registerUser(blockedName, "Pass12345", "test@example.com");
            assertThat(regErr).isEqualTo(Session.MSG_USERNAME_NOT_ALLOWED);
            assertThat(regErr.toLowerCase(Locale.ROOT)).doesNotContain("admin");
            assertThat(regErr.toLowerCase(Locale.ROOT)).doesNotContain("reserved");
        }
    }

    @Test
    void test_UserManagerImplIsAdmin_ChecksActiveAdminSessionNotUsername() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        UserManagerImpl realUserManager = new UserManagerImpl(managers);
        try {
            // A User named "Admin" without an admin session must NOT be admin
            User fakeAdmin = realUserManager.createUser(User.ADMIN_NAME, "127.0.0.1", null)
                    .orElseThrow(AssertionError::new);
            assertThat(realUserManager.isAdmin(fakeAdmin.getId())).isFalse();

            String userSessionId = UUID.randomUUID().toString();
            managers.sessionManager().createSession(userSessionId, null);
            realUserManager.connectToSession(userSessionId, fakeAdmin.getId());

            try (LogCapture logs = new LogCapture(Logger.getLogger(SessionManagerImpl.class))) {
                assertThat(managers.sessionManager().isAdmin(userSessionId)).isFalse();
                assertThat(realUserManager.isAdmin(fakeAdmin.getId())).isFalse();
                // Quiet isAdmin(sessionId) check must not spam ERROR logs on regular sessions
                assertThat(logs.errorMessages()).isEmpty();
            }

            // Real admin session via SessionManager.connectAdmin returns true
            String adminSessionId = UUID.randomUUID().toString();
            managers.sessionManager().createSession(adminSessionId, null);
            assertThat(managers.sessionManager().connectAdmin(adminSessionId)).isTrue();
            assertThat(managers.sessionManager().isAdmin(adminSessionId)).isTrue();

            // Binding realUserManager's user to the real admin session makes isAdmin true until disconnect
            realUserManager.connectToSession(adminSessionId, fakeAdmin.getId());
            assertThat(realUserManager.isAdmin(fakeAdmin.getId())).isTrue();

            managers.sessionManager().disconnect(adminSessionId, DisconnectReason.DisconnectedByUser, false);
            assertThat(managers.sessionManager().isAdmin(adminSessionId)).isFalse();
            assertThat(realUserManager.isAdmin(fakeAdmin.getId())).isFalse();
            assertThat(managers.sessionManager().isAdmin(null)).isFalse();
            assertThat(managers.sessionManager().isAdmin("")).isFalse();
        } finally {
            realUserManager.CONNECTION_EXPIRED_EXECUTOR.shutdownNow();
            realUserManager.USERS_LIST_REFRESH_EXECUTOR.shutdownNow();
        }
    }

    @Test
    void test_TableRemove_RejectsFakeAdminNameAndAllowsRealAdminSession() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addConnectedUser("HostPlayer");
        Table table = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), createMatchOptions(true, ""));

        // Even if a User named "Admin" exists with a regular non-admin session, it cannot remove another player's table
        User spoofedAdmin = managers.addRecordingUser(User.ADMIN_NAME);
        String spoofSessionId = UUID.randomUUID().toString();
        managers.sessionManager().createSession(spoofSessionId, null);
        managers.userManager().connectToSession(spoofSessionId, spoofedAdmin.getId());
        assertThat(managers.userManager().isAdmin(spoofedAdmin.getId())).isFalse();
        assertThat(managers.tableManager().removeTable(spoofedAdmin.getId(), table.getId())).isFalse();
        assertThat(managers.tableManager().getTable(table.getId())).isNotNull();

        // Real admin session can remove the table
        RecordingUser realAdmin = managers.addConnectedAdmin();
        assertThat(managers.userManager().isAdmin(realAdmin.getId())).isTrue();
        assertThat(managers.tableManager().removeTable(realAdmin.getId(), table.getId())).isTrue();
        assertThat(managers.tableManager().getTable(table.getId())).isNull();
    }

    @Test
    void test_ConnectAdmin_StartsFromCleanSlateOnNewAndReusedSession() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        UUID roomId = managers.gamesRoomManager().getMainRoomId();

        // Simulate a pre-existing user named "admin" with a live session and an active waiting table
        RecordingUser staleAdmin = managers.addRecordingUser("admin");
        String staleSessionId = UUID.randomUUID().toString();
        managers.sessionManager().createSession(staleSessionId, null);
        managers.userManager().connectToSession(staleSessionId, staleAdmin.getId());
        staleAdmin.setUserState(User.UserState.Connected);

        Table staleTable = managers.tableManager().createTable(roomId, staleAdmin.getId(), createMatchOptions(true, ""));
        TableController staleController = managers.tableManager().getController(staleTable.getId()).orElseThrow(AssertionError::new);
        assertThat(staleController.joinTable(staleAdmin.getId(), staleAdmin.getName(), PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        assertThat(managers.tableManager().getTable(staleTable.getId())).isNotNull();

        // Real admin connects on a new session: old user/session/table are wiped and admin gets a fresh User + UUID
        String adminSessionId = UUID.randomUUID().toString();
        managers.sessionManager().createSession(adminSessionId, null);
        assertThat(managers.sessionManager().connectAdmin(adminSessionId)).isTrue();

        Session adminSession = managers.sessionManager().getSession(adminSessionId).orElseThrow(AssertionError::new);
        User adminUser1 = managers.userManager().getUser(adminSession.getUserId()).orElseThrow(AssertionError::new);
        assertThat(adminUser1.getId()).isNotEqualTo(staleAdmin.getId());
        assertThat(adminUser1.getName()).isEqualTo(User.ADMIN_NAME);
        assertThat(managers.userManager().isAdmin(adminUser1.getId())).isTrue();
        assertThat(managers.sessionManager().isValidSession(staleSessionId)).isFalse();
        assertThat(managers.userManager().getUser(staleAdmin.getId())).isEmpty();
        assertThat(managers.tableManager().getTable(staleTable.getId())).isNull();

        // Re-login over the SAME sessionId: still creates a brand-new clean User while keeping adminSessionId valid
        assertThat(managers.sessionManager().connectAdmin(adminSessionId)).isTrue();
        assertThat(managers.sessionManager().isValidSession(adminSessionId)).isTrue();
        assertThat(managers.sessionManager().isAdmin(adminSessionId)).isTrue();

        User adminUser2 = managers.userManager().getUser(adminSession.getUserId()).orElseThrow(AssertionError::new);
        assertThat(adminUser2.getId()).isNotEqualTo(adminUser1.getId());
        assertThat(managers.userManager().getUser(adminUser1.getId())).isEmpty();
        assertThat(managers.userManager().isAdmin(adminUser1.getId())).isFalse();
        assertThat(managers.userManager().isAdmin(adminUser2.getId())).isTrue();
    }

    @Test
    void test_AdminWatch_BypassesSpectatorsDisabledBannedAndPasswordOnMatchTableAndGame() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addConnectedUser("HostPlayer");
        RecordingUser opponent = managers.addConnectedUser("OpponentOne");
        RecordingUser normalWatcher = managers.addConnectedUser("NormalWatch");
        RecordingUser bannedWatcher = managers.addConnectedUser("BannedWatch");
        RecordingUser admin = managers.addConnectedAdmin();

        MatchOptions options = createMatchOptions(false, "secret123", "Admin", "BannedWatch");
        Table table = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), options);
        TableController tableController = managers.tableManager().getController(table.getId()).orElseThrow(AssertionError::new);
        assertThat(tableController.joinTable(host.getId(), host.getName(), PlayerType.HUMAN, 1, new DeckCardLists(), "secret123")).isTrue();
        assertThat(tableController.joinTable(opponent.getId(), opponent.getName(), PlayerType.HUMAN, 1, new DeckCardLists(), "secret123")).isTrue();

        // Prepare dueling state with an active game
        table.getMatch().startMatch();
        table.getMatch().startGame();
        table.initGame();
        table.setState(TableState.DUELING);
        Game game = table.getMatch().getGame();
        game.setGameOptions(new GameOptions());

        // Normal and banned users are blocked from watching the table
        assertThat(tableController.watchTable(normalWatcher.getId())).isFalse();
        assertThat(tableController.watchTable(bannedWatcher.getId())).isFalse();
        assertThat(normalWatcher.hasCallback(ClientCallbackMethod.WATCHGAME)).isFalse();
        assertThat(bannedWatcher.hasCallback(ClientCallbackMethod.WATCHGAME)).isFalse();

        // Admin bypasses password, spectatorsAllowed=false, and bannedUsers on TableController.watchTable
        admin.clearCallbacks();
        assertThat(tableController.watchTable(admin.getId())).isTrue();
        assertThat(admin.hasCallback(ClientCallbackMethod.WATCHGAME)).isTrue();

        // Same enforcement and admin bypass on GameController.watch & isAllowedToWatch
        GameController gameController = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                table.getId(),
                null
        );
        assertThat(gameController.watch(normalWatcher.getId())).isFalse();
        assertThat(gameController.isAllowedToWatch(bannedWatcher.getId())).isFalse();
        assertThat(gameController.watch(bannedWatcher.getId())).isFalse();

        admin.clearCallbacks();
        assertThat(gameController.isAllowedToWatch(admin.getId())).isTrue();
        assertThat(gameController.watch(admin.getId())).isTrue();
        assertThat(admin.hasCallback(ClientCallbackMethod.GAME_INIT)).isTrue();

        // Once admin disconnects, admin privilege is revoked immediately
        managers.sessionManager().disconnect(admin.getSessionId(), DisconnectReason.DisconnectedByUser, true);
        assertThat(managers.userManager().isAdmin(admin.getId())).isFalse();
        assertThat(gameController.isAllowedToWatch(admin.getId())).isFalse();
    }

    @Test
    void test_AdminWatch_BypassesWatchingDisabledBannedAndPasswordOnTournamentAndSubTable() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        RecordingUser host = managers.addConnectedUser("TourneyHost");
        RecordingUser normalWatcher = managers.addConnectedUser("NormalWatch");
        RecordingUser bannedWatcher = managers.addConnectedUser("BannedWatch");
        RecordingUser admin = managers.addConnectedAdmin();

        TournamentOptions tourneyOptions = createTournamentOptions(false, "tourneyPass", "Admin", "BannedWatch");
        Table tourneyTable = managers.tableManager().createTournamentTable(UUID.randomUUID(), host.getId(), tourneyOptions);
        TableController tourneyController = managers.tableManager().getController(tourneyTable.getId()).orElseThrow(AssertionError::new);

        // Banned user cannot watch tournament; admin bypasses bannedUsers and password
        assertThat(tourneyController.watchTable(bannedWatcher.getId())).isFalse();
        assertThat(bannedWatcher.hasCallback(ClientCallbackMethod.SHOW_TOURNAMENT)).isFalse();

        admin.clearCallbacks();
        assertThat(tourneyController.watchTable(admin.getId())).isTrue();
        assertThat(admin.hasCallback(ClientCallbackMethod.SHOW_TOURNAMENT)).isTrue();

        // Create a tournament sub-table (inherits watchingAllowed=false and bannedUsers from tournament)
        MatchOptions subMatchOptions = createMatchOptions(true, "subPass", "Admin", "BannedWatch");
        Table subTable = managers.tableManager().createTable(UUID.randomUUID(), host.getId(), subMatchOptions);
        subTable.setTournamentSubTable(tourneyTable.getId());
        subTable.setTournament(tourneyTable.getTournament());
        subTable.getMatch().startMatch();
        subTable.getMatch().startGame();
        subTable.initGame();
        subTable.setState(TableState.DUELING);

        TableController subController = managers.tableManager().getController(subTable.getId()).orElseThrow(AssertionError::new);
        assertThat(subController.watchTable(normalWatcher.getId())).isFalse();
        assertThat(subController.watchTable(bannedWatcher.getId())).isFalse();

        admin.clearCallbacks();
        assertThat(subController.watchTable(admin.getId())).isTrue();
        assertThat(admin.hasCallback(ClientCallbackMethod.WATCHGAME)).isTrue();

        // GameController for the tournament sub-table also blocks regular watchers and allows admin
        GameController subGameController = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                subTable.getId(),
                null
        );
        assertThat(subGameController.watch(normalWatcher.getId())).isFalse();
        assertThat(subGameController.watch(bannedWatcher.getId())).isFalse();

        admin.clearCallbacks();
        assertThat(subGameController.isAllowedToWatch(admin.getId())).isTrue();
        assertThat(subGameController.watch(admin.getId())).isTrue();
        assertThat(admin.hasCallback(ClientCallbackMethod.GAME_INIT)).isTrue();
    }

    @Test
    void test_ConnectAdmin_ReLoginOverNonAdminSessionReplacesUserCleanly() throws Exception {
        TestManagerFactory managers = new TestManagerFactory();
        UUID roomId = managers.gamesRoomManager().getMainRoomId();

        // Connect as a regular user who creates and joins a table
        RecordingUser regular = managers.addConnectedUser("NormalUser");
        String sharedSessionId = regular.getSessionId();
        Table regularTable = managers.tableManager().createTable(roomId, regular.getId(), createMatchOptions(true, ""));
        TableController controller = managers.tableManager().getController(regularTable.getId()).orElseThrow(AssertionError::new);
        assertThat(controller.joinTable(regular.getId(), regular.getName(), PlayerType.HUMAN, 1, new DeckCardLists(), "")).isTrue();
        assertThat(managers.sessionManager().isAdmin(sharedSessionId)).isFalse();

        // Calling connectAdmin on the same session detaches and removes the old user/table and starts Admin cleanly
        assertThat(managers.sessionManager().connectAdmin(sharedSessionId)).isTrue();
        assertThat(managers.sessionManager().isValidSession(sharedSessionId)).isTrue();
        assertThat(managers.sessionManager().isAdmin(sharedSessionId)).isTrue();
        assertThat(managers.userManager().getUser(regular.getId())).isEmpty();
        assertThat(managers.tableManager().getTable(regularTable.getId())).isNull();

        Session session = managers.sessionManager().getSession(sharedSessionId).orElseThrow(AssertionError::new);
        User adminUser = managers.userManager().getUser(session.getUserId()).orElseThrow(AssertionError::new);
        assertThat(adminUser.getId()).isNotEqualTo(regular.getId());
        assertThat(adminUser.getName()).isEqualTo(User.ADMIN_NAME);
        assertThat(managers.userManager().isAdmin(adminUser.getId())).isTrue();
    }

    private static final class LogCapture extends AppenderSkeleton implements AutoCloseable {

        private final Logger logger;
        private final List<LoggingEvent> events = new ArrayList<>();

        private LogCapture(Logger logger) {
            this.logger = logger;
            this.logger.addAppender(this);
        }

        @Override
        protected void append(LoggingEvent event) {
            events.add(event);
        }

        private List<String> errorMessages() {
            List<String> result = new ArrayList<>();
            for (LoggingEvent event : events) {
                if (event.getLevel().isGreaterOrEqual(Level.ERROR)) {
                    result.add(String.valueOf(event.getRenderedMessage()));
                }
            }
            return result;
        }

        @Override
        public void close() {
            logger.removeAppender(this);
        }

        @Override
        public boolean requiresLayout() {
            return false;
        }
    }
}
