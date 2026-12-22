package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.constants.Outcome;
import mage.game.Game;
import mage.game.permanent.Permanent;

/**
 * @author Crog294
 */
public class RemoveAllCountersEnchantedEffect extends OneShotEffect {

    public RemoveAllCountersEnchantedEffect() {
        super(Outcome.Benefit);
        staticText = "and remove all counters from it";
    }

    protected RemoveAllCountersEnchantedEffect(final RemoveAllCountersEnchantedEffect effect) {
        super(effect);
    }

    @Override
    public RemoveAllCountersEnchantedEffect copy() {
        return new RemoveAllCountersEnchantedEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent aura = source.getSourcePermanentOrLKI(game);
        if (aura == null) {
            return false;
        }
        Permanent enchanted = game.getPermanent(aura.getAttachedTo());
        if (enchanted == null) {
            return false;
        }
        return enchanted.removeAllCounters(source, game) > 0;
    }
}
