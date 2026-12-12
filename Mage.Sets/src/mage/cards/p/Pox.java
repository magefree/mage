package mage.cards.p;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.common.FilterControlledLandPermanent;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.Target;
import mage.target.common.TargetSacrifice;

/**
 *
 * @author emerald000, JayDi85
 */
public final class Pox extends CardImpl {

    public Pox(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{B}{B}{B}");

        // Each player loses a third of their life, then discards a third of the cards in their hand, then sacrifices a third of the creatures they control, then sacrifices a third of the lands they control. Round up each time.
        this.getSpellAbility().addEffect(new PoxEffect());
    }

    private Pox(final Pox card) {
        super(card);
    }

    @Override
    public Pox copy() {
        return new Pox(this);
    }
}

class PoxEffect extends OneShotEffect {

    PoxEffect() {
        super(Outcome.Detriment);
        this.staticText = "Each player loses a third of their life, "
                + "then discards a third of the cards in their hand, "
                + "then sacrifices a third of the creatures they control, "
                + "then sacrifices a third of the lands they control. "
                + "Round up each time.";
    }

    private PoxEffect(final PoxEffect effect) {
        super(effect);
    }

    @Override
    public PoxEffect copy() {
        return new PoxEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller != null) {
            // Each player loses a third of their life,
            for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
                Player player = game.getPlayer(playerId);
                if (player != null) {
                    int lifeToLose = (int) Math.ceil(player.getLife() / 3.0);
                    player.loseLife(lifeToLose, game, source, false);
                }
            }
            game.processAction(); // each step is a separate event, e.g. for one or more triggers

            // then discards a third of the cards in their hand,
            Map<UUID, Integer> playerAmounts = new LinkedHashMap<>();
            for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
                Player player = game.getPlayer(playerId);
                if (player != null) {
                    playerAmounts.put(playerId, (int) Math.ceil(player.getHand().size() / 3.0));
                }
            }
            DiscardEachPlayerEffect.doDiscard(game, source, playerAmounts, false);
            game.processAction(); // each step is a separate event, e.g. for one or more triggers

            // then sacrifices a third of the creatures they control,
            List<Permanent> creaturesToSacrificeList = new ArrayList<>();
            for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
                Player player = game.getPlayer(playerId);
                if (player != null) {
                    FilterControlledCreaturePermanent filter = new FilterControlledCreaturePermanent();
                    int creaturesToSacrifice = (int) Math.ceil(game.getBattlefield().count(filter, player.getId(), source, game) / 3.0);
                    if (creaturesToSacrifice > 0) {
                        Target target = new TargetSacrifice(creaturesToSacrifice, filter);
                        target.chooseTarget(Outcome.Sacrifice, playerId, source, game);
                        for (UUID permanentId : target.getTargets()) {
                            Permanent permanent = game.getPermanent(permanentId);
                            if (permanent != null) {
                                creaturesToSacrificeList.add(permanent);
                            }
                        }
                    }
                }
            }
            for (Permanent permanent : creaturesToSacrificeList) {
                permanent.sacrifice(source, game);
            }
            game.processAction(); // each step is a separate event, e.g. for one or more triggers

            // then sacrifices a third of the lands they control.
            List<Permanent> landsToSacrificeList = new ArrayList<>();
            for (UUID playerId : game.getState().getPlayersInRange(controller.getId(), game)) {
                Player player = game.getPlayer(playerId);
                if (player != null) {
                    FilterControlledLandPermanent filter = new FilterControlledLandPermanent();
                    int landsToSacrifice = (int) Math.ceil(game.getBattlefield().count(filter, player.getId(), source, game) / 3.0);
                    if (landsToSacrifice > 0) {
                        Target target = new TargetSacrifice(landsToSacrifice, filter);
                        target.chooseTarget(Outcome.Sacrifice, playerId, source, game);
                        for (UUID permanentId : target.getTargets()) {
                            Permanent permanent = game.getPermanent(permanentId);
                            if (permanent != null) {
                                landsToSacrificeList.add(permanent);
                            }
                        }
                    }
                }
            }
            for (Permanent permanent : landsToSacrificeList) {
                permanent.sacrifice(source, game);
            }
            return true;
        }
        return false;
    }
}
