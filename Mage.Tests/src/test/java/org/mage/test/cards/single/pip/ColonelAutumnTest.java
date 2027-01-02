package org.mage.test.cards.single.pip;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class ColonelAutumnTest extends CardTestPlayerBase {

    // Lifelink
    // Exploit
    // Other legendary creatures you control have exploit.
    // Whenever a creature you control exploits a creature, put a +1/+1 counter on each creature you control.
    private static final String autumn = "Colonel Autumn"; // {1}{W}{B}

    private static final String isamaru = "Isamaru, Hound of Konda"; // {W}, 2/2

    @Test
    public void test_ExploitsItself() {
        addCard(Zone.HAND, playerA, autumn);
        addCard(Zone.BATTLEFIELD, playerA, "Scrubland", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, autumn);
        setChoice(playerA, true); // use exploit
        setChoice(playerA, autumn);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, autumn, 1);
        assertPowerToughness(playerA, "Grizzly Bears", 3, 3);
    }

    @Test
    public void test_ExploitedByAnother() {
        addCard(Zone.BATTLEFIELD, playerA, autumn);
        addCard(Zone.HAND, playerA, isamaru);
        addCard(Zone.BATTLEFIELD, playerA, "Plains", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, isamaru);
        setChoice(playerA, true); // use exploit
        setChoice(playerA, autumn);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, autumn, 1);
        assertPowerToughness(playerA, isamaru, 3, 3);
    }

    @Test
    public void test_LeftBeforeExploit() {
        // If Colonel Autumn isn't on the battlefield as an exploit ability of a creature you control resolves,
        // Colonel Autumn's last ability won't trigger.
        // (2024-03-08)
        addCard(Zone.HAND, playerA, autumn);
        addCard(Zone.BATTLEFIELD, playerA, "Scrubland", 3);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears"); // 2/2
        addCard(Zone.BATTLEFIELD, playerA, "Silvercoat Lion"); // 2/2
        addCard(Zone.HAND, playerB, "Lightning Bolt");
        addCard(Zone.BATTLEFIELD, playerB, "Mountain", 1);

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, autumn);
        waitStackResolved(1, PhaseStep.PRECOMBAT_MAIN, 1); // exploit trigger on stack
        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerB, "Lightning Bolt", autumn);
        setChoice(playerA, true); // use exploit
        setChoice(playerA, "Silvercoat Lion");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, autumn, 1);
        assertGraveyardCount(playerA, "Silvercoat Lion", 1);
        assertPowerToughness(playerA, "Grizzly Bears", 2, 2);
    }
}
