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
import mage.game.Game;
import mage.players.Player;
import mage.players.PlayerList;
import mage.target.common.TargetDiscard;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author TheElk801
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
            return true;
        }

        PlayerList turnOrder = game.getState().getPlayerList().copy();
        turnOrder.setCurrent(game.getActivePlayerId());
        Map<UUID, Cards> cardsToDiscard = new LinkedHashMap<>();
        for (int seat = 0; seat < turnOrder.size(); seat++) {
            UUID playerId = turnOrder.get();
            if (game.isTurnOrderReversed()) {
                turnOrder.getPrevious();
            } else {
                turnOrder.getNext();
            }
            Player player = game.getPlayer(playerId);
            if (player == null || !player.isInGame() || !controller.hasPlayerInRange(playerId)) {
                continue;
            }
            if (player.getHand().size() <= 1) {
                cardsToDiscard.put(playerId, player.getHand().copy());
            } else {
                TargetDiscard target = new TargetDiscard(playerId);
                target.choose(Outcome.Discard, playerId, source, game);
                cardsToDiscard.put(playerId, new CardsImpl(target.getTargets()));
            }
        }

        boolean controllerDiscarded = false;
        for (Map.Entry<UUID, Cards> entry : cardsToDiscard.entrySet()) {
            Player player = game.getPlayer(entry.getKey());
            if (player != null && player.isInGame() && !player.discard(entry.getValue(), false, source, game).isEmpty()
                    && entry.getKey().equals(source.getControllerId())) {
                controllerDiscarded = true;
            }
        }
        game.processAction();
        if (controllerDiscarded) {
            controller.drawCards(1, source, game);
        }
        return true;
    }
}
