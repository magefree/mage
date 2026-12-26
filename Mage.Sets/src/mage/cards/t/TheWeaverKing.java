package mage.cards.t;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.ShadowAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.filter.common.FilterCreatureCard;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.players.Player;
import mage.target.TargetCard;
import mage.target.common.TargetCardInGraveyard;
import mage.watchers.Watcher;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class TheWeaverKing extends CardImpl {

    public TheWeaverKing(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{U}{B}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HORROR);
        this.subtype.add(SubType.WIZARD);
        this.power = new MageInt(3);
        this.toughness = new MageInt(6);

        // Shadow
        this.addAbility(ShadowAbility.getInstance());

        // Whenever The Weaver King deals combat damage to a player, they mill that many cards. Then for each opponent, put a creature card from that player's graveyard that was put there from their library this turn onto the battlefield under your control.
        this.addAbility(new DealsCombatDamageToAPlayerTriggeredAbility(new TheWeaverKingEffect(), false, true), new TheWeaverKingWatcher());
    }

    private TheWeaverKing(final TheWeaverKing card) {
        super(card);
    }

    @Override
    public TheWeaverKing copy() {
        return new TheWeaverKing(this);
    }
}

class TheWeaverKingEffect extends OneShotEffect {

    TheWeaverKingEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "they mill that many cards. Then for each opponent, put a creature card from that player's graveyard "
                + "that was put there from their library this turn onto the battlefield under your control";
    }

    private TheWeaverKingEffect(final TheWeaverKingEffect effect) {
        super(effect);
    }

    @Override
    public TheWeaverKingEffect copy() {
        return new TheWeaverKingEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Player player = game.getPlayer(getTargetPointer().getFirst(game, source));
        Integer damage = (Integer) getValue("damage");
        if (player != null && damage != null) {
            player.millCards(damage, source, game);
            game.processAction(); // the watcher sees the milled cards
        }
        TheWeaverKingWatcher watcher = game.getState().getWatcher(TheWeaverKingWatcher.class);
        if (watcher == null) {
            return false;
        }
        Cards toBattlefield = new CardsImpl();
        for (UUID opponentId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player opponent = game.getPlayer(opponentId);
            if (opponent == null || !controller.hasOpponent(opponentId, game)) {
                continue;
            }
            Cards cards = new CardsImpl(opponent.getGraveyard());
            cards.removeIf(cardId -> !watcher.wasMilledThisTurn(cardId, game)
                    || !StaticFilters.FILTER_CARD_CREATURE.match(game.getCard(cardId), controller.getId(), source, game));
            if (cards.isEmpty()) {
                continue;
            }
            if (cards.size() == 1) {
                toBattlefield.addAll(cards);
                continue;
            }
            TargetCard target = new TargetCardInGraveyard(1, 1, new FilterCreatureCard("creature card from " + opponent.getName() + "'s graveyard"), true);
            controller.choose(outcome, cards, target, source, game);
            toBattlefield.add(target.getFirstTarget());
        }
        return controller.moveCards(toBattlefield, Zone.BATTLEFIELD, source, game);
    }
}

class TheWeaverKingWatcher extends Watcher {

    private final Set<MageObjectReference> fromLibrary = new HashSet<>();

    TheWeaverKingWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.ZONE_CHANGE
                && ((ZoneChangeEvent) event).getFromZone() == Zone.LIBRARY
                && ((ZoneChangeEvent) event).getToZone() == Zone.GRAVEYARD) {
            fromLibrary.add(new MageObjectReference(event.getTargetId(), game));
        }
    }

    @Override
    public void reset() {
        super.reset();
        fromLibrary.clear();
    }

    boolean wasMilledThisTurn(UUID cardId, Game game) {
        return fromLibrary.contains(new MageObjectReference(cardId, game));
    }
}
