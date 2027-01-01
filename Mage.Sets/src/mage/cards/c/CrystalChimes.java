
package mage.cards.c;

import java.util.UUID;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.SacrificeSourceCost;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.common.ReturnToHandFromGraveyardAllEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.TargetController;
import mage.filter.StaticFilters;

/**
 *
 * @author fireshoes
 */
public final class CrystalChimes extends CardImpl {

    public CrystalChimes(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.ARTIFACT},"{3}");

        // {3}, {tap}, Sacrifice Crystal Chimes: Return all enchantment cards from your graveyard to your hand.
        Ability ability = new SimpleActivatedAbility(
                new ReturnToHandFromGraveyardAllEffect(StaticFilters.FILTER_CARD_ENCHANTMENT, TargetController.YOU)
                        .setText("return all enchantment cards from your graveyard to your hand"),
                new GenericManaCost(3)
        );
        ability.addCost(new TapSourceCost());
        ability.addCost(new SacrificeSourceCost());
        this.addAbility(ability);
    }

    private CrystalChimes(final CrystalChimes card) {
        super(card);
    }

    @Override
    public CrystalChimes copy() {
        return new CrystalChimes(this);
    }
}
