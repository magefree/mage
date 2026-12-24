package mage.cards.t;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.SacrificePermanentTriggeredAbility;
import mage.abilities.costs.Cost;
import mage.abilities.costs.common.PayLifeCost;
import mage.abilities.costs.common.SacrificeTargetCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.keyword.IndestructibleAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.DrawCardEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetOpponent;

import java.util.UUID;

public final class TresserhornsLordReturned extends CardImpl {

    public TresserhornsLordReturned(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}{B}{R}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.ZOMBIE);
        this.subtype.add(SubType.NOBLE);
        this.power = new MageInt(10);
        this.toughness = new MageInt(4);

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // Indestructible
        this.addAbility(IndestructibleAbility.getInstance());

        // When Tresserhorn's Lord enters, sacrifice him unless you sacrifice three creatures, pay 3 life, and have target opponent draw three cards.
        Ability ability = new EntersBattlefieldTriggeredAbility(new TresserhornsLordReturnedEffect());
        ability.addTarget(new TargetOpponent());
        this.addAbility(ability);

        // Whenever you sacrifice a creature, draw a card.
        this.addAbility(new SacrificePermanentTriggeredAbility(
                new DrawCardSourceControllerEffect(1), StaticFilters.FILTER_PERMANENT_CREATURE
        ));
    }

    private TresserhornsLordReturned(final TresserhornsLordReturned card) {
        super(card);
    }

    @Override
    public TresserhornsLordReturned copy() {
        return new TresserhornsLordReturned(this);
    }
}

class TresserhornsLordReturnedEffect extends OneShotEffect {

    TresserhornsLordReturnedEffect() {
        super(Outcome.Neutral);
        staticText = "sacrifice him unless you sacrifice three creatures, pay 3 life, and have target opponent draw three cards";
    }

    private TresserhornsLordReturnedEffect(final TresserhornsLordReturnedEffect effect) {
        super(effect);
    }

    @Override
    public TresserhornsLordReturnedEffect copy() {
        return new TresserhornsLordReturnedEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || opponent == null) {
            return false;
        }
        Cost sacrificeCost = new SacrificeTargetCost(3, StaticFilters.FILTER_PERMANENT_CREATURES);
        Cost lifeCost = new PayLifeCost(3);
        // all or nothing: 121.3 a player who can't draw cards can't be made to draw as a part of a cost
        if (sacrificeCost.canPay(source, source, controller.getId(), game)
                && lifeCost.canPay(source, source, controller.getId(), game)
                && !game.getContinuousEffects().preventedByRuleModification(
                new DrawCardEvent(opponent.getId(), source, null), null, game, true)
                && controller.chooseUse(
                Outcome.Benefit, "Sacrifice three creatures, pay 3 life, and have " + opponent.getName() + " draw three cards?",
                "Otherwise the source creature is sacrificed.", "Pay", "Sacrifice it", source, game)
                && sacrificeCost.pay(source, game, source, controller.getId(), true)
                && lifeCost.pay(source, game, source, controller.getId(), true)) {
            opponent.drawCards(3, source, game);
            return true;
        }
        Permanent permanent = source.getSourcePermanentIfItStillExists(game);
        return permanent != null && permanent.sacrifice(source, game);
    }
}
