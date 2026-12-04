package mage.cards.g;

import mage.abilities.effects.common.DamageWithPowerFromOneToAnotherTargetEffect;
import mage.abilities.keyword.JumpStartAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.target.TargetPlayer;
import mage.target.common.TargetControlledCreaturePermanent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class GraviticPunch extends CardImpl {

    public GraviticPunch(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{3}{R}");

        // Target creature you control deals damage equal to its power to target player.
        this.getSpellAbility().addEffect(new DamageWithPowerFromOneToAnotherTargetEffect());
        this.getSpellAbility().addTarget(new TargetControlledCreaturePermanent());
        this.getSpellAbility().addTarget(new TargetPlayer());

        // Jump-start
        this.addAbility(new JumpStartAbility(this));

    }

    private GraviticPunch(final GraviticPunch card) {
        super(card);
    }

    @Override
    public GraviticPunch copy() {
        return new GraviticPunch(this);
    }
}
