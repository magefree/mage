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
 * @author noxx, JayDi85
 */
public class ReturnToBattlefieldUnderYourControlTargetEffect extends OneShotEffect {

    private final boolean returnFromExileZoneOnly;
    private final boolean tapped;
    private final String description;
    private boolean transformed = false;

    public ReturnToBattlefieldUnderYourControlTargetEffect() {
        this(false);
    }

    public ReturnToBattlefieldUnderYourControlTargetEffect(boolean returnFromExileZoneOnly) {
        this(returnFromExileZoneOnly, false, "that card");
    }

    public ReturnToBattlefieldUnderYourControlTargetEffect(boolean returnFromExileZoneOnly, boolean tapped) {
        this(returnFromExileZoneOnly, tapped, "that card");
    }

    /**
     * @param returnFromExileZoneOnly see https://github.com/magefree/mage/issues/5151
     *                                return it or that card - false
     *                                return exiled card - true
     */
    public ReturnToBattlefieldUnderYourControlTargetEffect(boolean returnFromExileZoneOnly, boolean tapped, String description) {
        super(Outcome.Benefit);
        this.returnFromExileZoneOnly = returnFromExileZoneOnly;
        this.tapped = tapped;
        this.description = description;
    }

    protected ReturnToBattlefieldUnderYourControlTargetEffect(final ReturnToBattlefieldUnderYourControlTargetEffect effect) {
        super(effect);
        this.returnFromExileZoneOnly = effect.returnFromExileZoneOnly;
        this.tapped = effect.tapped;
        this.description = effect.description;
        this.transformed = effect.transformed;
    }

    @Override
    public ReturnToBattlefieldUnderYourControlTargetEffect copy() {
        return new ReturnToBattlefieldUnderYourControlTargetEffect(this);
    }

    public ReturnToBattlefieldUnderYourControlTargetEffect withTransformed(boolean transformed) {
        this.transformed = transformed;
        return this;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller != null) {
            Cards cardsToBattlefield = new CardsImpl();
            if (returnFromExileZoneOnly) {
                for (UUID targetId : this.getTargetPointer().getTargets(game, source)) {
                    UUID mainCardId = CardUtil.getMainCardId(game, targetId);
                    if (game.getExile().containsId(mainCardId, game)) {
                        cardsToBattlefield.add(mainCardId);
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
            Set<Card> cards = cardsToBattlefield.getCards(game);
            if (!cards.isEmpty()) {
                if (transformed) {
                    cards.forEach(card -> DoubleFacedCard.setEnterTransformed(game, card));
                }
                controller.moveCards(cards, Zone.BATTLEFIELD, source, game, tapped, false, false, null);
            }
            return true;
        }
        return false;
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        StringBuilder sb = new StringBuilder("return ");
        sb.append(description);
        sb.append(" to the battlefield");
        if (tapped) {
            sb.append(" tapped");
        }
        if (transformed) {
            if (tapped) {
                sb.append(" and");
            }
            sb.append(" transformed");
        }
        sb.append(" under your control");
        return sb.toString();
    }
}
