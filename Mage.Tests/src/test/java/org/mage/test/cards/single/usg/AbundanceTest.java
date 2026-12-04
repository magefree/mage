package org.mage.test.cards.single.usg;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class AbundanceTest extends CardTestPlayerBase {

    @Test
    public void test_MultiCardDraw_UseOnFirstDeclineOnSecond() {
        // Abundance ruling:
        // If you use this on a multi-card draw, each replaced draw is handled separately. In other words, you reveal
        // and then put on the bottom of the library for the first card, then do the same for the second, and so on.
        // In a multi-card draw you do not have to choose how many of those draws will be replaced before you do any
        // drawing or use of this card.
        // (2004-10-04)
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library
        // until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way
        // on the bottom of your library in any order.
        addCard(Zone.BATTLEFIELD, playerA, "Abundance");
        // Draw two cards.
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        //
        // Library bottom -> top: Plains, Grizzly Bears
        addCard(Zone.LIBRARY, playerA, "Plains");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        // First draw: use Abundance and choose land -> puts Plains in hand, Grizzly Bears on bottom
        setChoice(playerA, true); // use Abundance
        setChoice(playerA, true); // choose land
        // Second draw: decline Abundance -> draws Grizzly Bears normally
        setChoice(playerA, false); // normal card draw

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Plains", 1);
        assertHandCount(playerA, "Grizzly Bears", 1);
        assertLibraryCount(playerA, 0);
    }

    @Test
    public void test_OrderWithArchmageAscension_ApplyAbundanceFirst_SkipsArchmage() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library
        // until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way
        // on the bottom of your library in any order.
        addCard(Zone.BATTLEFIELD, playerA, "Abundance");
        // As long as this enchantment has six or more quest counters on it, if you would draw a card,
        // you may instead search your library for a card, put that card into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Archmage Ascension");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Archmage Ascension", CounterType.QUEST, 6);
        // Draw a card.
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Library bottom -> top: Plains, Grizzly Bears
        addCard(Zone.LIBRARY, playerA, "Plains");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        // Order replacement effects BEFORE any chooseUse dialog; choosing and using Abundance replaces the draw
        // completely so Archmage Ascension never prompts
        setChoice(playerA, "Abundance"); // replacement effect order
        setChoice(playerA, true); // use Abundance
        setChoice(playerA, true); // choose land -> Plains to hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Plains", 1);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
    }

    @Test
    public void test_OrderWithArchmageAscension_DeclineAbundance_AppliesArchmage() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library
        // until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way
        // on the bottom of your library in any order.
        addCard(Zone.BATTLEFIELD, playerA, "Abundance");
        // As long as this enchantment has six or more quest counters on it, if you would draw a card,
        // you may instead search your library for a card, put that card into your hand, then shuffle.
        addCard(Zone.BATTLEFIELD, playerA, "Archmage Ascension");
        addCounters(1, PhaseStep.UPKEEP, playerA, "Archmage Ascension", CounterType.QUEST, 6);
        // Draw a card.
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Library bottom -> top: Lightning Bolt, Grizzly Bears
        addCard(Zone.LIBRARY, playerA, "Lightning Bolt");
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        // Order Abundance first, decline it -> falls through to Archmage Ascension without Abundance prompting again
        setChoice(playerA, "Abundance"); // replacement effect order
        setChoice(playerA, false); // decline Abundance
        setChoice(playerA, true); // use Archmage Ascension
        addTarget(playerA, "Lightning Bolt"); // search library for Lightning Bolt

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Lightning Bolt", 1);
        assertLibraryCount(playerA, "Grizzly Bears", 1);
    }
}
