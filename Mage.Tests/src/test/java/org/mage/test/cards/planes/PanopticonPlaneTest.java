package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Panopticon: at the beginning of your draw step, draw an additional card
 *
 * @author DarioBarrabinoDev
 */
public class PanopticonPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_ExtraCardOnTheDrawStep() {
        addPlane(playerA, Planes.PLANE_PANOPTICON);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        // playerA skips the draw on turn 1, so this is turn 3: the normal card plus the extra one
        assertHandCount(playerA, 2);
    }
}
