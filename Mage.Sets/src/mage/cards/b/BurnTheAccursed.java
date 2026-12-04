package mage.cards.b;

import mage.abilities.effects.common.DamageTargetAndTargetControllerEffect;
import mage.abilities.effects.common.ExileTargetIfDiesEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.target.common.TargetCreaturePermanent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class BurnTheAccursed extends CardImpl {

    public BurnTheAccursed(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{4}{R}");

        // Burn the Accused deals 5 damage to target creature and 2 damage to that creature's controller. If that creature would die this turn, exile it instead.
        this.getSpellAbility().addEffect(new DamageTargetAndTargetControllerEffect(5, 2));
        this.getSpellAbility().addEffect(new ExileTargetIfDiesEffect());
        this.getSpellAbility().addTarget(new TargetCreaturePermanent());
    }

    private BurnTheAccursed(final BurnTheAccursed card) {
        super(card);
    }

    @Override
    public BurnTheAccursed copy() {
        return new BurnTheAccursed(this);
    }
}
