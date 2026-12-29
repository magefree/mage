package mage.cards.t;

import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.common.SagaAbility;
import mage.abilities.costs.common.ExileFromHandCost;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DamageTargetEffect;
import mage.abilities.effects.common.DoIfCostPaid;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.SacrificeOpponentsEffect;
import mage.abilities.effects.common.UntapTargetEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.effects.common.continuous.GainControlTargetEffect;
import mage.abilities.keyword.HasteAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SagaChapter;
import mage.constants.SubType;
import mage.filter.FilterPermanent;
import mage.filter.StaticFilters;
import mage.filter.predicate.permanent.TokenPredicate;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;
import mage.target.common.TargetCardInHand;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

public final class TheWrathOfKhan extends CardImpl {

    private static final FilterPermanent NON_TOKEN = new FilterPermanent("nontoken permanent");

    static {
        NON_TOKEN.add(TokenPredicate.FALSE);
    }

    public TheWrathOfKhan(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{2}{R}");
        this.subtype.add(SubType.SAGA);

        // I — This Saga deals 4 damage to target creature an opponent controls. At the beginning of the next combat this turn, gain control of that creature until end of turn. Untap it. It gains haste until end of turn.
        // II — You may exile a card from your hand. If you do, draw a card.
        // III — Each opponent sacrifices a nontoken permanent of their choice.
        SagaAbility saga = new SagaAbility(this);
        saga.addChapterEffect(this, SagaChapter.CHAPTER_I, trigger -> {
            trigger.addTarget(new TargetPermanent(StaticFilters.FILTER_OPPONENTS_PERMANENT_CREATURE));
            trigger.addEffect(new DamageTargetEffect(4));
            trigger.addEffect(new WrathOfKhanDelayedControlEffect());
        });
        saga.addChapterEffect(this, SagaChapter.CHAPTER_II, new DoIfCostPaid(
                new DrawCardSourceControllerEffect(1), new ExileFromHandCost(new TargetCardInHand())
        ));
        saga.addChapterEffect(this, SagaChapter.CHAPTER_III, new SacrificeOpponentsEffect(NON_TOKEN));
        this.addAbility(saga);
    }

    private TheWrathOfKhan(final TheWrathOfKhan card) {
        super(card);
    }

    @Override
    public TheWrathOfKhan copy() {
        return new TheWrathOfKhan(this);
    }
}

class WrathOfKhanDelayedControlEffect extends OneShotEffect {

    WrathOfKhanDelayedControlEffect() {
        super(Outcome.GainControl);
        staticText = "At the beginning of the next combat this turn, gain control of that creature until end of turn. "
                + "Untap it. It gains haste until end of turn";
    }

    private WrathOfKhanDelayedControlEffect(final WrathOfKhanDelayedControlEffect effect) {
        super(effect);
    }

    @Override
    public WrathOfKhanDelayedControlEffect copy() {
        return new WrathOfKhanDelayedControlEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent creature = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (creature == null) {
            return false;
        }
        FixedTarget target = new FixedTarget(creature, game);
        DelayedTriggeredAbility delayed = new WrathOfKhanCombatAbility(
                new GainControlTargetEffect(Duration.EndOfTurn).setTargetPointer(target.copy())
        );
        delayed.addEffect(new UntapTargetEffect().setTargetPointer(target.copy()));
        delayed.addEffect(new GainAbilityTargetEffect(HasteAbility.getInstance(), Duration.EndOfTurn)
                .setTargetPointer(target.copy()));
        game.addDelayedTriggeredAbility(delayed, source);
        return true;
    }
}

class WrathOfKhanCombatAbility extends DelayedTriggeredAbility {

    WrathOfKhanCombatAbility(Effect effect) {
        super(effect, Duration.EndOfTurn, true);
        setTriggerPhrase("At the beginning of the next combat this turn, ");
    }

    private WrathOfKhanCombatAbility(final WrathOfKhanCombatAbility ability) {
        super(ability);
    }

    @Override
    public WrathOfKhanCombatAbility copy() {
        return new WrathOfKhanCombatAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.BEGIN_COMBAT_STEP_PRE;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        return true;
    }
}
