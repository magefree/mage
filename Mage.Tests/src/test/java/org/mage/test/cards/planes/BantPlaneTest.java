package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Bant: all creatures have exalted
 *
 * @author DarioBarrabinoDev
 */
public class BantPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_AttackingAloneGetsExalted() {
        addPlane(playerA, Planes.PLANE_BANT);

        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2

        attack(1, playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
    }
}
