package mage.cards.f;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetSacrifice;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 *
 * @author TheElk801, JayDi85
 */
public final class FrayingOmnipotence extends CardImpl {

    public FrayingOmnipotence(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{3}{B}{B}");

        // Each player loses half their life, then discards half the cards in their hand, then sacrifices half the creatures they control. Round up each time.
        this.getSpellAbility().addEffect(new FrayingOmnipotenceEffect());
    }

    private FrayingOmnipotence(final FrayingOmnipotence card) {
        super(card);
    }

    @Override
    public FrayingOmnipotence copy() {
        return new FrayingOmnipotence(this);
    }
}

class FrayingOmnipotenceEffect extends OneShotEffect {

    FrayingOmnipotenceEffect() {
        super(Outcome.Detriment);
        this.staticText = "Each player loses half their life, "
                + "then discards half the cards in their hand, "
                + "then sacrifices half the creatures they control. "
                + "Round up each time.";
    }

    private FrayingOmnipotenceEffect(final FrayingOmnipotenceEffect effect) {
        super(effect);
    }

    @Override
    public FrayingOmnipotenceEffect copy() {
        return new FrayingOmnipotenceEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        // Each player loses half of their life,
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player player = game.getPlayer(playerId);
            if (player == null) {
                continue;
            }
            int lifeToLose = (int) Math.ceil(player.getLife() / 2.0);
            player.loseLife(lifeToLose, game, source, false);
        }
        game.processAction();

        // then discards half of the cards in their hand,
        Map<UUID, Integer> playerAmounts = new LinkedHashMap<>();
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player player = game.getPlayer(playerId);
            if (player != null) {
                playerAmounts.put(playerId, (int) Math.ceil(player.getHand().size() / 2.0));
            }
        }
        DiscardEachPlayerEffect.doDiscard(game, source, playerAmounts, false);
        game.processAction();

        // then sacrifices half of the creatures they control,
        List<Permanent> permanentsToSacrifice = new ArrayList<>();
        for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
            Player player = game.getPlayer(playerId);
            if (player == null) {
                continue;
            }
            int creaturesToSacrifice = (int) Math.ceil(game.getBattlefield().count(StaticFilters.FILTER_CONTROLLED_CREATURE, player.getId(), source, game) / 2.0);
            if (creaturesToSacrifice == 0) {
                continue;
            }
            TargetSacrifice target = new TargetSacrifice(creaturesToSacrifice, StaticFilters.FILTER_PERMANENT_CREATURE);
            target.chooseTarget(Outcome.Sacrifice, playerId, source, game);
            for (UUID permanentId : target.getTargets()) {
                Permanent permanent = game.getPermanent(permanentId);
                if (permanent != null) {
                    permanentsToSacrifice.add(permanent);
                }
            }
        }
        for (Permanent permanent : permanentsToSacrifice) {
            permanent.sacrifice(source, game);
        }
        return true;
    }
}
