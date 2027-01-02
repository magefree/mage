package mage.cards.t;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.costs.Cost;
import mage.abilities.costs.common.SacrificeTargetCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.ReturnToBattlefieldUnderOwnerControlTargetEffect;
import mage.abilities.keyword.DefenderAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.mageobject.AnotherPredicate;
import mage.filter.predicate.permanent.TokenPredicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

public final class TheGuardianOfForever extends CardImpl {

    public TheGuardianOfForever(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{3}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.CONSTRUCT);
        this.power = new MageInt(0);
        this.toughness = new MageInt(6);

        // Defender
        this.addAbility(DefenderAbility.getInstance());

        // {4}, Sacrifice another nontoken creature: Return that card to the battlefield under its owner's control at the beginning of the next end step.
        FilterControlledCreaturePermanent filter = new FilterControlledCreaturePermanent("another nontoken creature");
        filter.add(Predicates.not(TokenPredicate.TRUE));
        filter.add(AnotherPredicate.instance);
        Ability ability = new SimpleActivatedAbility(new GuardianReturnEffect(), new GenericManaCost(4));
        ability.addCost(new SacrificeTargetCost(filter));
        this.addAbility(ability);
    }

    private TheGuardianOfForever(final TheGuardianOfForever card) {
        super(card);
    }

    @Override
    public TheGuardianOfForever copy() {
        return new TheGuardianOfForever(this);
    }
}

final class GuardianReturnEffect extends OneShotEffect {

    GuardianReturnEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "return that card to the battlefield under its owner's control at the beginning of the next end step";
    }

    private GuardianReturnEffect(final GuardianReturnEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        for (Cost cost : source.getCosts()) {
            if (cost instanceof SacrificeTargetCost) {
                for (Permanent permanent : ((SacrificeTargetCost) cost).getPermanents()) {
                    Card card = game.getCard(permanent.getId());
                    if (card == null) {
                        continue;
                    }
                    card = card.getMainCard();
                    Zone destination = game.getState().getZone(card.getId());
                    // the cost could move the card to another public zone (400.7j)
                    if (destination != null && destination.isPublicZone() && destination != Zone.BATTLEFIELD
                            && card.getZoneChangeCounter(game) == permanent.getZoneChangeCounter(game) + 1) {
                        game.addDelayedTriggeredAbility(new AtTheBeginOfNextEndStepDelayedTriggeredAbility(
                                new ReturnToBattlefieldUnderOwnerControlTargetEffect(false, false)
                                        .setTargetPointer(new FixedTarget(card, game))), source);
                    }
                }
            }
        }
        return true;
    }

    @Override
    public GuardianReturnEffect copy() {
        return new GuardianReturnEffect(this);
    }
}
