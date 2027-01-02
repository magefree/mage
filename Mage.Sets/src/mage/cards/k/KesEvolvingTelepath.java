package mage.cards.k;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.condition.common.SourceHasCounterCondition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.dynamicvalue.common.CountersSourceCount;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.SacrificeSourceEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;

public final class KesEvolvingTelepath extends CardImpl {

    public KesEvolvingTelepath(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.OCAMPA);
        this.subtype.add(SubType.ADVISOR);
        this.power = new MageInt(2);
        this.toughness = new MageInt(6);

        Ability ability = new BeginningOfEndStepTriggeredAbility(
                new AddCountersSourceEffect(CounterType.TIME.createInstance())
        );
        ability.addEffect(new DrawCardSourceControllerEffect(new CountersSourceCount(CounterType.TIME))
                .setText(", then draw X cards, where X is the number of time counters on {this}"));
        ability.addEffect(new ConditionalOneShotEffect(
                new SacrificeSourceEffect(), new SourceHasCounterCondition(CounterType.TIME, 9),
                "Then if {this} has nine or more time counters on it, sacrifice it"
        ));
        this.addAbility(ability);
    }

    private KesEvolvingTelepath(final KesEvolvingTelepath card) {
        super(card);
    }

    @Override
    public KesEvolvingTelepath copy() {
        return new KesEvolvingTelepath(this);
    }
}
