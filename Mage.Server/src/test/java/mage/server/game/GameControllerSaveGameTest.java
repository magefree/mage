package mage.server.game;

import mage.constants.MultiplayerAttackOption;
import mage.constants.RangeOfInfluence;
import mage.game.Game;
import mage.game.GameOptions;
import mage.game.GameStates;
import mage.game.TwoPlayerDuel;
import mage.game.mulligan.MulliganType;
import mage.server.managers.ManagerFactory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

import static org.assertj.core.api.Assertions.assertThat;

public class GameControllerSaveGameTest {

    @Test
    public void savedGameCanBeReadBack() throws IOException, ClassNotFoundException {
        Game game = new TwoPlayerDuel(MultiplayerAttackOption.LEFT, RangeOfInfluence.ALL,
                MulliganType.GAME_DEFAULT.getMulligan(0), 60, 20, 7);
        GameController controller = new GameController(stub(ManagerFactory.class), game,
                new ConcurrentHashMap<>(), UUID.randomUUID(), UUID.randomUUID(), new GameOptions());

        Path folder = Paths.get("saved");
        boolean folderExisted = Files.exists(folder);
        Files.createDirectories(folder);
        Path file = folder.resolve(game.getId() + ".game");
        try {
            assertThat(controller.saveGame()).isTrue();

            try (InputStream stream = Files.newInputStream(file);
                 ObjectInputStream input = new ObjectInputStream(new GZIPInputStream(stream))) {
                assertThat(((Game) input.readObject()).getId()).isEqualTo(game.getId());
                assertThat(input.readObject()).isInstanceOf(GameStates.class);
                assertThat(input.read()).isEqualTo(-1); // reading to the end also checks the gzip trailer
            }
        } finally {
            Files.deleteIfExists(file);
            if (!folderExisted) {
                Files.delete(folder);
            }
        }
    }

    /**
     * Server services that do nothing: saving a game does not depend on them
     */
    private static <T> T stub(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            Class<?> result = method.getReturnType();
            if (result == Boolean.class || result == boolean.class) {
                return false;
            }
            return result.isInterface() ? stub(result) : null;
        }));
    }
}
