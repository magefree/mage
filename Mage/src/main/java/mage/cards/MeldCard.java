package mage.cards;

import mage.abilities.Ability;
import mage.constants.CardType;
import mage.constants.Zone;
import mage.counters.Counter;
import mage.game.Game;
import mage.game.events.ZoneChangeEvent;
import mage.game.permanent.Permanent;
import mage.util.CardUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * @author emerald000, JayDi85
 */
public abstract class MeldCard extends CardImpl {

    protected Card topHalfCard;
    protected Card bottomHalfCard;
    protected int topLastZoneChangeCounter;
    protected int bottomLastZoneChangeCounter;
    protected Cards halves;

    public MeldCard(UUID ownerId, CardSetInfo setInfo, CardType[] cardTypes, String costs) {
        super(ownerId, setInfo, cardTypes, costs);
        halves = new CardsImpl();
        this.nightCard = true;
    }

    protected MeldCard(final MeldCard card) {
        super(card);
        this.topHalfCard = CardUtil.deepCopyObject(card.topHalfCard);
        this.bottomHalfCard = CardUtil.deepCopyObject(card.bottomHalfCard);
        this.topLastZoneChangeCounter = card.topLastZoneChangeCounter;
        this.bottomLastZoneChangeCounter = card.bottomLastZoneChangeCounter;
        this.halves = new CardsImpl(card.halves);
    }

    @Override
    public abstract MeldCard copy();

    public void setMelded(boolean isMelded, Game game) {
        game.getState().getCardState(getId()).setMelded(isMelded);
    }

    public boolean isMelded(Game game) {
        return game.getState().getCardState(getId()).isMelded();
    }

    public Card getTopHalfCard() {
        return topHalfCard;
    }

    public void setTopHalfCard(Card topHalfCard, Game game) {
        this.topHalfCard = topHalfCard;
        this.topLastZoneChangeCounter = topHalfCard.getZoneChangeCounter(game);
        halves.add(topHalfCard.getId());
    }

    public int getTopLastZoneChangeCounter() {
        return topLastZoneChangeCounter;
    }

    public void setTopLastZoneChangeCounter(int topLastZoneChangeCounter) {
        this.topLastZoneChangeCounter = topLastZoneChangeCounter;
    }

    public Card getBottomHalfCard() {
        return bottomHalfCard;
    }

    public void setBottomHalfCard(Card bottomHalfCard, Game game) {
        this.bottomHalfCard = bottomHalfCard;
        this.bottomLastZoneChangeCounter = bottomHalfCard.getZoneChangeCounter(game);
        halves.add(bottomHalfCard.getId());
    }

    public int getBottomLastZoneChangeCounter() {
        return bottomLastZoneChangeCounter;
    }

    public void setBottomLastZoneChangeCounter(int bottomLastZoneChangeCounter) {
        this.bottomLastZoneChangeCounter = bottomLastZoneChangeCounter;
    }

    @Override
    public void assignNewId() {
        super.assignNewId();
        topHalfCard.assignNewId();
        bottomHalfCard.assignNewId();
    }

    @Override
    public void setOwnerId(UUID ownerId) {
        super.setOwnerId(ownerId);
        abilities.setControllerId(ownerId);
    }

    @Override
    public int getManaValue() {
        // 202.3c
        // The mana value of a melded permanent is calculated as though it had the combined mana cost 
        // of the front faces of each card that represents it. If a permanent is a copy of a melded 
        // permanent (even if that copy is represented by two other meld cards), the mana value of 
        // the copy is 0.
        if (this.isCopy()) {
            return 0;
        } else {
            return (this.topHalfCard != null ? this.topHalfCard.getManaValue() : 0)
                    + (this.bottomHalfCard != null ? this.bottomHalfCard.getManaValue() : 0);
        }
    }

    @Override
    public boolean isTransformable() {
        // there are multiple day cards for one meld card, so can't show it as second side
        // TODO: can be fixed after mutiple sides implement, e.g. with Mutate support
        return false;
    }

    @Override
    public boolean addCounters(Counter counter, UUID playerAddingCounters, Ability source, Game game, List<UUID> appliedEffects) {
        if (this.isMelded(game)) {
            return super.addCounters(counter, playerAddingCounters, source, game, appliedEffects);
        } else {
            // can this really happen?
            boolean returnState = true;
            if (hasTopHalf(game)) {
                returnState |= topHalfCard.addCounters(counter, playerAddingCounters, source, game, appliedEffects == null ? null : new ArrayList<>(appliedEffects));
            }
            if (hasBottomHalf(game)) {
                returnState |= bottomHalfCard.addCounters(counter, playerAddingCounters, source, game, appliedEffects == null ? null : new ArrayList<>(appliedEffects));
            }
            return returnState;
        }
    }

    public boolean hasTopHalf(Game game) {
        boolean value = topLastZoneChangeCounter == topHalfCard.getZoneChangeCounter(game)
                && halves.contains(topHalfCard.getId());
        if (!value) {
            // TODO: sync code with deleting halfs ref smells bad - looks like melds have problems with zcc sync (topLastZoneChangeCounter)
            halves.remove(topHalfCard);
        }
        return value;
    }

    public boolean hasBottomHalf(Game game) {
        boolean value = bottomLastZoneChangeCounter == bottomHalfCard.getZoneChangeCounter(game)
                && halves.contains(bottomHalfCard.getId());
        if (!value) {
            // TODO: sync code with deleting halfs ref smells bad - looks like melds have problems with zcc sync (bottomLastZoneChangeCounter)
            halves.remove(bottomHalfCard);
        }
        return value;
    }

    @Override
    public boolean moveToZone(Zone toZone, Ability source, Game game, boolean flag, List<UUID> appliedEffects) {
        // TODO: missing override method for meld cards? See removeFromZone, updateZoneChangeCounter, etc
        return super.moveToZone(toZone, source, game, flag, appliedEffects);
    }

    @Override
    public void setZone(Zone zone, Game game) {
        // TODO: missing override method for meld cards? See removeFromZone, updateZoneChangeCounter, etc
        super.setZone(zone, game);
    }

    @Override
    public boolean moveToExile(UUID exileId, String name, Ability source, Game game, List<UUID> appliedEffects) {
        // TODO: missing override method for meld cards? See removeFromZone, updateZoneChangeCounter, etc
        return super.moveToExile(exileId, name, source, game, appliedEffects);
    }

    @Override
    public boolean removeFromZone(Game game, Zone fromZone, Ability source) {
        if (isCopy()) {
            return super.removeFromZone(game, fromZone, source);
        }
        if (isMelded(game) && fromZone == Zone.BATTLEFIELD) {
            Permanent permanent = game.getPermanent(objectId);
            return permanent != null && permanent.removeFromZone(game, fromZone, source);
        }
        boolean topRemoved = hasTopHalf(game) && topHalfCard.removeFromZone(game, fromZone, source);
        if (!topRemoved) {
            // The top half isn't being moved with the pair anymore.
            halves.remove(topHalfCard);
        }
        boolean bottomRemoved = hasBottomHalf(game) && bottomHalfCard.removeFromZone(game, fromZone, source);
        if (!bottomRemoved) {
            // The bottom half isn't being moved with the pair anymore.
            halves.remove(bottomHalfCard);
        }
        return topRemoved || bottomRemoved;
    }

    @Override
    public void updateZoneChangeCounter(Game game, ZoneChangeEvent event) {
        if (isCopy() || !isMelded(game)) {
            super.updateZoneChangeCounter(game, event);
            return;
        }
        super.updateZoneChangeCounter(game, event);

        // meld support - sync halves (same as maybeRemoveFromSourceZone)
        // WARNING, PermanentMeld holds a blueprint copy of MeldCard (from ZonesHandler.prepareBlueprintCardFromSpell),
        // so additionally sync last-seen half ZCCs back to the live MeldCard
        MeldCard liveMeld = game.getMeldCard(getId());
        if (topHalfCard != null
                && topLastZoneChangeCounter == topHalfCard.getZoneChangeCounter(game)
                && halves.contains(topHalfCard.getId())) {
            topHalfCard.updateZoneChangeCounter(game, event);
            topLastZoneChangeCounter = topHalfCard.getZoneChangeCounter(game);
            if (liveMeld != null && liveMeld != this) {
                liveMeld.setTopLastZoneChangeCounter(topLastZoneChangeCounter);
            }
        }
        if (bottomHalfCard != null
                && bottomLastZoneChangeCounter == bottomHalfCard.getZoneChangeCounter(game)
                && halves.contains(bottomHalfCard.getId())) {
            bottomHalfCard.updateZoneChangeCounter(game, event);
            bottomLastZoneChangeCounter = bottomHalfCard.getZoneChangeCounter(game);
            if (liveMeld != null && liveMeld != this) {
                liveMeld.setBottomLastZoneChangeCounter(bottomLastZoneChangeCounter);
            }
        }
    }

    public Cards getHalves() {
        return halves;
    }

}
