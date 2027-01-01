package org.mage.test.cards.single.znr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class TazeemRaptorTest extends CardTestPlayerBase {

    // A land you control but an opponent owns goes to the opponent's hand.
    @Test
    public void testReturnsLandToItsOwner() {
        // When Tazeem Raptor enters the battlefield, you may return a land you control to its owner's hand.
        addCard(Zone.HAND, playerA, "Tazeem Raptor"); // {2}{W}
        // {2}{U}: Exchange control of target land you control and target land an opponent controls.
        addCard(Zone.HAND, playerA, "Political Trickery");
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 7);
        addCard(Zone.BATTLEFIELD, playerB, "Forest");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Political Trickery", "Tundra^Forest");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tazeem Raptor");
        setChoice(playerA, true);
        addTarget(playerA, "Forest");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPermanentCount(playerA, "Tazeem Raptor", 1);
        assertHandCount(playerB, "Forest", 1);
        assertHandCount(playerA, "Forest", 0);
        assertPermanentCount(playerB, "Tundra", 1);
    }
}
