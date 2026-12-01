package mage.abilities.common;

import mage.abilities.SpecialAction;
import mage.abilities.condition.common.MainPhaseStackEmptyCondition;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.Effect;
import mage.abilities.effects.common.RollPlanarDieEffect;
import mage.constants.Zone;
import mage.target.Target;

import java.util.List;

/**
 * 901.9. Any time the active player has priority and the stack is empty, but only during a main phase of their
 * turn, that player may roll the planar die. This is a special action, so it doesn't use the stack
 *
 * @author DarioBarrabinoDev
 */
public class RollPlanarDieSpecialAction extends SpecialAction {

    public RollPlanarDieSpecialAction(List<Effect> chaosEffects, List<Target> chaosTargets) {
        super(Zone.COMMAND);
        this.addEffect(new RollPlanarDieEffect(chaosEffects, chaosTargets));
        this.addCost(new GenericManaCost(0));
        this.setCondition(MainPhaseStackEmptyCondition.instance);
    }

    protected RollPlanarDieSpecialAction(final RollPlanarDieSpecialAction action) {
        super(action);
    }

    @Override
    public String getRule() {
        return super.getRule() + " Take this action only " + condition + '.';
    }

    @Override
    public RollPlanarDieSpecialAction copy() {
        return new RollPlanarDieSpecialAction(this);
    }
}
