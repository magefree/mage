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
 * @author Crog294
 */
public class ReturnSourceFromGraveyardToBattlefieldAttachedTargetEffect extends OneShotEffect {

    public ReturnSourceFromGraveyardToBattlefieldAttachedTargetEffect() {
        this("target creature");
    }

    public ReturnSourceFromGraveyardToBattlefieldAttachedTargetEffect(String targetDescription) {
        super(Outcome.PutCardInPlay);
        staticText = "Return this card from your graveyard to the battlefield attached to " + targetDescription;
    }

    protected ReturnSourceFromGraveyardToBattlefieldAttachedTargetEffect(final ReturnSourceFromGraveyardToBattlefieldAttachedTargetEffect effect) {
        super(effect);
    }

    @Override
    public ReturnSourceFromGraveyardToBattlefieldAttachedTargetEffect copy() {
        return new ReturnSourceFromGraveyardToBattlefieldAttachedTargetEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Card aura = game.getCard(source.getSourceId());
        Player controller = game.getPlayer(source.getControllerId());
        if (aura != null && controller != null
                && game.getState().getZone(aura.getId()) == Zone.GRAVEYARD) {
            Permanent targetPermanent = game.getPermanent(getTargetPointer().getFirst(game, source));
            if (!targetPermanent.cantBeAttachedBy(aura, source, game, false)) {
                AttachEffect.setAttachTo(game, aura.getId(), targetPermanent);
                controller.moveCards(aura, Zone.BATTLEFIELD, source, game);
                Permanent attachment = CardUtil.getPermanentFromCardPutToBattlefield(aura, game);
                return attachment != null && targetPermanent.addAttachment(attachment.getId(), source, game);
            }
        }
        return false;
    }
}
