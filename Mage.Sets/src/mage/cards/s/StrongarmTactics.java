
package mage.cards.s;

import java.util.Map;
import java.util.UUID;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.TargetController;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.players.Player;

/**
 *
 * @author TheElk801, JayDi85
 */
public final class StrongarmTactics extends CardImpl {

    public StrongarmTactics(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{1}{B}");

        // Each player discards a card. Then each player who didn't discard a creature card this way loses 4 life.
        this.getSpellAbility().addEffect(new StrongarmTacticsEffect());
    }

    private StrongarmTactics(final StrongarmTactics card) {
        super(card);
    }

    @Override
    public StrongarmTactics copy() {
        return new StrongarmTactics(this);
    }
}

class StrongarmTacticsEffect extends OneShotEffect {

    StrongarmTacticsEffect() {
        super(Outcome.Discard);
        this.staticText = "Each player discards a card. Then each player who didn't discard a creature card this way loses 4 life.";
    }

    private StrongarmTacticsEffect(final StrongarmTacticsEffect effect) {
        super(effect);
    }

    @Override
    public StrongarmTacticsEffect copy() {
        return new StrongarmTacticsEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Map<UUID, Cards> discarded = DiscardEachPlayerEffect.doDiscard(game, source, TargetController.ANY, 1);
        for (Map.Entry<UUID, Cards> entry : discarded.entrySet()) {
            if (entry.getValue().count(StaticFilters.FILTER_CARD_CREATURE, game) == 0) {
                Player player = game.getPlayer(entry.getKey());
                if (player != null) {
                    player.loseLife(4, game, source, false);
                }
            }
        }
        return true;
    }
}
