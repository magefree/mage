package org.mage.test.cards.planes;

import mage.constants.PhaseStep;
import mage.constants.Planes;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Astral Arena: whenever chaos ensues, it deals 2 damage to each creature.
 * Its "no more than one creature can attack" restriction reads the attackers already declared, so the test
 * framework cannot check it: a refused attack leaves an unused command and fails the run
 *
 * @author DarioBarrabinoDev
 */
public class AstralArenaPlaneTest extends CardTestPlayerBase {

    @Test
    public void test_ChaosDealsTwoDamageToEachCreature() {
        addPlane(playerA, Planes.PLANE_ASTRAL_ARENA);

        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2
        addCard(Zone.BATTLEFIELD, playerB, "Colossal Dreadmaw"); // 6/6

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{0}: Roll the planar");
        setDieRollResult(playerA, 1); // chaos
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertGraveyardCount(playerA, "Silvercoat Lion", 1);
        assertPermanentCount(playerB, "Colossal Dreadmaw", 1);
    }
}
