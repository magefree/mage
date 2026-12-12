package org.mage.test.cards.single.war;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class GodEternalKefnetTest extends CardTestPlayerBase {

    @Test
    public void test_Reduce_NormalSpell() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or sorcery
        // card this way, copy that card and you may cast the copy. That copy costs {2} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "God-Eternal Kefnet");
        //
        // Precision Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Precision Bolt"); // sorcery {2}{R}
        addCard(Zone.LIBRARY, playerA, "Grizzly Bears"); // creature
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        // draw on tune 3 - bear - ignore
        setChoice(playerA, true);

        // draw on tune 5 - bolt - reveal and cast
        setChoice(playerA, true); // reveal
        setChoice(playerA, true); // cast
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Precision Bolt", 1);
        assertGraveyardCount(playerA, "Precision Bolt", 0);
        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_Reduce_Split() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or sorcery
        // card this way, copy that card and you may cast the copy. That copy costs {2} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "God-Eternal Kefnet");
        //
        // Fire {1}{R}
        // Fire deals 2 damage divided as you choose among one or two target creatures and/or players.
        // Ice {1}{U}
        // Tap target permanent.
        // Draw a card.
        addCard(Zone.LIBRARY, playerA, "Fire // Ice");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        showAvailableMana("before", 1, PhaseStep.PRECOMBAT_MAIN, playerA);
        setChoice(playerA, true); // reveal
        setChoice(playerA, true); // cast
        setChoice(playerA, "Cast Fire");
        addTargetAmount(playerA, playerB, 2);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Fire // Ice", 1);
        assertGraveyardCount(playerA, "Fire // Ice", 0);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void test_ReplaceFirstDrawWithAbundance_StillTriggersOnNextDraw() {
        // God-Eternal Kefnet ruling:
        // If an effect puts a card into your hand without using the word "draw," the card wasn't drawn.
        // (2019-05-03)
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or sorcery
        // card this way, copy that card and you may cast the copy. That copy costs {2} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "God-Eternal Kefnet");
        // If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library
        // until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way
        // on the bottom of your library in any order.
        addCard(Zone.BATTLEFIELD, playerA, "Abundance");
        // Draw two cards.
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3); // pays Divination {2}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1); // pays Precision Bolt copy ({2}{R} - {2} = {R})
        //
        // Library bottom -> top: Plains (found by Abundance), Precision Bolt (drawn second, first real draw of turn)
        addCard(Zone.LIBRARY, playerA, "Plains");
        // Precision Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Precision Bolt"); // {2}{R}

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {U}", 3);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        // First draw of Divination: choose Abundance first so Kefnet is neither asked nor consumed
        setChoice(playerA, "Abundance"); // replacement effect order
        setChoice(playerA, true); // use Abundance
        setChoice(playerA, true); // choose land -> reveals Precision Bolt (bottom) and Plains (to hand)
        // Second draw of Divination: still the first actual draw of the turn -> Kefnet applies
        setChoice(playerA, "God-Eternal Kefnet"); // replacement effect order
        setChoice(playerA, true); // reveal Precision Bolt
        setChoice(playerA, true); // copy and cast Precision Bolt for {R}
        addTarget(playerA, playerB);
        setChoice(playerA, false); // decline Abundance so Precision Bolt is drawn normally

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Plains", 1);
        assertHandCount(playerA, "Precision Bolt", 1);
        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_DeclineRevealWithOtherReplacement_NotAskedAgain() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or sorcery
        // card this way, copy that card and you may cast the copy. That copy costs {2} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "God-Eternal Kefnet");
        // If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library
        // until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way
        // on the bottom of your library in any order.
        addCard(Zone.BATTLEFIELD, playerA, "Abundance");
        // Draw a card.
        addCard(Zone.HAND, playerA, "Think Twice"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 2);
        //
        // Precision Bolt deals 3 damage to any target.
        addCard(Zone.LIBRARY, playerA, "Precision Bolt");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Think Twice");
        setChoice(playerA, "God-Eternal Kefnet"); // choose Kefnet first
        setChoice(playerA, false); // decline reveal
        setChoice(playerA, false); // decline Abundance -> Kefnet must NOT ask a second time

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Precision Bolt", 1);
        assertLife(playerB, 20);
    }

    @Test
    public void test_Reduce_Adventure() {
        removeAllCardsFromHand(playerA);
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();

        // You may reveal the first card you draw each turn as you draw it. Whenever you reveal an instant or sorcery
        // card this way, copy that card and you may cast the copy. That copy costs {2} less to cast.
        addCard(Zone.BATTLEFIELD, playerA, "God-Eternal Kefnet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1); // pays Unlikely Meeting ({2}{U} - {2} = {U})
        // Legendary Creature — Time Lord Doctor (found by Unlikely Meeting)
        addCard(Zone.LIBRARY, playerA, "The First Doctor");
        // Twice Upon a Time {4}{U}{U} Sorcery // Unlikely Meeting {2}{U} Sorcery — Adventure:
        // Search your library for a Doctor card, reveal it, put it into your hand, then shuffle.
        addCard(Zone.LIBRARY, playerA, "Twice Upon a Time");

        setChoice(playerA, true); // reveal Twice Upon a Time
        setChoice(playerA, true); // copy and cast for {2} less
        setChoice(playerA, "Cast Unlikely Meeting");
        addTarget(playerA, "The First Doctor");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.BEGIN_COMBAT);
        execute();

        assertHandCount(playerA, "Twice Upon a Time", 1);
        assertHandCount(playerA, "The First Doctor", 1);
        assertExileCount(playerA, "Twice Upon a Time", 0);
    }
}