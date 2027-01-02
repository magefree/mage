package mage.cards.w;

import mage.abilities.Ability;
import mage.abilities.common.CastOnlyDuringPhaseStepSourceAbility;
import mage.abilities.common.delayed.AtTheEndOfCombatDelayedTriggeredAbility;
import mage.abilities.condition.Condition;
import mage.abilities.costs.Cost;
import mage.abilities.costs.CostAdjuster;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DestroyTargetEffect;
import mage.abilities.effects.common.PreventDamageByTargetEffect;
import mage.abilities.effects.common.PreventDamageToTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.choices.Choice;
import mage.choices.ChoiceImpl;
import mage.constants.*;
import mage.filter.common.FilterControlledLandPermanent;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetAttackingCreature;
import mage.target.targetadjustment.XTargetsCountAdjuster;
import mage.target.targetpointer.FixedTarget;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class WintersChill extends CardImpl {

    static final FilterControlledLandPermanent snowLandFilter = new FilterControlledLandPermanent("snow lands you control");

    static {
        snowLandFilter.add(SuperType.SNOW.getPredicate());
    }

    public WintersChill(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{X}{U}");

        // Cast this spell only during combat before blockers are declared.
        this.addAbility(new CastOnlyDuringPhaseStepSourceAbility(
                TurnPhase.COMBAT,
                null,
                WintersChillBeforeBlockersCondition.instance,
                "Cast this spell only during combat before blockers are declared"
        ));

        // X can't be greater than the number of snow lands you control.
        this.getSpellAbility().setCostAdjuster(WintersChillCostAdjuster.instance);

        // Choose X target attacking creatures. For each of those creatures, its controller may pay {1} or {2}. If that player doesn't, destroy that creature at end of combat. If that player pays only {1}, prevent all combat damage that would be dealt to and dealt by that creature this combat.
        this.getSpellAbility().addEffect(new WintersChillEffect());
        this.getSpellAbility().addTarget(new TargetAttackingCreature());
        this.getSpellAbility().setTargetAdjuster(new XTargetsCountAdjuster());
    }

    private WintersChill(final WintersChill card) {
        super(card);
    }

    @Override
    public WintersChill copy() {
        return new WintersChill(this);
    }
}

enum WintersChillBeforeBlockersCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        PhaseStep step = game.getTurnStepType();
        return step == PhaseStep.BEGIN_COMBAT || step == PhaseStep.DECLARE_ATTACKERS;
    }

    @Override
    public String toString() {
        return "before blockers are declared";
    }
}

enum WintersChillCostAdjuster implements CostAdjuster {
    instance;

    @Override
    public void prepareX(Ability ability, Game game) {
        int snowLands = game.getBattlefield().count(
                WintersChill.snowLandFilter, ability.getControllerId(), ability, game
        );
        ability.setVariableCostsMinMax(0, snowLands);
    }
}

class WintersChillEffect extends OneShotEffect {

    static final String CHOICE_PAY_TWO = "Pay {2} (normal combat)";
    static final String CHOICE_PAY_ONE = "Pay {1} (prevent combat damage to and by it)";
    static final String CHOICE_PAY_ZERO = "Pay {0} (destroy at end of combat)";

    WintersChillEffect() {
        super(Outcome.Detriment);
        staticText = "X can't be greater than the number of snow lands you control.<br>" +
                "Choose X target attacking creatures. For each of those creatures, its controller may pay {1} or {2}. " +
                "If that player doesn't, destroy that creature at end of combat. " +
                "If that player pays only {1}, prevent all combat damage that would be dealt to and dealt by that creature this combat";
    }

    private WintersChillEffect(final WintersChillEffect effect) {
        super(effect);
    }

    @Override
    public WintersChillEffect copy() {
        return new WintersChillEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        for (UUID targetId : getTargetPointer().getTargets(game, source)) {
            Permanent creature = game.getPermanent(targetId);
            if (creature == null) {
                continue;
            }
            Player creatureController = game.getPlayer(creature.getControllerId());
            if (creatureController == null) {
                continue;
            }
            // {2} - acts as normal, {1} - prevent combat damage to and by it, nothing - destroyed at end of combat (ruling 2004-10-04)
            Choice choice = new ChoiceImpl(true);
            choice.setMessage("Choose payment for " + creature.getLogName());
            Set<String> options = new LinkedHashSet<>();
            options.add(CHOICE_PAY_TWO);
            options.add(CHOICE_PAY_ONE);
            options.add(CHOICE_PAY_ZERO);
            choice.setChoices(options);

            if (creatureController.choose(Outcome.Benefit, choice, game)) {
                String picked = choice.getChoice();
                if (CHOICE_PAY_TWO.equals(picked)) {
                    Cost payTwo = new GenericManaCost(2);
                    if (payTwo.pay(source, game, source, creatureController.getId(), false)) {
                        continue;
                    }
                } else if (CHOICE_PAY_ONE.equals(picked)) {
                    Cost payOne = new GenericManaCost(1);
                    if (payOne.pay(source, game, source, creatureController.getId(), false)) {
                        FixedTarget fixed = new FixedTarget(creature, game);
                        game.addEffect(new PreventDamageByTargetEffect(Duration.EndOfCombat, true).setTargetPointer(fixed.copy()), source);
                        game.addEffect(new PreventDamageToTargetEffect(Duration.EndOfCombat, true).setTargetPointer(fixed.copy()), source);
                        continue;
                    }
                }
            }
            DestroyTargetEffect destroyEffect = new DestroyTargetEffect();
            destroyEffect.setTargetPointer(new FixedTarget(creature, game));
            game.addDelayedTriggeredAbility(new AtTheEndOfCombatDelayedTriggeredAbility(destroyEffect), source);
        }
        return true;
    }
}
