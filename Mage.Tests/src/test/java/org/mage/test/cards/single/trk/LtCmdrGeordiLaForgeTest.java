package org.mage.test.cards.single.trk;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * Lt. Cmdr. Geordi La Forge {2}{U}
 * <p>
 * If you would put one or more charge counters on an artifact you control, put twice that many charge counters on that artifact instead.
 */
public class LtCmdrGeordiLaForgeTest extends CardTestPlayerBase {

    @Test
    public void test_ChargeCounters() {
        addCard(Zone.BATTLEFIELD, playerA, "Lt. Cmdr. Geordi La Forge");
        addCard(Zone.BATTLEFIELD, playerA, "Tumble Magnet");
        addCard(Zone.BATTLEFIELD, playerA, "Island", 3);
        addCard(Zone.HAND, playerA, "Everflowing Chalice"); // {0}

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Everflowing Chalice");
        setChoice(playerA, true);
        setChoice(playerA, false);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Everflowing Chalice", CounterType.CHARGE, 2);
    }

    @Test
    public void test_CountersFromOpponent() {
        addCard(Zone.BATTLEFIELD, playerA, "Lt. Cmdr. Geordi La Forge");
        addCard(Zone.HAND, playerB, "Everflowing Chalice"); // {0}
        addCard(Zone.BATTLEFIELD, playerB, "Island", 2);

        castSpell(2, PhaseStep.PRECOMBAT_MAIN, playerB, "Everflowing Chalice");
        setChoice(playerB, true);
        setChoice(playerB, false);

        setStrictChooseMode(true);
        setStopAt(2, PhaseStep.POSTCOMBAT_MAIN);
        execute();

        assertCounterCount("Everflowing Chalice", CounterType.CHARGE, 1);
    }
}
