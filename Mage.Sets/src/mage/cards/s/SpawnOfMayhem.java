package mage.cards.s;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.condition.common.LifeCompareCondition;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.DamagePlayersEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.SpectacleAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.abilities.triggers.BeginningOfUpkeepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.ComparisonType;
import mage.constants.SubType;
import mage.constants.TargetController;
import mage.counters.CounterType;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class SpawnOfMayhem extends CardImpl {

    public SpawnOfMayhem(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{B}{B}");

        this.subtype.add(SubType.DEMON);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // Spectacle {1}{B}{B}
        this.addAbility(new SpectacleAbility(this, new ManaCostsImpl<>("{1}{B}{B}")));

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // At the beginning of your upkeep, Spawn of Mayhem deals 1 damage to each player. Then if you have 10 or less life, put a +1/+1 counter on Spawn of Mayhem.
        Ability ability = new BeginningOfUpkeepTriggeredAbility(
                new DamagePlayersEffect(1, TargetController.ANY)
        );
        ability.addEffect(new ConditionalOneShotEffect(
                new AddCountersSourceEffect(CounterType.P1P1.createInstance()),
                new LifeCompareCondition(TargetController.YOU, ComparisonType.FEWER_THAN, 11),
                "Then if you have 10 or less life, put a +1/+1 counter on {this}."
        ));
        this.addAbility(ability);
    }

    private SpawnOfMayhem(final SpawnOfMayhem card) {
        super(card);
    }

    @Override
    public SpawnOfMayhem copy() {
        return new SpawnOfMayhem(this);
    }
}
