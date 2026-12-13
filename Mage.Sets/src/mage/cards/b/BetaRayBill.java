package mage.cards.b;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.ValiantTriggeredAbility;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.effects.common.counter.AddCountersTargetEffect;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.counters.CounterType;
import mage.filter.common.FilterControlledPermanent;
import mage.target.common.TargetControlledPermanent;

/**
 *
 * @author muz
 */
public final class BetaRayBill extends CardImpl {

    private static final FilterControlledPermanent filter = new FilterControlledPermanent(SubType.GOD);

    public BetaRayBill(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{G/W}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.ALIEN);
        this.subtype.add(SubType.WARRIOR);
        this.subtype.add(SubType.HERO);
        this.power = new MageInt(2);
        this.toughness = new MageInt(3);

        // Valiant -- Whenever Beta Ray Bill becomes the target of a spell or ability you control for the first time each turn,
        // put a +1/+1 counter on him and up to one target God you control.
        Ability ability = new ValiantTriggeredAbility(
            new AddCountersSourceEffect(CounterType.P1P1.createInstance())
                .setText("put a +1/+1 counter on him")
        );
        ability.addEffect(
            new AddCountersTargetEffect(CounterType.P1P1.createInstance())
                .setText("and a +1/+1 counter on up to one target God you control")
        );
        ability.addTarget(new TargetControlledPermanent(0, 1, filter, false));
        this.addAbility(ability);
    }

    private BetaRayBill(final BetaRayBill card) {
        super(card);
    }

    @Override
    public BetaRayBill copy() {
        return new BetaRayBill(this);
    }
}
