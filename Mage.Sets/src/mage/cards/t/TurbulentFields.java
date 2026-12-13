package mage.cards.t;

import java.util.UUID;
import mage.constants.SubType;
import mage.abilities.common.EntersBattlefieldTappedUnlessAbility;
import mage.abilities.condition.common.OpponentsControlEightLandsCondition;
import mage.abilities.mana.GreenManaAbility;
import mage.abilities.mana.WhiteManaAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;

/**
 *
 * @author muz
 */
public final class TurbulentFields extends CardImpl {

    public TurbulentFields(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.LAND}, "");

        this.subtype.add(SubType.FOREST);
        this.subtype.add(SubType.PLAINS);

        // ({T}: Add {G} or {W}.)
        this.addAbility(new GreenManaAbility());
        this.addAbility(new WhiteManaAbility());

        // This land enters tapped unless your opponents control eight or more lands.
        this.addAbility(new EntersBattlefieldTappedUnlessAbility(OpponentsControlEightLandsCondition.instance)
            .addHint(OpponentsControlEightLandsCondition.getHint()));
    }

    private TurbulentFields(final TurbulentFields card) {
        super(card);
    }

    @Override
    public TurbulentFields copy() {
        return new TurbulentFields(this);
    }
}
