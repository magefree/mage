package mage.cards.n;

import mage.MageInt;
import mage.abilities.common.BecomesBlockedByCreatureTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.common.DrawCardTargetControllerEffect;
import mage.abilities.effects.common.combat.MustBeBlockedByAllSourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class NessianBoar extends CardImpl {

    public NessianBoar(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{G}{G}");

        this.subtype.add(SubType.BOAR);
        this.power = new MageInt(10);
        this.toughness = new MageInt(6);

        // All creatures able to block Nessian Boar do so.
        this.addAbility(new SimpleStaticAbility(new MustBeBlockedByAllSourceEffect()));

        // Whenever Nessian Boar becomes blocked by a creature, that creature's controller draws a card.
        this.addAbility(new BecomesBlockedByCreatureTriggeredAbility(
                new DrawCardTargetControllerEffect(1).setText("that creature's controller draws a card"), false
        ));
    }

    private NessianBoar(final NessianBoar card) {
        super(card);
    }

    @Override
    public NessianBoar copy() {
        return new NessianBoar(this);
    }
}
