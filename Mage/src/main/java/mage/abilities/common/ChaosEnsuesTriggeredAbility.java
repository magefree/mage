package mage.abilities.common;

import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.effects.Effect;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;

/**
 * 311.7. Each plane card has a triggered ability that triggers "Whenever chaos ensues". Chaos ensues when the
 * chaos symbol is rolled on the planar die (901.9b) or when a resolving spell or ability says it does.
 * A chaos ability is controlled by the current planar controller
 *
 * @author DarioBarrabinoDev
 */
public class ChaosEnsuesTriggeredAbility extends TriggeredAbilityImpl {

    public ChaosEnsuesTriggeredAbility(Effect effect) {
        super(Zone.COMMAND, effect, false);
        setTriggerPhrase("Whenever chaos ensues, ");
    }

    protected ChaosEnsuesTriggeredAbility(final ChaosEnsuesTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.CHAOS_ENSUED;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        return this.isControlledBy(event.getPlayerId());
    }

    @Override
    public ChaosEnsuesTriggeredAbility copy() {
        return new ChaosEnsuesTriggeredAbility(this);
    }
}
