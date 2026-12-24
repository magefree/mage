package mage.cards.a;

import mage.MageInt;
import mage.abilities.common.AttacksWithCreaturesTriggeredAbility;
import mage.abilities.dynamicvalue.common.AttackingCreatureCount;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class AncestorDragon extends CardImpl {

    public AncestorDragon(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{W}{W}");

        this.subtype.add(SubType.DRAGON);
        this.power = new MageInt(5);
        this.toughness = new MageInt(6);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Whenever one or more creatures you control attack, you gain 1 life for each attacking creature.
        this.addAbility(new AttacksWithCreaturesTriggeredAbility(
                new GainLifeEffect(new AttackingCreatureCount())
                        .setText("you gain 1 life for each attacking creature"), 1
        ).setTriggerPhrase("Whenever one or more creatures you control attack, "));
    }

    private AncestorDragon(final AncestorDragon card) {
        super(card);
    }

    @Override
    public AncestorDragon copy() {
        return new AncestorDragon(this);
    }
}
