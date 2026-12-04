package mage.cards.d;

import mage.MageInt;
import mage.abilities.common.DealsDamageToACreatureTriggeredAbility;
import mage.abilities.effects.common.DestroyTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.filter.common.FilterCreaturePermanent;

import java.util.UUID;

/**
 * @author JayDi85
 */
public final class DinosaurHunter extends CardImpl {

    private static final FilterCreaturePermanent filter = new FilterCreaturePermanent(SubType.DINOSAUR, "a Dinosaur");

    public DinosaurHunter(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{B}");

        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.PIRATE);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Whenever Dinosaur Hunter deals damage to a Dinosaur, destroy that creature.
        this.addAbility(new DealsDamageToACreatureTriggeredAbility(
                new DestroyTargetEffect(), false, false, true, filter
        ));
    }

    private DinosaurHunter(final DinosaurHunter card) {
        super(card);
    }

    @Override
    public DinosaurHunter copy() {
        return new DinosaurHunter(this);
    }
}
