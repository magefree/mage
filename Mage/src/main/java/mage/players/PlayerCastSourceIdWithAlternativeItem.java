package mage.players;

import mage.MageIdentifier;
import mage.abilities.costs.Cost;
import mage.abilities.costs.Costs;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.costs.mana.ManaCosts;
import mage.util.Copyable;

import java.io.Serializable;

/**
 * Stores dynamic alternative mana and non-mana costs for casting a spell from an effect.
 *
 * @author JayDi85
 */
public class PlayerCastSourceIdWithAlternativeItem implements Serializable, Copyable<PlayerCastSourceIdWithAlternativeItem> {

    private final MageIdentifier identifier;
    private final ManaCosts<ManaCost> manaCosts; // null means cast without paying mana cost
    private final Costs<Cost> costs;

    public PlayerCastSourceIdWithAlternativeItem(MageIdentifier identifier, ManaCosts<ManaCost> manaCosts, Costs<Cost> costs) {
        this.identifier = identifier;
        // cost must be copied for data consistency between game simulations
        this.manaCosts = manaCosts != null ? manaCosts.copy() : null;
        this.costs = costs != null ? costs.copy() : null;
    }

    protected PlayerCastSourceIdWithAlternativeItem(final PlayerCastSourceIdWithAlternativeItem source) {
        this.identifier = source.identifier;
        this.manaCosts = source.manaCosts != null ? source.manaCosts.copy() : null;
        this.costs = source.costs != null ? source.costs.copy() : null;
    }

    @Override
    public PlayerCastSourceIdWithAlternativeItem copy() {
        return new PlayerCastSourceIdWithAlternativeItem(this);
    }

    public MageIdentifier getIdentifier() {
        return identifier;
    }

    public ManaCosts<ManaCost> getManaCosts() {
        return manaCosts;
    }

    public Costs<Cost> getCosts() {
        return costs;
    }
}
