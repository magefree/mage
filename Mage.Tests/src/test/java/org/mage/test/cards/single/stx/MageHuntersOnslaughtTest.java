package org.mage.test.cards.single.stx;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class MageHuntersOnslaughtTest extends CardTestPlayerBase {

    @Test
    public void test_BlockingCreatureControllerLosesLifeAfterTargetDestroyed() {
        // Destroy target creature or planeswalker.
        // Whenever a creature blocks this turn, its controller loses 1 life.
        addCard(Zone.HAND, playerA, "Mage Hunters' Onslaught"); // {2}{B}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 4);
        //
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2 attacker
        addCard(Zone.BATTLEFIELD, playerB, "Memnite"); // 1/1 target to destroy
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant"); // 3/3 blocker

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Mage Hunters' Onslaught", "Memnite");

        attack(1, playerA, "Grizzly Bears");
        block(1, playerB, "Hill Giant", "Grizzly Bears");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerB, "Memnite", 1);
        assertLife(playerB, 20 - 1);
    }
}
