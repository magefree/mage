package mage.cards.h;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.dynamicvalue.common.PermanentsTargetOpponentControlsCount;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.constants.SubType;
import mage.abilities.keyword.TrampleAbility;
import mage.abilities.keyword.CrewAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.filter.StaticFilters;
import mage.game.permanent.token.TreasureToken;

/**
 *
 * @author weirddan455
 */
public final class HoardHauler extends CardImpl {

    public HoardHauler(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{3}{R}");

        this.subtype.add(SubType.VEHICLE);
        this.power = new MageInt(5);
        this.toughness = new MageInt(5);

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // Whenever Hoard Hauler deals combat damage to a player, create a Treasure token for each artifact they control.
        this.addAbility(new DealsCombatDamageToAPlayerTriggeredAbility(
                new CreateTokenEffect(
                        new TreasureToken(),
                        new PermanentsTargetOpponentControlsCount(StaticFilters.FILTER_PERMANENT_ARTIFACT)
                ).setText("create a Treasure token for each artifact they control"),
                false, true
        ));

        // Crew 3
        this.addAbility(new CrewAbility(3));
    }

    private HoardHauler(final HoardHauler card) {
        super(card);
    }

    @Override
    public HoardHauler copy() {
        return new HoardHauler(this);
    }
}
