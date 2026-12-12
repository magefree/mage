package org.mage.test.cards.single.sos;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class PoxPlagueTest extends CardTestPlayerBase {

    @Test
    public void test_EachPlayerLosesHalfLifeDiscardsHalfSacrificesHalfRoundedDown() {
        // Each player loses half their life, then discards half the cards in their hand, then sacrifices half
        // the permanents they control of their choice. Round down each time.
        addCard(Zone.HAND, playerA, "Pox Plague"); // {B}{B}{B}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.HAND, playerA, "Forest", 2);
        addCard(Zone.HAND, playerA, "Island");
        //
        addCard(Zone.HAND, playerB, "Forest", 2);
        addCard(Zone.HAND, playerB, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 3);

        setLife(playerA, 5);
        setLife(playerB, 5);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Pox Plague");
        addTarget(playerA, "Forest"); // playerA discards floor(3/2) = 1
        addTarget(playerB, "Forest"); // playerB discards floor(3/2) = 1 simultaneously
        addTarget(playerA, "Swamp", 2); // playerA sacrifices floor(5/2) = 2
        addTarget(playerB, "Plains"); // playerB sacrifices floor(3/2) = 1 simultaneously

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 5 - 2); // floor(5 / 2) = 2
        assertLife(playerB, 5 - 2);
        assertGraveyardCount(playerA, "Forest", 1);
        assertGraveyardCount(playerB, "Forest", 1);
        assertHandCount(playerA, 3 - 1);
        assertHandCount(playerB, 3 - 1);
        assertPermanentCount(playerA, "Swamp", 5 - 2);
        assertPermanentCount(playerB, "Plains", 3 - 1);
    }
}
