package org.mage.test.cards.single.fdn;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class TragicBansheeTest extends CardTestPlayerBase {

    @Test
    public void reductionStaysAtMinusOneAndEndsWhenTargetReturns() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Mogg Fanatic");
        addCard(Zone.HAND, playerA, "Tragic Banshee");
        addCard(Zone.BATTLEFIELD, playerB, "Plains", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Hill Giant");
        addCard(Zone.HAND, playerB, "Flicker of Fate");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tragic Banshee");
        addTarget(playerA, "Hill Giant");
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice");
        addTarget(playerA, playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        checkPT("After a creature dies", 1, PhaseStep.BEGIN_COMBAT, playerB, "Hill Giant", 2, 2);
        castSpell(1, PhaseStep.POSTCOMBAT_MAIN, playerB, "Flicker of Fate", "Hill Giant");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerB, "Hill Giant", 3, 3);
    }

    @Test
    public void morbidAppliesIfCreatureDiedBeforeTriggerResolves() {
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Mogg Fanatic");
        addCard(Zone.HAND, playerA, "Tragic Banshee");
        addCard(Zone.BATTLEFIELD, playerB, "Worldspine Wurm");

        activateAbility(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Sacrifice");
        addTarget(playerA, playerB);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Tragic Banshee");
        addTarget(playerA, "Worldspine Wurm");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPowerToughness(playerB, "Worldspine Wurm", 2, 2);
    }
}
