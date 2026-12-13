package mage.cards.s;

import java.util.UUID;

import mage.abilities.dynamicvalue.common.PermanentsOnBattlefieldCount;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.keyword.ConvokeAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.filter.StaticFilters;

/**
 * @author muz
 */
public final class SynchronizedSwim extends CardImpl {

    public SynchronizedSwim(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{5}{G}{U}");

        // Convoke
        this.addAbility(new ConvokeAbility());

        // Draw a card for each creature you control.
        this.getSpellAbility().addEffect(new DrawCardSourceControllerEffect(
            new PermanentsOnBattlefieldCount(StaticFilters.FILTER_CONTROLLED_CREATURE)
        ));
    }

    private SynchronizedSwim(final SynchronizedSwim card) {
        super(card);
    }

    @Override
    public SynchronizedSwim copy() {
        return new SynchronizedSwim(this);
    }
}
