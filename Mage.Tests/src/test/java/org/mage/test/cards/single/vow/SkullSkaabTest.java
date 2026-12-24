package org.mage.test.cards.single.vow;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class SkullSkaabTest extends CardTestPlayerBase {

    // Exploit
    // Whenever a creature you control exploits a nontoken creature, create a 2/2 black Zombie creature token.
    private static final String skaab = "Skull Skaab"; // {U}{B}

    private void runExploit(String exploited, int zombies) {
        addCard(Zone.HAND, playerA, skaab);
        addCard(Zone.BATTLEFIELD, playerA, "Underground Sea", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, skaab);
        setChoice(playerA, true); // use exploit
        setChoice(playerA, exploited);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertGraveyardCount(playerA, exploited, 1);
        assertPermanentCount(playerA, "Zombie Token", zombies);
    }

    @Test
    public void test_ExploitsAnother() {
        runExploit("Grizzly Bears", 1);
    }

    @Test
    public void test_ExploitsItself() {
        runExploit(skaab, 1);
    }
}
