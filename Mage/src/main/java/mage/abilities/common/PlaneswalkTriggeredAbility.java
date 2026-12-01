package mage.abilities.common;

import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.effects.common.PlaneswalkEffect;
import mage.constants.PlanarDieRollResult;
import mage.constants.RollDieType;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.DieRolledEvent;
import mage.game.events.GameEvent;

/**
 * 901.8. The planeswalking ability reads "Whenever you roll the Planeswalker symbol on the planar die,
 * planeswalk." It's controlled by the player whose roll caused it to trigger
 * 901.9c. If the Planeswalker symbol is rolled, the planeswalking ability triggers and goes on the stack
 *
 * @author DarioBarrabinoDev
 */
public class PlaneswalkTriggeredAbility extends TriggeredAbilityImpl {

    public PlaneswalkTriggeredAbility() {
        super(Zone.COMMAND, new PlaneswalkEffect(false), false);
        setTriggerPhrase("Whenever you roll {PW}, ");
    }

    protected PlaneswalkTriggeredAbility(final PlaneswalkTriggeredAbility ability) {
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
                && drEvent.getPlanarResult() == PlanarDieRollResult.PLANAR_ROLL
                && this.isControlledBy(event.getTargetId());
    }

    @Override
    public PlaneswalkTriggeredAbility copy() {
        return new PlaneswalkTriggeredAbility(this);
    }
}
