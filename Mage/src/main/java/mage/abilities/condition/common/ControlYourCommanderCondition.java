package mage.abilities.condition.common;

import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.game.Game;
import mage.players.Player;

/**
 * Checks if a player controls their commander.
 *
 * @author Alex-Vasile, JayDi85
 */
public enum ControlYourCommanderCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }
        return game.getBattlefield()
                .getAllActivePermanents(source.getControllerId())
                .stream()
                .anyMatch(permanent -> game.isCommanderObject(player, permanent));
    }

    @Override
    public String toString() {
        return "you control your commander";
    }
}
