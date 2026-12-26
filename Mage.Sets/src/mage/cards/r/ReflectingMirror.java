package mage.cards.r;

import mage.abilities.Ability;
import mage.abilities.Abilities;
import mage.abilities.AbilitiesImpl;
import mage.abilities.Mode;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.CostAdjuster;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.ComparisonType;
import mage.constants.Outcome;
import mage.filter.FilterPlayer;
import mage.filter.FilterSpell;
import mage.filter.predicate.Predicate;
import mage.filter.predicate.mageobject.ManaValuePredicate;
import mage.filter.predicate.other.NumberOfTargetsPredicate;
import mage.game.Game;
import mage.game.stack.Spell;
import mage.game.stack.StackObject;
import mage.players.Player;
import mage.target.Target;
import mage.target.TargetPlayer;
import mage.target.TargetSpell;
import mage.target.targetadjustment.TargetAdjuster;
import mage.util.CardUtil;

import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.Set;
import java.util.UUID;

public final class ReflectingMirror extends CardImpl {

    static final FilterSpell singleTargetSpellFilter = new FilterSpell("spell with a single target");

    static {
        singleTargetSpellFilter.add(new NumberOfTargetsPredicate(1));
    }

    public ReflectingMirror(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{4}");

        // {X}, {T}: Change the target of target spell with a single target if that target is you. The new target must be a player. X is twice the mana value of that spell.
        Ability ability = new SimpleActivatedAbility(new ReflectingMirrorEffect(), new ManaCostsImpl<>("{X}"));
        ability.addCost(new TapSourceCost());
        ability.addTarget(new TargetSpell(singleTargetSpellFilter));
        ability.setCostAdjuster(ReflectingMirrorCostAdjuster.instance);
        ability.setTargetAdjuster(ReflectingMirrorTargetAdjuster.instance);
        this.addAbility(ability);
    }

    private ReflectingMirror(final ReflectingMirror card) {
        super(card);
    }

    @Override
    public ReflectingMirror copy() {
        return new ReflectingMirror(this);
    }
}

enum ReflectingMirrorCostAdjuster implements CostAdjuster {
    instance;

    @Override
    public void prepareX(Ability ability, Game game) {
        IntSummaryStatistics stats = new IntSummaryStatistics();
        for (StackObject obj : game.getStack()) {
            if (obj instanceof Spell && ReflectingMirror.singleTargetSpellFilter.match(obj, ability.getControllerId(), ability, game)) {
                stats.accept(obj.getManaValue() * 2);
            }
        }
        if (stats.getCount() > 0) {
            ability.setVariableCostsMinMax(stats.getMin(), stats.getMax());
        } else {
            ability.setVariableCostsMinMax(0, 0);
        }
    }
}

enum ReflectingMirrorTargetAdjuster implements TargetAdjuster {
    instance;

    @Override
    public void adjustTargets(Ability ability, Game game) {
        int xValue = CardUtil.getSourceCostsTag(game, ability, "X", 0);
        // X is twice the mana value of the target spell
        FilterSpell filter = ReflectingMirror.singleTargetSpellFilter.copy();
        if (xValue % 2 != 0) {
            filter.add(new ManaValuePredicate(ComparisonType.EQUAL_TO, -1));
        } else {
            filter.add(new ManaValuePredicate(ComparisonType.EQUAL_TO, xValue / 2));
        }
        ability.getTargets().clear();
        ability.addTarget(new TargetSpell(filter));
    }
}

class ReflectingMirrorEffect extends OneShotEffect {

    ReflectingMirrorEffect() {
        super(Outcome.RedirectDamage);
        staticText = "Change the target of target spell with a single target if that target is you. " +
                "The new target must be a player. X is twice the mana value of that spell";
    }

    private ReflectingMirrorEffect(final ReflectingMirrorEffect effect) {
        super(effect);
    }

    @Override
    public ReflectingMirrorEffect copy() {
        return new ReflectingMirrorEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Spell spell = game.getStack().getSpell(getTargetPointer().getFirst(game, source));
        if (controller == null || spell == null) {
            return false;
        }
        // find the single target of the spell, do nothing if it's not the controller of this ability (115.7a)
        Ability targetAbility = null;
        Target originalTarget = null;
        UUID oldTargetId = null;
        int totalTargets = 0;

        Abilities<Ability> objectAbilities = new AbilitiesImpl<>();
        objectAbilities.addAll(spell.getSpellAbilities());
        for (Ability ab : objectAbilities) {
            for (UUID modeId : ab.getModes().getSelectedModes()) {
                Mode mode = ab.getModes().get(modeId);
                if (mode == null) {
                    continue;
                }
                for (Target target : mode.getTargets()) {
                    for (UUID tId : target.getTargets()) {
                        totalTargets++;
                        targetAbility = ab;
                        originalTarget = target;
                        oldTargetId = tId;
                    }
                }
            }
        }
        if (totalTargets != 1 || originalTarget == null || oldTargetId == null
                || !oldTargetId.equals(source.getControllerId())) {
            return false;
        }

        // 115.7a: the new target must be another player who is a legal target for the spell
        Set<UUID> legalNewPlayerIds = new HashSet<>();
        for (UUID playerId : game.getState().getPlayersInRange(source.getControllerId(), game)) {
            if (!playerId.equals(oldTargetId)
                    && originalTarget.canTarget(spell.getControllerId(), playerId, targetAbility, game)) {
                legalNewPlayerIds.add(playerId);
            }
        }
        if (legalNewPlayerIds.isEmpty()) {
            return false;
        }

        FilterPlayer legalPlayersFilter = new FilterPlayer("another legal player target for " + spell.getName());
        legalPlayersFilter.add(new ReflectingMirrorPlayerIdPredicate(legalNewPlayerIds));
        TargetPlayer chooseNewPlayer = new TargetPlayer(1, 1, true, legalPlayersFilter);
        chooseNewPlayer.withChooseHint("new target for " + spell.getName());
        if (!controller.chooseTarget(Outcome.RedirectDamage, chooseNewPlayer, source, game)) {
            return false;
        }
        UUID newTargetId = chooseNewPlayer.getFirstTarget();
        if (newTargetId == null || !legalNewPlayerIds.contains(newTargetId)) {
            return false;
        }

        int amount = originalTarget.getTargetAmount(oldTargetId);
        originalTarget.clearChosen();
        originalTarget.addTarget(newTargetId, amount, targetAbility, game, false);
        Player newTargetPlayer = game.getPlayer(newTargetId);
        if (newTargetPlayer != null && !game.isSimulation()) {
            game.informPlayers(spell.getLogName() + " is now targeting " + newTargetPlayer.getLogName());
        }
        return true;
    }
}

class ReflectingMirrorPlayerIdPredicate implements Predicate<Player> {

    private final Set<UUID> allowedIds;

    ReflectingMirrorPlayerIdPredicate(Set<UUID> allowedIds) {
        this.allowedIds = new HashSet<>(allowedIds);
    }

    @Override
    public boolean apply(Player input, Game game) {
        return input != null && allowedIds.contains(input.getId());
    }
}
