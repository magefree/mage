package org.mage.test.cards.single.m21;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class RookieMistakeTest extends CardTestPlayerBase {

    // Until end of turn, target creature gets +0/+2 and another target creature gets -2/-0.
    private static final String mistake = "Rookie Mistake"; // {U}

    @Test
    public void testEachTargetGetsItsBoost() {
        addCard(Zone.HAND, playerA, mistake);
        addCard(Zone.BATTLEFIELD, playerA, "Island", 1);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, mistake, "Grizzly Bears^Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 2, 2 + 2);
        assertPowerToughness(playerB, "Hill Giant", 3 - 2, 3);
    }
}
