package mage.abilities.condition.common;

import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.filter.FilterPermanent;
import mage.filter.predicate.mageobject.CommanderPredicate;
import mage.game.Game;

/**
 * Checks if a player control ANY (not just their own) commander.
 *
 * @author TheElk801, JayDi85
 */
public enum ControlACommanderCondition implements Condition {
    instance;

    private static final FilterPermanent filter = new FilterPermanent();

    static {
        filter.add(CommanderPredicate.instance);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        return game.getBattlefield().countAll(filter, source.getControllerId(), game) > 0;
    }

    @Override
    public String toString() {
        return "you control a commander";
    }
}
