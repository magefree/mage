package mage.cards.u;

import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.dynamicvalue.common.TargetPermanentPowerCount;
import mage.abilities.effects.common.continuous.BoostTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.target.common.TargetCreaturePermanent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class UnleashFury extends CardImpl {

    public UnleashFury(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{1}{R}");

        // Double the power of target creature until end of turn.
        this.getSpellAbility().addEffect(new BoostTargetEffect(
                TargetPermanentPowerCount.instance, StaticValue.get(0), Duration.EndOfTurn
        ).setText("double the power of target creature until end of turn"));
        this.getSpellAbility().addTarget(new TargetCreaturePermanent());
    }

    private UnleashFury(final UnleashFury card) {
        super(card);
    }

    @Override
    public UnleashFury copy() {
        return new UnleashFury(this);
    }
}
