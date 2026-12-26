package mage.abilities.dynamicvalue.common;

import mage.abilities.Ability;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.effects.Effect;
import mage.abilities.hint.Hint;
import mage.abilities.hint.ValueHint;
import mage.game.Game;
import mage.watchers.common.FacedDilemmaWatcher;

/**
 * Requires FacedDilemmaWatcher.
 *
 * @author JayDi85
 */
public enum FacedDilemmaCount implements DynamicValue {
    instance;
    private static final Hint hint = new ValueHint("Dilemmas you've faced this turn", instance);

    public static Hint getHint() {
        return hint;
    }

    @Override
    public int calculate(Game game, Ability sourceAbility, Effect effect) {
        return FacedDilemmaWatcher.getCount(sourceAbility.getControllerId(), game);
    }

    @Override
    public FacedDilemmaCount copy() {
        return this;
    }

    @Override
    public String getMessage() {
        return "dilemma you've faced this turn";
    }

    @Override
    public String toString() {
        return "1";
    }
}
