package mage.cards.s;

import mage.MageInt;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.TargetController;
import mage.game.Game;
import mage.players.Player;

import java.util.Map;
import java.util.UUID;

/**
 * @author jeffwadsworth, JayDi85
 */
public final class ScytheSpecter extends CardImpl {

    public ScytheSpecter(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{B}{B}");

        this.subtype.add(SubType.SPECTER);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Whenever Scythe Specter deals combat damage to a player, each opponent discards a card. Each player who discarded a card with the highest converted mana cost among cards discarded this way loses life equal to that converted mana cost.
        this.addAbility(new DealsCombatDamageToAPlayerTriggeredAbility(new ScytheSpecterEffect(), false));

    }

    private ScytheSpecter(final ScytheSpecter card) {
        super(card);
    }

    @Override
    public ScytheSpecter copy() {
        return new ScytheSpecter(this);
    }
}

class ScytheSpecterEffect extends OneShotEffect {

    ScytheSpecterEffect() {
        super(Outcome.Discard);
        this.staticText = "each opponent discards a card. Each player who discarded a card with the highest mana value among cards discarded this way loses life equal to that mana value";
    }

    private ScytheSpecterEffect(final ScytheSpecterEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Map<UUID, Cards> discarded = DiscardEachPlayerEffect.doDiscard(game, source, TargetController.OPPONENT, 1);
        int highestCMC = discarded.values()
                .stream()
                .flatMap(cards -> cards.getCards(game).stream())
                .mapToInt(MageObject::getManaValue)
                .max()
                .orElse(-1);
        if (highestCMC < 0) {
            return true;
        }
        for (Map.Entry<UUID, Cards> entry : discarded.entrySet()) {
            boolean hasHighest = entry.getValue()
                    .getCards(game)
                    .stream()
                    .anyMatch(card -> card.getManaValue() == highestCMC);
            if (hasHighest) {
                Player opponent = game.getPlayer(entry.getKey());
                if (opponent != null) {
                    opponent.loseLife(highestCMC, game, source, false);
                }
            }
        }
        return true;
    }

    @Override
    public ScytheSpecterEffect copy() {
        return new ScytheSpecterEffect(this);
    }
}
