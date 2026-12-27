package org.mage.test.cards.single.ala;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class LavalancheTest extends CardTestPlayerBase {

    // Lavalanche deals X damage to target player or planeswalker and each creature
    // that player or that planeswalker's controller controls.
    private static final String lavalanche = "Lavalanche"; // {X}{B}{R}{G}

    @Test
    public void testTargetPlaneswalker() {
        addCard(Zone.HAND, playerA, lavalanche);
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Taiga", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Jace Beleren"); // loyalty 3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, lavalanche);
        setChoice(playerA, "X=2");
        addTarget(playerA, "Jace Beleren");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerB, "Jace Beleren", CounterType.LOYALTY, 1);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 20);
    }

    @Test
    public void testTargetPlayer() {
        addCard(Zone.HAND, playerA, lavalanche);
        addCard(Zone.BATTLEFIELD, playerA, "Badlands", 2);
        addCard(Zone.BATTLEFIELD, playerA, "Taiga", 3);
        addCard(Zone.BATTLEFIELD, playerB, "Jace Beleren"); // loyalty 3
        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, lavalanche);
        setChoice(playerA, "X=2");
        addTarget(playerA, playerB);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertCounterCount(playerB, "Jace Beleren", CounterType.LOYALTY, 3);
        assertGraveyardCount(playerB, "Grizzly Bears", 1);
        assertLife(playerB, 18);
    }
}
