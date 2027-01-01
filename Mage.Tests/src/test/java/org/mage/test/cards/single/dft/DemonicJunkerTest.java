package org.mage.test.cards.single.dft;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * @author JayDi85
 */
public class DemonicJunkerTest extends CardTestPlayerBase {

    @Test
    public void test_DestroysOwnAndOpponentsCreature_GetsTwoCounters() {
        // When this Vehicle enters, for each player, destroy up to one target creature that player
        // controls. If a creature you controlled was destroyed this way, put two +1/+1 counters on
        // this Vehicle.
        addCard(Zone.HAND, playerA, "Demonic Junker"); // {6}{B}
        addCard(Zone.BATTLEFIELD, playerA, "Swamp", 7);
        addCard(Zone.BATTLEFIELD, playerA, "Grizzly Bears");
        //
        // Indestructible
        addCard(Zone.BATTLEFIELD, playerB, "Darksteel Myr");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Demonic Junker");
        addTarget(playerA, "Grizzly Bears");
        addTarget(playerA, "Darksteel Myr");

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertGraveyardCount(playerA, "Grizzly Bears", 1);
        assertPermanentCount(playerB, "Darksteel Myr", 1);
        assertCounterCount(playerA, "Demonic Junker", CounterType.P1P1, 2);
    }
}
