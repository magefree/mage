package org.mage.test.cards.single.m19;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class FrayingOmnipotenceTest extends CardTestPlayerBase {

    @Test
    public void test_EachPlayerLosesHalfLifeDiscardsHalfSacrificesHalf() {
        // Fraying Omnipotence ruling:
        // When Fraying Omnipotence resolves, first each player loses the appropriate amount of life at once.
        // Next, the player whose turn it is chooses an appropriate number of cards in hand without revealing them,
        // then each other player in turn order does the same, and then those cards are all discarded simultaneously.
        // Then, the player whose turn it is chooses an appropriate number of creatures they control. Each other
        // player in turn order does the same, knowing choices made by previous players. Finally, all of the chosen
        // creatures are sacrificed simultaneously.
        // (2018-07-13)

        // Each player loses half their life, then discards half the cards in their hand, then sacrifices half
        // the creatures they control of their choice. Round up each time.
        addCard(Zone.HAND, playerA, "Fraying Omnipotence"); // {3}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.HAND, playerA, "Forest", 2);
        addCard(Zone.HAND, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears", 3);
        //
        addCard(Zone.HAND, playerB, "Forest", 2);
        addCard(Zone.HAND, playerB, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears", 3);

        setLife(playerA, 5);
        setLife(playerB, 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Fraying Omnipotence");
        addTarget(playerA, "Forest^Island"); // playerA discards ceil(3/2) = 2
        addTarget(playerB, "Forest^Island"); // playerB discards ceil(3/2) = 2 simultaneously
        addTarget(playerA, "Grizzly Bears", 2); // playerA sacrifices ceil(3/2) = 2
        addTarget(playerB, "Grizzly Bears", 2); // playerB sacrifices ceil(3/2) = 2 simultaneously

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 5 - 3); // ceil(5 / 2) = 3
        assertLife(playerB, 5 - 3);
        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerA, "Island", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertGraveyardCount(playerB, "Island", 1);
        assertHandCount(playerA, 3 - 2);
        assertHandCount(playerB, 3 - 2);
        assertPermanentCount(playerA, "Grizzly Bears", 3 - 2);
        assertPermanentCount(playerB, "Grizzly Bears", 3 - 2);
    }
}
