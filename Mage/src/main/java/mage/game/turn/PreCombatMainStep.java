package mage.game.turn;

import mage.abilities.common.SagaAbility;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.counters.CounterType;
import mage.filter.FilterPermanent;
import mage.filter.predicate.mageobject.AbilityPredicate;
import mage.game.Game;
import mage.game.events.GameEvent.EventType;
import mage.game.permanent.Permanent;

import java.util.UUID;

/**
 * @author BetaSteward_at_googlemail.com
 */
public class PreCombatMainStep extends Step {

    private static final FilterPermanent filter = new FilterPermanent("Saga");

    static {
        filter.add(SubType.SAGA.getPredicate());
        filter.add(new AbilityPredicate(SagaAbility.class));
    }

    public PreCombatMainStep() {
        super(PhaseStep.PRECOMBAT_MAIN, true);
        this.stepEvent = EventType.PRECOMBAT_MAIN_STEP;
        this.preStepEvent = EventType.PRECOMBAT_MAIN_STEP_PRE;
        this.postStepEvent = EventType.PRECOMBAT_MAIN_STEP_POST;
    }

    private PreCombatMainStep(final PreCombatMainStep step) {
        super(step);
    }

    @Override
    public void beginStep(Game game, UUID activePlayerId) {
        super.beginStep(game, activePlayerId);
        for (Permanent saga : game.getBattlefield().getAllActivePermanents(filter, activePlayerId, game)) {
            if (saga != null) {
                // 715.3c
                // As a player's precombat main phase begins, that player puts a lore counter on each Saga they
                // control with one or more chapter abilities. This turn-based action doesn't use the stack.
                // 
                // it's a turn base action, not effect - e.g. not affected by Doubling Season (see 715.3c / 505.4)
                saga.addCounters(CounterType.LORE.createInstance(), activePlayerId, null, game, false);
            }
        }
    }

    @Override
    public PreCombatMainStep copy() {
        return new PreCombatMainStep(this);
    }

}
