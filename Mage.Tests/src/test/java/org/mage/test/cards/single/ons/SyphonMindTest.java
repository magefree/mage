package org.mage.test.cards.single.ons;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * @author JayDi85
 */
public class SyphonMindTest extends CardTestCommander4Players {

    @Test
    public void test_EachOtherPlayerDiscardsSimultaneously_ControllerDraws() {
        // Each other player discards a card. You draw a card for each card discarded this way.
        addCard(Zone.HAND, playerA, "Syphon Mind"); // {3}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.HAND, playerD, "Forest");
        addCard(Zone.HAND, playerD, "Island");
        addCard(Zone.HAND, playerC, "Forest");
        addCard(Zone.HAND, playerC, "Island");
        // playerB has empty hand

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Syphon Mind");
        addTarget(playerD, "Forest"); // playerD chooses first
        addTarget(playerC, "Forest"); // playerC chooses before discards happen

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerD, "Forest", 1);
        assertGraveyardCount(playerC, "Forest", 1);
        assertHandCount(playerD, 2 - 1);
        assertHandCount(playerC, 2 - 1);
        assertHandCount(playerB, 0);
        assertHandCount(playerA, 1 + 2); // turn 1 draw + 2 drawn for 2 discards
    }
}
