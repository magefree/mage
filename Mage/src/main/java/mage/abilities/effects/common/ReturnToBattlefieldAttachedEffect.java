package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.util.CardUtil;

/**
 * Used for "Return {this} to the battlefield attached to that creature at the beginning of the next end step" abilities.
 * E.g.g Gift of Immortality and Next of Kin.
 *
 * @author LevelX2, Alex-Vasile
 */
public class ReturnToBattlefieldAttachedEffect extends OneShotEffect {

    public ReturnToBattlefieldAttachedEffect() {
        super(Outcome.PutCardInPlay);
        staticText = "Return {this} to the battlefield attached to that creature at the beginning of the next end step";
    }

    protected ReturnToBattlefieldAttachedEffect(final ReturnToBattlefieldAttachedEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Permanent creature = game.getPermanent(getTargetPointer().getFirst(game, source));
        Card aura = game.getCard(source.getSourceId());
        if (controller == null
                || creature == null
                || aura == null
                || game.getState().getZone(aura.getId()) != Zone.GRAVEYARD) {
            return false;
        }
        int zcc = aura.getZoneChangeCounter(game);
        if (zcc != source.getStackMomentSourceZCC()
                && zcc != source.getStackMomentSourceZCC() + 1) {
            return false;
        }

        AttachEffect.setAttachTo(game, aura.getId(), creature);
        controller.moveCards(aura, Zone.BATTLEFIELD, source, game);
        Permanent attachment = CardUtil.getPermanentFromCardPutToBattlefield(aura, game);
        return attachment != null && creature.addAttachment(attachment.getId(), source, game);
    }

    @Override
    public ReturnToBattlefieldAttachedEffect copy() {
        return new ReturnToBattlefieldAttachedEffect(this);
    }
}