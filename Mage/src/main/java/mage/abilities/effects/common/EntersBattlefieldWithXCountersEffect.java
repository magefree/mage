package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.constants.AbilityType;
import mage.constants.Outcome;
import mage.counters.Counter;
import mage.game.Game;
import mage.game.events.EntersTheBattlefieldEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.util.CardUtil;

/**
 * Use this effect only (I guess) with EntersBattlefieldAbility like abilities
 *
 * @author LevelX2
 */
public class EntersBattlefieldWithXCountersEffect extends OneShotEffect {

    protected final Counter counter;
    private final int multiplier;

    public EntersBattlefieldWithXCountersEffect(Counter counter) {
        this(counter, 1);
    }

    public EntersBattlefieldWithXCountersEffect(Counter counter, int multiplier) {
        super(Outcome.BoostCreature);
        this.counter = counter;
        this.multiplier = multiplier;

        String countText = "X";
        if (multiplier == 2) {
            countText = "twice " + countText;
        }
        if (multiplier > 2) {
            countText = CardUtil.numberToText(multiplier) + " times " + countText;
        }
        staticText = "with " + countText + " " + counter.getName() + " counters on it";
    }

    protected EntersBattlefieldWithXCountersEffect(final EntersBattlefieldWithXCountersEffect effect) {
        super(effect);
        this.counter = effect.counter.copy();
        this.multiplier = effect.multiplier;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent permanent = game.getPermanent(source.getSourceId());
        if (permanent == null) {
            if (source.getAbilityType() == AbilityType.STATIC) {
                permanent = game.getPermanentEntering(source.getSourceId());
            }
        }
        if (permanent != null) {
            int amount = CardUtil.getSourceCostsTag(game, source, "X", 0) * multiplier;
            if (amount > 0) {
                Counter counterToAdd = counter.copy();
                counterToAdd.add(amount - counter.getCount());
                GameEvent event = (GameEvent) this.getValue("replaceEvent");
                if (event instanceof EntersTheBattlefieldEvent) {
                    ((EntersTheBattlefieldEvent) event).addEnteringCounters(counterToAdd, source.getControllerId(), source);
                } else {
                    permanent.addCounters(counterToAdd, source.getControllerId(), source, game);
                }
            }
        }
        return true;
    }

    @Override
    public EntersBattlefieldWithXCountersEffect copy() {
        return new EntersBattlefieldWithXCountersEffect(this);
    }

}
