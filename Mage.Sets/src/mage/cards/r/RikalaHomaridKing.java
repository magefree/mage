package mage.cards.r;

import mage.MageInt;
import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.common.TapForManaAllTriggeredManaAbility;
import mage.abilities.condition.Condition;
import mage.abilities.condition.common.SourceHasCounterCondition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.dynamicvalue.common.CountersSourceCount;
import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.effects.common.RemoveAllCountersSourceEffect;
import mage.abilities.effects.common.continuous.BoostControlledEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.effects.mana.BasicManaEffect;
import mage.abilities.effects.mana.ManaEffect;
import mage.abilities.triggers.BeginningOfUpkeepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.SetTargetPointer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterControlledLandPermanent;

import java.util.UUID;

/**
 * @author DarioBarrabinoDev
 */
public final class RikalaHomaridKing extends CardImpl {

    private static final FilterPermanent filter = new FilterControlledLandPermanent(SubType.ISLAND, "you tap an Island");

    private static final Condition conditionFour = new SourceHasCounterCondition(CounterType.TIDE, 4);
    private static final Condition conditionThree = new SourceHasCounterCondition(CounterType.TIDE, 3);

    public RikalaHomaridKing(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{G}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.LOBSTER);
        this.subtype.add(SubType.NOBLE);
        this.power = new MageInt(0);
        this.toughness = new MageInt(4);

        // At the beginning of your upkeep, put a tide counter on Rikala, Homarid King.
        // Then if there are four or more tide counters on Rikala, Homarid King, remove them.
        Ability ability = new BeginningOfUpkeepTriggeredAbility(new AddCountersSourceEffect(CounterType.TIDE.createInstance()));
        ability.addEffect(new ConditionalOneShotEffect(
                new RemoveAllCountersSourceEffect(CounterType.TIDE), conditionFour,
                "Then if there are four or more tide counters on {this}, remove them"
        ));
        this.addAbility(ability);

        // Creatures you control get +1/+0 for each tide counter on Rikala, Homarid King.
        this.addAbility(new SimpleStaticAbility(new BoostControlledEffect(
                new CountersSourceCount(CounterType.TIDE), StaticValue.get(0), Duration.WhileOnBattlefield
        )));

        // Whenever you tap an Island for mana, if there are three or more tide counters on Rikala, Homarid King, add an additional {U}.
        this.addAbility(new TapForManaAllTriggeredManaAbility(
                (ManaEffect) new BasicManaEffect(Mana.BlueMana(1)).setText("add an additional {U}"),
                filter, SetTargetPointer.NONE
        ).withInterveningIf(conditionThree));
    }

    private RikalaHomaridKing(final RikalaHomaridKing card) {
        super(card);
    }

    @Override
    public RikalaHomaridKing copy() {
        return new RikalaHomaridKing(this);
    }
}
