package org.mage.test.cards.single.war;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class TimeWipeTest extends CardTestPlayerBase {

    // Return a creature you control to its owner's hand, then destroy all creatures.
    private static final String wipe = "Time Wipe"; // {2}{W}{W}{U}

    @Test
    public void testReturnThenDestroy() {
        addCard(Zone.HAND, playerA, wipe);
        addCard(Zone.BATTLEFIELD, playerA, "Tundra", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, wipe);
        addTarget(playerA, "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertHandCount(playerA, "Grizzly Bears", 1);
        assertGraveyardCount(playerA, "Silvercoat Lion", 1);
        assertGraveyardCount(playerB, "Hill Giant", 1);
    }
}
