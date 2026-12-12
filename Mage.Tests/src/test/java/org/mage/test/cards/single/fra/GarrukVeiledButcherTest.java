package org.mage.test.cards.single.fra;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * @author JayDi85
 */
public class GarrukVeiledButcherTest extends CardTestCommander4Players {

    @Test
    public void test_Minus3_EachOpponentDiscardsTwoSimultaneously_DrawsForNonNonland() {
        // -3: Each opponent discards two cards. For each opponent who didn't discard two nonland cards this way, draw a card.
        addCard(Zone.BATTLEFIELD, playerA, "Garruk, Veiled Butcher"); // starting loyalty 5
        //
        addCard(Zone.HAND, playerD, "Grizzly Bears");
        addCard(Zone.HAND, playerD, "Runeclaw Bear");
        addCard(Zone.HAND, playerD, "Forest");
        //
        addCard(Zone.HAND, playerC, "Grizzly Bears");
        addCard(Zone.HAND, playerC, "Forest");
        addCard(Zone.HAND, playerC, "Island");
        //
        addCard(Zone.HAND, playerB, "Grizzly Bears"); // only 1 card in hand -> didn't discard 2 nonland cards

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "-3:");
        // Opponents all choose before discards happen
        addTarget(playerD, "Grizzly Bears^Runeclaw Bear"); // 2 nonland cards -> no draw
        addTarget(playerC, "Grizzly Bears^Forest"); // 1 nonland + 1 land -> +1 draw
        addTarget(playerB, "Grizzly Bears"); // only 1 card -> +1 draw

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerD, "Grizzly Bears", 1);
        assertGraveyardCount(playerD, "Runeclaw Bear", 1);
        assertGraveyardCount(playerC, "Grizzly Bears", 1);
        assertGraveyardCount(playerC, "Forest", 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertHandCount(playerD, 3 - 2);
        assertHandCount(playerC, 3 - 2);
        assertHandCount(playerB, 1 - 1);
        assertHandCount(playerA, 1 + 2); // turn 1 draw + 2 drawn from Garruk
    }
}
