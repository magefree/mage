

package mage.cards.b;

import java.util.UUID;
import mage.abilities.common.AttacksCreatureYouControlTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.condition.Condition;
import mage.abilities.condition.common.SourceHasCounterCondition;
import mage.abilities.decorator.ConditionalContinuousEffect;
import mage.abilities.effects.common.continuous.BoostControlledEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.counters.CounterType;

/**
 *
 * @author BetaSteward_at_googlemail.com
 */
public final class BeastmasterAscension extends CardImpl {

    private static final Condition condition = new SourceHasCounterCondition(CounterType.QUEST, 7);

    public BeastmasterAscension(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.ENCHANTMENT},"{2}{G}");


        this.addAbility(new AttacksCreatureYouControlTriggeredAbility(new AddCountersSourceEffect(CounterType.QUEST.createInstance()), true));
        this.addAbility(new SimpleStaticAbility(new ConditionalContinuousEffect(
                new BoostControlledEffect(5, 5, Duration.WhileOnBattlefield), condition,
                "As long as {this} has seven or more quest counters on it, creatures you control get +5/+5"
        )));
    }

    private BeastmasterAscension(final BeastmasterAscension card) {
        super(card);
    }

    @Override
    public BeastmasterAscension copy() {
        return new BeastmasterAscension(this);
    }

}
