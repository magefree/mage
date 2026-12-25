package mage.server.game;

import mage.constants.MultiplayerAttackOption;
import mage.constants.RangeOfInfluence;
import mage.game.Game;
import mage.game.GameOptions;
import mage.game.GameStates;
import mage.game.TwoPlayerDuel;
import mage.game.mulligan.MulliganType;
import mage.server.TestManagerFactory;
import mage.server.User;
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
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests that GameController enforces watcher bans without storing bannedUsers on Game / GameOptions.
 *
 * @author JayDi85
 */
public class GameControllerBannedUsersTest {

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

    @Test
    void test_IsAllowedToWatch_BlocksBannedAndAllowsUnbanned() {
        TestManagerFactory managers = new TestManagerFactory();
        User bannedUser = managers.addUser("BannedWatcher");
        User allowedUser = managers.addUser("AllowedWatcher");

        GameController controller = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                UUID.randomUUID(),
                null,
                Collections.singleton("BannedWatcher")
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
    void test_IsAllowedToWatch_UsesImmutableSnapshotOfBannedUsers() {
        TestManagerFactory managers = new TestManagerFactory();
        User initialBanned = managers.addUser("InitialBanned");
        User addedLater = managers.addUser("AddedLater");

        Set<String> mutableBanned = new HashSet<>();
        mutableBanned.add("InitialBanned");

        GameController controller = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                UUID.randomUUID(),
                null,
                mutableBanned
        );
        try {
            mutableBanned.clear();
            mutableBanned.add("AddedLater");

            assertThat(controller.isAllowedToWatch(initialBanned.getId())).isFalse();
            assertThat(controller.isAllowedToWatch(addedLater.getId())).isTrue();
        } finally {
            controller.cleanUp();
        }
    }

    @Test
    void test_IsAllowedToWatch_HandlesNullAndEmptyBannedUsers() {
        TestManagerFactory managers = new TestManagerFactory();
        User allowedUser = managers.addUser("AllowedWatcher");

        GameController nullBannedController = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                UUID.randomUUID(),
                null,
                null
        );
        GameController emptyBannedController = new GameController(
                managers,
                createGame(),
                new ConcurrentHashMap<>(),
                UUID.randomUUID(),
                null,
                Collections.emptySet()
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
        String bannedSentinel = "SecretBannedWatcher_U1_9f2c8d";
        TestManagerFactory managers = new TestManagerFactory();
        User bannedUser = managers.addUser(bannedSentinel);
        Game game = createGame();

        GameController controller = new GameController(
                managers,
                game,
                new ConcurrentHashMap<>(),
                UUID.randomUUID(),
                null,
                Collections.singleton(bannedSentinel)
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
