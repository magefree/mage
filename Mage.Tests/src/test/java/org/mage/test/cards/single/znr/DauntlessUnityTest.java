package org.mage.test.cards.single.znr;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class DauntlessUnityTest extends CardTestPlayerBase {

    @Test
    public void testKickedSkipsLaterCreatures() {
        // Kicker {1}{W}
        // Creatures you control get +1/+1 until end of turn. If this spell was kicked, those creatures get +2/+1 until end of turn instead.
        addCard(Zone.HAND, playerA, "Dauntless Unity"); // {1}{W}
        addCard(Zone.HAND, playerA, "Memnite"); // {0}, 1/1
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 4);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Dauntless Unity");
        setChoice(playerA, true); // use kicker
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN);
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Memnite");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertPowerToughness(playerA, "Grizzly Bears", 2 + 2, 2 + 1);
        assertPowerToughness(playerA, "Memnite", 1, 1);
    }
}
