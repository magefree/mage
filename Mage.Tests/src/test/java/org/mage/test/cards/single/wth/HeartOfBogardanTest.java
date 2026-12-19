package org.mage.test.cards.single.wth;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class HeartOfBogardanTest extends CardTestPlayerBase {

    @Test
    public void testTargetPlaneswalker() {
        // Cumulative upkeep {2}
        // When a player doesn't pay this enchantment's cumulative upkeep, this enchantment deals X damage
        // to target player or planeswalker and each creature that player or that planeswalker's controller
        // controls, where X is twice the number of age counters on this enchantment minus 2.
        addCard(Zone.BATTLEFIELD, playerA, "Heart of Bogardan");
        addCard(Zone.BATTLEFIELD, playerA, "Mountain", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Jace Beleren"); // loyalty 3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        setChoice(playerA, true); // turn 1: pay {2}
        setChoice(playerA, false); // turn 3: don't pay, 2 age counters, X = 2
        addTarget(playerA, "Jace Beleren");

        setStrictChooseMode(true);
        setStopAt(3, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Heart of Bogardan", 1);
        assertCounterCount(playerB, "Jace Beleren", CounterType.LOYALTY, 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 20);
    }
}
