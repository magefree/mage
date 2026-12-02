package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Lethe Lake: at the beginning of your upkeep, you mill ten cards
 *
 * @author DarioBarrabinoDev
 */
public class LetheLakePlaneTest extends CardTestPlayerBase {

    @Test
    public void test_UpkeepMillsTen() {
        addPlane(playerA, Planes.PLANE_LETHE_LAKE);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, 10);
    }
}
