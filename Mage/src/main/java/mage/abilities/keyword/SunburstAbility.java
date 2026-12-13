package mage.abilities.keyword;

import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldAbility;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.SunburstCount;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.constants.Outcome;
import mage.counters.Counter;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.events.EntersTheBattlefieldEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;

/**
 * @author Plopman
 */
public class SunburstAbility extends EntersBattlefieldAbility {

    private static final String ruleCreature = "Sunburst <i>(This enters the battlefield with a +1/+1 counter on it for each color of mana spent to cast it.)</i>";
    private static final String ruleNonCreature = "Sunburst <i>(This enters the battlefield with a charge counter on it for each color of mana spent to cast it.)</i>";
    private final boolean isCreature;

    public SunburstAbility(Card card) {
        super(new SunburstEffect(), "");
        isCreature = card.isCreature();
    }

    protected SunburstAbility(final SunburstAbility ability) {
        super(ability);
        this.isCreature = ability.isCreature;
    }

    @Override
    public SunburstAbility copy() {
        return new SunburstAbility(this);
    }

    @Override
    public String getRule() {
        return isCreature ? ruleCreature : ruleNonCreature;
    }

    @Override
    public boolean caresAboutManaColor() {
        return true;
    }

}

class SunburstEffect extends OneShotEffect {

    private static final DynamicValue amount = SunburstCount.instance;

    public SunburstEffect() {
        super(Outcome.Benefit);
        staticText = "Sunburst";
    }

    protected SunburstEffect(final SunburstEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent permanent = game.getPermanentEntering(source.getSourceId());
        if (permanent != null) {
            int countersAmount = amount.calculate(game, source, this);
            if (countersAmount > 0) {
                Counter counter;
                if (permanent.isCreature(game)) {
                    counter = CounterType.P1P1.createInstance(countersAmount);
                } else {
                    counter = CounterType.CHARGE.createInstance(countersAmount);
                }
                GameEvent event = (GameEvent) this.getValue("replaceEvent");
                if (event instanceof EntersTheBattlefieldEvent) {
                    ((EntersTheBattlefieldEvent) event).addEnteringCounters(counter, source.getControllerId(), source);
                } else {
                    permanent.addCounters(counter, source.getControllerId(), source, game);
                }
            }
        }
        return true;
    }

    @Override
    public SunburstEffect copy() {
        return new SunburstEffect(this);
    }

}
