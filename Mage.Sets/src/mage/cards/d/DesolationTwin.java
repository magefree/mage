
package mage.cards.d;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.effects.common.CastSourceTriggeredAbility;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.game.permanent.token.EldraziToken;

/**
 *
 * @author fireshoes
 */
public final class DesolationTwin extends CardImpl {

    public DesolationTwin(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{10}");
        this.subtype.add(SubType.ELDRAZI);
        this.power = new MageInt(10);
        this.toughness = new MageInt(10);

        // When you cast Desolation Twin, create a 10/10 colorless Eldrazi creature token.
        this.addAbility(new CastSourceTriggeredAbility(new CreateTokenEffect(new EldraziToken())));
    }

    private DesolationTwin(final DesolationTwin card) {
        super(card);
    }

    @Override
    public DesolationTwin copy() {
        return new DesolationTwin(this);
    }
}
