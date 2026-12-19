package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.cards.DoubleFacedCard;
import mage.cards.MeldCard;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.Set;
import java.util.UUID;

/**
 * @author LevelX2, JayDi85
 */
public class ReturnToBattlefieldUnderOwnerControlTargetEffect extends OneShotEffect {

    private final boolean tapped;
    private final boolean returnFromExileZoneOnly;
    private boolean transformed = false;

    /**
     * @param returnFromExileZoneOnly see https://github.com/magefree/mage/issues/5151
     *                                return it or that card - false
     *                                return exiled card - true
     */
    public ReturnToBattlefieldUnderOwnerControlTargetEffect(boolean tapped, boolean returnFromExileZoneOnly) {
        super(Outcome.Benefit);
        this.tapped = tapped;
        this.returnFromExileZoneOnly = returnFromExileZoneOnly;
    }

    protected ReturnToBattlefieldUnderOwnerControlTargetEffect(final ReturnToBattlefieldUnderOwnerControlTargetEffect effect) {
        super(effect);
        this.tapped = effect.tapped;
        this.returnFromExileZoneOnly = effect.returnFromExileZoneOnly;
        this.transformed = effect.transformed;
    }

    @Override
    public ReturnToBattlefieldUnderOwnerControlTargetEffect copy() {
        return new ReturnToBattlefieldUnderOwnerControlTargetEffect(this);
    }

    public ReturnToBattlefieldUnderOwnerControlTargetEffect withTransformed(boolean transformed) {
        this.transformed = transformed;
        return this;
    }

    protected Cards getCardsToReturn(Game game, Ability source) {
        Cards cardsToBattlefield = new CardsImpl();
        if (returnFromExileZoneOnly) {
            for (UUID targetId : this.getTargetPointer().getTargets(game, source)) {
                if (game.getExile().containsId(targetId, game)) {
                    cardsToBattlefield.add(targetId);
                } else {
                    Card card = game.getCard(targetId);
                    if (card instanceof MeldCard) {
                        MeldCard meldCard = (MeldCard) card;
                        Card topCard = meldCard.getTopHalfCard();
                        Card bottomCard = meldCard.getBottomHalfCard();
                        if (topCard.getZoneChangeCounter(game) == meldCard.getTopLastZoneChangeCounter() && game.getExile().containsId(topCard.getId(), game)) {
                            cardsToBattlefield.add(topCard);
                        }
                        if (bottomCard.getZoneChangeCounter(game) == meldCard.getBottomLastZoneChangeCounter() && game.getExile().containsId(bottomCard.getId(), game)) {
                            cardsToBattlefield.add(bottomCard);
                        }
                    }
                }
            }
        } else {
            for (UUID targetId : getTargetPointer().getTargets(game, source)) {
                // 400.7e: return only from public non-battlefield zones
                Zone zone = game.getState().getZone(CardUtil.getMainCardId(game, targetId));
                if (zone != null && zone.isPublicZone() && zone != Zone.BATTLEFIELD && zone != Zone.STACK) {
                    cardsToBattlefield.add(targetId);
                }
            }
        }
        return cardsToBattlefield;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Set<Card> cardsToBattlefield = getCardsToReturn(game, source).getCards(game);
        if (!cardsToBattlefield.isEmpty()) {
            if (transformed) {
                cardsToBattlefield.forEach(card -> DoubleFacedCard.setEnterTransformed(game, card));
            }
            controller.moveCards(cardsToBattlefield, Zone.BATTLEFIELD, source, game, tapped, false, true, null);
        }
        return true;
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        StringBuilder sb = new StringBuilder("return that card to the battlefield");
        if (tapped) {
            sb.append(" tapped");
        }
        if (transformed) {
            if (tapped) {
                sb.append(" and");
            }
            sb.append(" transformed");
        }
        sb.append(" under its owner's control");
        return sb.toString();
    }
}
