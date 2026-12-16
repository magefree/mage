
package mage.cards.r;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.LeavesBattlefieldTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.ContinuousEffect;
import mage.abilities.effects.ContinuousRuleModifyingEffectImpl;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.SacrificeTargetEffect;
import mage.abilities.effects.common.continuous.BoostTargetEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.effects.common.replacement.DealtDamageToCreatureBySourceDies;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.WatcherScope;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.permanent.Permanent;
import mage.target.common.TargetAttackingCreature;
import mage.target.targetpointer.FixedTarget;
import mage.watchers.Watcher;

/**
 *
 * @author L_J
 */
public final class Runesword extends CardImpl {

    public Runesword(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId,setInfo,new CardType[]{CardType.ARTIFACT},"{6}");

        // {3}, {T}: Target attacking creature gets +2/+0 until end of turn.
        Ability ability = new SimpleActivatedAbility(new BoostTargetEffect(2, 0, Duration.EndOfTurn), new GenericManaCost(3));
        // When that creature leaves the battlefield this turn, sacrifice Runesword.
        ability.addEffect(new RuneswordCreateTriggeredAbilityEffect());
        // If the creature deals damage to a creature this turn, the creature dealt damage can't be regenerated this turn.
        ability.addEffect(new RuneswordCantBeRegeneratedEffect());
        // If a creature dealt damage by the targeted creature would die this turn, exile that creature instead.
        SimpleStaticAbility ability2 = new SimpleStaticAbility(new RuneswordExileDamagedCreatureEffect(this));
        ability2.setRuleVisible(false);
        ability.addEffect(new GainAbilityTargetEffect(ability2, Duration.EndOfTurn, null, false).setText(
                "If a creature dealt damage by the targeted creature would die this turn, exile that creature instead"));
        ability.addCost(new TapSourceCost());
        ability.addTarget(new TargetAttackingCreature());
        this.addAbility(ability, new RuneswordWatcher());
    }

    private Runesword(final Runesword card) {
        super(card);
    }

    @Override
    public Runesword copy() {
        return new Runesword(this);
    }
}

class RuneswordCreateTriggeredAbilityEffect extends OneShotEffect {

    RuneswordCreateTriggeredAbilityEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "When that creature leaves the battlefield this turn, sacrifice {this}";
    }

    private RuneswordCreateTriggeredAbilityEffect(final RuneswordCreateTriggeredAbilityEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent sourceObject = game.getPermanentOrLKIBattlefield(source.getSourceId());
        Permanent targetObject = game.getPermanent(this.getTargetPointer().getFirst(game, source));
        if (sourceObject != null && targetObject != null) {
            Effect sacrificeEffect = new SacrificeTargetEffect("sacrifice " + sourceObject.getName());
            sacrificeEffect.setTargetPointer(new FixedTarget(sourceObject, game));
            LeavesBattlefieldTriggeredAbility triggerAbility = new LeavesBattlefieldTriggeredAbility(sacrificeEffect, false);
            triggerAbility.setRuleVisible(false);
            ContinuousEffect continuousEffect = new GainAbilityTargetEffect(triggerAbility, Duration.EndOfTurn);
            continuousEffect.setTargetPointer(new FixedTarget(targetObject, game));
            game.addEffect(continuousEffect, source);
            return true;
        }
        return false;
    }

    @Override
    public RuneswordCreateTriggeredAbilityEffect copy() {
        return new RuneswordCreateTriggeredAbilityEffect(this);
    }
}

class RuneswordCantBeRegeneratedEffect extends ContinuousRuleModifyingEffectImpl {

    private UUID targetCreatureId;

    public RuneswordCantBeRegeneratedEffect() {
        super(Duration.EndOfTurn, Outcome.Benefit, false, false);
        this.staticText = "If the creature deals damage to a creature this turn, the creature dealt damage can't be regenerated this turn";
    }

    private RuneswordCantBeRegeneratedEffect(final RuneswordCantBeRegeneratedEffect effect) {
        super(effect);
        targetCreatureId = effect.targetCreatureId;
    }

    @Override
    public RuneswordCantBeRegeneratedEffect copy() {
        return new RuneswordCantBeRegeneratedEffect(this);
    }

    public void init(Ability source, Game game) {
        super.init(source, game);
        targetCreatureId = getTargetPointer().getFirst(game, source);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.REGENERATE;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        Permanent permanent = game.getPermanent(event.getTargetId());
        RuneswordWatcher watcher = game.getState().getWatcher(RuneswordWatcher.class);
        return targetCreatureId != null
                && permanent != null
                && watcher != null
                && watcher.wasDamaged(targetCreatureId, permanent, game);
    }

}

class RuneswordExileDamagedCreatureEffect extends DealtDamageToCreatureBySourceDies {

    RuneswordExileDamagedCreatureEffect(Card card) {
        super(card, Duration.Custom);
    }

    private RuneswordExileDamagedCreatureEffect(final RuneswordExileDamagedCreatureEffect effect) {
        super(effect);
    }

    @Override
    public RuneswordExileDamagedCreatureEffect copy() {
        return new RuneswordExileDamagedCreatureEffect(this);
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        ZoneChangeEvent zce = (ZoneChangeEvent) event;
        if (!zce.isDiesEvent()) {
            return false;
        }
        RuneswordWatcher watcher = game.getState().getWatcher(RuneswordWatcher.class);
        return watcher != null && watcher.wasDamaged(source.getSourceId(), zce.getTarget(), game);
    }
}

class RuneswordWatcher extends Watcher {

    private final Map<UUID, Set<MageObjectReference>> damagedBySource = new HashMap<>();

    RuneswordWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() != GameEvent.EventType.DAMAGED_PERMANENT || event.getSourceId() == null) {
            return;
        }
        Permanent permanent = game.getPermanent(event.getTargetId());
        if (permanent == null || !permanent.isCreature(game)) {
            return;
        }
        damagedBySource
                .computeIfAbsent(event.getSourceId(), x -> new HashSet<>())
                .add(new MageObjectReference(permanent, game));
    }

    @Override
    public void reset() {
        super.reset();
        damagedBySource.clear();
    }

    boolean wasDamaged(UUID sourceId, Permanent permanent, Game game) {
        if (sourceId == null || permanent == null) {
            return false;
        }
        Set<MageObjectReference> damaged = damagedBySource.get(sourceId);
        return damaged != null && damaged.contains(new MageObjectReference(permanent, game));
    }
}
