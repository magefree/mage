package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBaseWithRangeAll;

/**
 * 901.6. The planar controller is the player designated as such, which is normally the active player
 * 800.4p. If the player designated as the planar controller would leave the game, instead the next player
 * in turn order that wouldn't leave the game becomes the planar controller
 *
 * @author DarioBarrabinoDev
 */
public class PlanarDieMultiplayerTest extends CardTestMultiPlayerBaseWithRangeAll {

    // Player order: A -> D -> C -> B

    @Test
    public void test_PlanarControllerFollowsTheActivePlayerAroundTheTable() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        runCode("playerA on turn 1", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertEquals(info, playerA.getId(), game.getState().getCurrentPlane().getControllerId()));
        runCode("playerD on turn 2", 2, PhaseStep.PRECOMBAT_MAIN, playerD,
                (info, player, game) -> Assert.assertEquals(info, playerD.getId(), game.getState().getCurrentPlane().getControllerId()));
        runCode("playerC on turn 3", 3, PhaseStep.PRECOMBAT_MAIN, playerC,
                (info, player, game) -> Assert.assertEquals(info, playerC.getId(), game.getState().getCurrentPlane().getControllerId()));
        runCode("playerB on turn 4", 4, PhaseStep.PRECOMBAT_MAIN, playerB,
                (info, player, game) -> Assert.assertEquals(info, playerB.getId(), game.getState().getCurrentPlane().getControllerId()));

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_OnlyTheActivePlayerCanRollWithFourPlayers() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        checkPlayableAbility("active player can roll", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", true);
        checkPlayableAbility("playerB can't roll", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "{0}: Roll the planar", false);
        checkPlayableAbility("playerC can't roll", 1, PhaseStep.PRECOMBAT_MAIN, playerC, "{0}: Roll the planar", false);
        checkPlayableAbility("playerD can't roll", 1, PhaseStep.PRECOMBAT_MAIN, playerD, "{0}: Roll the planar", false);
        checkPlayableAbility("playerD can roll on their own turn", 2, PhaseStep.PRECOMBAT_MAIN, playerD, "{0}: Roll the planar", true);
        checkPlayableAbility("playerA can't roll anymore", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_PlaneStaysWhenThePlanarControllerLeavesTheGame() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        concede(1, PhaseStep.POSTCOMBAT_MAIN, playerA);

        runCode("the plane stays and the next player in turn order gets it", 1, PhaseStep.END_TURN, playerD,
                (info, player, game) -> {
                    Assert.assertEquals(info, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM, game.getState().getCurrentPlane().getPlaneType());
                    Assert.assertEquals(info, playerD.getId(), game.getState().getCurrentPlane().getControllerId());
                });

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.PRECOMBAT_MAIN);
        execute();
    }

    @Test
    public void test_NewPlanarControllerCantRollOnTheOldActivePlayersTurn() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        concede(1, PhaseStep.PRECOMBAT_MAIN, playerA);

        // playerD became the planar controller, but playerA is still the active player of this turn
        checkPlayableAbility("playerD can't roll on playerA's turn", 1, PhaseStep.POSTCOMBAT_MAIN, playerD, "{0}: Roll the planar", false);
        checkPlayableAbility("playerD can roll on their own turn", 2, PhaseStep.PRECOMBAT_MAIN, playerD, "{0}: Roll the planar", true);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_PlaneGoesToTheNextPlayerInTurnOrderWhenAMidTableControllerLeaves() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        // turn 3 is playerC's turn, so playerC is the planar controller when they leave
        concede(3, PhaseStep.POSTCOMBAT_MAIN, playerC);

        runCode("the next player in turn order after playerC is playerB", 3, PhaseStep.END_TURN, playerB,
                (info, player, game) -> Assert.assertEquals(info, playerB.getId(), game.getState().getCurrentPlane().getControllerId()));

        setStrictChooseMode(true);
        setStopAt(4, PhaseStep.PRECOMBAT_MAIN);
        execute();
    }
}
