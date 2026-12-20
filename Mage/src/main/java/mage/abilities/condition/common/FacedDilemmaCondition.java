package mage.abilities.condition.common;

import mage.abilities.Ability;
import mage.abilities.condition.Condition;
import mage.abilities.hint.ConditionHint;
import mage.abilities.hint.Hint;
import mage.game.Game;
import mage.watchers.common.FacedDilemmaWatcher;

/**
 * Requires FacedDilemmaWatcher.
 *
 * @author JayDi85
 */
public enum FacedDilemmaCondition implements Condition {
    instance;
    private static final Hint hint = new ConditionHint(instance, "You faced a dilemma this turn");

    public static Hint getHint() {
        return hint;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        return FacedDilemmaWatcher.checkPlayer(source.getControllerId(), game);
    }

    @Override
    public String toString() {
        return "you faced a dilemma this turn";
    }
}
