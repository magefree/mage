package mage.abilities.effects.common;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.effects.OneShotEffect;
import mage.constants.Outcome;
import mage.constants.PlanarDieRollResult;
import mage.game.Game;
import mage.players.Player;

/**
 * @author spjspj
 */
public class RollPlanarDieEffect extends OneShotEffect {

    public RollPlanarDieEffect() {
        super(Outcome.Neutral);
    }

    protected RollPlanarDieEffect(final RollPlanarDieEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        MageObject mageObject = game.getObject(source);
        if (controller == null || mageObject == null) {
            return false;
        }
        // 901.9b. the chaos abilities of the plane trigger on the roll itself
        if (controller.rollPlanarDie(outcome, source, game) == PlanarDieRollResult.PLANAR_ROLL) {
            return new PlaneswalkEffect(false).apply(game, source);
        }
        return true;
    }

    @Override
    public String getText(Mode mode) {
        if (!staticText.isEmpty()) {
            return staticText;
        }
        return "Roll the planar die. If you roll PW, planeswalk to a new plane";
    }

    @Override
    public RollPlanarDieEffect copy() {
        return new RollPlanarDieEffect(this);
    }
}
