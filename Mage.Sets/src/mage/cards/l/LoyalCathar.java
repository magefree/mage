package mage.cards.l;

import mage.abilities.common.CantBlockAbility;
import mage.abilities.common.DiesSourceTriggeredAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.effects.common.CreateDelayedTriggeredAbilityEffect;
import mage.abilities.effects.common.ReturnToBattlefieldUnderYourControlTargetEffect;
import mage.abilities.keyword.VigilanceAbility;
import mage.cards.CardSetInfo;
import mage.cards.TransformingDoubleFacedCard;
import mage.constants.CardType;
import mage.constants.SetTargetPointer;
import mage.constants.SubType;

import java.util.UUID;

public final class LoyalCathar extends TransformingDoubleFacedCard {

    public LoyalCathar(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo,
                new CardType[]{CardType.CREATURE}, new SubType[]{SubType.HUMAN, SubType.SOLDIER}, "{W}{W}",
                "Unhallowed Cathar",
                new CardType[]{CardType.CREATURE}, new SubType[]{SubType.ZOMBIE, SubType.SOLDIER}, "B"
        );

        // Loyal Cathar
        this.getLeftHalfCard().setPT(2, 2);

        // Vigilance
        this.getLeftHalfCard().addAbility(VigilanceAbility.getInstance());

        // When Loyal Cathar dies, return it to the battlefield transformed under your control at the beginning of the next end step.
        this.getLeftHalfCard().addAbility(new DiesSourceTriggeredAbility(
                new CreateDelayedTriggeredAbilityEffect(
                        new AtTheBeginOfNextEndStepDelayedTriggeredAbility(
                                new ReturnToBattlefieldUnderYourControlTargetEffect(false, false, "it")
                                        .withTransformed(true)
                        )
                ).setText("return it to the battlefield transformed under your control at the beginning of the next end step"),
                false, SetTargetPointer.CARD
        ));

        // Unhallowed Cathar
        this.getRightHalfCard().setPT(2, 1);

        // Unhallowed Cathar can't block.
        this.getRightHalfCard().addAbility(new CantBlockAbility());
    }

    private LoyalCathar(final LoyalCathar card) {
        super(card);
    }

    @Override
    public LoyalCathar copy() {
        return new LoyalCathar(this);
    }
}
