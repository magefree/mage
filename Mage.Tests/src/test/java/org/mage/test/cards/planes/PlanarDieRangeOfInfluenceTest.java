package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBase;

/**
 * 801.18. Plane cards are exempt from the limited range of influence, so every player can roll the planar die
 * on their own turn no matter who the planar controller is
 *
 * @author DarioBarrabinoDev
 */
public class PlanarDieRangeOfInfluenceTest extends CardTestMultiPlayerBase {

    // Player order: A -> D -> C -> B, with a range of influence of one

    @Test
    public void test_EveryPlayerCanRollOnTheirTurnWithLimitedRange() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        checkPlayableAbility("playerA on turn 1", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", true);
        checkPlayableAbility("playerD on turn 2", 2, PhaseStep.PRECOMBAT_MAIN, playerD, "{0}: Roll the planar", true);
        checkPlayableAbility("playerC on turn 3", 3, PhaseStep.PRECOMBAT_MAIN, playerC, "{0}: Roll the planar", true);
        checkPlayableAbility("playerB on turn 4", 4, PhaseStep.PRECOMBAT_MAIN, playerB, "{0}: Roll the planar", true);

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_PlayerOutsideTheControllerRangeStillCantRoll() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        // playerC is not a neighbour of playerA, so it is outside playerA's range of influence
        runCode("playerC is outside playerA's range", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertFalse(info, player.hasPlayerInRange(playerC.getId())));
        checkPlayableAbility("playerC still can't roll on playerA's turn", 1, PhaseStep.PRECOMBAT_MAIN, playerC, "{0}: Roll the planar", false);
        checkPlayableAbility("and playerC can roll on their own turn", 3, PhaseStep.PRECOMBAT_MAIN, playerC, "{0}: Roll the planar", true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();
    }
}
