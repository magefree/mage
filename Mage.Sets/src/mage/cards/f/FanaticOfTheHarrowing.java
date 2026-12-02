package mage.cards.f;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.players.Player;
import mage.target.Target;
import mage.target.common.TargetDiscard;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author TheElk801, JayDi85
 */
public final class FanaticOfTheHarrowing extends CardImpl {

    public FanaticOfTheHarrowing(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{B}");

        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.CLERIC);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // When Fanatic of the Harrowing enters, each player discards a card. If you discarded a card this way, draw a card.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new FanaticOfTheHarrowingEffect()));
    }

    private FanaticOfTheHarrowing(final FanaticOfTheHarrowing card) {
        super(card);
    }

    @Override
    public FanaticOfTheHarrowing copy() {
        return new FanaticOfTheHarrowing(this);
    }
}

class FanaticOfTheHarrowingEffect extends OneShotEffect {

    FanaticOfTheHarrowingEffect() {
        super(Outcome.Benefit);
        staticText = "each player discards a card. If you discarded a card this way, draw a card";
    }

    private FanaticOfTheHarrowingEffect(final FanaticOfTheHarrowingEffect effect) {
        super(effect);
    }

    @Override
    public FanaticOfTheHarrowingEffect copy() {
        return new FanaticOfTheHarrowingEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }

        // choose first then discard due rules
        // example:
        // Each player discards a card.
        // When Liliana’s first ability resolves, first the player whose turn it is chooses a card in hand without revealing it, then each other player in turn order does the same. Then all the chosen cards are discarded at the same time.
        // (2022-09-09)
        Map<UUID, Cards> cardsToDiscard = new HashMap<>();
        // choose cards to discard
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player player = game.getPlayer(playerId);
            if (player == null) {
                continue;
            }
            int numberOfCardsToDiscard = Math.min(1, player.getHand().size());
            Cards cards = new CardsImpl();
            if (numberOfCardsToDiscard > 0) {
                Target target = new TargetDiscard(
                        numberOfCardsToDiscard, numberOfCardsToDiscard,
                        StaticFilters.FILTER_CARD, playerId
                );
                player.chooseTarget(Outcome.Discard, target, source, game);
                cards.addAll(target.getTargets());
            }
            cardsToDiscard.put(playerId, cards);
        }

        // discard all chosen cards
        boolean flag = false;
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player player = game.getPlayer(playerId);
            if (player == null) {
                continue;
            }
            if (!player.discard(cardsToDiscard.get(playerId), false, source, game).isEmpty()
                    && playerId.equals(source.getControllerId())) {
                flag = true;
            }
        }

        game.processAction();
        if (flag) {
            controller.drawCards(1, source, game);
        }

        return true;
    }
}
