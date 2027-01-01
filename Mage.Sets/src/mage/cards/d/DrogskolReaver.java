
package mage.cards.d;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.common.GainLifeControllerTriggeredAbility;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.keyword.DoubleStrikeAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.LifelinkAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;

/**
 *
 * @author Loki
 */
public final class DrogskolReaver extends CardImpl {

    public DrogskolReaver(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.CREATURE},"{5}{W}{U}");
        this.subtype.add(SubType.SPIRIT);

        this.power = new MageInt(3);
        this.toughness = new MageInt(5);

        this.addAbility(FlyingAbility.getInstance());
        this.addAbility(DoubleStrikeAbility.getInstance());
        this.addAbility(LifelinkAbility.getInstance());
        // Whenever you gain life, draw a card.
        this.addAbility(new GainLifeControllerTriggeredAbility(new DrawCardSourceControllerEffect(1)));
    }

    private DrogskolReaver(final DrogskolReaver card) {
        super(card);
    }

    @Override
    public DrogskolReaver copy() {
        return new DrogskolReaver(this);
    }
}