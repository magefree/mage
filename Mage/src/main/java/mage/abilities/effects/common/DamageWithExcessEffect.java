package mage.abilities.effects.common;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.effects.OneShotEffect;
import mage.constants.Outcome;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author TheElk801, JayDi85
 */
public class DamageWithExcessEffect extends OneShotEffect {

    private final DynamicValue amount;

    public DamageWithExcessEffect(int amount) {
        this(StaticValue.get(amount));
    }

    public DamageWithExcessEffect(DynamicValue amount) {
        super(Outcome.Damage);
        this.amount = amount;
        this.staticText = "{this} deals " + (amount instanceof StaticValue ? amount : "X") + " damage to target creature" +
                (amount instanceof StaticValue ? "" : ", where X is the number of " + amount.getMessage()) +
                ". Excess damage is dealt to that creature's controller instead";
    }

    private DamageWithExcessEffect(final DamageWithExcessEffect effect) {
        super(effect);
        this.amount = effect.amount;
    }

    @Override
    public DamageWithExcessEffect copy() {
        return new DamageWithExcessEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent permanent = game.getPermanent(getTargetPointer().getFirst(game, source));
        MageObject sourceObject = source.getSourceObject(game);
        if (permanent == null || sourceObject == null) {
            return false;
        }
        int damage = amount.calculate(game, source, this);
        doDamageWithExcessToController(permanent, damage, source, game);
        return true;
    }

    /**
     * Splits incoming damage into lethal damage to the permanent and excess damage to
     * its controller instead, determined before replacement and prevention effects apply due 120.4a
     *
     * @return the amount of excess damage that would be dealt (and is redirected to the controller)
     */
    public static int doDamageWithExcessToController(Permanent permanent, int damage, Ability source, Game game) {
        return doDamageWithExcessToController(permanent, damage, source.getSourceId(), source, game);
    }

    public static int doDamageWithExcessToController(Permanent permanent, int damage, UUID attackerId, Ability source, Game game) {
        if (permanent == null || damage < 1) {
            return 0;
        }
        int lethal = permanent.getLethalDamage(attackerId, game);
        int excess = Math.max(CardUtil.overflowDec(damage, lethal), 0);
        int dealt = Math.min(lethal, damage);
        UUID controllerId = permanent.getControllerId();
        if (dealt > 0) {
            permanent.damage(dealt, attackerId, source, game);
        }
        if (excess > 0) {
            Player controller = game.getPlayer(controllerId);
            if (controller != null) {
                controller.damage(excess, attackerId, source, game);
            }
        }
        return excess;
    }
}
