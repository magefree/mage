package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Academy at Tolaria West: at the beginning of your end step, if you have no cards in hand, draw seven cards
 *
 * @author DarioBarrabinoDev
 */
public class AcademyAtTolariaWestPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_EmptyHandDrawsSevenOnTheEndStep() {
        addPlane(playerA, Planes.PLANE_ACADEMY_AT_TOLARIA_WEST);

        checkHandCount("no cards before the end step", 1, PhaseStep.PRECOMBAT_MAIN, playerA, 0);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertHandCount(playerA, 7);
    }
}
