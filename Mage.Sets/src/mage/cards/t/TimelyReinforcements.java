
package mage.cards.t;

import java.util.UUID;
import mage.abilities.condition.Condition;
import mage.abilities.condition.common.OpponentControlsMoreCondition;
import mage.abilities.condition.common.OpponentHasMoreLifeCondition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.filter.StaticFilters;
import mage.game.permanent.token.SoldierToken;

/**
 * @author nantuko
 */
public final class TimelyReinforcements extends CardImpl {

    private static final Condition condition = new OpponentControlsMoreCondition(StaticFilters.FILTER_PERMANENT_CREATURES);

    public TimelyReinforcements(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.SORCERY},"{2}{W}");


        // If you have less life than an opponent, you gain 6 life. If you control fewer creatures than an opponent, create three 1/1 white Soldier creature tokens.
        this.getSpellAbility().addEffect(new ConditionalOneShotEffect(
                new GainLifeEffect(6), OpponentHasMoreLifeCondition.instance,
                "if you have less life than an opponent, you gain 6 life"
        ));
        this.getSpellAbility().addEffect(new ConditionalOneShotEffect(
                new CreateTokenEffect(new SoldierToken(), 3), condition,
                "if you control fewer creatures than an opponent, create three 1/1 white Soldier creature tokens"
        ));
    }

    private TimelyReinforcements(final TimelyReinforcements card) {
        super(card);
    }

    @Override
    public TimelyReinforcements copy() {
        return new TimelyReinforcements(this);
    }
}
