package org.mage.test.cards.single.dst;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

public class EmissaryOfHopeTest extends CardTestCommander4Players {

    @Test
    public void testBasic() {
        addCard(Zone.BATTLEFIELD, playerA, "Emissary of Hope");
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerB, "Gilded Lotus");

        attack(1, playerA, "Emissary of Hope", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 2);
        assertLife(playerB, 20 - 2);
    }

    @Test
    public void testKillsPlayer() {
        addCard(Zone.BATTLEFIELD, playerA, "Emissary of Hope");
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerB, "Gilded Lotus");
        setLife(playerB, 2);

        attack(1, playerA, "Emissary of Hope", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        Assert.assertTrue("playerB must lose", playerB.hasLost());
        assertLife(playerA, 20 + 2);
    }

    @Test
    public void testHexproofPlayer() {
        addCard(Zone.BATTLEFIELD, playerA, "Emissary of Hope");
        addCard(Zone.BATTLEFIELD, playerB, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerB, "Gilded Lotus");
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 2);
        addCard(Zone.HAND, playerA, "Everybody Lives!");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Everybody Lives!");

        attack(1, playerA, "Emissary of Hope", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20 + 2);
    }
}
