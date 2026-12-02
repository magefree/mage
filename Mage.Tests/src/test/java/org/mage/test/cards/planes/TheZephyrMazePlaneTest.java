package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * The Zephyr Maze: creatures with flying get +2/+0, creatures without flying get -2/+0
 *
 * @author DarioBarrabinoDev
 */
public class TheZephyrMazePlaneTest extends CardTestPlayerBase {

    @Test
    public void test_FlyingAndGroundCreaturesGetOppositeBoosts() {
        addPlane(playerA, Planes.PLANE_THE_ZEPHYR_MAZE_FOG);

        addCard(Zone.BATTLEFIELD, playerA, "Wind Drake"); // 2/2 flying
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2 without flying

        checkPT("the flyer is boosted", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Wind Drake", 4, 2);
        checkPT("the ground one is weakened", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silvercoat Lion", 0, 2);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }
}
