package org.mage.test.cards.single.atq;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class RocketLauncherTest extends CardTestPlayerBase {

    @Test
    public void test_DestroyedAtEndStepAfterTargetDied() {
        // {2}: Rocket Launcher deals 1 damage to any target. Destroy Rocket Launcher at the beginning of the next end step.
        // Activate only if you've controlled Rocket Launcher continuously since the beginning of your most recent turn.
        addCard(Zone.BATTLEFIELD, playerA, "Rocket Launcher");
        addCard(Zone.BATTLEFIELD, playerA, "Wastes", 2);
        //
        addCard(Zone.BATTLEFIELD, playerB, "Memnite"); // 1/1 target that dies to 1 damage

        activateAbility(3, PhaseStep.PRECOMBAT_MAIN, playerA, "{2}: {this} deals 1 damage", "Memnite");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.CLEANUP);
        execute();

        assertGraveyardCount(playerB, "Memnite", 1);
        assertGraveyardCount(playerA, "Rocket Launcher", 1);
        assertPermanentCount(playerA, "Rocket Launcher", 0);
    }
}
