package mage.cards.s;

import mage.abilities.condition.LockedInCondition;
import mage.abilities.condition.common.KickedCondition;
import mage.abilities.decorator.ConditionalContinuousEffect;
import mage.abilities.effects.common.continuous.BoostTargetEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.keyword.HexproofAbility;
import mage.abilities.keyword.KickerAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.target.common.TargetControlledCreaturePermanent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class ShellShield extends CardImpl {

    public ShellShield(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{U}");

        // Kicker {1}
        this.addAbility(new KickerAbility("{1}"));

        // Target creature you control gets +0/+3 until end of turn. If this spell was kicked, that creature also gains hexproof until end of turn.
        this.getSpellAbility().addEffect(new BoostTargetEffect(0, 3, Duration.EndOfTurn));
        this.getSpellAbility().addEffect(new ConditionalContinuousEffect(
                new GainAbilityTargetEffect(HexproofAbility.getInstance(), Duration.EndOfTurn),
                new LockedInCondition(KickedCondition.ONCE),
                "If this spell was kicked, that creature also gains hexproof until end of turn."
        ));
        this.getSpellAbility().addTarget(new TargetControlledCreaturePermanent());
    }

    private ShellShield(final ShellShield card) {
        super(card);
    }

    @Override
    public ShellShield copy() {
        return new ShellShield(this);
    }
}
