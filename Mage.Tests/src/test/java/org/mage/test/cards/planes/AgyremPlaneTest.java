package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Agyrem: whenever chaos ensues, creatures can't attack you until a player planeswalks.
 * "You" is the planar controller when chaos ensued, and the planar controller changes every turn (901.6)
 *
 * @author DarioBarrabinoDev
 */
public class AgyremPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_ChaosKeepsProtectingThePlayerWhoRolledOnLaterTurns() {
        addPlane(playerA, Planes.PLANE_AGYREM);

        addCard(Zone.BATTLEFIELD, playerB, "Silvercoat Lion"); // 2/2

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 1); // chaos
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        checkMayAttackDefender("playerB can't attack playerA on the next turn", 2, playerB, "Silvercoat Lion", playerA, false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.END_TURN);
        execute();

        assertLife(playerA, 20);
    }
}
