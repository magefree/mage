package mage.abilities.hint.common;

import mage.abilities.Ability;
import mage.abilities.hint.Hint;
import mage.game.Game;
import mage.players.Player;
import mage.watchers.common.PlayerLostLifeWatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Shows the amount of life lost this turn by each player in range,
 * starting with the controller in range order.
 *
 * @author JayDi85
 */
public enum PlayersLostLifeHint implements Hint {
    instance;

    @Override
    public String getText(Game game, Ability ability) {
        PlayerLostLifeWatcher watcher = game.getState().getWatcher(PlayerLostLifeWatcher.class);
        if (watcher == null) {
            return null;
        }
        List<String> info = new ArrayList<>();
        for (UUID playerId : game.getState().getPlayersInRange(ability.getControllerId(), game, true)) {
            Player player = game.getPlayer(playerId);
            if (player != null) {
                info.add(player.getLogName() + " (" + watcher.getLifeLost(playerId) + ')');
            }
        }
        if (info.isEmpty()) {
            return null;
        }
        return "Lost life this turn: " + String.join(", ", info);
    }

    @Override
    public PlayersLostLifeHint copy() {
        return this;
    }
}
