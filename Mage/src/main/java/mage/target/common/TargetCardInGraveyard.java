package mage.target.common;

import mage.constants.Zone;
import mage.filter.FilterCard;
import mage.target.TargetCard;

/**
 * @author BetaSteward_at_googlemail.com
 */
public class TargetCardInGraveyard extends TargetCard {

    private static final FilterCard defaultFilterSingular = new FilterCard("card from a graveyard");
    private static final FilterCard defaultFilterPlural = new FilterCard("cards from graveyards");

    public TargetCardInGraveyard() {
        this(1, 1);
    }

    public TargetCardInGraveyard(FilterCard filter) {
        this(1, filter);
    }

    public TargetCardInGraveyard(int numTargets, FilterCard filter) {
        this(numTargets, numTargets, filter, false);
    }

    public TargetCardInGraveyard(int minNumTargets, int maxNumTargets) {
        this(minNumTargets, maxNumTargets, maxNumTargets > 1 ? defaultFilterPlural : defaultFilterSingular, false);
    }

    public TargetCardInGraveyard(int minNumTargets, int maxNumTargets, FilterCard filter) {
        this(minNumTargets, maxNumTargets, filter, false);
    }

    public TargetCardInGraveyard(int minNumTargets, int maxNumTargets, FilterCard filter, boolean notTarget) {
        super(minNumTargets, maxNumTargets, Zone.GRAVEYARD, filter);
        this.withNotTarget(notTarget);
    }

    protected TargetCardInGraveyard(final TargetCardInGraveyard target) {
        super(target);
    }

    @Override
    public TargetCardInGraveyard copy() {
        return new TargetCardInGraveyard(this);
    }
}
