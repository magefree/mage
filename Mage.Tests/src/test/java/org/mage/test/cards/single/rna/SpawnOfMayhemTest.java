package org.mage.test.cards.single.rna;

import mage.constants.PhaseStep;
import mage.constants.Zone;
import mage.counters.CounterType;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

public class SpawnOfMayhemTest extends CardTestPlayerBase {

    // At the beginning of your upkeep, Spawn of Mayhem deals 1 damage to each player. Then if you have 10 or less
    // life, put a +1/+1 counter on Spawn of Mayhem.
    private static final String spawn = "Spawn of Mayhem";

    // Life is checked after the damage, so 11 life is enough.
    @Test
    public void testLifeCheckedAfterDamage() {
        addCard(Zone.BATTLEFIELD, playerA, spawn);
        setLife(playerA, 11);

        setStrictChooseMode(true);
        setStopAt(1, PhaseStep.PRECOMBAT_MAIN);
        execute();

        assertLife(playerA, 10);
        assertLife(playerB, 19);
        assertCounterCount(playerA, spawn, CounterType.P1P1, 1);
    }
}
