package mage.cards.u;

import mage.abilities.Ability;
import mage.abilities.common.UnlockThisDoorTriggeredAbility;
import mage.abilities.condition.common.PermanentsOnTheBattlefieldCondition;
import mage.abilities.decorator.ConditionalOneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.LoseLifeOpponentsEffect;
import mage.abilities.effects.common.LoseLifeSourceControllerEffect;
import mage.abilities.hint.ConditionHint;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.CardSetInfo;
import mage.cards.RoomCard;
import mage.constants.SubType;
import mage.filter.common.FilterControlledPermanent;
import mage.game.permanent.token.Demon66Token;

import java.util.UUID;

/**
 * @author PurpleCrowbar
 */
public final class UnholyAnnexRitualChamber extends RoomCard {

    private static final FilterControlledPermanent filter = new FilterControlledPermanent("Demon");

    static {
        filter.add(SubType.DEMON.getPredicate());
    }

    public UnholyAnnexRitualChamber(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, "{2}{B}", "{3}{B}{B}");

        // Unholy Annex: At the beginning of your end step, draw a card. If you control a Demon, each opponent loses 2 life and you gain 2 life. Otherwise, you lose 2 life.
        Ability left = new BeginningOfEndStepTriggeredAbility(new DrawCardSourceControllerEffect(1));
        left.addEffect(new ConditionalOneShotEffect(
                new LoseLifeOpponentsEffect(2), new LoseLifeSourceControllerEffect(2),
                new PermanentsOnTheBattlefieldCondition(filter), "If you control a Demon, each opponent loses 2 life and you gain 2 life. Otherwise, you lose 2 life"
        ).addEffect(new GainLifeEffect(2)));
        left.addHint(new ConditionHint(new PermanentsOnTheBattlefieldCondition(filter), "You control a Demon"));
        this.getLeftHalfCard().addAbility(left);

        // Ritual Chamber: When you unlock this door, create a 6/6 black Demon creature token with flying.
        Ability right = new UnlockThisDoorTriggeredAbility(new CreateTokenEffect(new Demon66Token()), false, false);
        this.getRightHalfCard().addAbility(right);
    }

    private UnholyAnnexRitualChamber(final UnholyAnnexRitualChamber card) {
        super(card);
    }

    @Override
    public UnholyAnnexRitualChamber copy() {
        return new UnholyAnnexRitualChamber(this);
    }
}
