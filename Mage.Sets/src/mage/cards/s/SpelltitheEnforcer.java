package mage.cards.s;

import mage.MageInt;
import mage.abilities.common.SpellCastOpponentTriggeredAbility;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.common.DoUnlessTargetPlayerOrTargetsControllerPaysEffect;
import mage.abilities.effects.common.SacrificeEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SetTargetPointer;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.StaticFilters;

import java.util.UUID;

/**
 * @author LevelX2
 */
public final class SpelltitheEnforcer extends CardImpl {

    public SpelltitheEnforcer(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{W}{W}");
        this.subtype.add(SubType.ELEPHANT);
        this.subtype.add(SubType.WIZARD);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Whenever an opponent casts a spell, that player sacrifices a permanent unless they pay {1}.
        this.addAbility(new SpellCastOpponentTriggeredAbility(
                Zone.BATTLEFIELD,
                new DoUnlessTargetPlayerOrTargetsControllerPaysEffect(
                        new SacrificeEffect(StaticFilters.FILTER_PERMANENT, 1, "that player"), new GenericManaCost(1)
                ).withTheyText(),
                StaticFilters.FILTER_SPELL_A,
                false,
                SetTargetPointer.PLAYER
        ));
    }

    private SpelltitheEnforcer(final SpelltitheEnforcer card) {
        super(card);
    }

    @Override
    public SpelltitheEnforcer copy() {
        return new SpelltitheEnforcer(this);
    }
}
