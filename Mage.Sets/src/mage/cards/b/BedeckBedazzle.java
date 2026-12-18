package mage.cards.b;

import mage.abilities.effects.common.DamageTargetEffect;
import mage.abilities.effects.common.DestroyTargetEffect;
import mage.abilities.effects.common.continuous.BoostTargetEffect;
import mage.cards.CardSetInfo;
import mage.cards.SplitCard;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.SpellAbilityType;
import mage.target.common.TargetCreaturePermanent;
import mage.target.common.TargetNonBasicLandPermanent;
import mage.target.common.TargetOpponentOrPlaneswalker;
import mage.target.targetpointer.SecondTargetPointer;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class BedeckBedazzle extends SplitCard {

    public BedeckBedazzle(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{B/R}{B/R}", "{4}{B}{R}", SpellAbilityType.SPLIT);

        // Bedeck
        // Target creature gets +3/-3 until end of turn.
        this.getLeftHalfCard().getSpellAbility().addEffect(
                new BoostTargetEffect(3, -3, Duration.EndOfTurn)
        );
        this.getLeftHalfCard().getSpellAbility().addTarget(new TargetCreaturePermanent());

        // Bedazzle
        // Destroy target nonbasic land. Bedazzle deals 2 damage to target opponent or planeswalker.
        this.getRightHalfCard().getSpellAbility().addEffect(new DestroyTargetEffect());
        this.getRightHalfCard().getSpellAbility().addEffect(new DamageTargetEffect(2)
                .setTargetPointer(new SecondTargetPointer()));
        this.getRightHalfCard().getSpellAbility().addTarget(new TargetNonBasicLandPermanent());
        this.getRightHalfCard().getSpellAbility().addTarget(new TargetOpponentOrPlaneswalker());
    }

    private BedeckBedazzle(final BedeckBedazzle card) {
        super(card);
    }

    @Override
    public BedeckBedazzle copy() {
        return new BedeckBedazzle(this);
    }
}
