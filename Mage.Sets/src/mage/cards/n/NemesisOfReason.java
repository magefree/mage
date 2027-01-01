

package mage.cards.n;

import mage.MageInt;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.effects.common.MillCardsTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SetTargetPointer;
import mage.constants.SubType;

import java.util.UUID;

/**
 * @author Loki
 */
public final class NemesisOfReason extends CardImpl {

    public NemesisOfReason(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{U}{B}");
        this.subtype.add(SubType.LEVIATHAN);
        this.subtype.add(SubType.HORROR);

        this.power = new MageInt(3);
        this.toughness = new MageInt(7);

        // Whenever Nemesis of Reason attacks, defending player puts the top ten cards of their library into their graveyard.
        this.addAbility(new AttacksTriggeredAbility(
                new MillCardsTargetEffect(10).withTargetDescription("defending player"),
                false, null, SetTargetPointer.PLAYER
        ));
    }

    private NemesisOfReason(final NemesisOfReason card) {
        super(card);
    }

    @Override
    public NemesisOfReason copy() {
        return new NemesisOfReason(this);
    }
}
