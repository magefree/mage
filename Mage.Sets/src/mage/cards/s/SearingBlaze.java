package mage.cards.s;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.AbilityWord;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.common.TargetPlayerOrPlaneswalker;
import mage.watchers.common.LandfallWatcher;

import java.util.Set;
import java.util.UUID;

/**
 * @author BetaSteward_at_googlemail.com, North
 */
public final class SearingBlaze extends CardImpl {

    public SearingBlaze(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{R}{R}");

        // Searing Blaze deals 1 damage to target player and 1 damage to target creature that player controls.
        // Landfall - If you had a land enter the battlefield under your control this turn, Searing Blaze deals 3 damage to that player and 3 damage to that creature instead.
        this.getSpellAbility().addTarget(new TargetPlayerOrPlaneswalker());
        this.getSpellAbility().addTarget(new SearingBlazeTarget());
        this.getSpellAbility().addEffect(new SearingBlazeEffect());
        this.getSpellAbility().addWatcher(new LandfallWatcher());
    }

    private SearingBlaze(final SearingBlaze card) {
        super(card);
    }

    @Override
    public SearingBlaze copy() {
        return new SearingBlaze(this);
    }

}

class SearingBlazeEffect extends OneShotEffect {

    SearingBlazeEffect() {
        super(Outcome.Damage);
        staticText = "{this} deals 1 damage to target player or planeswalker and 1 damage to target creature " +
                "that player or that planeswalker's controller controls.<br>" + AbilityWord.LANDFALL.formatWord() +
                "If you had a land enter the battlefield under your control this turn, {this} deals 3 damage " +
                "to that player or planeswalker and 3 damage to that creature instead.";
    }

    private SearingBlazeEffect(final SearingBlazeEffect effect) {
        super(effect);
    }

    @Override
    public SearingBlazeEffect copy() {
        return new SearingBlazeEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        LandfallWatcher watcher = game.getState().getWatcher(LandfallWatcher.class);
        Permanent creature = game.getPermanent(source.getTargets().get(1).getFirstTarget());
        int damage = 1;
        if (watcher != null && watcher.landPlayed(source.getControllerId())) {
            damage = 3;
        }
        game.damagePlayerOrPermanent(source.getTargets().get(0).getFirstTarget(), damage, source.getSourceId(), source, game, false, true);
        if (creature != null) {
            creature.damage(damage, source.getSourceId(), source, game, false, true);
        }
        return true;
    }

}

class SearingBlazeTarget extends TargetPermanent {

    public SearingBlazeTarget() {
        super(1, 1, StaticFilters.FILTER_PERMANENT_CREATURE, false);
    }

    private SearingBlazeTarget(final SearingBlazeTarget target) {
        super(target);
    }

    @Override
    public boolean canTarget(UUID playerId, UUID id, Ability source, Game game) {
        if (!super.canTarget(playerId, id, source, game)) {
            return false;
        }
        Player needPlayer = source == null ? null : game.getPlayerOrPlaneswalkerController(source.getFirstTarget());
        if (needPlayer == null) {
            // playable or first target not yet selected
            // use all
            return true;
        } else {
            // real
            // filter by controller
            Permanent permanent = game.getPermanent(id);
            return permanent != null
                    && !permanent.getId().equals(source.getFirstTarget())
                    && permanent.isControlledBy(needPlayer.getId());
        }
    }

    @Override
    public Set<UUID> possibleTargets(UUID sourceControllerId, Ability source, Game game) {
        Set<UUID> possibleTargets = super.possibleTargets(sourceControllerId, source, game);

        Player needPlayer = game.getPlayerOrPlaneswalkerController(source.getFirstTarget());
        if (needPlayer == null) {
            // playable or not selected - use any
        } else {
            // filter by controller
            possibleTargets.removeIf(id -> {
                Permanent permanent = game.getPermanent(id);
                return permanent == null
                        || permanent.getId().equals(source.getFirstTarget())
                        || !permanent.isControlledBy(needPlayer.getId());
            });
        }

        return possibleTargets;
    }

    @Override
    public SearingBlazeTarget copy() {
        return new SearingBlazeTarget(this);
    }
}
