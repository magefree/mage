package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Planet Killer {8}
 * <p>
 * Flying, indestructible
 * This creature attacks each combat if able.
 * Whenever this creature deals combat damage to a player, put a +1/+1 counter on it for each land that player controls.
 */
public class PlanetKillerTest extends CardTestPlayerBase {

    @Test
    public void test_CountLands() {
        addCard(Zone.BATTLEFIELD, playerA, "Planet Killer");
        addCard(Zone.BATTLEFIELD, playerA, "Island");
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 3);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Planet Killer", CounterType.P1P1, 3);
        assertLife(playerB, 11);
    }
}
