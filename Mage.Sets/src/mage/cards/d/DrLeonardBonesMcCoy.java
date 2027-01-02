package mage.cards.d;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.common.delayed.WhenTargetDiesDelayedTriggeredAbility;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateDelayedTriggeredAbilityEffect;
import mage.abilities.effects.common.ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect;
import mage.abilities.effects.common.ReturnFromGraveyardToHandTargetEffect;
import mage.abilities.keyword.FlashAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SetTargetPointer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.FilterCard;
import mage.filter.StaticFilters;
import mage.filter.common.FilterPermanentCard;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.target.TargetPermanent;
import mage.target.common.TargetCardInYourGraveyard;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

public final class DrLeonardBonesMcCoy extends CardImpl {

    private static final FilterCard NON_DOCTOR = new FilterPermanentCard("non-Doctor permanent card from your graveyard");

    static {
        NON_DOCTOR.add(Predicates.not(SubType.DOCTOR.getPredicate()));
    }

    public DrLeonardBonesMcCoy(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{G}{G}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.DOCTOR);
        this.power = new MageInt(3);
        this.toughness = new MageInt(2);

        // Flash
        // When Dr. McCoy enters, choose one —
        // • Return target non-Doctor permanent card from your graveyard to your hand.
        // • Choose up to one other target creature. When it dies this turn, return that card to the battlefield under its owner's control with a +1/+1 counter on it at the beginning of the next end step.
        this.addAbility(FlashAbility.getInstance());
        Ability ability = new EntersBattlefieldTriggeredAbility(new ReturnFromGraveyardToHandTargetEffect());
        ability.addTarget(new TargetCardInYourGraveyard(NON_DOCTOR));
        Mode second = new Mode(new CreateDelayedTriggeredAbilityEffect(new WhenTargetDiesDelayedTriggeredAbility(
                new BonesScheduleReturnEffect(), SetTargetPointer.CARD
        )).setText("Choose up to one other target creature. When it dies this turn, return that card to the "
                + "battlefield under its owner's control with a +1/+1 counter on it at the beginning of the next end step"));
        second.addTarget(new TargetPermanent(0, 1, StaticFilters.FILTER_ANOTHER_TARGET_CREATURE));
        ability.addMode(second);
        this.addAbility(ability);
    }

    private DrLeonardBonesMcCoy(final DrLeonardBonesMcCoy card) {
        super(card);
    }

    @Override
    public DrLeonardBonesMcCoy copy() {
        return new DrLeonardBonesMcCoy(this);
    }
}

class BonesScheduleReturnEffect extends OneShotEffect {

    BonesScheduleReturnEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "return that card to the battlefield under its owner's control with a +1/+1 counter on it "
                + "at the beginning of the next end step";
    }

    private BonesScheduleReturnEffect(final BonesScheduleReturnEffect effect) {
        super(effect);
    }

    @Override
    public BonesScheduleReturnEffect copy() {
        return new BonesScheduleReturnEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Card card = game.getCard(getTargetPointer().getFirst(game, source));
        if (card == null || game.getState().getZone(card.getId()) != Zone.GRAVEYARD) {
            return false;
        }
        Effect returnCard = new ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(CounterType.P1P1.createInstance())
                .setTargetPointer(new FixedTarget(card, game));
        game.addDelayedTriggeredAbility(new AtTheBeginOfNextEndStepDelayedTriggeredAbility(returnCard), source);
        return true;
    }
}
