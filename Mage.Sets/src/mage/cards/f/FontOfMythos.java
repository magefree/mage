
package mage.cards.f;

import java.util.UUID;
import mage.abilities.effects.common.DrawCardTargetEffect;
import mage.abilities.triggers.BeginningOfDrawTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.TargetController;

/**
 *
 * @author BetaSteward_at_googlemail.com
 */
public final class FontOfMythos extends CardImpl {

    public FontOfMythos(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{4}");
        // At the beginning of each player's draw step, that player draws two additional cards.
        this.addAbility(new BeginningOfDrawTriggeredAbility(
                TargetController.EACH_PLAYER, new DrawCardTargetEffect(2).setText("that player draws two additional cards"), false
        ));
    }

    private FontOfMythos(final FontOfMythos card) {
        super(card);
    }

    @Override
    public FontOfMythos copy() {
        return new FontOfMythos(this);
    }

}
