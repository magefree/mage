
package mage.cards.d;

import java.util.UUID;
import mage.abilities.effects.common.DrawCardTargetEffect;
import mage.abilities.keyword.FlashAbility;
import mage.abilities.triggers.BeginningOfDrawTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.TargetController;

/**
 *
 * @author LevelX2
 */
public final class DictateOfKruphix extends CardImpl {

    public DictateOfKruphix(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.ENCHANTMENT},"{1}{U}{U}");


        // Flash
        this.addAbility(FlashAbility.getInstance());
        // At the beginning of each player's draw step, that player draws an additional card.
        this.addAbility(new BeginningOfDrawTriggeredAbility(TargetController.EACH_PLAYER,
                new DrawCardTargetEffect(1).setText("that player draws an additional card"), false));
    }

    private DictateOfKruphix(final DictateOfKruphix card) {
        super(card);
    }

    @Override
    public DictateOfKruphix copy() {
        return new DictateOfKruphix(this);
    }
}