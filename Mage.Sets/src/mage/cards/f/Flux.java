
package mage.cards.f;

import java.util.Map;
import java.util.UUID;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.TargetController;
import mage.game.Game;
import mage.players.Player;

/**
 *
 * @author emerald000, JayDi85
 */
public final class Flux extends CardImpl {

    public Flux(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{2}{U}");

        // Each player discards any number of cards, then draws that many cards.
        this.getSpellAbility().addEffect(new FluxEffect());

        // Draw a card.
        this.getSpellAbility().addEffect(new DrawCardSourceControllerEffect(1).concatBy("<br>"));
    }

    private Flux(final Flux card) {
        super(card);
    }

    @Override
    public Flux copy() {
        return new Flux(this);
    }
}

class FluxEffect extends OneShotEffect {

    FluxEffect() {
        super(Outcome.DrawCard);
        this.staticText = "Each player discards any number of cards, then draws that many cards";
    }

    private FluxEffect(final FluxEffect effect) {
        super(effect);
    }

    @Override
    public FluxEffect copy() {
        return new FluxEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Map<UUID, Cards> discarded = DiscardEachPlayerEffect.doDiscard(
                game, source, TargetController.ANY, 0, Integer.MAX_VALUE, false, null
        );
        game.processAction();
        for (Map.Entry<UUID, Cards> entry : discarded.entrySet()) {
            Player player = game.getPlayer(entry.getKey());
            if (player != null && !entry.getValue().isEmpty()) {
                player.drawCards(entry.getValue().size(), source, game);
            }
        }
        return true;
    }
}
