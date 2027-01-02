package mage.game;

import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.effects.AuraReplacementEffect;
import mage.abilities.effects.common.AttachEffect;
import mage.abilities.keyword.BestowAbility;
import mage.abilities.keyword.SneakAbility;
import mage.cards.*;
import mage.constants.AbilityType;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.filter.FilterCard;
import mage.game.command.Commander;
import mage.game.events.ZoneChangeBatchEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentCard;
import mage.game.permanent.PermanentMeld;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.TargetCard;
import mage.util.CardUtil;
import mage.util.FuzzyTestsUtil;

import java.util.*;

/**
 * Created by samuelsandeen on 9/6/16.
 *
 * @author samuelsandeen, JayDi85
 */
public final class ZonesHandler {

    public static boolean cast(ZoneChangeInfo info, Ability source, Game game) {
        if (maybeRemoveFromSourceZone(info, game, source)) {
            placeInDestinationZone(info, 0, source, game);
            // normal movement
            game.fireEvent(info.event);
            // create a batch zone change event if a card is moved to stack for casting (it's always only one card, but some effects check for batch events (one or more xxx))
            ZoneChangeBatchEvent batchEvent = new ZoneChangeBatchEvent();
            batchEvent.addEvent(info.event);
            game.fireEvent(batchEvent);
            return true;
        }
        return false;
    }

    public static boolean moveCard(ZoneChangeInfo info, Game game, Ability source) {
        List<ZoneChangeInfo> list = new ArrayList<>();
        list.add(info);
        return !moveCards(list, source, game).isEmpty();
    }

    public static List<ZoneChangeInfo> moveCards(List<ZoneChangeInfo> zoneChangeInfos, Ability source, Game game) {
        // phased-out permanents are treated as though they don't exist, so they can't be moved (702.26b),
        // but game rules (without source) can remove them when a player leaves the game (702.26k, 702.26n)
        zoneChangeInfos.removeIf(info -> {
            Permanent permanent = CardUtil.getPermanentFromCardPutToBattlefield(getTargetCard(game, info.event.getTargetId()), game);
            return source != null && permanent != null && !permanent.isPhasedIn();
        });

        // meld cards support
        // handle unmelded meld cards (when a previously melded card reference is moved again, move its remaining halves)
        for (ListIterator<ZoneChangeInfo> itr = zoneChangeInfos.listIterator(); itr.hasNext(); ) {
            ZoneChangeInfo info = itr.next();
            MeldCard card = game.getMeldCard(info.event.getTargetId());
            // Copies should be handled as normal cards.
            if (card != null && !card.isMelded(game) && !card.isCopy()) {
                ZoneChangeInfo.Unmelded unmelded = new ZoneChangeInfo.Unmelded(info, game);
                if (unmelded.additionalMoves.isEmpty()) {
                    // already moved halves somehow
                    itr.remove();
                } else if (info.event.getToZone() == Zone.BATTLEFIELD) {
                    // Expand halves into individual battlefield moves so each enters as its own permanent.
                    itr.remove();
                    for (ZoneChangeInfo additionalMove : unmelded.additionalMoves) {
                        itr.add(additionalMove);
                    }
                } else {
                    itr.set(unmelded);
                }
            }
        }

        // keep all attempted moves so one-shot flags can be cleared at the end
        List<ZoneChangeInfo> allZoneChangeInfos = new ArrayList<>(zoneChangeInfos);

        // double-faced cards support
        for (ListIterator<ZoneChangeInfo> itr = zoneChangeInfos.listIterator(); itr.hasNext(); ) {
            ZoneChangeInfo info = itr.next();
            if (!info.event.getToZone().equals(Zone.BATTLEFIELD)) {
                continue;
            }
            Card card = game.getCard(info.event.getTargetId());
            if (!(card instanceof DoubleFacedCard) && !(card instanceof DoubleFacedCardHalf)) {
                continue;
            }
            DoubleFacedCard mainCard = (DoubleFacedCard) card.getMainCard();
            if (info.faceDown) {
                // as face down - as front face (712.12a)
                //
                // 712.12a
                // While face down, a double-faced permanent can't transform or convert. If it's turned face up,
                // it will have its front face up.
                info.event.setTargetId(mainCard.getLeftHalfCard().getId());
            } else if (DoubleFacedCard.isEnterTransformed(game, mainCard)) {
                // as transformed - as back face (712.11a, 712.8a, 702.145b)
                //
                // 712.11a
                // If a spell or ability puts a double-faced card onto the battlefield "transformed" or
                // "converted," it enters the battlefield with its back face up. If a player is instructed to put a card
                // that isn't a double-faced card onto the battlefield transformed or converted, that card stays in its
                // current zone.
                // 712.8a
                // If a double-faced card or a copy of a double-faced card is cast as a spell "transformed" or
                // "converted," it's put on the stack with its back face up.
                // 702.145b
                // Daybound is found on the front faces of some double-faced cards and represents three static
                // abilities. "Daybound" means "If it is night and this permanent is represented by a double-faced
                // card, it enters transformed," "As it becomes night, if this permanent is front face up, transform
                // it," and "This permanent can't transform except due to its daybound ability." See rule 732,
                // "Day and Night."
                info.event.setTargetId(mainCard.getRightHalfCard().getId());
            } else if (card instanceof DoubleFacedCardHalf
                    && source != null
                    && (source.getAbilityType() == AbilityType.PLAY_LAND
                    || (source.getAbilityType() == AbilityType.SPELL && info.event.getFromZone() == Zone.STACK))) {
                // from stack - as chosen face (712.9, 712.10)
                //
                // 712.9
                // A player playing a modal double-faced card or a copy of a modal double-faced card as a land
                // chooses one of its faces that's a land before putting it onto the battlefield. It enters the
                // battlefield with that face up. See rule 305, "Lands."
                // 712.10
                // By default, a resolving double-faced spell that becomes a permanent is put onto the battlefield
                // with the same face up that was face up on the stack. (See rule 701.27j.)
            } else {
                // from non-stack - as front face (712.11)
                //
                // 712.11. A double-faced card put onto the battlefield from a zone other than the stack enters the
                // battlefield with its front face up by default.
                info.event.setTargetId(mainCard.getLeftHalfCard().getId());
            }
        }

        // room cards support (only the main room card can enter the battlefield)
        for (ZoneChangeInfo info : zoneChangeInfos) {
            if (!info.event.getToZone().equals(Zone.BATTLEFIELD)) {
                continue;
            }
            Card card = game.getCard(info.event.getTargetId());
            if (card instanceof RoomCardHalf) {
                info.event.setTargetId(card.getMainCard().getId());
            }
        }

        // aura support
        //
        // 303.4g
        // If an Aura is entering the battlefield and there is no legal object or player for it to enchant,
        // the Aura remains in its current zone, unless that zone is the stack. In that case, the Aura is put
        // into its owner's graveyard instead of entering the battlefield. If the Aura is a token, it isn't created.
        for (ListIterator<ZoneChangeInfo> itr = zoneChangeInfos.listIterator(); itr.hasNext(); ) {
            ZoneChangeInfo info = itr.next();
            if (!info.event.getToZone().equals(Zone.BATTLEFIELD)) {
                continue;
            }
            Card card = game.getCard(info.event.getTargetId());
            if (card == null) {
                continue;
            }
            Card auraCard = AuraReplacementEffect.findEnteringAura(game, card, info.faceDown);
            if (auraCard != null && !(source instanceof BestowAbility)) {
                SpellAbility auraSpellAbility;
                if (source instanceof SpellAbility && auraCard.getAbilities(game).contains(source)) {
                    // cast aura - use source ability
                    auraSpellAbility = (SpellAbility) source;
                } else {
                    // put to battlefield by another effect - use default spell
                    auraSpellAbility = auraCard.getSpellAbility();
                }
                if (auraSpellAbility != null) {
                    if (auraSpellAbility.getTargets().isEmpty()) {
                        throw new IllegalArgumentException("Something wrong, found etb aura with empty spell ability or without any targets: " + auraCard + ", source: " + source);
                    }
                    if (!auraSpellAbility.getTargets().get(0).copy().withNotTarget(true).canChooseOrAlreadyChosen(info.event.getPlayerId(), source, game)) {
                        itr.remove();
                    }
                }
            }
        }

        zoneChangeInfos.removeIf(zoneChangeInfo -> !maybeRemoveFromSourceZone(zoneChangeInfo, game, source));
        int createOrder = 0;
        for (ZoneChangeInfo zoneChangeInfo : zoneChangeInfos) {
            if (createOrder == 0 && Zone.BATTLEFIELD.equals(zoneChangeInfo.event.getToZone())) {
                // All permanents go to battlefield at the same time (=create order)
                createOrder = game.getState().getNextPermanentOrderNumber();
            }
            placeInDestinationZone(zoneChangeInfo, createOrder, source, game);
            if (game.getPhase() != null) { // moving cards to zones before game started does not need events
                game.addSimultaneousEvent(zoneChangeInfo.event);
            }
        }

        // enters attacking (508.4): only after the whole group is on the battlefield and effects are applied,
        // so a defender choice shows a finished game state
        // same for tokens in another place
        List<UUID> enteringAttackers = new ArrayList<>();
        for (ZoneChangeInfo zoneChangeInfo : zoneChangeInfos) {
            if (Zone.BATTLEFIELD.equals(zoneChangeInfo.event.getToZone())
                    && zoneChangeInfo.event.getTarget().isEntersAttacking()) {
                enteringAttackers.add(zoneChangeInfo.event.getTarget().getId());
            }
        }
        if (!enteringAttackers.isEmpty()) {
            game.applyEffects();
            game.getCombat().addEnteringAttackers(enteringAttackers, game);
        }

        // cleanup un-used flags and other data for non-moved objects (example: transform flags, attach target)
        // so next tries will not see it
        // (removed by 303.4g, restricted by 712.11a / 712.11b, prevented by a replacement effect, or failed)
        if (zoneChangeInfos.size() < allZoneChangeInfos.size()) {
            for (ZoneChangeInfo info : allZoneChangeInfos) {
                if (!zoneChangeInfos.contains(info)) {
                    // doubled-faced cards - etb with transform
                    DoubleFacedCard.clearEnterTransformed(game, getTargetCard(game, info.event.getTargetId()));
                    // aura - etb attach target
                    AttachEffect.pollAttachTo(game, info.event.getTargetId());
                }
            }
        }

        return zoneChangeInfos;
    }

    private static void placeInDestinationZone(ZoneChangeInfo info, int createOrder, Ability source, Game game) {
        // Handle unmelded cards
        if (info instanceof ZoneChangeInfo.Unmelded) {
            ZoneChangeInfo.Unmelded unmelded = (ZoneChangeInfo.Unmelded) info;
            Zone toZone = null;
            for (ZoneChangeInfo additionalMove : unmelded.additionalMoves) {
                toZone = additionalMove.event.getToZone();
                placeInDestinationZone(additionalMove, createOrder, source, game);
            }
            // We arbitrarily prefer the bottom half card. This should never be relevant.
            if (toZone != null) {
                game.setZone(unmelded.event.getTargetId(), toZone);
            }
            return;
        }
        // Handle normal cases
        ZoneChangeEvent event = info.event;
        Zone toZone = event.getToZone();
        Card targetCard = getTargetCard(game, event.getTargetId());

        Cards cardsToMove = null; // moving real cards
        Map<Zone, Cards> cardsToUpdate = new LinkedHashMap<>(); // updating all card's parts (must be ordered LinkedHashMap)
        cardsToUpdate.put(toZone, new CardsImpl());
        cardsToUpdate.put(Zone.OUTSIDE, new CardsImpl());
        // if we're moving a token it shouldn't be put into any zone as an object.
        if (!(targetCard instanceof Permanent) && targetCard != null) {
            if (targetCard instanceof MeldCard) {
                // meld/group cards must be independent (use can choose order)
                cardsToMove = ((MeldCard) targetCard).getHalves().copy();
                cardsToUpdate.get(toZone).addAll(cardsToMove);
            } else if (targetCard instanceof DoubleFacedCard
                    || targetCard instanceof DoubleFacedCardHalf) {
                // mdf cards must be moved as single object, but each half must be updated separately
                DoubleFacedCard mdfCard = (DoubleFacedCard) targetCard.getMainCard();
                cardsToMove = new CardsImpl(mdfCard);
                cardsToUpdate.get(toZone).add(mdfCard);
                // example: cast left side
                // result:
                // * main to battlefield
                // * left to battlefield
                // * right to outside (it helps to ignore all triggers and other effects from that card)
                switch (toZone) {
                    case STACK: {
                        Card stackCard = targetCard;
                        if (info instanceof ZoneChangeInfo.Stack && ((ZoneChangeInfo.Stack) info).spell != null) {
                            stackCard = ((ZoneChangeInfo.Stack) info).spell.getCard();
                        }
                        if (stackCard.getId().equals(mdfCard.getLeftHalfCard().getId())) {
                            // cast left
                            cardsToUpdate.get(toZone).add(mdfCard.getLeftHalfCard());
                            cardsToUpdate.get(Zone.OUTSIDE).add(mdfCard.getRightHalfCard());
                        } else if (stackCard.getId().equals(mdfCard.getRightHalfCard().getId())) {
                            // cast right
                            cardsToUpdate.get(toZone).add(mdfCard.getRightHalfCard());
                            cardsToUpdate.get(Zone.OUTSIDE).add(mdfCard.getLeftHalfCard());
                        } else {
                            // fallback: default front face
                            cardsToUpdate.get(toZone).add(mdfCard.getLeftHalfCard());
                            cardsToUpdate.get(Zone.OUTSIDE).add(mdfCard.getRightHalfCard());
                        }
                        break;
                    }
                    case BATTLEFIELD:
                        if (targetCard.getId().equals(mdfCard.getLeftHalfCard().getId())) {
                            // play left
                            cardsToUpdate.get(toZone).add(mdfCard.getLeftHalfCard());
                            cardsToUpdate.get(Zone.OUTSIDE).add(mdfCard.getRightHalfCard());
                        } else if (targetCard.getId().equals(mdfCard.getRightHalfCard().getId())) {
                            // play right
                            cardsToUpdate.get(toZone).add(mdfCard.getRightHalfCard());
                            cardsToUpdate.get(Zone.OUTSIDE).add(mdfCard.getLeftHalfCard());
                        } else {
                            throw new IllegalStateException("Wrong mdf card move to " + toZone + " in placeInDestinationZone");
                        }
                        break;
                    default:
                        // move front side to destination zone; for transforming DFC keep inactive back side outside
                        if (mdfCard instanceof ModalDoubleFacedCard) {
                            // TODO: mdfc - put both sides cause need cost reduction to work (must be reworked someday)
                            cardsToUpdate.get(toZone).add(mdfCard.getLeftHalfCard());
                            cardsToUpdate.get(toZone).add(mdfCard.getRightHalfCard());
                        } else {
                            cardsToUpdate.get(toZone).add(mdfCard.getLeftHalfCard());
                            cardsToUpdate.get(Zone.OUTSIDE).add(mdfCard.getRightHalfCard());
                        }
                        break;
                }
            } else if (targetCard instanceof RoomCard || targetCard instanceof RoomCardHalf) {
                // Room cards must be moved as single object
                RoomCard roomCard = (RoomCard) targetCard.getMainCard();
                cardsToMove = new CardsImpl(roomCard);
                cardsToUpdate.get(toZone).add(roomCard);
                switch (toZone) {
                    case STACK:
                    case BATTLEFIELD:
                        // We don't want room halves to ever be on the battlefield
                        cardsToUpdate.get(Zone.OUTSIDE).add(roomCard.getLeftHalfCard());
                        cardsToUpdate.get(Zone.OUTSIDE).add(roomCard.getRightHalfCard());
                        break;
                    default:
                        // move all parts
                        cardsToUpdate.get(toZone).add(roomCard.getLeftHalfCard());
                        cardsToUpdate.get(toZone).add(roomCard.getRightHalfCard());
                        // If we aren't casting onto the stack or etb'ing, we need to clear this state
                        // (countered, memory lapsed etc)
                        // This prevents the state persisting for a put into play effect later
                        roomCard.setLastCastHalf(null);
                        break;
                }
            } else {
                cardsToMove = new CardsImpl(targetCard);
                cardsToUpdate.get(toZone).addAll(cardsToMove);
            }

            Player owner = game.getPlayer(targetCard.getOwnerId());
            switch (toZone) {
                case HAND:
                    for (Card card : cardsToMove.getCards(game)) {
                        game.getPlayer(card.getOwnerId()).getHand().add(card);
                    }
                    break;
                case GRAVEYARD:
                    for (Card card : chooseOrder(
                            "order to put in graveyard (last chosen will be on top)",
                            cardsToMove, owner, source, game)) {
                        game.getPlayer(card.getOwnerId()).getGraveyard().add(card);
                    }
                    break;
                case LIBRARY:
                    if (info instanceof ZoneChangeInfo.Library && ((ZoneChangeInfo.Library) info).top) {
                        // on top
                        for (Card card : chooseOrder(
                                "order to put on top of library (last chosen will be topmost)",
                                cardsToMove, owner, source, game)) {
                            game.getPlayer(card.getOwnerId()).getLibrary().putOnTop(card, game);
                        }
                    } else {
                        // on bottom
                        for (Card card : chooseOrder(
                                "order to put on bottom of library (last chosen will be bottommost)",
                                cardsToMove, owner, source, game)) {
                            game.getPlayer(card.getOwnerId()).getLibrary().putOnBottom(card, game);
                        }
                    }
                    break;
                case EXILED:
                    for (Card card : cardsToMove.getCards(game)) {
                        if (info instanceof ZoneChangeInfo.Exile && ((ZoneChangeInfo.Exile) info).id != null) {
                            ZoneChangeInfo.Exile exileInfo = (ZoneChangeInfo.Exile) info;
                            game.getExile().createZone(exileInfo.id, exileInfo.name).add(card);
                        } else {
                            game.getExile().getPermanentExile().add(card);
                        }
                    }
                    break;
                case COMMAND:
                    // There should never be more than one card here.
                    for (Card card : cardsToMove.getCards(game)) {
                        game.addCommander(new Commander(card));
                    }
                    break;
                case STACK:
                    // There should never be more than one card here.
                    for (Card card : cardsToMove.getCards(game)) {
                        Spell spell;
                        if (info instanceof ZoneChangeInfo.Stack && ((ZoneChangeInfo.Stack) info).spell != null) {
                            spell = ((ZoneChangeInfo.Stack) info).spell;
                        } else {
                            spell = new Spell(card, card.getSpellAbility().copy(), card.getOwnerId(), event.getFromZone(), game);
                        }
                        spell.syncZoneChangeCounterOnStack(card, game);
                        game.getState().setZone(spell.getId(), Zone.STACK);
                        game.getState().setZone(card.getId(), Zone.STACK);
                        game.getStack().push(game, spell);
                    }
                    break;
                case BATTLEFIELD:
                    Permanent permanent = event.getTarget();
                    game.addPermanent(permanent, createOrder);
                    game.getPermanentsEntering().remove(permanent.getId());
                    break;
                default:
                    throw new UnsupportedOperationException("to Zone " + toZone + " not supported yet");
            }
        }

        // update zone in main (also covers tokens and meld card)
        game.setZone(event.getTargetId(), event.getToZone());

        // update zone in all card parts (meld cards, double-faced half cards, room half cards)
        cardsToUpdate.forEach((zone, cards) -> {
            for (Card card : cards.getCards(game)) {
                game.setZone(card.getId(), zone);
            }
        });

        // runtime check to make sure no bad zones
        if (targetCard instanceof DoubleFacedCard || targetCard instanceof DoubleFacedCardHalf) {
            DoubleFacedCard.checkGoodZones(game, (DoubleFacedCard) targetCard.getMainCard());
        }

        // reset meld status
        if (targetCard instanceof MeldCard) {
            if (event.getToZone() != Zone.BATTLEFIELD) {
                ((MeldCard) targetCard).setMelded(false, game);
            }
        }
    }

    public static Card getTargetCard(Game game, UUID targetId) {
        Card card = game.getCard(targetId);
        if (card != null) {
            return card;
        }

        card = game.getMeldCard(targetId);
        if (card != null) {
            return card;
        }

        return game.getPermanent(targetId);
    }

    private static boolean maybeRemoveFromSourceZone(ZoneChangeInfo info, Game game, Ability source) {
        ZoneChangeEvent event = info.event;

        // Handle Unmelded Cards
        if (info instanceof ZoneChangeInfo.Unmelded) {
            ZoneChangeInfo.Unmelded unmelded = (ZoneChangeInfo.Unmelded) info;
            MeldCard meld = game.getMeldCard(event.getTargetId());
            for (Iterator<ZoneChangeInfo> itr = unmelded.additionalMoves.iterator(); itr.hasNext(); ) {
                ZoneChangeInfo additionalMove = itr.next();
                if (!maybeRemoveFromSourceZone(additionalMove, game, source)) {
                    itr.remove();
                } else if (Objects.equals(additionalMove.event.getTargetId(), meld.getTopHalfCard().getId())) {
                    meld.setTopLastZoneChangeCounter(meld.getTopHalfCard().getZoneChangeCounter(game));
                } else if (Objects.equals(additionalMove.event.getTargetId(), meld.getBottomHalfCard().getId())) {
                    meld.setBottomLastZoneChangeCounter(meld.getBottomHalfCard().getZoneChangeCounter(game));
                }
            }
            if (unmelded.additionalMoves.isEmpty()) {
                return false;
            }
            // We arbitrarily prefer the bottom half card. This should never be relevant.
            meld.updateZoneChangeCounter(game, unmelded.additionalMoves.get(unmelded.additionalMoves.size() - 1).event);
            return true;
        }

        // Handle all normal cases
        Card card = getTargetCard(game, event.getTargetId());
        if (card == null) {
            // if we can't find the card we can't remove it.
            return false;
        }

        boolean isGoodToMove = false;
        if (info.faceDown) {
            // any card can be moved as face down (doubled-faced cards also support face down)
            isGoodToMove = true;
        } else if (event.getToZone().equals(Zone.BATTLEFIELD)) {
            boolean wantToTransform = DoubleFacedCard.isEnterTransformed(game, card);
            if (wantToTransform && !(card instanceof DoubleFacedCardHalf)) {
                // on non double-faced card - restrict etb
                //
                // 712.11a
                // If a spell or ability puts a double-faced card onto the battlefield "transformed" or
                // "converted," it enters the battlefield with its back face up. If a player is instructed to put a card
                // that isn't a double-faced card onto the battlefield transformed or converted, that card stays in its
                // current zone.
                isGoodToMove = false;
            } else {
                // on non permanent - restrict etb
                //
                // 712.11b
                // If a player is instructed to put a double-faced card onto the battlefield with an instant or
                // sorcery face up, that card stays in its current zone. If that zone is the stack, that card is put into
                // its owner's graveyard instead.
                isGoodToMove = card.isPermanent(game);
            }
        } else {
            // other zones allows to move
            isGoodToMove = true;
        }
        if (!isGoodToMove) {
            return false;
        }

        // TODO: is it buggy? Card characteristics are global - if you change face down then it will be
        //  changed in original card too, not in blueprint only
        card.setFaceDown(info.faceDown, game);

        boolean success = false;
        if (!game.replaceEvent(event)) {
            Zone fromZone = event.getFromZone();
            if (event.getToZone() == Zone.BATTLEFIELD) {
                // PUT TO BATTLEFIELD AS PERMANENT
                // prepare card and permanent (card must contain full data, even for face down)
                // if needed to take attributes from the spell (e.g. color of spell was changed)
                card = prepareBlueprintCardFromSpell(card, event, game);

                // controlling player can be replaced so use event player now
                Permanent permanent;
                if (card instanceof MeldCard) {
                    permanent = new PermanentMeld(card, event.getPlayerId(), game);
                } else if (card instanceof RoomCardHalf) {
                    // main room card must be processed before that call (e.g. only main room card can be moved to battlefield)
                    throw new IllegalStateException("Unexpected trying of move room half card to battlefield instead main");
                } else if (card instanceof DoubleFacedCard) {
                    // main mdf card must be processed before that call (e.g. only halves can be moved to battlefield)
                    throw new IllegalStateException("Unexpected trying of move mdf card to battlefield instead half");
                } else if (card instanceof Permanent) {
                    throw new IllegalStateException("Unexpected trying of move permanent to battlefield instead card");
                } else {
                    permanent = new PermanentCard(card, event.getPlayerId(), game);
                }

                // put onto battlefield with possible counters
                game.getPermanentsEntering().put(permanent.getId(), permanent);

                permanent.setTapped(info instanceof ZoneChangeInfo.Battlefield
                        && ((ZoneChangeInfo.Battlefield) info).tapped);

                // if need prototyped or sneaked version
                if (Zone.STACK == event.getFromZone()) {
                    Spell spell = game.getSpellOrLKIStack(event.getTargetId());
                    if (spell != null) {
                        permanent.setPrototyped(spell.isPrototyped());
                        // TODO: if more sneak style mechanics arrive then combine to shared logic and methods like CardUtil.getForcedAttackingDefenders(Game game, Ability source)
                        Set<UUID> sneakDefenders = SneakAbility.getSneakDefenders(spell, game);
                        if (sneakDefenders != null) {
                            permanent.setTapped(true);
                            permanent.setEntersAttacking(sneakDefenders);
                        }
                    }
                }

                permanent.setFaceDown(info.faceDown, game);
                if (info.faceDown) {
                    // TODO: need research cards with "setFaceDown(false"
                    // TODO: delete after new release and new face down bugs (old code remove face down status from a card for unknown reason), 2024-02-20
                    //card.setFaceDown(false, game);
                }

                // make sure the controller of all continuous effects of this card are switched to the current controller
                game.setScopeRelevant(true);
                try {
                    game.getContinuousEffects().setController(permanent.getId(), permanent.getControllerId());
                    if (permanent.entersBattlefield(source, game, fromZone, true)
                            && card.removeFromZone(game, fromZone, source)) {
                        success = true;
                        event.setTarget(permanent);

                        // tests only: inject fuzzy data with random phased out permanents
                        FuzzyTestsUtil.addRandomPhasedOutPermanent(permanent, source, game);
                    } else {
                        // revert controller to owner if permanent does not enter
                        game.getContinuousEffects().setController(permanent.getId(), permanent.getOwnerId());
                        game.getPermanentsEntering().remove(permanent.getId());
                    }
                } finally {
                    game.setScopeRelevant(false);
                }
            } else if (event.getTarget() != null) {
                // PUT PERMANENT TO OTHER ZONE (e.g. remove only)
                Permanent target = event.getTarget();
                success = target.removeFromZone(game, fromZone, source)
                        && game.getPlayer(target.getControllerId()).removeFromBattlefield(target, source, game);
            } else {
                // PUT CARD TO OTHER ZONE
                success = card.removeFromZone(game, fromZone, source);
            }
        }
        if (success) {
            // change ZCC on real enter
            // warning, tokens creation code uses same zcc logic as cards (+1 zcc on enter to battlefield)
            // so if you want to change zcc logic here (but I know you don't) then change token code
            // too in TokenImpl.putOntoBattlefieldHelper
            // KickerTest do many tests for token's zcc
            if (event.getToZone() == Zone.BATTLEFIELD && event.getTarget() != null) {
                event.getTarget().updateZoneChangeCounter(game, event);
            } else if (!(card instanceof Permanent)) {
                card.updateZoneChangeCounter(game, event);
            }
        }
        return success;
    }

    public static List<Card> chooseOrder(String message, Cards cards, Player player, Ability source, Game game) {
        List<Card> order = new ArrayList<>();
        if (cards.isEmpty()) {
            return order;
        }
        Cards remaining = cards.copy();
        TargetCard target = new TargetCard(Zone.ALL, new FilterCard(message));
        target.setRequired(true);
        while (player.canRespond() && remaining.size() > 1) {
            player.choose(Outcome.Neutral, remaining, target, source, game);
            Card card = remaining.get(target.getFirstTarget(), game);
            if (card != null) {
                order.add(card);
                remaining.remove(target.getFirstTarget());
                target.clearChosen();
            } else {
                break;
            }
        }
        order.addAll(remaining.getCards(game));
        return order;
    }

    private static Card prepareBlueprintCardFromSpell(Card card, ZoneChangeEvent event, Game game) {
        card = card.copy();
        if (Zone.STACK == event.getFromZone()) {
            // TODO: wtf, why only colors!? Must research and remove colors workaround or add all other data like types too
            Spell spell = game.getSpellOrLKIStack(event.getTargetId());

            // old version
            if (false && spell != null && !spell.isFaceDown(game)) {
                if (!card.getColor(game).equals(spell.getColor(game))) {
                    // the card that is referenced to in the permanent is copied and the spell attributes are set to this copied card
                    card.getColor(game).setColor(spell.getColor(game));
                }
            }

            // new version
            if (true && spell != null && spell.getSpellAbility() != null) {
                Card characteristics = spell.getSpellAbility().getCharacteristics(game);
                if (!characteristics.isFaceDown(game)) {
                    if (!spell.getCard().getColor(game).equals(characteristics.getColor(game))
                            && !card.getColor(game).equals(characteristics.getColor(game))) {
                        // TODO: don't work with prototyped spells (setColor can't set colorless color)
                        card.getColor(game).setColor(characteristics.getColor(game));
                    }
                }
            }
        }
        return card;
    }

}
