package mage.cards.b;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.SacrificeTargetCost;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.dynamicvalue.common.SacrificeCostCreaturesToughness;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.filter.StaticFilters;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class BushmeatPoacher extends CardImpl {

    public BushmeatPoacher(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{B}");

        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.SOLDIER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(4);

        // {1}, {T}, Sacrifice another creature: You gain life equal to that creature's toughness. Draw a card.
        Ability ability = new SimpleActivatedAbility(
                new GainLifeEffect(SacrificeCostCreaturesToughness.instance)
                        .setText("you gain life equal to the sacrificed creature's toughness"),
                new GenericManaCost(1)
        );
        ability.addEffect(new DrawCardSourceControllerEffect(1).concatBy("."));
        ability.addCost(new TapSourceCost());
        ability.addCost(new SacrificeTargetCost(StaticFilters.FILTER_CONTROLLED_ANOTHER_CREATURE));
        this.addAbility(ability);
    }

    private BushmeatPoacher(final BushmeatPoacher card) {
        super(card);
    }

    @Override
    public BushmeatPoacher copy() {
        return new BushmeatPoacher(this);
    }
}
