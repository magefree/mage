package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.Collections;

/**
 * 901.6. The controller of a face up plane card is the planar controller, which is normally the active player
 * 901.9. Any time the active player has priority and the stack is empty, but only during a main phase of their
 * turn, that player may roll the planar die. Rolling the planar die costs an amount of mana equal to the number
 * of times that player has previously rolled it that turn
 *
 * @author DarioBarrabinoDev
 */
public class PlanarDieTest extends CardTestPlayerBase {

    // planar die has 9 sides: 1-2 chaos, 3-7 blank, 8-9 planar

    @Test
    public void test_PlanarControllerIsTheActivePlayer() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        runCode("plane is controlled by playerA on playerA's turn", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertEquals(info, playerA.getId(), game.getState().getCurrentPlane().getControllerId()));
        runCode("plane is controlled by playerB on playerB's turn", 2, PhaseStep.PRECOMBAT_MAIN, playerB,
                (info, player, game) -> Assert.assertEquals(info, playerB.getId(), game.getState().getCurrentPlane().getControllerId()));
        runCode("plane is controlled by playerA again on playerA's next turn", 3, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertEquals(info, playerA.getId(), game.getState().getCurrentPlane().getControllerId()));

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_OnlyActivePlayerCanRollThePlanarDie() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        checkPlayableAbility("active player can roll in their precombat main", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", true);
        checkPlayableAbility("other player can't roll in that main phase", 1, PhaseStep.PRECOMBAT_MAIN, playerB, "{0}: Roll the planar", false);
        checkPlayableAbility("active player can roll in their postcombat main", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{0}: Roll the planar", true);
        checkPlayableAbility("other player can't roll in that main phase either", 1, PhaseStep.POSTCOMBAT_MAIN, playerB, "{0}: Roll the planar", false);
        checkPlayableAbility("new active player can roll on their own turn", 2, PhaseStep.PRECOMBAT_MAIN, playerB, "{0}: Roll the planar", true);
        checkPlayableAbility("previous active player can't roll anymore", 2, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_CantRollThePlanarDieOutsideMainPhase() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        checkPlayableAbility("can't roll in upkeep", 1, PhaseStep.UPKEEP, playerA, "{0}: Roll the planar", false);
        checkPlayableAbility("can't roll in begin combat", 1, PhaseStep.BEGIN_COMBAT, playerA, "{0}: Roll the planar", false);
        checkPlayableAbility("can't roll in end step", 1, PhaseStep.END_TURN, playerA, "{0}: Roll the planar", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();
    }

    @Test
    public void test_CantRollThePlanarDieWhileStackIsNotEmpty() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        addCard(Zone.BATTLEFIELD, playerA, "Mountain");
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", playerB);
        checkPlayableAbility("can't roll with a spell on the stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", false);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("can roll again once the stack is empty", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", true);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertLife(playerB, 20 - 3);
    }

    @Test
    public void test_PlanarDieCostIncreasesWithEachRollThisTurn() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        addCard(Zone.BATTLEFIELD, playerA, "Mountain");

        // first roll of the turn is free
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 3); // blank
        checkPermanentTapped("no mana spent on the first roll", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mountain", false, 1);

        // second roll of the turn costs {1}
        activateAbility(1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 3); // blank
        checkPermanentTapped("{1} paid for the second roll", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "Mountain", true, 1);

        // third roll of the turn costs {2} and playerA has no mana left for it
        checkPlayableAbility("can't pay for the third roll", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{0}: Roll the planar", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_PlanarDieCostResetsEachTurn() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        // playerA has no mana sources, so only a roll that costs {0} is playable
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 3); // blank
        checkPlayableAbility("second roll of the turn costs {1}", 1, PhaseStep.POSTCOMBAT_MAIN, playerA, "{0}: Roll the planar", false);
        checkPlayableAbility("first roll of the next turn is free again", 3, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", true);

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_RollingThePlanarDieDoesNotUseTheStack() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 3); // blank
        runCode("rolling the planar die is a special action, so nothing goes on the stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertTrue(info, game.getStack().isEmpty()));

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();
    }

    @Test
    public void test_PlanarDieCostDoesNotResetAfterPlaneswalking() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        // playerA has no mana sources, so only a roll that costs {0} is playable
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 8); // planar symbol, so playerA planeswalks to another plane
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPlayableAbility("the roll after planeswalking still costs {1}", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar", false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

    @Test
    public void test_ChaosEnsuesUsesTheStack() {
        // Whenever you roll {CHAOS}, create a 7/7 colorless Eldrazi creature token with annihilator 1
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 1); // chaos
        runCode("chaos ensues as a triggered ability, so it waits on the stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertEquals(info, 1, game.getStack().size()));
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, "Eldrazi Token", 1);
    }

    @Test
    public void test_PlaneswalkingUsesTheStack() {
        addPlane(playerA, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM);

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 8); // planar symbol
        runCode("planeswalking is a triggered ability, so the plane is still there while it waits on the stack", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> {
                    Assert.assertEquals(info, 1, game.getStack().size());
                    Assert.assertEquals(info, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM, game.getState().getCurrentPlane().getPlaneType());
                });
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        runCode("the plane only changes once the trigger resolves", 1, PhaseStep.PRECOMBAT_MAIN, playerA,
                (info, player, game) -> Assert.assertNotEquals(info, Planes.PLANE_HEDRON_FIELDS_OF_AGADEEM, game.getState().getCurrentPlane().getPlaneType()));

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();
    }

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
