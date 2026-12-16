package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Edge of Malacol: if a creature you control would untap during your untap step, put two +1/+1 counters
 * on it instead
 *
 * @author DarioBarrabinoDev
 */
public class EdgeOfMalacolPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_CountersInsteadOfUntapping() {
        addPlane(playerA, Planes.PLANE_EDGE_OF_MALACOL);

        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2

        attack(1, playerA, "Silvercoat Lion"); // taps it

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerB, 20 - 2);
        assertTappedCount("Silvercoat Lion", true, 1);
        assertCounterCount(playerA, "Silvercoat Lion", mage.counters.CounterType.P1P1, 2);
    }
}
