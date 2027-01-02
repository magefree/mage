package org.mage.test.cards.single.tla;

import mage.counters.CounterType;
import mage.constants.PhaseStep;
import mage.constants.Zone;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

/**
 * {@link mage.cards.h.HonestWork Honest Work} {U}
 * Enchantment — Aura
 * Enchant creature an opponent controls
 * When this Aura enters, tap enchanted creature and remove all counters from it.
 * Enchanted creature loses all abilities and is a Citizen with base power and toughness 1/1
 * and "{T}: Add {C}" named Humble Merchant.
 */
public class HonestWorkTest extends CardTestPlayerBase {

    @Test
    public void test_TapsAndRemovesAllCounters() {
        setStrictChooseMode(true);

        addCard(Zone.BATTLEFIELD, playerB, "Grizzly Bears");
        addCounters(1, PhaseStep.UPKEEP, playerB, "Grizzly Bears", CounterType.P1P1, 2);
        addCard(Zone.HAND, playerA, "Honest Work");
        addCard(Zone.BATTLEFIELD, playerA, "Island");

        castSpell(1, PhaseStep.PRECOMBAT_MAIN, playerA, "Honest Work", "Grizzly Bears");

        setStopAt(1, PhaseStep.BEGIN_COMBAT);
        execute();

        assertTapped("Humble Merchant", true);
        assertCounterCount(playerB, "Humble Merchant", CounterType.P1P1, 0);
        assertPowerToughness(playerB, "Humble Merchant", 1, 1);
    }
}
