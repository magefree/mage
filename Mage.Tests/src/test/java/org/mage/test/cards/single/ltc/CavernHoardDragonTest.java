package org.mage.test.cards.single.ltc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

public class CavernHoardDragonTest extends CardTestCommander4Players {

    @Test
    public void testBasic() {
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon");
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerB, "Gilded Lotus");

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 6);
        assertPermanentCount(playerA, "Treasure Token", 2);
    }

    @Test
    public void testKillsPlayer() {
        addCard(Zone.BATTLEFIELD, playerA, "Cavern-Hoard Dragon");
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerB, "Gilded Lotus");
        setLife(playerB, 3);

        attack(1, playerA, "Cavern-Hoard Dragon", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        Assert.assertTrue("playerB must lose", playerB.hasLost());
        assertPermanentCount(playerA, "Treasure Token", 2);
    }
}
