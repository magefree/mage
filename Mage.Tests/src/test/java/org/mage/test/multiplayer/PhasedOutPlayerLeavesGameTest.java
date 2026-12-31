package org.mage.test.multiplayer;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestMultiPlayerBase;

/**
 * @author jeffwadsworth, DarioBarrabinoDev
 */
public class PhasedOutPlayerLeavesGameTest extends CardTestMultiPlayerBase {

    // Player order: A -> D -> C -> B

    @Test
    public void test_ControllerLeaves_NoOtherController_Exile() {
        // 702.26n
        // In a multiplayer game, game rules may cause a phased-out permanent to leave the game or to be exiled once
        // a player leaves the game. (See rules 800.4a and 800.4c.)

        // Search target opponent's library for a creature card and put that card onto the battlefield under your
        // control. Then that player shuffles.
        addCard(Zone.HAND, playerA, "Bribery"); // {3}{U}{U}
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 7);
        addCard(Zone.LIBRARY, playerD, "Silvercoat Lion");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Bribery", playerD);
        addTarget(playerA, "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        checkPermanentCount("under A's control", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silvercoat Lion", 1);
        castSpell(1, PhaseStep.BEGIN_COMBAT, playerA, "Reality Ripple", "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.BEGIN_COMBAT, playerA);
        checkPermanentCount("phased out", 1, PhaseStep.BEGIN_COMBAT, playerA, "Silvercoat Lion", 0);

        concede(1, PhaseStep.POSTCOMBAT_MAIN, playerA);
        checkPlayerInGame("A left", 1, PhaseStep.END_TURN, playerD, playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertExileCount(playerD, "Silvercoat Lion", 1);
        assertPermanentCount(playerA, 0);
    }

    @Test
    public void test_ControllerLeaves_ControlEffectEnds_ReturnToOwner() {
        // Enchant creature
        // You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerD, "Silvercoat Lion");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        checkPermanentCount("under A's control", 1, PhaseStep.PRECOMBAT_MAIN, playerA, "Silvercoat Lion", 1);
        castSpell(1, PhaseStep.BEGIN_COMBAT, playerA, "Reality Ripple", "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.BEGIN_COMBAT, playerA);
        checkPermanentCount("phased out", 1, PhaseStep.BEGIN_COMBAT, playerA, "Silvercoat Lion", 0);

        // Control Magic leaves the game with its owner, so the Lion is under D's control again and isn't exiled
        concede(1, PhaseStep.POSTCOMBAT_MAIN, playerA);
        checkPlayerInGame("A left", 1, PhaseStep.END_TURN, playerD, playerA, false);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN); // D's next turn after the turn A would have had
        execute();

        assertExileCount(playerD, "Silvercoat Lion", 0);
        assertPermanentCount(playerD, "Silvercoat Lion", 1);
    }

    @Test
    public void test_OwnerLeaves_LeavesGame() {
        // 702.26k
        // Phased-out permanents owned by a player who leaves the game also leave the game. This doesn't cause
        // zone-change abilities to trigger. See rule 800.4.

        // Enchant creature
        // You control enchanted creature.
        addCard(Zone.HAND, playerA, "Control Magic"); // {2}{U}{U}
        // Target artifact, creature, or land phases out.
        addCard(Zone.HAND, playerA, "Reality Ripple"); // {1}{U}
        addCard(Zone.BATTLEFIELD, playerA, "Island", 6);
        addCard(Zone.BATTLEFIELD, playerD, "Silvercoat Lion");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Control Magic", "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, playerA);
        castSpell(1, PhaseStep.BEGIN_COMBAT, playerA, "Reality Ripple", "Silvercoat Lion");
        waitStackResolved(1, PhaseStep.BEGIN_COMBAT, playerA);
        checkPermanentCount("phased out", 1, PhaseStep.BEGIN_COMBAT, playerA, "Silvercoat Lion", 0);

        concede(1, PhaseStep.POSTCOMBAT_MAIN, playerD);
        checkPlayerInGame("D left", 1, PhaseStep.END_TURN, playerA, playerD, false);

        setStrictChooseMode(true);
        setStopAt(5, PhaseStep.PRECOMBAT_MAIN); // A's next turn
        execute();

        assertPermanentCount(playerA, "Silvercoat Lion", 0);
        assertExileCount(playerD, "Silvercoat Lion", 0);
    }
}
