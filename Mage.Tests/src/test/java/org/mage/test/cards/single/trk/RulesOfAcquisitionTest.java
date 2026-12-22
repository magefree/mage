package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author PedroSeraggi
 */
public class RulesOfAcquisitionTest extends CardTestPlayerBase {

    private static final String rules = "Rules of Acquisition";
    private static final String bears = "Balduvian Bears";

    @Test
    public void testGain() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerB, bears);
        addCard(Zone.HAND, playerA, rules);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, rules);
        setModeChoice(playerA, "1");
        addTarget(playerA, bears);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.END_TURN);
        execute();

        assertPermanentCount(playerA, bears, 1);
        assertHandCount(playerB, 3);
        assertHandCount(playerA, 0);
    }

    @Test
    public void testGive() {
        addCard(Zone.BATTLEFIELD, playerA, "Island", 5);
        addCard(Zone.BATTLEFIELD, playerA, "Sol Ring");
        addCard(Zone.BATTLEFIELD, playerB, bears);
        addCard(Zone.HAND, playerA, rules);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, rules);
        setModeChoice(playerA, "2");
        addTarget(playerA, playerB);
        addTarget(playerA, "Sol Ring");

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.UPKEEP);
        execute();

        assertPermanentCount(playerB, "Sol Ring", 1);
        assertHandCount(playerA, 3);
        assertHandCount(playerB, 0);
    }
}
