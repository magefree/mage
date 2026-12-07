package mage.target.common;

import mage.constants.Zone;
import mage.filter.FilterCard;
import mage.filter.StaticFilters;
import mage.filter.predicate.card.OwnerIdPredicate;
import mage.target.TargetCard;

import java.util.UUID;

/**
 * @author BetaSteward_at_googlemail.com
 */
public class TargetDiscard extends TargetCard {

    public TargetDiscard(UUID playerId) {
        this(1, 1, StaticFilters.FILTER_CARD, playerId);
    }

    public TargetDiscard(FilterCard filter, UUID playerId) {
        this(1, 1, filter, playerId);
    }

    public TargetDiscard(int numTargets, FilterCard filter, UUID playerId) {
        this(numTargets, numTargets, filter, playerId);
    }

    public TargetDiscard(int minNumTargets, int maxNumTargets, FilterCard filter, UUID playerId) {
        super(minNumTargets, maxNumTargets, Zone.HAND, filter.copy());
        this.filter.add(new OwnerIdPredicate(playerId));
        this.targetName = this.filter.getMessage() + " to discard";
    }

    protected TargetDiscard(final TargetDiscard target) {
        super(target);
    }

    @Override
    public TargetDiscard copy() {
        return new TargetDiscard(this);
    }
}
