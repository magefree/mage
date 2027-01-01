package mage.target.common;

import mage.MageObject;
import mage.abilities.Ability;
import mage.cards.Card;
import mage.constants.Zone;
import mage.filter.Filter;
import mage.filter.common.FilterPermanentOrSuspendedCard;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.target.TargetImpl;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * @author emerald000
 */
public class TargetPermanentOrSuspendedCard extends TargetImpl {

    protected final FilterPermanentOrSuspendedCard filter;

    public TargetPermanentOrSuspendedCard() {
        this(new FilterPermanentOrSuspendedCard(), false);
    }

    public TargetPermanentOrSuspendedCard(FilterPermanentOrSuspendedCard filter, boolean notTarget) {
        this(filter, notTarget, 1, 1);
    }

    public TargetPermanentOrSuspendedCard(FilterPermanentOrSuspendedCard filter, boolean notTarget, int minTargets, int maxTargets) {
        super(notTarget);
        this.filter = filter;
        this.zone = Zone.ALL;
        this.targetName = filter.getMessage();
        this.minNumberOfTargets = minTargets;
        this.maxNumberOfTargets = maxTargets;
    }

    protected TargetPermanentOrSuspendedCard(final TargetPermanentOrSuspendedCard target) {
        super(target);
        this.filter = target.filter.copy();
    }

    @Override
    public Filter<MageObject> getFilter() {
        return this.filter;
    }

    @Override
    public TargetPermanentOrSuspendedCard copy() {
        return new TargetPermanentOrSuspendedCard(this);
    }

    @Override
    public boolean canChoose(UUID sourceControllerId, Ability source, Game game) {
        return canChooseFromPossibleTargets(sourceControllerId, source, game);
    }

    @Override
    public Set<UUID> possibleTargets(UUID sourceControllerId, Ability source, Game game) {
        Set<UUID> possibleTargets = new LinkedHashSet<>();
        for (Permanent permanent : game.getBattlefield().getActivePermanents(filter.getPermanentFilter(), sourceControllerId, source, game)) {
            if (filter.match(permanent, sourceControllerId, source, game)) {
                possibleTargets.add(permanent.getId());
            }
        }
        for (Card card : game.getExile().getCardsInRange(game, sourceControllerId)) {
            if (filter.match(card, sourceControllerId, source, game)) {
                possibleTargets.add(card.getId());
            }
        }
        return keepValidPossibleTargets(possibleTargets, sourceControllerId, source, game);
    }

    @Override
    public boolean canTarget(UUID playerId, UUID id, Ability source, Game game) {
        Permanent permanent = game.getPermanent(id);
        if (permanent != null) {
            if (source != null) {
                return (isNotTarget() || permanent.canBeTargetedBy(game.getObject(source), playerId, source, game))
                        && filter.match(permanent, playerId, source, game);
            } else if (playerId != null) {
                return filter.match(permanent, playerId, null, game);
            } else {
                return filter.match(permanent, game);
            }
        }
        Card card = game.getExile().getCard(id, game);
        if (card == null) {
            return false;
        }
        if (source != null) {
            return filter.match(card, playerId, source, game);
        }
        return playerId != null ? filter.match(card, playerId, null, game) : filter.match(card, game);
    }

    @Override
    public String getTargetedName(Game game) {
        StringBuilder sb = new StringBuilder();
        for (UUID targetId : this.getTargets()) {
            Permanent permanent = game.getPermanent(targetId);
            if (permanent != null) {
                sb.append(permanent.getLogName()).append(' ');
            } else {
                Card card = game.getExile().getCard(targetId, game);
                if (card != null) {
                    sb.append(card.getLogName()).append(' ');
                }
            }
        }
        return sb.toString().trim();
    }
}
