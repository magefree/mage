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
 * @author TheElk801
 */
public class TemptedByTheRingWatcher extends Watcher {

    private final Map<UUID, Integer> map = new HashMap<>();

    /**
     * Game default watcher
     */
    public TemptedByTheRingWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.TEMPTED_BY_RING) {
            map.compute(event.getPlayerId(), CardUtil::setOrIncrementValue);
        }
    }

    public static int getCount(UUID playerId, Game game) {
        return game
                .getState()
                .getWatcher(TemptedByTheRingWatcher.class)
                .map
                .getOrDefault(playerId, 0);
    }
}
