package mage.cards.p;

import mage.abilities.common.DiesCreatureTriggeredAbility;
import mage.abilities.costs.common.SacrificeSourceCost;
import mage.abilities.effects.common.DoIfCostPaid;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.filter.StaticFilters;
import mage.game.permanent.token.SpiritToken;

import java.util.UUID;

/**
 * @author LevelX2
 */
public final class PromiseOfBunrei extends CardImpl {

    public PromiseOfBunrei(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{2}{W}");

        // When a creature you control dies, sacrifice Promise of Bunrei. If you do, create four 1/1 colorless Spirit creature tokens.
        this.addAbility(new DiesCreatureTriggeredAbility(
                new DoIfCostPaid(new CreateTokenEffect(new SpiritToken(), 4), new SacrificeSourceCost(), null, false),
                false, StaticFilters.FILTER_CONTROLLED_A_CREATURE
        ).setTriggerPhrase("When a creature you control dies, "));
    }

    private PromiseOfBunrei(final PromiseOfBunrei card) {
        super(card);
    }

    @Override
    public PromiseOfBunrei copy() {
        return new PromiseOfBunrei(this);
    }
}
