package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Eon Fog: players skip their untap steps
 *
 * @author DarioBarrabinoDev
 */
public class TheEonFogPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_PermanentsDoNotUntap() {
        addPlane(playerA, Planes.PLANE_THE_EON_FOG);

        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        checkPermanentTapped("tapped for the bolt", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Mountain", true, 1);
        checkPermanentTapped("still tapped on the next turn", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain", true, 1);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
    }
}
