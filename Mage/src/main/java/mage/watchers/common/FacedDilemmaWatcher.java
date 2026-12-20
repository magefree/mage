package mage.watchers.common;

import mage.constants.WatcherScope;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.util.CardUtil;
import mage.watchers.Watcher;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author JayDi85
 */
public class FacedDilemmaWatcher extends Watcher {

    private final Map<UUID, Integer> playerMap = new HashMap<>();

    public FacedDilemmaWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.FACED_DILEMMA && event.getPlayerId() != null) {
            playerMap.compute(event.getPlayerId(), CardUtil::setOrIncrementValue);
        }
    }

    @Override
    public void reset() {
        super.reset();
        playerMap.clear();
    }

    public static int getCount(UUID playerId, Game game) {
        FacedDilemmaWatcher watcher = game.getState().getWatcher(FacedDilemmaWatcher.class);
        return watcher != null ? watcher.playerMap.getOrDefault(playerId, 0) : 0;
    }

    public static boolean checkPlayer(UUID playerId, Game game) {
        return getCount(playerId, game) > 0;
    }
}
