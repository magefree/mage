package mage.cards.e;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.dynamicvalue.common.PermanentsTargetOpponentControlsCount;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.filter.StaticFilters;

/**
 *
 * @author Loki
 */
public final class EmissaryOfHope extends CardImpl {

    public EmissaryOfHope(UUID ownerId,CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.CREATURE},"{1}{W}{W}");
        this.subtype.add(SubType.SPIRIT);

        this.power = new MageInt(2);
        this.toughness = new MageInt(1);

        this.addAbility(FlyingAbility.getInstance());

        // Whenever this creature deals combat damage to a player, you gain 1 life for each artifact that player controls.
        this.addAbility(new DealsCombatDamageToAPlayerTriggeredAbility(
                new GainLifeEffect(new PermanentsTargetOpponentControlsCount(StaticFilters.FILTER_PERMANENT_ARTIFACT))
                        .setText("you gain 1 life for each artifact that player controls"),
                false, true
        ));
    }

    private EmissaryOfHope(final EmissaryOfHope card) {
        super(card);
    }

    @Override
    public EmissaryOfHope copy() {
        return new EmissaryOfHope(this);
    }
}
