package mage.abilities.common;

import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.effects.Effect;
import mage.constants.PlanarDieRollResult;
import mage.constants.RollDieType;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.DieRolledEvent;
import mage.game.events.GameEvent;

/**
 * 901.9b. If the chaos symbol is rolled, chaos ensues (see rule 311.7), so the chaos abilities of the plane
 * trigger and go on the stack
 *
 * @author DarioBarrabinoDev
 */
public class ChaosEnsuesTriggeredAbility extends TriggeredAbilityImpl {

    public ChaosEnsuesTriggeredAbility(Effect effect) {
        super(Zone.COMMAND, effect, false);
        setTriggerPhrase("Whenever you roll {CHAOS}, ");
    }

    protected ChaosEnsuesTriggeredAbility(final ChaosEnsuesTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.DIE_ROLLED;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        DieRolledEvent drEvent = (DieRolledEvent) event;
        return drEvent.getRollDieType() == RollDieType.PLANAR
                && drEvent.getPlanarResult() == PlanarDieRollResult.CHAOS_ROLL
                && this.isControlledBy(event.getTargetId());
    }

    @Override
    public ChaosEnsuesTriggeredAbility copy() {
        return new ChaosEnsuesTriggeredAbility(this);
    }
}
