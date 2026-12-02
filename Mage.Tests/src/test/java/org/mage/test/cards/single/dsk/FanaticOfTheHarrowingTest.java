package org.mage.test.cards.single.dsk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class FanaticOfTheHarrowingTest extends CardTestPlayerBase {

    @Test
    public void test_EachPlayerDiscards_ControllerDraws() {
        // When this creature enters, each player discards a card. If you discarded a card this way, draw a card.
        addCard(Zone.HAND, playerA, "Fanatic of the Harrowing"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Island");
        addCard(Zone.HAND, playerB, "Forest");
        addCard(Zone.HAND, playerB, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fanatic of the Harrowing");
        addTarget(playerA, "Forest"); // playerA chooses first
        addTarget(playerB, "Forest"); // playerB chooses before discards happen

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 2 - 1 + 1); // 2 cards - 1 discarded + 1 drawn
        assertHandCount(playerB, 2 - 1);
    }

    @Test
    public void test_ControllerEmptyHand_DoesNotDraw() {
        // When this creature enters, each player discards a card. If you discarded a card this way, draw a card.
        addCard(Zone.HAND, playerA, "Fanatic of the Harrowing"); // {3}{B}, last card in hand
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.HAND, playerB, "Forest");
        addCard(Zone.HAND, playerB, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fanatic of the Harrowing");
        addTarget(playerB, "Forest"); // only playerB has cards to discard

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 0); // did not discard, so must not draw
        assertHandCount(playerB, 2 - 1);
    }

    @Test
    public void test_OpponentEmptyHand_ControllerDiscardsAndDraws() {
        // When this creature enters, each player discards a card. If you discarded a card this way, draw a card.
        addCard(Zone.HAND, playerA, "Fanatic of the Harrowing"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerA, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fanatic of the Harrowing");
        addTarget(playerA, "Forest"); // playerB has empty hand

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Forest", 1);
        assertHandCount(playerA, 2 - 1 + 1); // 2 cards - 1 discarded + 1 drawn
        assertHandCount(playerB, 0);
    }

    @Test
    public void test_SingleCardInHand_DiscardsAndDraws() {
        // When this creature enters, each player discards a card. If you discarded a card this way, draw a card.
        addCard(Zone.HAND, playerA, "Fanatic of the Harrowing"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.HAND, playerA, "Forest");
        addCard(Zone.HAND, playerB, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fanatic of the Harrowing");
        addTarget(playerA, "Forest");
        addTarget(playerB, "Forest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 1 - 1 + 1); // 1 card - 1 discarded + 1 drawn
        assertHandCount(playerB, 1 - 1);
    }
}
