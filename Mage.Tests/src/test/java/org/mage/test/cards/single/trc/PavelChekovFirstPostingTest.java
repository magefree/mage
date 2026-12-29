package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.player.TestPlayer;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Pavel Chekov, First Posting {2}{G}{U}
 * <p>
 * If you would draw a card, you may instead choose land or nonland and reveal cards from the top of your library until you reveal a card of the chosen kind. Put that card into your hand and put all other cards revealed this way on the bottom of your library in a random order.
 */
public class PavelChekovFirstPostingTest extends CardTestPlayerBase {

    @Test
    public void test_ChooseLand() {
        addCard(Zone.BATTLEFIELD, playerA, "Pavel Chekov, First Posting");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.HAND, playerA, "Opt"); // {U} Scry 1.  Draw a card
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest");
        addCard(Zone.LIBRARY, playerA, "Shock"); // {this} deals 2 damage to any target

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Opt");
        setChoice(playerA, true);
        setChoice(playerA, "Land");

        addTarget(playerA, TestPlayer.TARGET_SKIP); // scry

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Forest", 1);
        assertLibraryCount(playerA, "Shock", 1);
    }

    @Test
    public void test_NoCardOfChosenKind() {
        removeAllCardsFromLibrary(playerA);
        skipInitShuffling();
        addCard(Zone.LIBRARY, playerA, "Forest", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Pavel Chekov, First Posting");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U} Draw two cards

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        setChoice(playerA, true);
        setChoice(playerA, "Nonland");
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHandCount(playerA, "Forest", 1);
        assertLibraryCount(playerA, 2);
    }

    @Test
    public void test_EmptyLibrary() {
        removeAllCardsFromLibrary(playerA);
        addCard(Zone.BATTLEFIELD, playerA, "Pavel Chekov, First Posting");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Divination"); // {2}{U} Draw two cards

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Divination");
        setChoice(playerA, true);
        setChoice(playerA, "Land");
        setChoice(playerA, true);
        setChoice(playerA, "Land");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertHasNotLostTheGame(playerA);
        assertHandCount(playerA, 0);
    }
}
