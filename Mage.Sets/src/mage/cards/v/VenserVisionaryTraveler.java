package mage.cards.v;

import mage.abilities.Ability;
import mage.abilities.LoyaltyAbility;
import mage.abilities.common.CanBeYourCommanderAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.abilities.effects.common.ExileReturnBattlefieldNextEndStepTargetEffect;
import mage.abilities.effects.common.ReturnToHandTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.EntersTheBattlefieldEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentToken;
import mage.game.stack.Spell;
import mage.target.TargetPermanent;
import mage.target.targetadjustment.ForEachPlayerTargetsAdjuster;
import mage.target.targetpointer.EachTargetPointer;

import java.util.UUID;

public final class VenserVisionaryTraveler extends CardImpl {

    public VenserVisionaryTraveler(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.PLANESWALKER}, "{3}{W}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.VENSER);
        this.setStartingLoyalty(4);

        // Each nontoken creature you control that wasn't cast from your hand enters with two additional +1/+1 counters on it.
        this.addAbility(new SimpleStaticAbility(new VenserVisionaryTravelerEffect()));

        // +1: Exile up to one other target permanent you control. At the beginning of the next end step, return that card to the battlefield under its owner's control.
        Ability ability = new LoyaltyAbility(new ExileReturnBattlefieldNextEndStepTargetEffect()
                .setText("exile up to one other target permanent you control. At the beginning of the next end step, "
                        + "return that card to the battlefield under its owner's control"), 1);
        ability.addTarget(new TargetPermanent(0, 1, StaticFilters.FILTER_CONTROLLED_ANOTHER_TARGET_PERMANENT));
        this.addAbility(ability);

        // -2: For each opponent, return up to one target nonland permanent that player controls to its owner's hand.
        ability = new LoyaltyAbility(new ReturnToHandTargetEffect()
                .setTargetPointer(new EachTargetPointer())
                .setText("for each opponent, return up to one target nonland permanent that player controls to its owner's hand"), -2);
        ability.addTarget(new TargetPermanent(0, 1, StaticFilters.FILTER_PERMANENT_NON_LAND));
        ability.setTargetAdjuster(new ForEachPlayerTargetsAdjuster(false, true));
        this.addAbility(ability);

        // Venser, Visionary Traveler can be your commander.
        this.addAbility(CanBeYourCommanderAbility.getInstance());
    }

    private VenserVisionaryTraveler(final VenserVisionaryTraveler card) {
        super(card);
    }

    @Override
    public VenserVisionaryTraveler copy() {
        return new VenserVisionaryTraveler(this);
    }
}

class VenserVisionaryTravelerEffect extends ReplacementEffectImpl {

    VenserVisionaryTravelerEffect() {
        super(Duration.WhileOnBattlefield, Outcome.BoostCreature);
        staticText = "each nontoken creature you control that wasn't cast from your hand enters with two additional +1/+1 counters on it";
    }

    private VenserVisionaryTravelerEffect(final VenserVisionaryTravelerEffect effect) {
        super(effect);
    }

    @Override
    public VenserVisionaryTravelerEffect copy() {
        return new VenserVisionaryTravelerEffect(this);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ENTERS_THE_BATTLEFIELD;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        EntersTheBattlefieldEvent entersEvent = (EntersTheBattlefieldEvent) event;
        Permanent creature = entersEvent.getTarget();
        return creature != null
                && creature.isControlledBy(source.getControllerId())
                && creature.isCreature(game)
                && !(creature instanceof PermanentToken)
                && !wasCastFromControllersHand(entersEvent, creature, source, game);
    }

    private static boolean wasCastFromControllersHand(EntersTheBattlefieldEvent event, Permanent creature, Ability source, Game game) {
        if (event.getFromZone() != Zone.STACK) {
            return false;
        }
        Spell spell = game.getSpellOrLKIStack(creature.getId());
        // a card in a player's hand is owned by that player
        return spell != null && spell.getFromZone() == Zone.HAND && spell.isOwnedBy(source.getControllerId());
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        Permanent creature = ((EntersTheBattlefieldEvent) event).getTarget();
        if (creature != null) {
            creature.addCounters(CounterType.P1P1.createInstance(2), source.getControllerId(), source, game, event.getAppliedEffects());
        }
        return false;
    }
}
