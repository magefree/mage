package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Tazeem: creatures can't block
 *
 * @author DarioBarrabinoDev
 */
public class TazeemPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_CreaturesCantBlock() {
        addPlane(playerA, Planes.PLANE_TAZEEM);

        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears"); // 2/2

        attack(1, playerA, "Silvercoat Lion");
        block(1, playerB, "Grizzly Bears", "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 2);
        assertPermanentCount(playerB, "Grizzly Bears", 1);
    }
}
