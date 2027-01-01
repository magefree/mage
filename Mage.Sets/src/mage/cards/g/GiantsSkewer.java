package mage.cards.g;

import mage.abilities.common.DealsDamageToACreatureAttachedTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.common.continuous.BoostEquippedEffect;
import mage.abilities.keyword.EquipAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.game.permanent.token.FoodToken;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class GiantsSkewer extends CardImpl {

    public GiantsSkewer(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{1}{B}");

        this.subtype.add(SubType.EQUIPMENT);

        // Equipped creature gets +2/+1.
        this.addAbility(new SimpleStaticAbility(new BoostEquippedEffect(2, 1)));

        // Whenever equipped creature deals combat damage to a creature, create a Food token.
        this.addAbility(new DealsDamageToACreatureAttachedTriggeredAbility(
                new CreateTokenEffect(new FoodToken()), true, "equipped creature", false, false
        ));

        // Equip {3}
        this.addAbility(new EquipAbility(3));
    }

    private GiantsSkewer(final GiantsSkewer card) {
        super(card);
    }

    @Override
    public GiantsSkewer copy() {
        return new GiantsSkewer(this);
    }
}
