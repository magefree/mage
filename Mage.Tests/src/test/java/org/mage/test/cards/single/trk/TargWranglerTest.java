package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi
 */
public class TargWranglerTest extends CardTestPlayerBase {

    private static final String targ = "Targ Wrangler";

    @Test
    public void testAttacked() {
        addCard(Zone.BATTLEFIELD, playerA, targ);
        addCard(Zone.BATTLEFIELD, playerA, "Swamp");
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");
        attack(1, playerA, targ, playerB);
        setChoice(playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertLife(playerB, 15);
        assertGraveyardCount(playerA, "Sol Ring", 1);
        assertPermanentCount(playerA, targ, 1);
    }

    @Test
    public void testDidNotAttack() {
        addCard(Zone.BATTLEFIELD, playerA, targ);
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerA, "Sol Ring", 1);
        assertPermanentCount(playerA, targ, 1);
    }
}
