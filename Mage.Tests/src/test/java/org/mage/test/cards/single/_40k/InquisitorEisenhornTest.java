package org.mage.test.cards.single._40k;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class InquisitorEisenhornTest extends CardTestPlayerBase {

    @Test
    public void test_FirstDrawInstant_CreatesCherubaelToken() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or
        // sorcery card this way, create Cherubael, a legendary 4/4 black Demon creature token with flying.
        addCard(Zone.BATTLEFIELD, playerA, "Inquisitor Eisenhorn");
        // Draw a card.
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        setChoice(playerA, true); // reveal Lightning Bolt

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Lightning Bolt", 1);
        assertPermanentCount(playerA, "Cherubael", 1);
        assertPowerToughness(playerA, "Cherubael", 4, 4);
    }

    @Test
    public void test_ReplaceFirstDrawWithAbundance_StillTriggersOnNextDraw() {
        // Inquisitor Eisenhorn ruling:
        // If an effect puts a card into your hand without using the word "draw," the card wasn't drawn.
        // (2022-10-07)
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or
        // sorcery card this way, create Cherubael, a legendary 4/4 black Demon creature token with flying.
        addCard(Zone.BATTLEFIELD, playerA, "Inquisitor Eisenhorn");
        // If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library
        // until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way
        // on the bottom of your library in any order.
        addCard(Zone.BATTLEFIELD, playerA, "Abundance");
        // Draw two cards.
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        // Library bottom -> top: Plains (found by Abundance), Lightning Bolt (first real draw of turn)
        addCard(Zone.LIBRARY, playerA, "Plains");
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        // First draw: choose Abundance first so Eisenhorn is not asked or marked used
        setChoice(playerA, "Abundance"); // replacement effect order
        setChoice(playerA, true); // use Abundance
        setChoice(playerA, true); // choose land -> Plains to hand, Lightning Bolt to bottom
        // Second draw: first actual draw of the turn -> Eisenhorn applies
        setChoice(playerA, "Inquisitor Eisenhorn"); // replacement effect order
        setChoice(playerA, true); // reveal Lightning Bolt -> create Cherubael
        setChoice(playerA, false); // decline Abundance -> draw Lightning Bolt normally

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Plains", 1);
        assertHandCount(playerA, "Lightning Bolt", 1);
        assertPermanentCount(playerA, "Cherubael", 1);
    }
}
