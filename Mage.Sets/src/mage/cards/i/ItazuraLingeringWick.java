package mage.cards.i;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.triggers.BeginningOfUpkeepTriggeredAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.FilterPlayer;
import mage.filter.StaticFilters;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.other.PlayerIdPredicate;
import mage.game.Game;
import mage.players.Player;
import mage.target.TargetCard;
import mage.target.TargetPlayer;
import mage.target.common.TargetCardInExile;
import mage.util.CardUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ItazuraLingeringWick extends CardImpl {

    public ItazuraLingeringWick(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}{R}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.SPIRIT);
        this.power = new MageInt(1);
        this.toughness = new MageInt(5);

        // At the beginning of your upkeep, exile the top three cards of your library. Each opponent secretly chooses a number 0 or greater. Then those numbers are revealed. Choose an opponent with the highest number. Itazura deals that much damage to them, then they may cast a spell from among those cards without paying its mana cost. You put a card from among them that wasn't cast this way into your hand.
        this.addAbility(new BeginningOfUpkeepTriggeredAbility(new ItazuraLingeringWickEffect()));
    }

    private ItazuraLingeringWick(final ItazuraLingeringWick card) {
        super(card);
    }

    @Override
    public ItazuraLingeringWick copy() {
        return new ItazuraLingeringWick(this);
    }
}

class ItazuraLingeringWickEffect extends OneShotEffect {

    ItazuraLingeringWickEffect() {
        super(Outcome.DrawCard);
        staticText = "exile the top three cards of your library. Each opponent secretly chooses a number 0 or greater. "
                + "Then those numbers are revealed. Choose an opponent with the highest number. {this} deals that much damage to them, "
                + "then they may cast a spell from among those cards without paying its mana cost. "
                + "You put a card from among them that wasn't cast this way into your hand";
    }

    private ItazuraLingeringWickEffect(final ItazuraLingeringWickEffect effect) {
        super(effect);
    }

    @Override
    public ItazuraLingeringWickEffect copy() {
        return new ItazuraLingeringWickEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Cards cards = new CardsImpl(controller.getLibrary().getTopCards(game, 3));
        controller.moveCards(cards, Zone.EXILED, source, game);
        cards.retainZone(Zone.EXILED, game);

        // nothing is shown until everybody has chosen
        Map<UUID, Integer> numbers = new LinkedHashMap<>();
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player opponent = game.getPlayer(playerId);
            if (opponent != null && controller.hasOpponent(playerId, game)) {
                numbers.put(playerId, opponent.getAmount(0, Integer.MAX_VALUE, "Secretly choose a number (0 or greater)", source, game));
            }
        }
        numbers.forEach((playerId, number) -> game.informPlayers(game.getPlayer(playerId).getLogName() + " chose " + number));

        Player chosen = chooseOpponent(controller, numbers, source, game);
        if (chosen != null) {
            chosen.damage(numbers.get(chosen.getId()), source.getSourceId(), source, game);
            CardUtil.castSpellWithAttributesForFree(chosen, source, game, new CardsImpl(cards), StaticFilters.FILTER_CARD);
        }

        cards.retainZone(Zone.EXILED, game);
        if (cards.isEmpty()) {
            return true;
        }
        TargetCard target = new TargetCardInExile(StaticFilters.FILTER_CARD);
        target.withNotTarget(true);
        if (cards.size() > 1) {
            controller.choose(Outcome.DrawCard, cards, target, source, game);
        }
        Card card = cards.size() > 1 ? game.getCard(target.getFirstTarget()) : cards.getRandom(game);
        controller.moveCards(card, Zone.HAND, source, game);
        return true;
    }

    private Player chooseOpponent(Player controller, Map<UUID, Integer> numbers, Ability source, Game game) {
        int highest = numbers.values().stream().mapToInt(x -> x).max().orElse(0);
        List<UUID> candidates = numbers
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() == highest)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        if (candidates.size() < 2) {
            return candidates.isEmpty() ? null : game.getPlayer(candidates.get(0));
        }
        FilterPlayer filter = new FilterPlayer("an opponent with the highest number");
        filter.add(Predicates.or(candidates.stream().map(PlayerIdPredicate::new).collect(Collectors.toList())));
        TargetPlayer target = new TargetPlayer(1, 1, true, filter);
        controller.choose(Outcome.Damage, target, source, game);
        return game.getPlayer(target.getFirstTarget());
    }
}
