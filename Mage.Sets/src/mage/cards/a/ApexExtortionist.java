package mage.cards.a;

import java.util.UUID;
import mage.MageInt;
import mage.constants.SubType;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.common.DiscardCardControllerTriggeredAbility;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.keyword.WardAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;

/**
 *
 * @author muz
 */
public final class ApexExtortionist extends CardImpl {

    public ApexExtortionist(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{U}");

        this.subtype.add(SubType.SHARK);
        this.subtype.add(SubType.PIRATE);
        this.power = new MageInt(4);
        this.toughness = new MageInt(3);

        // Ward {1}
        this.addAbility(new WardAbility(new ManaCostsImpl<>("{1}")));

        // Whenever you discard a card, draw a card. This ability triggers only once each turn.
        this.addAbility(new DiscardCardControllerTriggeredAbility(
            new DrawCardSourceControllerEffect(1), false
        ).setTriggersLimitEachTurn(1));
    }

    private ApexExtortionist(final ApexExtortionist card) {
        super(card);
    }

    @Override
    public ApexExtortionist copy() {
        return new ApexExtortionist(this);
    }
}
