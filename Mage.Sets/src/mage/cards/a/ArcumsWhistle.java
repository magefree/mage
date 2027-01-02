package mage.cards.a;

import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.ActivateIfConditionActivatedAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.costs.Cost;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.combat.AttacksIfAbleTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.Predicate;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.targetpointer.FixedTarget;
import mage.watchers.Watcher;
import mage.watchers.common.AttackedThisTurnWatcher;

import java.util.UUID;

public final class ArcumsWhistle extends CardImpl {

    private static final FilterCreaturePermanent filter = new FilterCreaturePermanent(
            "non-Wall creature the active player has controlled continuously since the beginning of the turn"
    );

    static {
        filter.add(Predicates.not(SubType.WALL.getPredicate()));
        filter.add(TargetController.ACTIVE.getControllerPredicate());
        filter.add(ArcumsWhistleContinuousControlPredicate.instance);
    }

    public ArcumsWhistle(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{3}");

        // {3}, {T}: Choose target non-Wall creature the active player has controlled continuously since the beginning of the turn. That player may pay {X}, where X is that creature's mana value. If they don't pay, the creature attacks this turn if able, and at the beginning of the next end step, destroy it if it didn't attack this turn. Activate only before attackers are declared.
        Ability ability = new ActivateIfConditionActivatedAbility(
                new ArcumsWhistleEffect(),
                new GenericManaCost(3),
                ArcumsWhistleBeforeFirstAttackersCondition.instance
        );
        ability.addCost(new TapSourceCost());
        ability.addTarget(new TargetPermanent(filter));
        ability.addWatcher(new ArcumsWhistleCombatWatcher());
        ability.addWatcher(new AttackedThisTurnWatcher());
        this.addAbility(ability);
    }

    private ArcumsWhistle(final ArcumsWhistle card) {
        super(card);
    }

    @Override
    public ArcumsWhistle copy() {
        return new ArcumsWhistle(this);
    }
}

enum ArcumsWhistleContinuousControlPredicate implements Predicate<Permanent> {
    instance;

    @Override
    public boolean apply(Permanent input, Game game) {
        return input != null && input.wasControlledFromStartOfControllerTurn();
    }
}

enum ArcumsWhistleBeforeFirstAttackersCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        // 506.8e, 506.8g: can't be activated after a skipped combat phase
        TurnPhase phase = game.getTurnPhaseType();
        if (phase == TurnPhase.POSTCOMBAT_MAIN || phase == TurnPhase.END) {
            return false;
        }
        ArcumsWhistleCombatWatcher watcher = game.getState().getWatcher(ArcumsWhistleCombatWatcher.class);
        return watcher != null && !watcher.hasPassedFirstAttackersWindowThisTurn();
    }

    @Override
    public String toString() {
        return "before attackers are declared";
    }
}

class ArcumsWhistleCombatWatcher extends Watcher {

    private boolean reachedDeclareAttackers;

    ArcumsWhistleCombatWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() == GameEvent.EventType.DECLARE_ATTACKERS_STEP_PRE
                || event.getType() == GameEvent.EventType.POSTCOMBAT_MAIN_PHASE_PRE) {
            reachedDeclareAttackers = true;
        }
    }

    @Override
    public void reset() {
        super.reset();
        reachedDeclareAttackers = false;
    }

    boolean hasPassedFirstAttackersWindowThisTurn() {
        return reachedDeclareAttackers;
    }
}

class ArcumsWhistleEffect extends OneShotEffect {

    ArcumsWhistleEffect() {
        super(Outcome.Detriment);
        staticText = "Choose target non-Wall creature the active player has controlled continuously since the beginning of the turn. " +
                "That player may pay {X}, where X is that creature's mana value. If they don't pay, the creature attacks this turn if able, " +
                "and at the beginning of the next end step, destroy it if it didn't attack this turn";
    }

    private ArcumsWhistleEffect(final ArcumsWhistleEffect effect) {
        super(effect);
    }

    @Override
    public ArcumsWhistleEffect copy() {
        return new ArcumsWhistleEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent creature = game.getPermanent(getTargetPointer().getFirst(game, source));
        Player activePlayer = game.getPlayer(game.getActivePlayerId());
        if (creature == null || activePlayer == null) {
            return false;
        }
        int manaValue = creature.getManaValue();
        Cost cost = new GenericManaCost(manaValue);
        if (cost.canPay(source, source, activePlayer.getId(), game)
                && activePlayer.chooseUse(Outcome.Benefit, "Pay {" + manaValue + "} so " + creature.getLogName() + " doesn't have to attack?", source, game)
                && cost.pay(source, game, source, activePlayer.getId(), false)) {
            return true;
        }
        FixedTarget fixed = new FixedTarget(creature, game);
        game.addEffect(new AttacksIfAbleTargetEffect(Duration.EndOfTurn).setTargetPointer(fixed), source);
        MageObjectReference mor = new MageObjectReference(creature, game);
        game.addDelayedTriggeredAbility(
                new AtTheBeginOfNextEndStepDelayedTriggeredAbility(new ArcumsWhistleDestroyIfDidNotAttackEffect(mor)),
                source
        );
        return true;
    }
}

class ArcumsWhistleDestroyIfDidNotAttackEffect extends OneShotEffect {

    private final MageObjectReference mor;

    ArcumsWhistleDestroyIfDidNotAttackEffect(MageObjectReference mor) {
        super(Outcome.DestroyPermanent);
        this.mor = mor;
        staticText = "destroy that creature if it didn't attack this turn";
    }

    private ArcumsWhistleDestroyIfDidNotAttackEffect(final ArcumsWhistleDestroyIfDidNotAttackEffect effect) {
        super(effect);
        this.mor = effect.mor;
    }

    @Override
    public ArcumsWhistleDestroyIfDidNotAttackEffect copy() {
        return new ArcumsWhistleDestroyIfDidNotAttackEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent creature = mor.getPermanent(game);
        if (creature == null) {
            return false;
        }
        AttackedThisTurnWatcher watcher = game.getState().getWatcher(AttackedThisTurnWatcher.class);
        if (watcher != null && watcher.getAttackedThisTurnCreatures().contains(mor)) {
            return true;
        }
        creature.destroy(source, game, false);
        return true;
    }
}
