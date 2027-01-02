package mage.cards.c;

import java.util.UUID;
import mage.abilities.common.EntersBattlefieldControlledTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.continuous.BoostAllEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.predicate.mageobject.SeaMonsterPredicate;

/**
 * @author muz
 */
public final class CallForthTheDeep extends CardImpl {

    private static final FilterControlledPermanent filter = new FilterControlledPermanent("sea monsters you control");

    static {
        filter.add(SeaMonsterPredicate.instance);
    }

    public CallForthTheDeep(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{2}{U}");

        // Sea monsters you control get +1/+1.
        this.addAbility(new SimpleStaticAbility(new BoostAllEffect(
            1, 1, Duration.WhileOnBattlefield, filter, false
        )));

        // Whenever a sea monster you control enters, draw a card.
        this.addAbility(new EntersBattlefieldControlledTriggeredAbility(
            new DrawCardSourceControllerEffect(1), filter
        ));
    }

    private CallForthTheDeep(final CallForthTheDeep card) {
        super(card);
    }

    @Override
    public CallForthTheDeep copy() {
        return new CallForthTheDeep(this);
    }
}
