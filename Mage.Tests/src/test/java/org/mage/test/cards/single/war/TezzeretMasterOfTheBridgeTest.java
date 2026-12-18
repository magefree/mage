package org.mage.test.cards.single.war;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class TezzeretMasterOfTheBridgeTest extends CardTestPlayerBase {

    // +2: Tezzeret, Master of the Bridge deals X damage to each opponent, where X is the number of artifacts you
    // control. You gain X life.
    private static final String tezzeret = "Tezzeret, Master of the Bridge";

    @Test
    public void testPlusTwo() {
        addCard(Zone.BATTLEFIELD, playerA, tezzeret);
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring"); // an opponent's artifact doesn't count

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "+2:");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 2);
        assertLife(playerA, 20 + 2);
    }
}
