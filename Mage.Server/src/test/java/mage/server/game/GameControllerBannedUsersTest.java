package mage.server.game;

import mage.constants.MultiplayerAttackOption;
import mage.constants.RangeOfInfluence;
import mage.game.Game;
import mage.game.GameOptions;
import mage.game.GameStates;
import mage.game.Table;
import mage.game.TwoPlayerDuel;
import mage.game.match.MatchOptions;
import mage.game.mulligan.MulliganType;
import mage.players.PlayerType;
import mage.server.TestManagerFactory;
import mage.server.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests that GameController enforces watcher bans via Table / MatchOptions without storing
 * bannedUsers on Game / GameOptions.
 *
 * @author JayDi85
 */
public class GameControllerBannedUsersTest {

    @BeforeAll
    static void loadPlugins() {
        TestManagerFactory.ensurePluginsLoaded();
    }

    private static Game createGame() {
        Game game = new TwoPlayerDuel(
                MultiplayerAttackOption.LEFT,
                RangeOfInfluence.ALL,
                MulliganType.GAME_DEFAULT.getMulligan(0),
                60, 20, 7
        );
        GameOptions options = new GameOptions();
        options.rollbackTurnsAllowed = true;
        game.setGameOptions(options);
        return game;
    }

    private static Table createTable(TestManagerFactory managers, UUID hostId, Set<String> bannedUsers) {
        MatchOptions options = new MatchOptions("Test Match", "Two Player Duel", false);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.getPlayerTypes().add(PlayerType.HUMAN);
        options.setDeckType("Constructed - Freeform Unlimited");
        options.setQuitRatio(100);
        options.setMinimumRating(0);
        options.setEdhPowerLevel(0);
        options.setSpectatorsAllowed(true);
        options.setBannedUsers(bannedUsers);
        return managers.tableManager().createTable(UUID.randomUUID(), hostId, options);
    }

    @Test
    void test_IsAllowedToWatch_BlocksBannedAndAllowsUnbanned() {
        TestManagerFactory managers = new TestManagerFactory();
        User host = managers.addUser("HostPlayer");
        User bannedUser = managers.addUser("BannedWatcher");
        User allowedUser = managers.addUser("AllowedWatcher");
        Table table = createTable(managers, host.getId(), Collections.singleton("BannedWatcher"));

        GameController controller = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                table.getId(),
                null
        );
        try {
            assertThat(controller.isAllowedToWatch(bannedUser.getId())).isFalse();
            assertThat(controller.isAllowedToWatch(allowedUser.getId())).isTrue();
            assertThat(controller.isAllowedToWatch(UUID.randomUUID())).isFalse();
        } finally {
            controller.cleanUp();
        }
    }

    @Test
    void test_IsAllowedToWatch_HandlesNullAndEmptyBannedUsers() {
        TestManagerFactory managers = new TestManagerFactory();
        User host = managers.addUser("HostPlayer");
        User allowedUser = managers.addUser("AllowedWatcher");

        Table nullBannedTable = createTable(managers, host.getId(), null);
        Table emptyBannedTable = createTable(managers, host.getId(), Collections.emptySet());

        GameController nullBannedController = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                nullBannedTable.getId(),
                null
        );
        GameController emptyBannedController = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                emptyBannedTable.getId(),
                null
        );
        try {
            assertThat(nullBannedController.isAllowedToWatch(allowedUser.getId())).isTrue();
            assertThat(emptyBannedController.isAllowedToWatch(allowedUser.getId())).isTrue();
        } finally {
            nullBannedController.cleanUp();
            emptyBannedController.cleanUp();
        }
    }

    @Test
    void test_SaveGame_DoesNotSerializeBannedUsers(@TempDir Path tempDir) throws IOException, ClassNotFoundException {
        String bannedSentinel = "SecretBannedWatcher_9f2c8d";
        TestManagerFactory managers = new TestManagerFactory();
        User host = managers.addUser("HostPlayer");
        User bannedUser = managers.addUser(bannedSentinel);
        Table table = createTable(managers, host.getId(), Collections.singleton(bannedSentinel));
        Game game = createGame();

        GameController controller = new GameController(
                managers,
                game,
                new ConcurrentHashMap<>(),
                table.getId(),
                null
        );
        try {
            assertThat(controller.isAllowedToWatch(bannedUser.getId())).isFalse();

            game.setSaveGame(true);
            game.saveState(false);

            Path file = tempDir.resolve(game.getId() + ".game");
            assertThat(GameController.saveGame(game, file)).isTrue();

            byte[] uncompressed = readGzipBytes(file);
            String serializedContent = new String(uncompressed, StandardCharsets.ISO_8859_1);
            assertThat(serializedContent).doesNotContain(bannedSentinel);

            try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(uncompressed))) {
                Game loadedGame = (Game) input.readObject();
                GameStates loadedStates = (GameStates) input.readObject();
                assertThat(loadedGame.getId()).isEqualTo(game.getId());
                assertThat(loadedStates.getSize()).isEqualTo(1);
            }
        } finally {
            controller.cleanUp();
        }
    }

    private static byte[] readGzipBytes(Path file) throws IOException {
        try (InputStream stream = Files.newInputStream(file);
             InputStream gzip = new GZIPInputStream(stream);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int read;
            while ((read = gzip.read(buf)) != -1) {
                out.write(buf, 0, read);
            }
            return out.toByteArray();
        }
    }
}
