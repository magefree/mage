package mage.server.game;

import mage.constants.MultiplayerAttackOption;
import mage.constants.RangeOfInfluence;
import mage.game.Game;
import mage.game.GameStates;
import mage.game.TwoPlayerDuel;
import mage.game.mulligan.MulliganType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author JayDi85
 */
public class GameControllerSaveGameTest {

    @Test
    void test_SaveGame_WritesCompleteArchive(@TempDir Path tempDir) throws IOException, ClassNotFoundException {
        Game game = new TwoPlayerDuel(
                MultiplayerAttackOption.LEFT,
                RangeOfInfluence.ALL,
                MulliganType.GAME_DEFAULT.getMulligan(0),
                60, 20, 7
        );
        game.setSaveGame(true);
        game.saveState(false);

        Path file = tempDir.resolve(game.getId() + ".game");
        assertThat(GameController.saveGame(game, file)).isTrue();

        try (InputStream stream = Files.newInputStream(file);
             InputStream gzip = new GZIPInputStream(stream);
             ObjectInputStream input = new ObjectInputStream(gzip)) {
            Game loadedGame = (Game) input.readObject();
            GameStates loadedStates = (GameStates) input.readObject();
            assertThat(loadedGame.getId()).isEqualTo(game.getId());
            assertThat(loadedStates.getSize()).isEqualTo(1);
            assertThat(input.read()).isEqualTo(-1); // verify complete GZIP trailer
        }
    }

    @Test
    void test_SaveGame_MissingParentDirectoryReturnsFalse(@TempDir Path tempDir) {
        Game game = new TwoPlayerDuel(
                MultiplayerAttackOption.LEFT,
                RangeOfInfluence.ALL,
                MulliganType.GAME_DEFAULT.getMulligan(0),
                60, 20, 7
        );

        Path file = tempDir.resolve("missing").resolve(game.getId() + ".game");
        assertThat(GameController.saveGame(game, file)).isFalse();
        assertThat(Files.exists(file)).isFalse();
    }
}
