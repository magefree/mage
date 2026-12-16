package mage.cards.w;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.DealsDamageToOpponentTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.combat.CantAttackYouAllEffect;
import mage.abilities.keyword.CantBeBlockedSourceAbility;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.StaticFilters;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.permanent.ControllerIdPredicate;
import mage.game.Game;
import mage.players.Player;
import mage.target.targetpointer.FixedTarget;

public final class WillieLumpkinPostman extends CardImpl {

    public WillieLumpkinPostman(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{W}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.CITIZEN);
        this.power = new MageInt(1);
        this.toughness = new MageInt(3);

        // Willie Lumpkin can't be blocked.
        this.addAbility(new CantBeBlockedSourceAbility());

        // Whenever Willie Lumpkin deals combat damage to an opponent, you draw a card and that player may draw a card. If they do, that player can't attack you or permanents you control during their next turn.
        this.addAbility(new DealsDamageToOpponentTriggeredAbility(new WillieLumpkinPostmanEffect(), false, true, true));
    }

    private WillieLumpkinPostman(final WillieLumpkinPostman card) {
        super(card);
    }

    @Override
    public WillieLumpkinPostman copy() {
        return new WillieLumpkinPostman(this);
    }
}

class WillieLumpkinPostmanEffect extends OneShotEffect {
    WillieLumpkinPostmanEffect() {
        super(Outcome.Benefit);
        this.staticText = "you draw a card and that player may draw a card. If they do, that player can't attack you or permanents you control during their next turn.";
    }

    private WillieLumpkinPostmanEffect(final WillieLumpkinPostmanEffect effect) {
        super(effect);
    }

    @Override
    public WillieLumpkinPostmanEffect copy() {
        return new WillieLumpkinPostmanEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.drawCards(1, source, game);
        Player opponent = game.getPlayer(this.getTargetPointer().getFirst(game, source));
        if (opponent == null) {
            return false;
        }
        if (opponent.chooseUse(Outcome.DrawCard, "Draw a card?", source, game)) {
            opponent.drawCards(1, source, game);
            FilterCreaturePermanent filter = new FilterCreaturePermanent();
            filter.add(new ControllerIdPredicate(opponent.getId()));
            game.addEffect(
                new CantAttackYouAllEffect(
                    Duration.UntilEndOfYourNextTurn,
                    filter,
                    StaticFilters.FILTER_CONTROLLED_PERMANENTS
                ).setTargetPointer(new FixedTarget(opponent.getId())),
            source);
        }
        return true;
    }
}
