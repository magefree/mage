package mage.cards.t;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import mage.abilities.Ability;
import mage.abilities.costs.common.SacrificeTargetCost;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.FilterPermanent;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.players.Player;

public final class ThePromiseOfKahless extends CardImpl {

    public ThePromiseOfKahless(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{4}{B}");

        // You may sacrifice a Klingon or Warrior. If you do, return all other Klingon and Warrior creature cards from your graveyard to the battlefield.
        this.getSpellAbility().addEffect(new KahlessPromiseEffect());
    }

    private ThePromiseOfKahless(final ThePromiseOfKahless card) {
        super(card);
    }

    @Override
    public ThePromiseOfKahless copy() {
        return new ThePromiseOfKahless(this);
    }
}

final class KahlessPromiseEffect extends OneShotEffect {

    KahlessPromiseEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "you may sacrifice a Klingon or Warrior. If you do, return all other Klingon and Warrior creature cards from your graveyard to the battlefield";
    }

    private KahlessPromiseEffect(final KahlessPromiseEffect effect) {
        super(effect);
    }

    @Override
    public KahlessPromiseEffect copy() {
        return new KahlessPromiseEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        FilterPermanent filter = new FilterPermanent("Klingon or Warrior");
        filter.add(Predicates.or(SubType.KLINGON.getPredicate(), SubType.WARRIOR.getPredicate()));
        SacrificeTargetCost cost = new SacrificeTargetCost(filter);
        if (controller == null || !cost.canPay(source, source, controller.getId(), game)
                || !controller.chooseUse(Outcome.PutCreatureInPlay, "Sacrifice a Klingon or Warrior?", source, game)
                || !cost.pay(source, game, source, controller.getId(), false)) {
            return false;
        }
        UUID sacrificed = cost.getPermanents().get(0).getMainCard().getId();
        Set<Card> returning = controller.getGraveyard().getCards(game).stream()
                .filter(card -> !card.getId().equals(sacrificed))
                .filter(card -> card.isCreature(game))
                .filter(card -> card.hasSubtype(SubType.KLINGON, game) || card.hasSubtype(SubType.WARRIOR, game))
                .collect(Collectors.toSet());
        return controller.moveCards(returning, Zone.BATTLEFIELD, source, game);
    }
}
