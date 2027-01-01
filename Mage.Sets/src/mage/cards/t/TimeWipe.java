package mage.cards.t;

import mage.abilities.effects.common.DestroyAllEffect;
import mage.abilities.effects.common.ReturnToHandChosenControlledPermanentEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.filter.StaticFilters;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class TimeWipe extends CardImpl {

    public TimeWipe(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{2}{W}{W}{U}");

        // Return a creature you control to its owner's hand, then destroy all creatures.
        this.getSpellAbility().addEffect(new ReturnToHandChosenControlledPermanentEffect(StaticFilters.FILTER_CONTROLLED_CREATURE));
        this.getSpellAbility().addEffect(new DestroyAllEffect(StaticFilters.FILTER_PERMANENT_CREATURES).concatBy(", then"));
    }

    private TimeWipe(final TimeWipe card) {
        super(card);
    }

    @Override
    public TimeWipe copy() {
        return new TimeWipe(this);
    }
}
