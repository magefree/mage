package mage.abilities.keyword;

import mage.abilities.Ability;
import mage.abilities.common.ActivateAsSorceryActivatedAbility;
import mage.abilities.common.delayed.ReflexiveTriggeredAbility;
import mage.abilities.costs.Cost;
import mage.abilities.costs.common.DiscardSourceCost;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.counter.AddCountersTargetEffect;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import mage.target.common.TargetControlledCreaturePermanent;
import mage.util.CardUtil;

/**
 * @author muz
 */
public class FlowAbility extends ActivateAsSorceryActivatedAbility {

    private final Cost cost;

    public FlowAbility(Cost cost) {
        super(Zone.HAND, new FlowEffect(), cost);
        this.addCost(new DiscardSourceCost());
        this.cost = cost;
    }

    protected FlowAbility(final FlowAbility ability) {
        super(ability);
        this.cost = ability.cost;
    }

    @Override
    public FlowAbility copy() {
        return new FlowAbility(this);
    }

    @Override
    public String getRule() {
        StringBuilder rule = new StringBuilder("Flow");
        if (cost instanceof ManaCost) {
            rule.append(' ').append(cost.getText());
        } else {
            rule.append("&mdash;").append(CardUtil.getTextWithFirstCharUpperCase(cost.getText())).append('.');
        }
        rule.append(" <i>(").append(super.getRule()).append(")</i>");
        return rule.toString();
    }
}

class FlowEffect extends OneShotEffect {

    FlowEffect() {
        super(Outcome.DrawCard);
        staticText = "draw a card. When you do, put a +1/+1 counter on target creature you control";
    }

    private FlowEffect(final FlowEffect effect) {
        super(effect);
    }

    @Override
    public FlowEffect copy() {
        return new FlowEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        if (!new DrawCardSourceControllerEffect(1).apply(game, source)) {
            return false;
        }

        ReflexiveTriggeredAbility reflexive = new ReflexiveTriggeredAbility(
            new AddCountersTargetEffect(CounterType.P1P1.createInstance()),
            false,
            "put a +1/+1 counter on target creature you control"
        );
        reflexive.addTarget(new TargetControlledCreaturePermanent());
        game.fireReflexiveTriggeredAbility(reflexive, source);
        return true;
    }
}
