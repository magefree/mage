package org.mage.test.cards.single.trc;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestCommander4Players;

/**
 * Planet Killer {8}
 * <p>
 * Flying, indestructible
 * This creature attacks each combat if able.
 * Whenever this creature deals combat damage to a player, put a +1/+1 counter on it for each land that player controls.
 */
public class PlanetKillerMultiplayerTest extends CardTestCommander4Players {

    @Test
    public void test_MustAttack() {
        addCard(Zone.BATTLEFIELD, playerA, "Planet Killer");
        addCard(Zone.BATTLEFIELD, playerC, "Forest", 2);
        addCard(Zone.BATTLEFIELD, playerB, "Forest", 5);

        addTarget(playerA, playerC);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertTapped("Planet Killer", true);
    }
}
