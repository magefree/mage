package org.mage.test.cards.single.otj;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * @author JayDi85
 */
public class HollowMarauderTest extends CardTestCommander4Players {

    @Test
    public void test_Enters_TargetOpponentsDiscardSimultaneously_DrawsForLowManaValue() {
        // When this creature enters, any number of target opponents each discard a card.
        // For each of those opponents who didn't discard a card with mana value 4 or greater, draw a card.
        addCard(Zone.HAND, playerA, "Hollow Marauder"); // {6}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 7);
        //
        addCard(Zone.HAND, playerD, "Hill Giant"); // {3}{R}, MV 4 -> no draw
        addCard(Zone.HAND, playerD, "Forest");
        //
        addCard(Zone.HAND, playerC, "Grizzly Bears"); // {1}{G}, MV 2 -> +1 draw
        addCard(Zone.HAND, playerC, "Forest");
        // playerB has empty hand -> didn't discard MV 4+ -> +1 draw

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Hollow Marauder");
        addTarget(playerA, playerD); // target all 3 opponents
        addTarget(playerA, playerC);
        addTarget(playerA, playerB);
        addTarget(playerD, "Hill Giant"); // playerD discards MV 4
        addTarget(playerC, "Grizzly Bears"); // playerC chooses before discards happen

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerD, "Hill Giant", 1);
        assertGraveyardCount(playerC, "Grizzly Bears", 1);
        assertHandCount(playerD, 2 - 1);
        assertHandCount(playerC, 2 - 1);
        assertHandCount(playerB, 0);
        assertHandCount(playerA, 1 + 2); // turn 1 draw + 2 drawn (playerC MV < 4, playerB empty hand)
    }
}
