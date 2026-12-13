package mage.abilities.common;

import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.effects.Effect;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.target.targetpointer.FixedTarget;
import mage.target.targetpointer.FixedTargets;
import mage.util.CardUtil;

/**
 * @author LevelX2
 */

public class SacrificeSourceTriggeredAbility extends TriggeredAbilityImpl {

    private final boolean setTargetPointer;

    public SacrificeSourceTriggeredAbility(Effect effect) {
        this(effect, false);
    }

    public SacrificeSourceTriggeredAbility(Effect effect, boolean optional) {
        this(effect, optional, false);
    }

    public SacrificeSourceTriggeredAbility(Effect effect, boolean optional, boolean setTargetPointer) {
        super(Zone.ALL, effect, optional);
        this.setTargetPointer = setTargetPointer;
        setTriggerPhrase("When you sacrifice {this}, ");
        setLeavesTheBattlefieldTrigger(true);
    }

    protected SacrificeSourceTriggeredAbility(final SacrificeSourceTriggeredAbility ability) {
        super(ability);
        this.setTargetPointer = ability.setTargetPointer;
    }

    @Override
    public SacrificeSourceTriggeredAbility copy() {
        return new SacrificeSourceTriggeredAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.SACRIFICED_PERMANENT;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (!event.getTargetId().equals(this.getSourceId())) {
            return false;
        }
        if (this.setTargetPointer) {
            Permanent permanent = game.getPermanentOrLKIBattlefield(event.getTargetId());
            if (permanent != null) {
                this.getEffects().setTargetPointer(new FixedTargets(
                        CardUtil.getAllCardsFromPermanentLeftBattlefield(permanent, game), game
                ));
            } else {
                this.getEffects().setTargetPointer(new FixedTarget(event.getTargetId(), game));
            }
        }
        return true;
    }
}
