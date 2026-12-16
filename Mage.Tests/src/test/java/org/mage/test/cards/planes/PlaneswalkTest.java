package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.Collections;

/**
 * Planeswalking moves the players to a random plane they have not been to yet, so every plane they
 * reach has to be remembered
 *
 * @author DarioBarrabinoDev
 */
public class PlaneswalkTest extends CardTestPlayerBase {

    // planar die has 9 sides: 1-2 chaos, 3-7 blank, 8-9 planar

    @Test
    public void test_VisitedPlanesAreRememberedSoPlaneswalkingDoesNotRepeatThem() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        runCode("the starting plane is remembered", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertEquals(info,
                        Collections.singletonList(Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM.getFullName()), game.getState().getSeenPlanes()));

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 8); // planar symbol
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        runCode("and so is the plane we walked to", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> {
                    Assert.assertEquals(info, 2, game.getState().getSeenPlanes().size());
                    Assert.assertTrue(info, game.getState().getSeenPlanes().contains(game.getState().getCurrentPlane().getName()));
                });

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_TheSamePlaneIsNotRememberedTwice() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        runCode("a plane is remembered only once", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertEquals(info,
                        Collections.singletonList(Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM.getFullName()), game.getState().getSeenPlanes()));

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }
}
