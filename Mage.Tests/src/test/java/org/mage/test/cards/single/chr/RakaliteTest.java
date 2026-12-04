package org.mage.test.cards.single.chr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class RakaliteTest extends CardTestPlayerBase {

    @Test
    public void test_ReturnsToHandAtEndStepAfterTargetDied() {
        // {2}: Prevent the next 1 damage that would be dealt to any target this turn.
        // Return Rakalite to its owner's hand at the beginning of the next end step.
        addCard(Zone.BATTLEFIELD, playerA, "Rakalite");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        // Lightning Bolt deals 3 damage to any target.
        addCard(Zone.HAND, playerA, "Lightning Bolt"); // {R}
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 1);

        activateManaAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{T}: Add {C}", 2);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: Prevent", "Grizzly Bears");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);

        // 3 damage with 1 prevented still deals 2 lethal damage to Grizzly Bears
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Lightning Bolt", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertHandCount(playerA, "Rakalite", 1);
        assertPermanentCount(playerA, "Rakalite", 0);
    }
}
