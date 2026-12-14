package mage.abilities.keyword;

import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldAbility;
import mage.abilities.effects.OneShotEffect;
import mage.constants.Outcome;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.events.EntersTheBattlefieldEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.util.CardUtil;
import mage.watchers.common.BloodthirstWatcher;

/**
 * @author Loki
 */
public class BloodthirstAbility extends EntersBattlefieldAbility {

    private final int amount;

    public BloodthirstAbility(int amount) {
        super(new BloodthirstEffect(amount), "");
        this.amount = amount;
    }

    protected BloodthirstAbility(final BloodthirstAbility ability) {
        super(ability);
        this.amount = ability.amount;
    }

    @Override
    public BloodthirstAbility copy() {
        return new BloodthirstAbility(this);
    }

    @Override
    public String getRule() {
        return "Bloodthirst " + amount +
                " <i>(If an opponent was dealt damage this turn, this creature enters the battlefield with " +
                CardUtil.getOneOneCountersText(amount) + " on it.)</i>";
    }
}

class BloodthirstEffect extends OneShotEffect {

    private final int amount;

    BloodthirstEffect(int amount) {
        super(Outcome.BoostCreature);
        this.amount = amount;
        staticText = "this permanent comes into play with " + this.amount + " +1/+1 counters on it";
    }

    BloodthirstEffect(final BloodthirstEffect effect) {
        super(effect);
        this.amount = effect.amount;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player != null) {
            BloodthirstWatcher watcher = game.getState().getWatcher(BloodthirstWatcher.class, source.getControllerId());
            if (watcher != null && watcher.conditionMet()) {
                Permanent permanent = game.getPermanentEntering(source.getSourceId());
                if (permanent != null) {
                    GameEvent event = (GameEvent) this.getValue("replaceEvent");
                    if (event instanceof EntersTheBattlefieldEvent) {
                        ((EntersTheBattlefieldEvent) event).addEnteringCounters(CounterType.P1P1.createInstance(amount), source.getControllerId(), source);
                    } else {
                        permanent.addCounters(CounterType.P1P1.createInstance(amount), source.getControllerId(), source, game);
                    }
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public BloodthirstEffect copy() {
        return new BloodthirstEffect(this);
    }
}
