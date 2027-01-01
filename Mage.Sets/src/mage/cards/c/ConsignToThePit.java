package mage.cards.c;

import mage.abilities.effects.common.DamageTargetControllerEffect;
import mage.abilities.effects.common.DestroyTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.target.common.TargetCreaturePermanent;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class ConsignToThePit extends CardImpl {

    public ConsignToThePit(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{5}{B}");

        // Destroy target creature. Consign to the Pit deals 2 damage to that creature's controller.
        this.getSpellAbility().addEffect(new DestroyTargetEffect());
        this.getSpellAbility().addEffect(new DamageTargetControllerEffect(2));
        this.getSpellAbility().addTarget(new TargetCreaturePermanent());
    }

    private ConsignToThePit(final ConsignToThePit card) {
        super(card);
    }

    @Override
    public ConsignToThePit copy() {
        return new ConsignToThePit(this);
    }
}
