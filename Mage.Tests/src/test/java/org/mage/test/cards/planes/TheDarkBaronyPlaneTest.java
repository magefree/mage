package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Dark Barony: whenever a nonblack card is put into a graveyard from anywhere, that player loses 1 life
 *
 * @author DarioBarrabinoDev
 */
public class TheDarkBaronyPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_NonblackCardInGraveyardLosesLife() {
        addPlane(playerA, Planes.PLANE_THE_DARK_BARONY);

        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // red, so nonblack

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
        assertLife(playerA, 20 - 1); // the bolt went to playerA's graveyard
    }
}
