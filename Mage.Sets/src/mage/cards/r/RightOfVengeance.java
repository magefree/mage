package mage.cards.r;

import java.util.UUID;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.effects.common.CreateDelayedTriggeredAbilityEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.common.DestroyTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.game.Game;
import mage.game.events.DamagedPlayerEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.KlingonWarriorToken;
import mage.target.targetpointer.FixedTarget;

public final class RightOfVengeance extends CardImpl {

    public RightOfVengeance(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{3}{W}");

        // Until end of turn, whenever a creature deals combat damage to you, destroy that creature and create a 2/1 red Klingon Warrior creature token with haste.
        this.getSpellAbility().addEffect(new CreateDelayedTriggeredAbilityEffect(new VengeanceDamageTrigger())
                .setText("Until end of turn, whenever a creature deals combat damage to you, destroy that creature "
                        + "and create a 2/1 red Klingon Warrior creature token with haste"));
    }

    private RightOfVengeance(final RightOfVengeance card) {
        super(card);
    }

    @Override
    public RightOfVengeance copy() {
        return new RightOfVengeance(this);
    }
}

final class VengeanceDamageTrigger extends DelayedTriggeredAbility {

    VengeanceDamageTrigger() {
        super(new DestroyTargetEffect().setText("destroy that creature"), Duration.EndOfTurn, false);
        addEffect(new CreateTokenEffect(new KlingonWarriorToken()).concatBy("and"));
        setTriggerPhrase("Whenever a creature deals combat damage to you, ");
    }

    private VengeanceDamageTrigger(final VengeanceDamageTrigger ability) {
        super(ability);
    }

    @Override
    public VengeanceDamageTrigger copy() {
        return new VengeanceDamageTrigger(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.DAMAGED_PLAYER;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (!isControlledBy(event.getTargetId()) || !((DamagedPlayerEvent) event).isCombatDamage()) {
            return false;
        }
        Permanent attacker = game.getPermanentOrLKIBattlefield(event.getSourceId());
        if (attacker == null || !attacker.isCreature(game)) {
            return false;
        }
        getEffects().setTargetPointer(new FixedTarget(attacker, game));
        return true;
    }
}
