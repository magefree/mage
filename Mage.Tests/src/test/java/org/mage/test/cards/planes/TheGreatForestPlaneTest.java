package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Great Forest: each creature assigns combat damage equal to its toughness rather than its power
 *
 * @author DarioBarrabinoDev
 */
public class TheGreatForestPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_DamageComesFromToughness() {
        addPlane(playerA, Planes.PLANE_THE_GREAT_FOREST);

        addCard(Zone.BATTLEFIELD, playerA, "Yoked Ox"); // 0/4

        attack(1, playerA, "Yoked Ox");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 4);
    }
}
