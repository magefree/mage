package mage.cards.m;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.TargetController;
import mage.game.Game;
import mage.players.Player;

import java.util.Map;
import java.util.UUID;

/**
 * @author TheElk801, JayDi85
 */
public final class MindBomb extends CardImpl {

    public MindBomb(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{U}");

        // Each player may discard up to three cards. Mind Bomb deals damage to each player equal to 3 minus the number of cards they discarded this way.
        this.getSpellAbility().addEffect(new MindBombEffect());
    }

    private MindBomb(final MindBomb card) {
        super(card);
    }

    @Override
    public MindBomb copy() {
        return new MindBomb(this);
    }
}

class MindBombEffect extends OneShotEffect {

    MindBombEffect() {
        super(Outcome.Neutral);
        this.staticText = "Each player may discard up to three cards."
                + " {this} deals damage to each player equal to 3 minus the number of cards they discarded this way";
    }

    private MindBombEffect(final MindBombEffect effect) {
        super(effect);
    }

    @Override
    public MindBombEffect copy() {
        return new MindBombEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        MageObject sourceObject = source.getSourceObject(game);
        if (controller == null || sourceObject == null) {
            return false;
        }
        Map<UUID, Cards> discarded = DiscardEachPlayerEffect.doDiscard(
                game, source, TargetController.ANY, 0, 3, false, null
        );
        for (Map.Entry<UUID, Cards> entry : discarded.entrySet()) {
            Player player = game.getPlayer(entry.getKey());
            if (player != null) {
                player.damage(3 - entry.getValue().size(), source.getSourceId(), source, game);
            }
        }
        return true;
    }
}
